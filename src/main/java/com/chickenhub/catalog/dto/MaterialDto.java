package com.chickenhub.catalog.dto;

import com.chickenhub.catalog.domain.Material;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class MaterialDto {

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Mã nguyên liệu không được để trống")
        private String materialCode;
        @NotNull(message = "Đơn vị tính không được để trống")
        private Long uomId;
        @NotBlank(message = "Tên nguyên liệu không được để trống")
        private String name;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private Long uomId;
        private String name;
        private String status;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String materialCode;
        private Long uomId;
        private String name;
        private String status;

        public static Response fromEntity(Material m) {
            return Response.builder()
                    .id(m.getId())
                    .materialCode(m.getMaterialCode())
                    .uomId(m.getUomId())
                    .name(m.getName())
                    .status(m.getStatus())
                    .build();
        }
    }
}
