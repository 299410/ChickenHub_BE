package com.chickenhub.organization.dto;

import com.chickenhub.organization.domain.FranchiseStore;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    public static class UpdateRequest {
        @Size(max = 150, message = "Tên cửa hàng tối đa 150 ký tự")
        private String name;
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        private String address;
        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        private String phoneNumber;
        @Email(message = "Email không đúng định dạng")
        @Size(max = 150, message = "Email tối đa 150 ký tự")
        private String email;
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải trong khoảng [-90, 90]")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải trong khoảng [-90, 90]")
        private Double latitude;
        @DecimalMin(value = "-180.0", message = "Kinh độ phải trong khoảng [-180, 180]")
        @DecimalMax(value = "180.0", message = "Kinh độ phải trong khoảng [-180, 180]")
        private Double longitude;
        @Pattern(regexp = "^(ACTIVE|INACTIVE)$", message = "Trạng thái cửa hàng chỉ chấp nhận ACTIVE hoặc INACTIVE")
        private String status;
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
