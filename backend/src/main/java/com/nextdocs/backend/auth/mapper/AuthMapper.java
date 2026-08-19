package com.nextdocs.backend.auth.mapper;

import com.nextdocs.backend.auth.dto.RegisterRequest;
import com.nextdocs.backend.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public User toUser(RegisterRequest request) {

        return User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .build();
    }

}