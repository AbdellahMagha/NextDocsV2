package com.nextdocs.backend.organization.dto;

public class DepartmentRequest {
    private String name;
    private String description;
    private String companyId;

    public DepartmentRequest() {}

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
}