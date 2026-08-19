package com.nextdocs.backend.organization.service;

import com.nextdocs.backend.organization.dto.DepartmentRequest;
import com.nextdocs.backend.organization.dto.DepartmentResponse;
import com.nextdocs.backend.organization.entity.Company;
import com.nextdocs.backend.organization.entity.Department;
import com.nextdocs.backend.organization.exception.OrganizationException;
import com.nextdocs.backend.organization.mapper.DepartmentMapper;
import com.nextdocs.backend.organization.repository.CompanyRepository;
import com.nextdocs.backend.organization.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;
    private final CompanyRepository companyRepository;

    public DepartmentResponse createDepartment(DepartmentRequest request) {
        Company defaultCompany = companyRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow(() -> new OrganizationException("Aucune Company trouvée"));

        Department department = departmentMapper.toEntity(request);
        department.setCompany(defaultCompany);
        department = departmentRepository.save(department);
        return departmentMapper.toResponse(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllDepartments() {
        List<Department> departments = departmentRepository.findAllWithTeams();
        return departments.stream()
                .map(departmentMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentById(UUID id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new OrganizationException("Département non trouvé avec l'ID : " + id));
        return departmentMapper.toResponse(department);
    }

    public DepartmentResponse updateDepartment(UUID id, DepartmentRequest request) {
        Department existing = departmentRepository.findById(id)
                .orElseThrow(() -> new OrganizationException("Département non trouvé avec l'ID : " + id));
        departmentMapper.updateEntity(existing, request);
        Department updated = departmentRepository.save(existing);
        return departmentMapper.toResponse(updated);
    }

    public void deleteDepartment(UUID id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new OrganizationException("Département non trouvé avec l'ID : " + id));
        if (!department.getTeams().isEmpty()) {
            throw new OrganizationException("Impossible de supprimer un département qui contient des équipes");
        }
        departmentRepository.delete(department);
    }
}