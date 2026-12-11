package com.chickenhub.identity.dto;

import com.chickenhub.identity.domain.RoleCode;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignRoleRequest {
    @NotNull(message = "Mã vai trò (roleCode) không được để trống")
    private RoleCode roleCode;
}
