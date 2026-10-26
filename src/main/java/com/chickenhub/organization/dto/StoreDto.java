package com.chickenhub.organization.dto;

import com.chickenhub.organization.domain.FranchiseStore;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class StoreDto {

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Mã cửa hàng không được để trống")
        private String storeCode;
        @NotBlank(message = "Tên cửa hàng không được để trống")
        private String name;
        @NotBlank(message = "Địa chỉ không được để trống")
        private String address;
        private String phoneNumber;
        private String email;
        private Double latitude;
        private Double longitude;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String storeCode;
        private String name;
        private String address;
        private String phoneNumber;
        private String email;
        private Double latitude;
        private Double longitude;
        private String status;
        private Long warehouseId;

        public static Response fromEntity(FranchiseStore store, Long warehouseId) {
            return Response.builder()
                    .id(store.getId())
                    .storeCode(store.getStoreCode())
                    .name(store.getName())
                    .address(store.getAddress())
                    .phoneNumber(store.getPhoneNumber())
                    .email(store.getEmail())
                    .latitude(store.getLatitude())
                    .longitude(store.getLongitude())
                    .status(store.getStatus())
                    .warehouseId(warehouseId)
                    .build();
        }
    }
}
