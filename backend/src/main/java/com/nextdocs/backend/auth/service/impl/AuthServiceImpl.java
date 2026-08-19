package com.nextdocs.backend.auth.service.impl;

import com.nextdocs.backend.auth.dto.LoginRequest;
import com.nextdocs.backend.auth.dto.LoginResponse;
import com.nextdocs.backend.auth.dto.RegisterRequest;
import com.nextdocs.backend.auth.entity.Role;
import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.auth.repository.RoleRepository;
import com.nextdocs.backend.auth.service.AuthService;
import com.nextdocs.backend.security.jwt.JwtService;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.entity.UserStatus;
import com.nextdocs.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public LoginResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        UserDetails user = userDetailsService.loadUserByUsername(request.getEmail());

        String token = jwtService.generateToken(user);

        log.info(
                "Login success for user={} authorities={} tokenRoles={}",
                user.getUsername(),
                user.getAuthorities(),
                jwtService.extractRoles(token)
        );

        return new LoginResponse(token);
    }

    @Override
    public void register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        Role role = roleRepository.findByName(RoleName.EMPLOYEE)
                .orElseThrow(() -> new RuntimeException("Role not found"));

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .status(UserStatus.ACTIVE)
                .role(role)
                .build();

        userRepository.save(user);
    }
}
