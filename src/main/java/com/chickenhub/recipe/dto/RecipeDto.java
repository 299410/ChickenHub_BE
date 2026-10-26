package com.chickenhub.recipe.dto;

import com.chickenhub.recipe.domain.Recipe;
import com.chickenhub.recipe.domain.RecipeDetail;
import com.chickenhub.recipe.domain.RecipeStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

public class RecipeDto {

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotNull(message = "Mã sản phẩm không được để trống")
        private Long productId;

        @NotNull(message = "Sản lượng tiêu chuẩn không được để trống")
        @DecimalMin(value = "0.001", message = "Sản lượng tiêu chuẩn phải > 0")
        private BigDecimal standardYield;

        private String instructions;

        @NotEmpty(message = "Công thức phải có ít nhất một nguyên liệu định mức")
        private List<DetailRequest> details;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetailRequest {
        @NotNull(message = "Mã nguyên liệu không được để trống")
        private Long materialId;

        @NotNull(message = "Số lượng định mức không được để trống")
        @DecimalMin(value = "0.001", message = "Số lượng định mức phải > 0")
        private BigDecimal requiredQuantity;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private Long productId;
        private int versionNumber;
        private BigDecimal standardYield;
        private String instructions;
        private RecipeStatus status;
        private Instant activatedAt;
        private Instant retiredAt;
        private List<DetailResponse> details;

        public static Response fromEntity(Recipe r) {
            return Response.builder()
                    .id(r.getId())
                    .productId(r.getProductId())
                    .versionNumber(r.getVersionNumber())
                    .standardYield(r.getStandardYield())
                    .instructions(r.getInstructions())
                    .status(r.getStatus())
                    .activatedAt(r.getActivatedAt())
                    .retiredAt(r.getRetiredAt())
                    .details(r.getDetails().stream().map(DetailResponse::fromEntity).collect(Collectors.toList()))
                    .build();
        }
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetailResponse {
        private Long id;
        private Long materialId;
        private BigDecimal requiredQuantity;

        public static DetailResponse fromEntity(RecipeDetail d) {
            return DetailResponse.builder()
                    .id(d.getId())
                    .materialId(d.getMaterialId())
                    .requiredQuantity(d.getRequiredQuantity())
                    .build();
        }
    }
}
