package com.nextdocs.backend.user.service;

import com.nextdocs.backend.auth.entity.Role;
import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.auth.repository.RoleRepository;
import com.nextdocs.backend.mail.service.EmailService;
import com.nextdocs.backend.user.dto.CreateUserRequest;
import com.nextdocs.backend.user.dto.PasswordChangeRequest;
import com.nextdocs.backend.user.dto.UpdateUserRequest;
import com.nextdocs.backend.user.dto.UpdateUserStatusRequest;
import com.nextdocs.backend.user.dto.UserResponse;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.entity.UserStatus;
import com.nextdocs.backend.user.repository.UserRepository;
import com.nextdocs.backend.organization.repository.TeamRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.nextdocs.backend.organization.entity.Department;
import com.nextdocs.backend.organization.entity.Team;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final TeamRepository teamRepository;

    @Override
    public List<UserResponse> findActiveUsers() {
        return userRepository.findAllByStatus(UserStatus.ACTIVE)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<UserResponse> findInactiveUsers() {
        return userRepository.findAllByStatus(UserStatus.INACTIVE)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public UserResponse findById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé avec l'ID : " + id));
        return toResponse(user);
    }

    @Override
    public UserResponse findByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé avec l'email : " + email));
        return toResponse(user);
    }

    @Override
    public void changePassword(UUID id, PasswordChangeRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new RuntimeException("Mot de passe actuel incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Override
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Un utilisateur avec cet email existe déjà.");
        }

        Role role = roleRepository.findByName(request.getRole())
                .orElseThrow(() -> new RuntimeException("Rôle non trouvé : " + request.getRole()));

        String rawPassword = generateRandomPassword();
        String encodedPassword = passwordEncoder.encode(rawPassword);

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(encodedPassword)
                .status(UserStatus.ACTIVE)
                .role(role)
                .phone(request.getPhone())
                .build();

        user = userRepository.save(user);

        emailService.sendWelcomeEmail(user.getEmail(), user.getFirstName(), rawPassword);

        return toResponse(user);
    }

    @Override
    public UserResponse update(UUID id, UpdateUserRequest request) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé avec l'ID : " + id));

        if (request.getFirstName() != null) existing.setFirstName(request.getFirstName());
        if (request.getLastName() != null) existing.setLastName(request.getLastName());
        if (request.getPhone() != null) existing.setPhone(request.getPhone());
        if (request.getEmail() != null) {
            if (userRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
                throw new RuntimeException("Cet email est déjà utilisé par un autre utilisateur.");
            }
            existing.setEmail(request.getEmail());
        }
        if (request.getRole() != null) {
            Role role = roleRepository.findByName(request.getRole())
                    .orElseThrow(() -> new RuntimeException("Rôle non trouvé : " + request.getRole()));
            existing.setRole(role);
        }

        existing = userRepository.save(existing);
        return toResponse(existing);
    }

    @Override
    public UserResponse updateStatus(UUID id, UpdateUserStatusRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé avec l'ID : " + id));
        user.setStatus(request.getStatus());
        user = userRepository.save(user);
        return toResponse(user);
    }

    @Override
    public Page<UserResponse> searchUsers(
            String keyword,
            UserStatus status,
            RoleName role,
            UUID departmentId,
            UUID teamId,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Join<User, Department> departmentJoin = root.join("department", JoinType.LEFT);
            Join<User, Team> teamJoin = root.join("team", JoinType.LEFT);
            Join<User, Role> roleJoin = root.join("role", JoinType.LEFT);

            if (keyword != null && !keyword.isEmpty()) {
                String likePattern = "%" + keyword.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), likePattern),
                        cb.like(cb.lower(root.get("lastName")), likePattern),
                        cb.like(cb.lower(root.get("email")), likePattern),
                        cb.like(cb.lower(departmentJoin.get("name")), likePattern),
                        cb.like(cb.lower(teamJoin.get("name")), likePattern),
                        cb.like(cb.lower(roleJoin.get("name")), likePattern)
                ));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (role != null) {
                predicates.add(cb.equal(root.get("role").get("name"), role));
            }

            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }

            if (teamId != null) {
                predicates.add(cb.equal(root.get("team").get("id"), teamId));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<User> userPage = userRepository.findAll(spec, pageable);
        return userPage.map(this::toResponse);
    }

    @Override
    public void deleteUser(UUID id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("Utilisateur avec l'ID " + id + " introuvable.");
        }
        userRepository.deleteById(id);
        log.info("Utilisateur supprimé avec succès : {}", id);
    }

    @Override
    public List<UserResponse> getTeamMembers(UUID managerId) {
        log.info("Récupération des membres de l'équipe pour le manager ID: {}", managerId);

        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new RuntimeException("Manager introuvable"));

        // Récupérer l'équipe du manager
        Team team = manager.getTeam();
        if (team == null) {
            log.info("Le manager n'a pas de team_id direct, recherche via manager_id");
            // ✅ CORRECTION ICI : Utilisation de List<Team>
            List<Team> managedTeams = teamRepository.findByManagerId(managerId);
            if (managedTeams.isEmpty()) {
                return List.of();
            }
            team = managedTeams.get(0); // On prend la première équipe gérée
        }

        List<User> members = userRepository.findAllByTeamId(team.getId());

        return members.stream()
                .filter(u -> !u.getId().equals(managerId))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private String generateRandomPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            int index = (int) (Math.random() * chars.length());
            sb.append(chars.charAt(index));
        }
        return sb.toString();
    }

    @Override
    public UserResponse toResponse(User user) {
        UserResponse.UserResponseBuilder builder = UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().getName())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt());

        // Récupération de l'équipe
        Team userTeam = user.getTeam();
        if (userTeam == null && user.getRole().getName() == RoleName.MANAGER) {
            // ✅ CORRECTION ICI : Utilisation de List<Team>
            List<Team> managedTeams = teamRepository.findByManagerId(user.getId());
            if (!managedTeams.isEmpty()) {
                userTeam = managedTeams.get(0);
            }
        }

        // Gestion du Département
        if (user.getDepartment() != null) {
            builder.departmentId(user.getDepartment().getId());
            builder.departmentName(user.getDepartment().getName());
        } else if (userTeam != null && userTeam.getDepartment() != null) {
            builder.departmentId(userTeam.getDepartment().getId());
            builder.departmentName(userTeam.getDepartment().getName());
        }

        // Gestion de l'Équipe
        if (userTeam != null) {
            builder.teamId(userTeam.getId());
            builder.teamName(userTeam.getName());
        }

        // Gestion du Manager de l'équipe
        if (userTeam != null && userTeam.getManager() != null) {
            User manager = userTeam.getManager();
            builder.managerFirstName(manager.getFirstName());
            builder.managerLastName(manager.getLastName());
            builder.managerEmail(manager.getEmail());
        }

        return builder.build();
    }
}