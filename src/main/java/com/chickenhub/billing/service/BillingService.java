package com.chickenhub.billing.service;

import com.chickenhub.billing.domain.*;
import com.chickenhub.billing.dto.BillingDto;
import com.chickenhub.billing.repository.BillableTransactionRepository;
import com.chickenhub.billing.repository.BillingAdjustmentRepository;
import com.chickenhub.billing.repository.BillingStatementRepository;
import com.chickenhub.billing.repository.InvoiceRepository;
import com.chickenhub.payment.domain.PaymentStatus;
import com.chickenhub.payment.repository.PaymentRepository;
import com.chickenhub.policy.service.PolicyService;
import com.chickenhub.receiving.domain.DiscrepancyStatus;
import com.chickenhub.receiving.domain.ReceivingStatus;
import com.chickenhub.receiving.dto.ReceivingDto;
import com.chickenhub.receiving.repository.DiscrepancyRepository;
import com.chickenhub.receiving.service.ReceivingService;
import com.chickenhub.receiving.service.port.ReceivingBillingPort;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import com.chickenhub.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService implements ReceivingBillingPort {

    private static final DateTimeFormatter INV_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BillableTransactionRepository transactionRepository;
    private final InvoiceRepository invoiceRepository;
    private final BillingAdjustmentRepository adjustmentRepository;
    private final BillingStatementRepository statementRepository;
    private final PaymentRepository paymentRepository;
    private final DiscrepancyRepository discrepancyRepository;
    private final PolicyService policyService;

    @Override
    @Transactional
    public void recordBillableTransaction(
            Long storeId,
            Long receivingId,
            Long receivingItemId,
            Long storeOrderItemId,
            Long discrepancyId,
            String sourceType,
            BigDecimal acceptedQuantity,
            BigDecimal unitPriceSnapshot) {

        BillableTransaction tx = new BillableTransaction(
                storeId, receivingId, receivingItemId, storeOrderItemId,
                discrepancyId, sourceType, acceptedQuantity, unitPriceSnapshot
        );
        BillableTransaction saved = transactionRepository.save(tx);
        log.info("Recorded BillableTransaction #{} source={} storeId={} qty={} x {} = {}",
                saved.getId(), saved.getSourceType(), storeId, saved.getAcceptedQuantity(),
                saved.getUnitPriceSnapshot(), saved.getAmount());
    }

    @Transactional(readOnly = true)
    public List<BillableTransaction> listBillableTransactions(Long storeId) {
        return storeId != null
                ? transactionRepository.findByStoreIdOrderByCreatedAtDesc(storeId)
                : transactionRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    /**
     * Generates at most 1 operational Invoice for a Completed Receiving (OBR-10, BR-BIL-05).
     */
    @Transactional
    public BillingDto.InvoiceResponse createInvoiceForReceiving(Long receivingId, ReceivingService receivingService) {
        ReceivingDto.ReceivingResponse receiving = receivingService.getReceivingById(receivingId, null, false);
        if (receiving.getStatus() != ReceivingStatus.COMPLETED) {
            throw new DomainRuleViolationException("Chỉ được tạo Hóa đơn sau khi Receiving đã ở trạng thái COMPLETED");
        }
        if (invoiceRepository.existsByReceivingId(receivingId)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS,
                    "Receiving #" + receivingId + " đã có Hóa đơn hoạt động (OBR-10: tối đa 1 Invoice / Receiving)");
        }

        List<BillableTransaction> unbilled = transactionRepository.findByReceivingIdAndInvoiceIdIsNull(receivingId);
        if (unbilled.isEmpty()) {
            throw new DomainRuleViolationException("Không có BillableTransaction nào chưa lập hóa đơn cho Receiving #" + receivingId);
        }

        BigDecimal subtotal = unbilled.stream()
                .map(BillableTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int paymentTermDays = policyService.resolvePaymentTermDays(receiving.getStoreId());
        String invoiceNumber = "INV-" + LocalDate.now().format(INV_DATE_FMT) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Invoice invoice = invoiceRepository.save(new Invoice(
                invoiceNumber, receiving.getStoreId(), receivingId, subtotal, paymentTermDays));

        for (BillableTransaction tx : unbilled) {
            tx.attachToInvoice(invoice.getId());
            transactionRepository.save(tx);
        }

        log.info("Created Invoice {} for Receiving #{} (subtotal={}, termDays={})",
                invoice.getInvoiceNumber(), receivingId, invoice.getSubtotal(), paymentTermDays);
        return toInvoiceResponse(invoice);
    }

    @Transactional(readOnly = true)
    public PageResponse<BillingDto.InvoiceResponse> listInvoices(
            Long storeId, InvoiceStatus status, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(
                pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Invoice> page;
        if (storeId != null && status != null) {
            page = invoiceRepository.findByStoreIdAndStatus(storeId, status, pageable);
        } else if (storeId != null) {
            page = invoiceRepository.findByStoreId(storeId, pageable);
        } else if (status != null) {
            page = invoiceRepository.findByStatus(status, pageable);
        } else {
            page = invoiceRepository.findAll(pageable);
        }
        return PageResponse.of(page.map(this::toInvoiceResponse));
    }

    @Transactional(readOnly = true)
    public BillingDto.InvoiceResponse getInvoiceById(Long invoiceId, Long userStoreId, boolean isStoreStaff) {
        Invoice invoice = getInvoiceOrThrow(invoiceId);
        if (isStoreStaff && !Objects.equals(invoice.getStoreId(), userStoreId)) {
            throw new BaseException(ErrorCode.STORE_ACCESS_DENIED);
        }
        return toInvoiceResponse(invoice);
    }

    @Transactional
    public BillingDto.InvoiceResponse issueInvoice(Long invoiceId) {
        Invoice invoice = getInvoiceOrThrow(invoiceId);
        int paymentTermDays = policyService.resolvePaymentTermDays(invoice.getStoreId());
        invoice.issue(paymentTermDays);
        Invoice saved = invoiceRepository.save(invoice);
        log.info("Issued Invoice {} (total={}, dueDate={})", saved.getInvoiceNumber(), saved.getTotalAmount(), saved.getDueDate());
        return toInvoiceResponse(saved);
    }

    @Transactional
    public BillingDto.InvoiceResponse cancelInvoice(Long invoiceId, BillingDto.CancelInvoiceRequest request) {
        Invoice invoice = getInvoiceOrThrow(invoiceId);
        invoice.cancel(request.getReason());
        return toInvoiceResponse(invoiceRepository.save(invoice));
    }

    @Transactional
    public BillingDto.InvoiceResponse addAdjustment(Long invoiceId, BillingDto.AdjustmentRequest request, Long actorUserId) {
        Invoice invoice = getInvoiceOrThrow(invoiceId);
        BillingAdjustment adj = adjustmentRepository.save(new BillingAdjustment(
                invoiceId, request.getDiscrepancyId(), request.getType(),
                request.getAmount(), request.getReason(), actorUserId));
        invoice.applyAdjustment(adj.getType(), adj.getAmount());
        BigDecimal confirmedPaid = paymentRepository.sumConfirmedAmountByInvoiceId(invoiceId, PaymentStatus.CONFIRMED);
        invoice.refreshPaymentStatus(confirmedPaid);
        Invoice saved = invoiceRepository.save(invoice);
        log.info("Applied BillingAdjustment {} {} to Invoice {}", adj.getType(), adj.getAmount(), saved.getInvoiceNumber());
        return toInvoiceResponse(saved);
    }

    @Transactional
    public void refreshInvoicePaymentStatus(Long invoiceId) {
        Invoice invoice = getInvoiceOrThrow(invoiceId);
        BigDecimal confirmedPaid = paymentRepository.sumConfirmedAmountByInvoiceId(invoiceId, PaymentStatus.CONFIRMED);
        invoice.refreshPaymentStatus(confirmedPaid);
        invoiceRepository.save(invoice);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Monthly Billing Statement (OBR-12, FR-BST-001..003)
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional
    public BillingDto.StatementResponse createMonthlyStatement(BillingDto.CreateStatementRequest request) {
        YearMonth ym = YearMonth.of(request.getYear(), request.getMonth());
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        if (statementRepository.existsByStoreIdAndPeriodStartAndPeriodEnd(request.getStoreId(), start, end)) {
            throw new BaseException(ErrorCode.RESOURCE_ALREADY_EXISTS,
                    "Cửa hàng #" + request.getStoreId() + " đã có Bảng kê tháng " + ym);
        }

        String stmtNumber = String.format("BST-%d%02d-S%d", request.getYear(), request.getMonth(), request.getStoreId());
        BillingStatement statement = statementRepository.save(
                new BillingStatement(stmtNumber, request.getStoreId(), start, end));

        List<Invoice> eligibleInvoices = invoiceRepository
                .findByStoreIdAndInvoiceDateBetweenAndBillingStatementIdIsNull(request.getStoreId(), start, end);
        for (Invoice inv : eligibleInvoices) {
            if (inv.getStatus() != InvoiceStatus.DRAFT) {
                inv.attachToStatement(statement.getId());
                invoiceRepository.save(inv);
            }
        }

        return toStatementResponse(statement);
    }

    @Transactional(readOnly = true)
    public List<BillingDto.StatementResponse> listStatements(Long storeId) {
        List<BillingStatement> statements = storeId != null
                ? statementRepository.findByStoreIdOrderByPeriodStartDesc(storeId)
                : statementRepository.findAll(Sort.by(Sort.Direction.DESC, "periodStart"));
        return statements.stream().map(this::toStatementResponse).toList();
    }

    @Transactional
    public BillingDto.StatementResponse issueStatement(Long statementId) {
        BillingStatement statement = statementRepository.findById(statementId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Bảng kê #" + statementId));
        statement.issue();
        return toStatementResponse(statementRepository.save(statement));
    }

    @Transactional
    public BillingDto.StatementResponse closeStatement(Long statementId) {
        BillingStatement statement = statementRepository.findById(statementId)
                .orElseThrow(() -> new BaseException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy Bảng kê #" + statementId));

        List<Invoice> invoices = invoiceRepository.findByBillingStatementId(statementId);
        boolean allTerminal = invoices.stream().allMatch(Invoice::isFinanciallyTerminal);
        boolean hasUnresolvedDisputes = false;
        for (Invoice inv : invoices) {
            if (discrepancyRepository.existsByReceivingIdAndBlockingTrueAndStatusNot(
                    inv.getReceivingId(), DiscrepancyStatus.RESOLVED)) {
                hasUnresolvedDisputes = true;
                break;
            }
        }

        statement.close(allTerminal, hasUnresolvedDisputes);
        return toStatementResponse(statementRepository.save(statement));
    }

    private Invoice getInvoiceOrThrow(Long invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));
    }

    private BillingDto.InvoiceResponse toInvoiceResponse(Invoice inv) {
        BigDecimal confirmedPaid = MoneyUtils.roundMoney(
                paymentRepository.sumConfirmedAmountByInvoiceId(inv.getId(), PaymentStatus.CONFIRMED));
        BigDecimal outstanding = MoneyUtils.roundMoney(inv.getTotalAmount().subtract(confirmedPaid).max(BigDecimal.ZERO));

        return BillingDto.InvoiceResponse.builder()
                .id(inv.getId())
                .invoiceNumber(inv.getInvoiceNumber())
                .storeId(inv.getStoreId())
                .receivingId(inv.getReceivingId())
                .billingStatementId(inv.getBillingStatementId())
                .invoiceDate(inv.getInvoiceDate())
                .dueDate(inv.getDueDate())
                .subtotal(inv.getSubtotal())
                .adjustmentTotal(inv.getAdjustmentTotal())
                .totalAmount(inv.getTotalAmount())
                .confirmedPaidAmount(confirmedPaid)
                .outstandingAmount(outstanding)
                .status(inv.getStatus())
                .issuedAt(inv.getIssuedAt())
                .cancellationReason(inv.getCancellationReason())
                .transactions(transactionRepository.findByInvoiceId(inv.getId()))
                .adjustments(adjustmentRepository.findByInvoiceIdOrderByCreatedAtDesc(inv.getId()))
                .build();
    }

    private BillingDto.StatementResponse toStatementResponse(BillingStatement s) {
        List<BillingDto.InvoiceResponse> invResponses = invoiceRepository.findByBillingStatementId(s.getId())
                .stream().map(this::toInvoiceResponse).toList();
        BigDecimal total = invResponses.stream()
                .filter(i -> i.getStatus() != InvoiceStatus.CANCELLED)
                .map(BillingDto.InvoiceResponse::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return BillingDto.StatementResponse.builder()
                .id(s.getId())
                .statementNumber(s.getStatementNumber())
                .storeId(s.getStoreId())
                .periodStart(s.getPeriodStart())
                .periodEnd(s.getPeriodEnd())
                .status(s.getStatus())
                .issuedAt(s.getIssuedAt())
                .closedAt(s.getClosedAt())
                .invoiceCount(invResponses.size())
                .totalAmount(MoneyUtils.roundMoney(total))
                .invoices(invResponses)
                .build();
    }
}
