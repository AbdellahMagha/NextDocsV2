package com.nextdocs.backend.organization.mapper;

import com.nextdocs.backend.organization.dto.TeamRequest;
import com.nextdocs.backend.organization.dto.TeamResponse;
import com.nextdocs.backend.organization.entity.Team;
import com.nextdocs.backend.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.stream.Collectors;

@Component
public class TeamMapper {

    public Team toEntity(TeamRequest request) {
        Team team = new Team();
        team.setName(request.getName());
        team.setDescription(request.getDescription());
        return team;
    }

    public TeamResponse toResponse(Team team) {
        TeamResponse response = new TeamResponse();
        response.setId(team.getId());
        response.setName(team.getName());
        response.setDescription(team.getDescription());
        if (team.getDepartment() != null) {
            response.setDepartmentId(team.getDepartment().getId());
        }
        if (team.getManager() != null) {
            response.setManagerId(team.getManager().getId());
            response.setManagerName(team.getManager().getFirstName() + " " + team.getManager().getLastName());
        } else {
            response.setManagerId(null);
            response.setManagerName(null);
        }
        // Les membres peuvent être non chargés (liste vide ou null)
        if (team.getMembers() != null && !team.getMembers().isEmpty()) {
            response.setMemberIds(team.getMembers().stream().map(User::getId).collect(Collectors.toList()));
        } else {
            response.setMemberIds(new ArrayList<>());
        }
        response.setCreatedAt(team.getCreatedAt());
        return response;
    }
}