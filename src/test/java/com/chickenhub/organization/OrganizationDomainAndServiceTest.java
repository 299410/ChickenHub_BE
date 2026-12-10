package com.chickenhub.organization;

import com.chickenhub.organization.domain.CentralKitchen;
import com.chickenhub.organization.domain.FranchiseStore;
import com.chickenhub.organization.domain.KitchenWarehouse;
import com.chickenhub.organization.domain.StoreWarehouse;
import com.chickenhub.organization.dto.KitchenDto;
import com.chickenhub.organization.dto.StoreDto;
import com.chickenhub.organization.repository.CentralKitchenRepository;
import com.chickenhub.organization.repository.FranchiseStoreRepository;
import com.chickenhub.organization.repository.KitchenWarehouseRepository;
import com.chickenhub.organization.repository.StoreWarehouseRepository;
import com.chickenhub.organization.service.KitchenService;
import com.chickenhub.organization.service.StoreService;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.DomainRuleViolationException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationDomainAndServiceTest {

    @Mock
    private CentralKitchenRepository kitchenRepository;
    @Mock
    private KitchenWarehouseRepository kitchenWarehouseRepository;
    @Mock
    private FranchiseStoreRepository storeRepository;
    @Mock
    private StoreWarehouseRepository storeWarehouseRepository;

    @InjectMocks
    private KitchenService kitchenService;
    @InjectMocks
    private StoreService storeService;

    @Test
    @DisplayName("CentralKitchen partial update preserves untouched fields and coordinates")
    void kitchenPartialUpdatePreservesCoordinates() {
        CentralKitchen kitchen = new CentralKitchen("CK-01", "Bếp SG", "Địa chỉ cũ", 10.81, 106.63, "0909000111");

        kitchen.updateInfo("  Bếp SG Mở Rộng  ", null, null, null, "  0909000222  ");
        kitchen.updateStatus("INACTIVE");

        assertEquals("CK-01", kitchen.getKitchenCode());
        assertEquals("Bếp SG Mở Rộng", kitchen.getName());
        assertEquals("Địa chỉ cũ", kitchen.getAddress());
        assertEquals(10.81, kitchen.getLatitude());
        assertEquals(106.63, kitchen.getLongitude());
        assertEquals("0909000222", kitchen.getPhoneNumber());
        assertEquals("INACTIVE", kitchen.getStatus());
    }

    @Test
    @DisplayName("CentralKitchen rejects blank name, out-of-range coordinates, and invalid status")
    void kitchenValidationRejectsInvalidInputs() {
        CentralKitchen kitchen = new CentralKitchen("CK-01", "Bếp SG", "Địa chỉ cũ", 10.81, 106.63, "0909000111");

        assertThrows(DomainRuleViolationException.class, () -> kitchen.updateInfo("   ", null, null, null, null));
        assertThrows(DomainRuleViolationException.class, () -> kitchen.updateInfo(null, "  ", null, null, null));
        assertThrows(DomainRuleViolationException.class, () -> kitchen.updateInfo(null, null, 95.0, null, null));
        assertThrows(DomainRuleViolationException.class, () -> kitchen.updateInfo(null, null, null, -181.0, null));
        assertThrows(DomainRuleViolationException.class, () -> kitchen.updateStatus("DELETED"));
    }

    @Test
    @DisplayName("FranchiseStore partial update normalizes email and preserves coordinates")
    void storePartialUpdatePreservesCoordinates() {
        FranchiseStore store = new FranchiseStore("FS-01", "CH Thủ Đức", "Số 1 Võ Văn Ngân", "0988111222", "old@chickenhub.vn", 10.85, 106.77);

        store.updateInfo("CH Thủ Đức New", null, "0988333444", "  NEW@CHICKENHUB.VN ", null, null);
        store.updateStatus("INACTIVE");

        assertEquals("FS-01", store.getStoreCode());
        assertEquals("CH Thủ Đức New", store.getName());
        assertEquals("Số 1 Võ Văn Ngân", store.getAddress());
        assertEquals("0988333444", store.getPhoneNumber());
        assertEquals("new@chickenhub.vn", store.getEmail());
        assertEquals(10.85, store.getLatitude());
        assertEquals(106.77, store.getLongitude());
        assertEquals("INACTIVE", store.getStatus());
    }

    @Test
    @DisplayName("FranchiseStore rejects blank name/address and invalid status")
    void storeValidationRejectsInvalidInputs() {
        FranchiseStore store = new FranchiseStore("FS-01", "CH Thủ Đức", "Số 1 Võ Văn Ngân", null, null, null, null);

        assertThrows(DomainRuleViolationException.class, () -> store.updateInfo("  ", null, null, null, null, null));
        assertThrows(DomainRuleViolationException.class, () -> store.updateInfo(null, "  ", null, null, null, null));
        assertThrows(DomainRuleViolationException.class, () -> store.updateInfo(null, null, null, null, -91.0, null));
        assertThrows(DomainRuleViolationException.class, () -> store.updateStatus("ARCHIVED"));
    }

    @Test
    @DisplayName("KitchenService.updateKitchen updates entity and returns mapped response")
    void kitchenServiceUpdateSuccess() {
        CentralKitchen existing = new CentralKitchen("CK-01", "Old Kitchen", "Old Address", 10.8, 106.6, "0901");
        KitchenWarehouse warehouse = new KitchenWarehouse(1L, "WH-CK-01", "Kho tổng");

        when(kitchenRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(kitchenRepository.save(any(CentralKitchen.class))).thenAnswer(inv -> inv.getArgument(0));
        when(kitchenWarehouseRepository.findByCentralKitchenId(any())).thenReturn(Optional.of(warehouse));

        KitchenDto.UpdateRequest req = KitchenDto.UpdateRequest.builder()
                .name("New Kitchen")
                .address("New Address")
                .status("INACTIVE")
                .build();

        KitchenDto.Response res = kitchenService.updateKitchen(1L, req);

        assertEquals("CK-01", res.getKitchenCode());
        assertEquals("New Kitchen", res.getName());
        assertEquals("New Address", res.getAddress());
        assertEquals("INACTIVE", res.getStatus());
        verify(kitchenRepository).save(existing);
    }

    @Test
    @DisplayName("KitchenService.updateKitchen throws RESOURCE_NOT_FOUND when missing")
    void kitchenServiceUpdateNotFound() {
        when(kitchenRepository.findById(99L)).thenReturn(Optional.empty());

        BaseException ex = assertThrows(BaseException.class,
                () -> kitchenService.updateKitchen(99L, KitchenDto.UpdateRequest.builder().name("X").build()));

        assertEquals(ErrorCode.RESOURCE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("StoreService.updateStore updates entity and returns mapped response")
    void storeServiceUpdateSuccess() {
        FranchiseStore existing = new FranchiseStore("FS-01", "Old Store", "Old Address", "0901", "old@ch.vn", 10.8, 106.7);
        StoreWarehouse warehouse = new StoreWarehouse(1L, "WH-FS-01", "Kho cửa hàng");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(storeRepository.save(any(FranchiseStore.class))).thenAnswer(inv -> inv.getArgument(0));
        when(storeWarehouseRepository.findByStoreId(any())).thenReturn(Optional.of(warehouse));

        StoreDto.UpdateRequest req = StoreDto.UpdateRequest.builder()
                .name("New Store")
                .email("new@ch.vn")
                .status("ACTIVE")
                .build();

        StoreDto.Response res = storeService.updateStore(1L, req);

        assertEquals("FS-01", res.getStoreCode());
        assertEquals("New Store", res.getName());
        assertEquals("new@ch.vn", res.getEmail());
        assertEquals("ACTIVE", res.getStatus());
        verify(storeRepository).save(existing);
    }

    @Test
    @DisplayName("StoreService.updateStore throws STORE_NOT_FOUND when missing")
    void storeServiceUpdateNotFound() {
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        BaseException ex = assertThrows(BaseException.class,
                () -> storeService.updateStore(99L, StoreDto.UpdateRequest.builder().name("X").build()));

        assertEquals(ErrorCode.STORE_NOT_FOUND, ex.getErrorCode());
    }
}
