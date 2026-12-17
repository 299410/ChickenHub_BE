package com.chickenhub.ordering.service;

import com.chickenhub.catalog.domain.Product;
import com.chickenhub.catalog.domain.UnitOfMeasure;
import com.chickenhub.catalog.repository.ProductRepository;
import com.chickenhub.catalog.repository.UnitOfMeasureRepository;
import com.chickenhub.ordering.domain.StoreOrder;
import com.chickenhub.ordering.domain.StoreOrderItem;
import com.chickenhub.ordering.domain.StoreOrderStatus;
import com.chickenhub.ordering.domain.StoreOrderStatusHistory;
import com.chickenhub.ordering.dto.request.*;
import com.chickenhub.ordering.dto.response.AllocatableOrderItemDto;
import com.chickenhub.ordering.dto.response.ConfirmedDemandResponse;
import com.chickenhub.ordering.dto.response.StoreOrderItemResponse;
import com.chickenhub.ordering.dto.response.StoreOrderResponse;
import com.chickenhub.ordering.dto.response.StoreOrderStatusHistoryResponse;
import com.chickenhub.ordering.repository.StoreOrderItemRepository;
import com.chickenhub.ordering.repository.StoreOrderRepository;
import com.chickenhub.ordering.repository.StoreOrderStatusHistoryRepository;
import com.chickenhub.organization.domain.FranchiseStore;
import com.chickenhub.organization.repository.FranchiseStoreRepository;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import com.chickenhub.shared.exception.ResourceNotFoundException;
import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreOrderServiceImpl implements StoreOrderService {

    private final StoreOrderRepository orderRepository;
    private final StoreOrderItemRepository orderItemRepository;
    private final StoreOrderStatusHistoryRepository statusHistoryRepository;
    private final FranchiseStoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final UnitOfMeasureRepository uomRepository;

    @Value("${chickenhub.ordering.cutoff-time:16:00}")
    private String cutoffTimeString;

    @Override
    @Transactional
    public StoreOrderResponse createOrder(CreateStoreOrderRequest request, Long authenticatedStoreId, Long userId, String userEmail) {
        if (authenticatedStoreId == null) {
            throw new DomainRuleViolationException("User is not assigned to any franchise store");
        }
        FranchiseStore store = getStoreOrThrow(authenticatedStoreId);

        String orderNumber = generateOrderNumber();
        StoreOrder order = new StoreOrder(orderNumber, store.getId(), request.getRequestedDeliveryDate(), request.getNote());

        // Validate and populate items (BR-CAT-01: Product must be ACTIVE and orderable)
        for (CreateOrderItemRequest itemReq : request.getItems()) {
            Product product = getProductOrThrow(itemReq.getProductId());
            validateOrderableProduct(product);
            getUomOrThrow(itemReq.getUomId());
            order.addItem(product.getId(), itemReq.getUomId(), itemReq.getRequestedQuantity());
        }

        StoreOrder saved = orderRepository.save(order);

        // Record initial status history
        recordStatusHistory(saved.getId(), StoreOrderStatus.DRAFT, StoreOrderStatus.DRAFT, userId, userEmail, "Khởi tạo đơn hàng bản nháp");

        log.info("StoreOrder created with id={} orderNumber={} by user={}", saved.getId(), saved.getOrderNumber(), userEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse submitOrder(Long orderId, Long authenticatedStoreId, Long userId, String userEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        assertStoreOwnership(order, authenticatedStoreId);

        // BR-CAT-01: Re-validate all products are still ACTIVE and orderable at submit time
        for (StoreOrderItem item : order.getItems()) {
            Product product = getProductOrThrow(item.getProductId());
            validateOrderableProduct(product);
        }

        // OBR-02 / BR-ORD-11: Evaluate cut-off at submit time; late order moves to next delivery cycle unless Coordinator overrode
        String cutoffShiftNote = applyCutoffAtSubmissionIfLate(order);

        StoreOrderStatus previousStatus = order.getStatus();
        order.submit();

        StoreOrder saved = orderRepository.save(order);
        String historyReason = cutoffShiftNote != null
                ? "Cửa hàng gửi đơn đặt hàng lên Bếp trung tâm (" + cutoffShiftNote + ")"
                : "Cửa hàng gửi đơn đặt hàng lên Bếp trung tâm";
        recordStatusHistory(saved.getId(), previousStatus, StoreOrderStatus.SUBMITTED, userId, userEmail, historyReason);

        log.info("StoreOrder submitted with id={} orderNumber={} by user={}", saved.getId(), saved.getOrderNumber(), userEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse updateOrder(Long orderId, UpdateStoreOrderRequest request, Long authenticatedStoreId, Long userId, String userEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        assertStoreOwnership(order, authenticatedStoreId);

        order.updateDeliveryDate(request.getRequestedDeliveryDate());
        order.updateNote(request.getNote());
        order.clearItems();

        for (CreateOrderItemRequest itemReq : request.getItems()) {
            Product product = getProductOrThrow(itemReq.getProductId());
            validateOrderableProduct(product);
            getUomOrThrow(itemReq.getUomId());
            order.addItem(product.getId(), itemReq.getUomId(), itemReq.getRequestedQuantity());
        }

        StoreOrder saved = orderRepository.save(order);
        recordStatusHistory(saved.getId(), saved.getStatus(), saved.getStatus(), userId, userEmail, "Cửa hàng cập nhật nội dung đơn hàng");

        log.info("StoreOrder updated with id={} orderNumber={} by user={}", saved.getId(), saved.getOrderNumber(), userEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse overrideCutoff(Long orderId, OverrideCutoffRequest request, Long coordinatorUserId, String coordinatorEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        LocalDate previousDate = order.getRequestedDeliveryDate();

        order.applyCutoffOverride(request.getRequestedDeliveryDate(), request.getReason());
        StoreOrder saved = orderRepository.save(order);

        recordStatusHistory(
                saved.getId(),
                saved.getStatus(),
                saved.getStatus(),
                coordinatorUserId,
                coordinatorEmail,
                String.format("Ghi đè giờ chốt đơn (Cut-off Override): %s -> %s. Lý do: %s",
                        previousDate, saved.getRequestedDeliveryDate(), request.getReason().trim())
        );

        log.info("StoreOrder cutoff overridden id={} orderNumber={} newDeliveryDate={} by={}",
                saved.getId(), saved.getOrderNumber(), saved.getRequestedDeliveryDate(), coordinatorEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse startReview(Long orderId, Long coordinatorUserId, String coordinatorEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        StoreOrderStatus previousStatus = order.getStatus();

        order.startReview();
        StoreOrder saved = orderRepository.save(order);

        recordStatusHistory(saved.getId(), previousStatus, StoreOrderStatus.UNDER_REVIEW, coordinatorUserId, coordinatorEmail,
                "Điều phối viên tiếp nhận rà soát và khóa quyền sửa của cửa hàng");

        log.info("StoreOrder review started with id={} orderNumber={} by coordinator={}", saved.getId(), saved.getOrderNumber(), coordinatorEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse requestRevision(Long orderId, RevisionOrderRequest request, Long coordinatorUserId, String coordinatorEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        StoreOrderStatus previousStatus = order.getStatus();

        order.requestRevision(request.getNote());
        StoreOrder saved = orderRepository.save(order);

        recordStatusHistory(saved.getId(), previousStatus, StoreOrderStatus.REVISION_REQUESTED, coordinatorUserId, coordinatorEmail,
                request.getNote());

        log.info("StoreOrder revision requested with id={} orderNumber={} by coordinator={}", saved.getId(), saved.getOrderNumber(), coordinatorEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse approveOrder(Long orderId, ApproveOrderRequest request, Long coordinatorUserId, String coordinatorEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        StoreOrderStatus previousStatus = order.getStatus();

        // 1. Collect current prices for all products in this order
        Map<Long, BigDecimal> catalogPrices = new HashMap<>();
        for (StoreOrderItem item : order.getItems()) {
            Product product = getProductOrThrow(item.getProductId());
            catalogPrices.put(product.getId(), product.getCurrentPrice());
        }

        // 2. Collect approved quantities if provided in request
        Map<Long, BigDecimal> approvedQuantities = new HashMap<>();
        if (request != null && request.getItems() != null) {
            for (ApproveOrderItemRequest approveItem : request.getItems()) {
                approvedQuantities.put(approveItem.getProductId(), approveItem.getApprovedQuantity());
            }
        }

        // 3. Approve and snapshot prices (BR-ORD-08, BR-ORD-09, BR-ORD-10)
        String agreementNote = request != null ? request.getAdjustmentAgreementNote() : null;
        order.approve(coordinatorUserId, coordinatorEmail, approvedQuantities, catalogPrices, agreementNote);
        StoreOrder saved = orderRepository.save(order);

        String approveHistoryReason = (agreementNote != null && !agreementNote.trim().isEmpty())
                ? "Đơn hàng được phê duyệt, chốt số lượng cam kết và đóng băng đơn giá snapshot. Thỏa thuận điều chỉnh: " + agreementNote.trim()
                : "Đơn hàng được phê duyệt, chốt số lượng cam kết và đóng băng đơn giá snapshot";
        recordStatusHistory(saved.getId(), previousStatus, StoreOrderStatus.APPROVED, coordinatorUserId, coordinatorEmail,
                approveHistoryReason);

        log.info("StoreOrder approved with id={} orderNumber={} totalAmount={} by coordinator={}",
                saved.getId(), saved.getOrderNumber(), saved.getTotalAmount(), coordinatorEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse rejectOrder(Long orderId, RejectOrderRequest request, Long coordinatorUserId, String coordinatorEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        StoreOrderStatus previousStatus = order.getStatus();

        order.reject(request.getReason());
        StoreOrder saved = orderRepository.save(order);

        recordStatusHistory(saved.getId(), previousStatus, StoreOrderStatus.REJECTED, coordinatorUserId, coordinatorEmail,
                request.getReason());

        log.info("StoreOrder rejected with id={} orderNumber={} by coordinator={}", saved.getId(), saved.getOrderNumber(), coordinatorEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public StoreOrderResponse cancelOrder(Long orderId, CancelOrderRequest request, Long actorUserId, String actorEmail, Long userStoreId, boolean isStoreStaff) {
        StoreOrder order = getOrderOrThrow(orderId);
        if (isStoreStaff) {
            assertStoreOwnership(order, userStoreId);
        }

        StoreOrderStatus previousStatus = order.getStatus();
        order.cancel(request.getReason(), isStoreStaff);
        StoreOrder saved = orderRepository.save(order);

        recordStatusHistory(saved.getId(), previousStatus, StoreOrderStatus.CANCELLED, actorUserId, actorEmail,
                request.getReason());

        log.info("StoreOrder cancelled with id={} orderNumber={} by user={}", saved.getId(), saved.getOrderNumber(), actorEmail);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StoreOrderResponse getOrderById(Long orderId, Long userStoreId, boolean isStoreStaff) {
        StoreOrder order = getOrderOrThrow(orderId);
        if (isStoreStaff) {
            assertStoreOwnership(order, userStoreId);
        }
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StoreOrderResponse> getStoreOrders(Long storeId, StoreOrderStatus status, LocalDate deliveryDate, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<StoreOrder> spec = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (storeId != null) {
                predicates.add(cb.equal(root.get("storeId"), storeId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (deliveryDate != null) {
                predicates.add(cb.equal(root.get("requestedDeliveryDate"), deliveryDate));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<StoreOrder> page = orderRepository.findAll(spec, pageable);
        return PageResponse.of(page.map(this::mapToResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StoreOrderResponse> getOrdersForApproval(StoreOrderStatus status, LocalDate deliveryDate, Long storeId, PageRequestDto pageRequest) {
        Pageable pageable = PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), Sort.by(Sort.Direction.ASC, "requestedDeliveryDate"));

        Specification<StoreOrder> spec = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else {
                predicates.add(root.get("status").in(StoreOrderStatus.SUBMITTED, StoreOrderStatus.UNDER_REVIEW, StoreOrderStatus.REVISION_REQUESTED));
            }
            if (deliveryDate != null) {
                predicates.add(cb.equal(root.get("requestedDeliveryDate"), deliveryDate));
            }
            if (storeId != null) {
                predicates.add(cb.equal(root.get("storeId"), storeId));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<StoreOrder> page = orderRepository.findAll(spec, pageable);
        return PageResponse.of(page.map(this::mapToResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfirmedDemandResponse> getConfirmedDemand(LocalDate deliveryDate, Long productId) {
        List<StoreOrder> orders = orderRepository.findByRequestedDeliveryDateAndStatusIn(
                deliveryDate,
                List.of(StoreOrderStatus.APPROVED, StoreOrderStatus.FULFILLING)
        );

        Map<Long, BigDecimal> aggregatedDemand = new HashMap<>();
        for (StoreOrder o : orders) {
            for (StoreOrderItem i : o.getItems()) {
                if (productId == null || Objects.equals(i.getProductId(), productId)) {
                    BigDecimal qty = i.getApprovedQuantity() != null ? i.getApprovedQuantity() : i.getRequestedQuantity();
                    aggregatedDemand.merge(i.getProductId(), qty, BigDecimal::add);
                }
            }
        }

        List<ConfirmedDemandResponse> result = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : aggregatedDemand.entrySet()) {
            Product product = productRepository.findById(entry.getKey()).orElse(null);
            if (product != null) {
                UnitOfMeasure uom = uomRepository.findById(product.getUomId()).orElse(null);
                result.add(ConfirmedDemandResponse.builder()
                        .deliveryDate(deliveryDate)
                        .productId(product.getId())
                        .productCode(product.getProductCode())
                        .productName(product.getName())
                        .uomId(product.getUomId())
                        .uomCode(uom != null ? uom.getCode() : "N/A")
                        .totalConfirmedQuantity(entry.getValue())
                        .build());
            }
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public AllocatableOrderItemDto getAllocatableOrderItem(Long storeOrderItemId) {
        StoreOrderItem item = orderItemRepository.findById(storeOrderItemId)
                .orElseThrow(() -> new ResourceNotFoundException("StoreOrderItem", storeOrderItemId));
        StoreOrder order = item.getOrder();
        if (order.getStatus() != StoreOrderStatus.APPROVED && order.getStatus() != StoreOrderStatus.FULFILLING) {
            throw new DomainRuleViolationException(
                    "Chỉ được phân bổ sản xuất cho dòng đơn hàng ở trạng thái APPROVED hoặc FULFILLING (hiện tại: " + order.getStatus() + ")"
            );
        }
        return AllocatableOrderItemDto.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .storeOrderItemId(item.getId())
                .storeId(order.getStoreId())
                .productId(item.getProductId())
                .approvedQuantity(item.getApprovedQuantity() != null ? item.getApprovedQuantity() : BigDecimal.ZERO)
                .unitPriceSnapshot(item.getUnitPriceSnapshot() != null ? item.getUnitPriceSnapshot() : BigDecimal.ZERO)
                .requestedDeliveryDate(order.getRequestedDeliveryDate())
                .approvedAt(order.getApprovedAt())
                .orderStatus(order.getStatus())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocatableOrderItemDto> getApprovedDemandQueue(Long productId) {
        List<StoreOrder> orders = orderRepository.findByStatusInOrderByRequestedDeliveryDateAscApprovedAtAsc(
                List.of(StoreOrderStatus.APPROVED, StoreOrderStatus.FULFILLING)
        );
        List<AllocatableOrderItemDto> queue = new ArrayList<>();
        for (StoreOrder order : orders) {
            for (StoreOrderItem item : order.getItems()) {
                if (productId == null || Objects.equals(item.getProductId(), productId)) {
                    queue.add(AllocatableOrderItemDto.builder()
                            .orderId(order.getId())
                            .orderNumber(order.getOrderNumber())
                            .storeOrderItemId(item.getId())
                            .storeId(order.getStoreId())
                            .productId(item.getProductId())
                            .approvedQuantity(item.getApprovedQuantity() != null ? item.getApprovedQuantity() : BigDecimal.ZERO)
                            .unitPriceSnapshot(item.getUnitPriceSnapshot() != null ? item.getUnitPriceSnapshot() : BigDecimal.ZERO)
                            .requestedDeliveryDate(order.getRequestedDeliveryDate())
                            .approvedAt(order.getApprovedAt())
                            .orderStatus(order.getStatus())
                            .build());
                }
            }
        }
        return queue;
    }

    @Override
    @Transactional
    public void markOrderFulfillingIfApproved(Long orderId, Long actorUserId, String actorEmail) {
        StoreOrder order = getOrderOrThrow(orderId);
        if (order.getStatus() == StoreOrderStatus.APPROVED) {
            order.startFulfillment();
            orderRepository.save(order);
            recordStatusHistory(
                    order.getId(),
                    StoreOrderStatus.APPROVED,
                    StoreOrderStatus.FULFILLING,
                    actorUserId,
                    actorEmail,
                    "Xuất kho chuyến giao hàng đầu tiên (Shipment Dispatched)"
            );
            log.info("StoreOrder {} transitioned APPROVED -> FULFILLING", order.getOrderNumber());
        }
    }

    @Override
    @Transactional
    public void markOrderCompletedIfFulfilling(Long orderId, Long actorUserId, String actorEmail, String reason) {
        StoreOrder order = getOrderOrThrow(orderId);
        if (order.getStatus() == StoreOrderStatus.FULFILLING) {
            order.complete();
            orderRepository.save(order);
            recordStatusHistory(
                    order.getId(),
                    StoreOrderStatus.FULFILLING,
                    StoreOrderStatus.COMPLETED,
                    actorUserId,
                    actorEmail,
                    reason != null ? reason : "Hoàn tất nghĩa vụ đơn hàng (Accepted + Settled Shortfall >= Approved)"
            );
            log.info("StoreOrder {} transitioned FULFILLING -> COMPLETED", order.getOrderNumber());
        }
    }

    private void validateOrderableProduct(Product product) {
        if (!"ACTIVE".equalsIgnoreCase(product.getStatus()) || !product.isOrderable()) {
            throw new BaseException(
                    ErrorCode.ORDER_PRODUCT_NOT_ORDERABLE,
                    String.format("Sản phẩm '%s' (%s) không ở trạng thái ACTIVE hoặc không được phép đặt hàng",
                            product.getName(), product.getProductCode())
            );
        }
    }

    private String applyCutoffAtSubmissionIfLate(StoreOrder order) {
        if (order.isCutoffOverridden()) {
            return null;
        }
        try {
            LocalTime cutoff = LocalTime.parse(cutoffTimeString);
            LocalDate tomorrow = LocalDate.now().plusDays(1);
            if (!order.getRequestedDeliveryDate().isAfter(tomorrow) && LocalTime.now().isAfter(cutoff)) {
                LocalDate previousDate = order.getRequestedDeliveryDate();
                LocalDate nextCycleDate = LocalDate.now().plusDays(2);
                order.shiftDeliveryDateForCutoff(nextCycleDate);
                log.warn("Order {} submitted after cut-off ({}). Shifted delivery date {} -> {}",
                        order.getOrderNumber(), cutoffTimeString, previousDate, nextCycleDate);
                return String.format("Gửi sau giờ chốt đơn %s — tự động chuyển ngày giao %s -> %s",
                        cutoffTimeString, previousDate, nextCycleDate);
            }
        } catch (Exception e) {
            log.debug("Cutoff time parse error: {}", e.getMessage());
        }
        return null;
    }

    private StoreOrder getOrderOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("StoreOrder", orderId));
    }

    private FranchiseStore getStoreOrThrow(Long storeId) {
        return storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("FranchiseStore", storeId));
    }

    private Product getProductOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
    }

    private UnitOfMeasure getUomOrThrow(Long uomId) {
        return uomRepository.findById(uomId)
                .orElseThrow(() -> new ResourceNotFoundException("UnitOfMeasure", uomId));
    }

    private void assertStoreOwnership(StoreOrder order, Long userStoreId) {
        if (userStoreId == null || !Objects.equals(order.getStoreId(), userStoreId)) {
            throw new DomainRuleViolationException("You can only operate on orders belonging to your assigned store");
        }
    }

    private void recordStatusHistory(Long orderId, StoreOrderStatus fromStatus, StoreOrderStatus toStatus,
                                     Long userId, String userEmail, String reason) {
        StoreOrderStatusHistory history = new StoreOrderStatusHistory(orderId, fromStatus, toStatus, userId, userEmail, reason);
        statusHistoryRepository.save(history);
    }

    private synchronized String generateOrderNumber() {
        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = orderRepository.countByRequestedDeliveryDate(LocalDate.now());
        int randomSuffix = new Random().nextInt(900) + 100;
        return String.format("ORD-%s-%04d%d", datePrefix, (count + 1), randomSuffix);
    }

    private StoreOrderResponse mapToResponse(StoreOrder order) {
        FranchiseStore store = storeRepository.findById(order.getStoreId()).orElse(null);

        List<StoreOrderItemResponse> itemResponses = order.getItems().stream().map(item -> {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            UnitOfMeasure uom = product != null ? uomRepository.findById(product.getUomId()).orElse(null) : null;

            return StoreOrderItemResponse.builder()
                    .id(item.getId())
                    .productId(item.getProductId())
                    .productCode(product != null ? product.getProductCode() : "N/A")
                    .productName(product != null ? product.getName() : "N/A")
                    .uomId(item.getUomId())
                    .uomCode(uom != null ? uom.getCode() : "N/A")
                    .requestedQuantity(item.getRequestedQuantity())
                    .approvedQuantity(item.getApprovedQuantity())
                    .unitPriceSnapshot(item.getUnitPriceSnapshot())
                    .lineTotal(item.getLineTotal())
                    .createdAt(item.getCreatedAt())
                    .updatedAt(item.getUpdatedAt())
                    .build();
        }).collect(Collectors.toList());

        List<StoreOrderStatusHistoryResponse> historyResponses = statusHistoryRepository
                .findByOrderIdOrderByChangedAtAsc(order.getId())
                .stream()
                .map(h -> StoreOrderStatusHistoryResponse.builder()
                        .id(h.getId())
                        .fromStatus(h.getFromStatus())
                        .toStatus(h.getToStatus())
                        .toStatusDescription(h.getToStatus().getDescription())
                        .changedBy(h.getChangedBy())
                        .changedByEmail(h.getChangedByEmail())
                        .reason(h.getReason())
                        .changedAt(h.getChangedAt())
                        .build())
                .collect(Collectors.toList());

        return StoreOrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .storeId(order.getStoreId())
                .storeCode(store != null ? store.getStoreCode() : "N/A")
                .storeName(store != null ? store.getName() : "N/A")
                .requestedDeliveryDate(order.getRequestedDeliveryDate())
                .status(order.getStatus())
                .statusDescription(order.getStatus().getDescription())
                .totalAmount(order.getTotalAmount())
                .note(order.getNote())
                .rejectionReason(order.getRejectionReason())
                .cancellationReason(order.getCancellationReason())
                .revisionNote(order.getRevisionNote())
                .cutoffOverridden(order.isCutoffOverridden())
                .cutoffOverrideReason(order.getCutoffOverrideReason())
                .submittedAt(order.getSubmittedAt())
                .reviewStartedAt(order.getReviewStartedAt())
                .approvedAt(order.getApprovedAt())
                .completedAt(order.getCompletedAt())
                .cancelledAt(order.getCancelledAt())
                .approvedByUserId(order.getApprovedByUserId())
                .approvedByEmail(order.getApprovedByEmail())
                .createdBy(order.getCreatedBy())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .items(itemResponses)
                .statusHistory(historyResponses)
                .build();
    }
}
