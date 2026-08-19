package com.nextdocs.backend.user.dto;

import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.user.entity.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
    private RoleName role;
    private UserStatus status;
    private LocalDateTime createdAt;
    private UUID departmentId;
    private UUID teamId;
    private String departmentName;
    private String teamName;
    private String phone;

    // ✅ NOUVEAUX CHAMPS POUR LE MANAGER DE L'EMPLOYÉ
    private String managerFirstName;
    private String managerLastName;
    private String managerEmail;
}