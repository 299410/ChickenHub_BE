package com.chickenhub.identity.dto;

import com.chickenhub.identity.domain.User;
import com.chickenhub.identity.domain.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String email;
    private String fullName;
    private String phoneNumber;
    private Long storeId;
    private UserStatus status;
    private List<String> roles;
    private Instant createdAt;

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .storeId(user.getStoreId())
                .status(user.getStatus())
                .roles(user.getRoleCodes())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
