package com.nextdocs.backend.organization.controller;

import com.nextdocs.backend.organization.dto.TeamRequest;
import com.nextdocs.backend.organization.dto.TeamResponse;
import com.nextdocs.backend.organization.service.TeamService;
import com.nextdocs.backend.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final UserDetailsService userDetailsService;

    @PostMapping
    public ResponseEntity<TeamResponse> createTeam(@RequestBody TeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.createTeam(request));
    }

    @GetMapping
    public ResponseEntity<List<TeamResponse>> getAllTeams() {
        return ResponseEntity.ok(teamService.getAllTeams());
    }

    @GetMapping("/my")
    public ResponseEntity<List<TeamResponse>> getMyTeams(Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return ResponseEntity.ok(teamService.findTeamsByManager(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamResponse> getTeamById(@PathVariable UUID id) {
        return ResponseEntity.ok(teamService.getTeamById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamResponse> updateTeam(@PathVariable UUID id, @RequestBody TeamRequest request) {
        return ResponseEntity.ok(teamService.updateTeam(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTeam(@PathVariable UUID id) {
        teamService.deleteTeam(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/manager")
    public ResponseEntity<TeamResponse> assignManager(@PathVariable UUID id, @RequestParam UUID userId) {
        return ResponseEntity.ok(teamService.assignManager(id, userId));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<TeamResponse> addMember(@PathVariable UUID id, @RequestParam UUID userId) {
        return ResponseEntity.ok(teamService.addMember(id, userId));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<TeamResponse> removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
        return ResponseEntity.ok(teamService.removeMember(id, userId));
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
