package com.chickenhub.organization.dto;

import com.chickenhub.organization.domain.CentralKitchen;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class KitchenDto {

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Mã bếp không được để trống")
        private String kitchenCode;
        @NotBlank(message = "Tên bếp không được để trống")
        private String name;
        @NotBlank(message = "Địa chỉ không được để trống")
        private String address;
        private Double latitude;
        private Double longitude;
        private String phoneNumber;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String kitchenCode;
        private String name;
        private String address;
        private Double latitude;
        private Double longitude;
        private String phoneNumber;
        private String status;
        private Long warehouseId;

        public static Response fromEntity(CentralKitchen kitchen, Long warehouseId) {
            return Response.builder()
                    .id(kitchen.getId())
                    .kitchenCode(kitchen.getKitchenCode())
                    .name(kitchen.getName())
                    .address(kitchen.getAddress())
                    .latitude(kitchen.getLatitude())
                    .longitude(kitchen.getLongitude())
                    .phoneNumber(kitchen.getPhoneNumber())
                    .status(kitchen.getStatus())
                    .warehouseId(warehouseId)
                    .build();
        }
    }
}
