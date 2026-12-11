package com.chickenhub.catalog.dto;

import com.chickenhub.catalog.domain.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

public class ProductDto {

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Mã sản phẩm không được để trống")
        private String productCode;
        @NotNull(message = "Danh mục không được để trống")
        private Long categoryId;
        @NotNull(message = "Đơn vị tính không được để trống")
        private Long uomId;
        @NotBlank(message = "Tên sản phẩm không được để trống")
        private String name;
        private String description;
        @NotNull(message = "Đơn giá không được để trống")
        @DecimalMin(value = "0.0", message = "Đơn giá phải >= 0")
        private BigDecimal currentPrice;
        @Min(value = 1, message = "Hạn sử dụng tổng phải >= 1 ngày")
        private int shelfLifeDays;
        @Min(value = 0, message = "MRSL phải >= 0 ngày")
        private int minimumRemainingShelfLifeDays;
        @DecimalMin(value = "0.0", message = "Safety Stock phải >= 0")
        private BigDecimal safetyStockTarget;
        @DecimalMin(value = "0.001", message = "Daily Capacity Limit phải > 0")
        private BigDecimal dailyCapacityLimit;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdatePlanningPolicyRequest {
        @DecimalMin(value = "0.0", message = "Safety Stock phải >= 0")
        private BigDecimal safetyStockTarget;
        @DecimalMin(value = "0.001", message = "Daily Capacity Limit phải > 0")
        private BigDecimal dailyCapacityLimit;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private Long categoryId;
        private Long uomId;
        private String name;
        private String description;
        private Integer shelfLifeDays;
        private Integer minimumRemainingShelfLifeDays;
        private Boolean orderable;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdatePriceRequest {
        @NotNull(message = "Đơn giá mới không được để trống")
        @DecimalMin(value = "0.0", message = "Đơn giá mới phải >= 0")
        private BigDecimal newPrice;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String productCode;
        private Long categoryId;
        private Long uomId;
        private String name;
        private String description;
        private BigDecimal currentPrice;
        private int shelfLifeDays;
        private int minimumRemainingShelfLifeDays;
        private String status;
        private boolean orderable;
        private BigDecimal safetyStockTarget;
        private BigDecimal dailyCapacityLimit;

        public static Response fromEntity(Product p) {
            return Response.builder()
                    .id(p.getId())
                    .productCode(p.getProductCode())
                    .categoryId(p.getCategoryId())
                    .uomId(p.getUomId())
                    .name(p.getName())
                    .description(p.getDescription())
                    .currentPrice(p.getCurrentPrice())
                    .shelfLifeDays(p.getShelfLifeDays())
                    .minimumRemainingShelfLifeDays(p.getMinimumRemainingShelfLifeDays())
                    .status(p.getStatus())
                    .orderable(p.isOrderable())
                    .safetyStockTarget(p.getSafetyStockTarget())
                    .dailyCapacityLimit(p.getDailyCapacityLimit())
                    .build();
        }
    }
}
