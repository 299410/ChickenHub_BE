package com.chickenhub.organization.dto;

import com.chickenhub.organization.domain.CentralKitchen;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    public static class UpdateRequest {
        @Size(max = 150, message = "Tên bếp tối đa 150 ký tự")
        private String name;
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        private String address;
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải trong khoảng [-90, 90]")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải trong khoảng [-90, 90]")
        private Double latitude;
        @DecimalMin(value = "-180.0", message = "Kinh độ phải trong khoảng [-180, 180]")
        @DecimalMax(value = "180.0", message = "Kinh độ phải trong khoảng [-180, 180]")
        private Double longitude;
        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        private String phoneNumber;
        @Pattern(regexp = "^(ACTIVE|INACTIVE)$", message = "Trạng thái bếp chỉ chấp nhận ACTIVE hoặc INACTIVE")
        private String status;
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
