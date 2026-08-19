package com.nextdocs.backend.user.controller;

import com.nextdocs.backend.user.dto.CreateUserRequest;
import com.nextdocs.backend.user.dto.PasswordChangeRequest;
import com.nextdocs.backend.user.dto.UpdateUserRequest;
import com.nextdocs.backend.user.dto.UpdateUserStatusRequest;
import com.nextdocs.backend.user.dto.UserResponse;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;
import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.user.entity.UserStatus;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserDetailsService userDetailsService;

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        try {
            User user = getUserFromAuthentication(authentication);
            log.info("GET /api/users/me authenticatedUser={}", authentication.getName());
            return ResponseEntity.ok(mapToResponse(user));
        } catch (Exception e) {
            log.error("Erreur lors de la récupération de l'utilisateur connecté", e);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Non authentifié");
        }
    }

    @GetMapping
    public List<UserResponse> getActiveUsers() {
        return userService.findActiveUsers();
    }

    @GetMapping("/inactive")
    public List<UserResponse> getInactiveUsers() {
        return userService.findInactiveUsers();
    }

    @GetMapping("/page")
    public Page<UserResponse> getUsersPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID teamId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "firstName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return userService.searchUsers(
                keyword,
                status,
                role,
                departmentId,
                teamId,
                page,
                size,
                sortBy,
                direction
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return userService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateUserStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return userService.updateStatus(id, request);
    }

    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable UUID id) {
        return userService.findById(id);
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(
            @PathVariable UUID id,
            @Valid @RequestBody PasswordChangeRequest request
    ) {
        userService.changePassword(id, request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable UUID id) {
        userService.deleteUser(id);
    }

    @GetMapping("/my-team")
    public ResponseEntity<?> getMyTeam(Authentication authentication) {
        try {
            User user = getUserFromAuthentication(authentication);
            log.info("GET /api/users/my-team authenticatedUser={}", authentication.getName());
            return ResponseEntity.ok(userService.getTeamMembers(user.getId()));
        } catch (Exception e) {
            log.error("Erreur lors de la récupération de l'équipe", e);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Non authentifié");
        }
    }

    private UserResponse mapToResponse(User user) {
        return userService.toResponse(user);
    }

    private User getUserFromAuthentication(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new InsufficientAuthenticationException("Utilisateur non authentifié");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof User user) {
            return user;
        }

        Object loadedUser = userDetailsService.loadUserByUsername(authentication.getName());
        if (loadedUser instanceof User user) {
            return user;
        }

        throw new InsufficientAuthenticationException("Impossible de charger l'utilisateur authentifié");
    }
}
