package com.nextdocs.backend.organization.service;

import com.nextdocs.backend.organization.dto.TeamRequest;
import com.nextdocs.backend.organization.dto.TeamResponse;
import com.nextdocs.backend.organization.entity.Department;
import com.nextdocs.backend.organization.entity.Team;
import com.nextdocs.backend.organization.exception.OrganizationException;
import com.nextdocs.backend.organization.mapper.TeamMapper;
import com.nextdocs.backend.organization.repository.DepartmentRepository;
import com.nextdocs.backend.organization.repository.TeamRepository;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamService {

    private final TeamRepository teamRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final TeamMapper teamMapper;

    public TeamResponse createTeam(TeamRequest request) {
        Department department = departmentRepository.findById(UUID.fromString(request.getDepartmentId()))
                .orElseThrow(() -> new OrganizationException("Département non trouvé"));

        Team team = teamMapper.toEntity(request);
        team.setDepartment(department);

        if (request.getManagerId() != null && !request.getManagerId().isEmpty()) {
            User manager = userRepository.findById(UUID.fromString(request.getManagerId()))
                    .orElseThrow(() -> new OrganizationException("Manager non trouvé"));
            team.setManager(manager);
        }

        team = teamRepository.save(team);
        return teamMapper.toResponse(team);
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> getAllTeams() {
        return teamRepository.findAll()
                .stream()
                .map(teamMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TeamResponse getTeamById(UUID id) {
        Team team = teamRepository.findByIdWithMembersAndManager(id)
                .orElseThrow(() -> new OrganizationException("Équipe non trouvée"));
        return teamMapper.toResponse(team);
    }

    public TeamResponse updateTeam(UUID id, TeamRequest request) {
        Team existing = teamRepository.findById(id)
                .orElseThrow(() -> new OrganizationException("Équipe non trouvée"));

        existing.setName(request.getName());
        existing.setDescription(request.getDescription());

        if (request.getDepartmentId() != null && !request.getDepartmentId().isEmpty()) {
            Department department = departmentRepository.findById(UUID.fromString(request.getDepartmentId()))
                    .orElseThrow(() -> new OrganizationException("Département non trouvé"));
            existing.setDepartment(department);
        }

        if (request.getManagerId() != null) {
            if (request.getManagerId().isEmpty()) {
                existing.setManager(null);
            } else {
                User manager = userRepository.findById(UUID.fromString(request.getManagerId()))
                        .orElseThrow(() -> new OrganizationException("Manager non trouvé"));
                existing.setManager(manager);
            }
        }

        Team updated = teamRepository.save(existing);
        return teamMapper.toResponse(updated);
    }

    public void deleteTeam(UUID id) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new OrganizationException("Équipe non trouvée"));
        if (!team.getMembers().isEmpty()) {
            throw new OrganizationException("Impossible de supprimer une équipe qui contient des membres");
        }
        teamRepository.delete(team);
    }

    public TeamResponse assignManager(UUID teamId, UUID userId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new OrganizationException("Équipe non trouvée"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new OrganizationException("Utilisateur non trouvé"));
        team.setManager(user);
        Team updated = teamRepository.save(team);
        return teamMapper.toResponse(updated);
    }

    public TeamResponse addMember(UUID teamId, UUID userId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new OrganizationException("Équipe non trouvée"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new OrganizationException("Utilisateur non trouvé"));
        if (user.getTeam() != null && !user.getTeam().getId().equals(teamId)) {
            throw new OrganizationException("Cet utilisateur est déjà dans une autre équipe");
        }
        team.addMember(user);
        Team updated = teamRepository.save(team);
        return teamMapper.toResponse(updated);
    }

    public TeamResponse removeMember(UUID teamId, UUID userId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new OrganizationException("Équipe non trouvée"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new OrganizationException("Utilisateur non trouvé"));
        if (!team.getMembers().contains(user)) {
            throw new OrganizationException("Cet utilisateur n'appartient pas à cette équipe");
        }
        team.removeMember(user);
        Team updated = teamRepository.save(team);
        return teamMapper.toResponse(updated);
    }

    // ✅ MÉTHODE CORRECTE : Récupère les équipes gérées par un manager spécifique
    @Transactional(readOnly = true)
    public List<TeamResponse> findTeamsByManager(UUID managerId) {
        // Cas nominal : le manager est bien relié via teams.manager_id
        List<Team> teams = new java.util.ArrayList<>(teamRepository.findByManagerId(managerId));

        // ✅ Fallback anti-bug : si la colonne manager_id est vide mais que le manager
        // a un team_id (table users), on retourne au moins cette équipe pour ne pas bloquer l'UI.
        if (teams.isEmpty()) {
            userRepository.findById(managerId)
                    .map(User::getTeam)
                    .ifPresent(teams::add);
        }

        return teams.stream()
                .distinct()
                .map(teamMapper::toResponse)
                .collect(Collectors.toList());
    }
}
