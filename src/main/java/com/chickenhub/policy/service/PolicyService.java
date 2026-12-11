package com.chickenhub.policy.service;

import com.chickenhub.policy.domain.DailyProductCapacityPolicy;
import com.chickenhub.policy.domain.StorePaymentTermPolicy;
import com.chickenhub.policy.domain.SystemPolicy;
import com.chickenhub.policy.repository.DailyProductCapacityPolicyRepository;
import com.chickenhub.policy.repository.StorePaymentTermPolicyRepository;
import com.chickenhub.policy.repository.SystemPolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PolicyService {

    private final SystemPolicyRepository systemPolicyRepository;
    private final StorePaymentTermPolicyRepository storePaymentTermRepository;
    private final DailyProductCapacityPolicyRepository capacityPolicyRepository;

    @Transactional(readOnly = true)
    public SystemPolicy getSystemPolicy() {
        return systemPolicyRepository.findByPolicyKey(SystemPolicy.DEFAULT_KEY)
                .orElseGet(() -> new SystemPolicy("16:00", 15));
    }

    @Transactional
    public SystemPolicy updateOrderCutoff(String orderCutoffTime) {
        SystemPolicy policy = systemPolicyRepository.findByPolicyKey(SystemPolicy.DEFAULT_KEY)
                .orElseGet(() -> new SystemPolicy(orderCutoffTime, 15));
        policy.updateOrderCutoff(orderCutoffTime);
        return systemPolicyRepository.save(policy);
    }

    @Transactional
    public SystemPolicy updateDefaultPaymentTermDays(int days) {
        SystemPolicy policy = systemPolicyRepository.findByPolicyKey(SystemPolicy.DEFAULT_KEY)
                .orElseGet(() -> new SystemPolicy("16:00", days));
        policy.updateDefaultPaymentTermDays(days);
        return systemPolicyRepository.save(policy);
    }

    @Transactional
    public StorePaymentTermPolicy upsertStorePaymentTerm(Long storeId, int paymentTermDays) {
        StorePaymentTermPolicy policy = storePaymentTermRepository.findByStoreId(storeId)
                .map(existing -> {
                    existing.updatePaymentTermDays(paymentTermDays);
                    return existing;
                })
                .orElseGet(() -> new StorePaymentTermPolicy(storeId, paymentTermDays));
        return storePaymentTermRepository.save(policy);
    }

    /**
     * Resolves payment term days for a Store: store-specific policy if configured, else global default (OBR-11).
     */
    @Transactional(readOnly = true)
    public int resolvePaymentTermDays(Long storeId) {
        if (storeId != null) {
            Optional<StorePaymentTermPolicy> storePolicy = storePaymentTermRepository.findByStoreId(storeId);
            if (storePolicy.isPresent()) {
                return storePolicy.get().getPaymentTermDays();
            }
        }
        return getSystemPolicy().getDefaultPaymentTermDays();
    }

    @Transactional(readOnly = true)
    public List<StorePaymentTermPolicy> listStorePaymentTerms() {
        return storePaymentTermRepository.findAll();
    }

    @Transactional
    public DailyProductCapacityPolicy upsertDailyCapacity(
            Long kitchenWarehouseId, Long productId, LocalDate plannedDate, BigDecimal maxQuantity) {
        DailyProductCapacityPolicy policy = capacityPolicyRepository
                .findByKitchenWarehouseIdAndProductIdAndPlannedDate(kitchenWarehouseId, productId, plannedDate)
                .map(existing -> {
                    existing.updateMaxQuantity(maxQuantity);
                    return existing;
                })
                .orElseGet(() -> new DailyProductCapacityPolicy(kitchenWarehouseId, productId, plannedDate, maxQuantity));
        return capacityPolicyRepository.save(policy);
    }

    @Transactional(readOnly = true)
    public Optional<BigDecimal> findDailyCapacityOverride(Long kitchenWarehouseId, Long productId, LocalDate plannedDate) {
        return capacityPolicyRepository
                .findByKitchenWarehouseIdAndProductIdAndPlannedDate(kitchenWarehouseId, productId, plannedDate)
                .map(DailyProductCapacityPolicy::getMaxQuantity);
    }

    @Transactional(readOnly = true)
    public List<DailyProductCapacityPolicy> listDailyCapacities(LocalDate plannedDate) {
        return plannedDate != null
                ? capacityPolicyRepository.findByPlannedDate(plannedDate)
                : capacityPolicyRepository.findAll();
    }
}
