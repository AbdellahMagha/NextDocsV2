package com.nextdocs.backend.organization.entity;

import com.nextdocs.backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "departments")
@Data
@EqualsAndHashCode(callSuper = true)
public class Department extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @OneToMany(mappedBy = "department", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Team> teams = new ArrayList<>();

    public Department() {}

    public Department(String name, String description, Company company) {
        this.name = name;
        this.description = description;
        this.company = company;
    }

    public void addTeam(Team team) {
        teams.add(team);
        team.setDepartment(this);
    }

    public void removeTeam(Team team) {
        teams.remove(team);
        team.setDepartment(null);
    }
}