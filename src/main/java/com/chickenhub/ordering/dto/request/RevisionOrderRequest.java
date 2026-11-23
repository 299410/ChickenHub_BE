package com.chickenhub.ordering.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevisionOrderRequest {

    @NotBlank(message = "Revision note is required when requesting demand revision")
    private String note;
}
