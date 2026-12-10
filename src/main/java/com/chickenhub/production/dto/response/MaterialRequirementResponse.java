package com.chickenhub.production.dto.response;

import com.chickenhub.production.domain.MaterialRequirement;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class MaterialRequirementResponse {
    Long id;
    Long materialId;
    BigDecimal requiredQuantity;
    BigDecimal actualConsumedQuantity;
    BigDecimal varianceQuantity;

    public static MaterialRequirementResponse fromEntity(MaterialRequirement req) {
        return MaterialRequirementResponse.builder()
                .id(req.getId())
                .materialId(req.getMaterialId())
                .requiredQuantity(req.getRequiredQuantity())
                .actualConsumedQuantity(req.getActualConsumedQuantity())
                .varianceQuantity(req.getVarianceQuantity())
                .build();
    }
}
