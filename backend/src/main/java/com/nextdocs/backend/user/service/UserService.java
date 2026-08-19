package com.nextdocs.backend.user.service;

import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.user.dto.CreateUserRequest;
import com.nextdocs.backend.user.dto.PasswordChangeRequest;
import com.nextdocs.backend.user.dto.UpdateUserRequest;
import com.nextdocs.backend.user.dto.UpdateUserStatusRequest;
import com.nextdocs.backend.user.dto.UserResponse;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.entity.UserStatus;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface UserService {

    List<UserResponse> findActiveUsers();

    List<UserResponse> findInactiveUsers();

    UserResponse findById(UUID id);

    UserResponse findByEmail(String email);

    UserResponse create(CreateUserRequest request);

    UserResponse update(UUID id, UpdateUserRequest request);

    UserResponse updateStatus(UUID id, UpdateUserStatusRequest request);

    Page<UserResponse> searchUsers(
            String keyword,
            UserStatus status,
            RoleName role,
            UUID departmentId,
            UUID teamId,
            int page,
            int size,
            String sortBy,
            String direction
    );

    void changePassword(UUID id, PasswordChangeRequest request);

    void deleteUser(UUID id);

    // ✅ Récupérer les membres de l'équipe d'un Manager
    List<UserResponse> getTeamMembers(UUID managerId);

    // ✅ Méthode utilitaire pour convertir User en UserResponse
    UserResponse toResponse(User user);
}