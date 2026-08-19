package com.nextdocs.backend.organization.mapper;

import com.nextdocs.backend.organization.dto.DepartmentRequest;
import com.nextdocs.backend.organization.dto.DepartmentResponse;
import com.nextdocs.backend.organization.dto.TeamResponse;
import com.nextdocs.backend.organization.entity.Department;
import com.nextdocs.backend.organization.entity.Team;
import com.nextdocs.backend.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class DepartmentMapper {

    public Department toEntity(DepartmentRequest request) {
        Department dept = new Department();
        dept.setName(request.getName());
        dept.setDescription(request.getDescription());
        return dept;
    }

    public DepartmentResponse toResponse(Department department) {
        DepartmentResponse response = new DepartmentResponse();
        response.setId(department.getId());
        response.setName(department.getName());
        response.setDescription(department.getDescription());
        if (department.getCompany() != null) {
            response.setCompanyId(department.getCompany().getId());
        }
        response.setCreatedAt(department.getCreatedAt());
        
        // Convertir les équipes en TeamResponse pour éviter les références circulaires
        List<TeamResponse> teamResponses = department.getTeams().stream()
            .map(this::toTeamResponse)
            .toList();
        response.setTeams(teamResponses);
        
        return response;
    }

    private TeamResponse toTeamResponse(Team team) {
        TeamResponse teamResponse = new TeamResponse();
        teamResponse.setId(team.getId());
        teamResponse.setName(team.getName());
        teamResponse.setDescription(team.getDescription());
        teamResponse.setDepartmentId(team.getDepartment() != null ? team.getDepartment().getId() : null);
        if (team.getManager() != null) {
            teamResponse.setManagerId(team.getManager().getId());
            teamResponse.setManagerName(team.getManager().getFirstName() + " " + team.getManager().getLastName());
        }
        if (team.getMembers() != null && !team.getMembers().isEmpty()) {
            teamResponse.setMemberIds(team.getMembers().stream().map(User::getId).collect(Collectors.toList()));
        } else {
            teamResponse.setMemberIds(new ArrayList<>());
        }
        teamResponse.setCreatedAt(team.getCreatedAt());
        return teamResponse;
    }

    public void updateEntity(Department entity, DepartmentRequest request) {
        entity.setName(request.getName());
        entity.setDescription(request.getDescription());
    }
}