package com.nextdocs.backend.security;

import com.nextdocs.backend.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final AuthenticationProvider authenticationProvider;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // ✅ Accès aux profils pour tout utilisateur authentifié
                        .requestMatchers("/api/users/me").authenticated()

                        // ✅ Accès à la liste de l'équipe pour l'Admin et le Manager
                        .requestMatchers("/api/users/my-team").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers("/api/users/page").hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers("/api/users/inactive").hasRole("ADMIN")
                        .requestMatchers("/api/mail/**").hasRole("ADMIN")
                        .requestMatchers("/api/departments/**").hasRole("ADMIN")

                        // ✅ Manager + Admin : récupérer les équipes gérées (sélecteur < > Manager)
                        .requestMatchers(HttpMethod.GET, "/api/teams/my").hasAnyRole("ADMIN", "MANAGER")

                        // ✅ Tout le reste des opérations sur les équipes reste réservé à l'Admin
                        .requestMatchers("/api/teams/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
