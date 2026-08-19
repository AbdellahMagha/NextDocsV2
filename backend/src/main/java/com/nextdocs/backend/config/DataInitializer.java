package com.nextdocs.backend.config;

import com.nextdocs.backend.auth.entity.Role;
import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.auth.repository.RoleRepository;
import com.nextdocs.backend.organization.entity.Company;
import com.nextdocs.backend.organization.entity.Department;
import com.nextdocs.backend.organization.entity.Team;
import com.nextdocs.backend.organization.repository.CompanyRepository;
import com.nextdocs.backend.organization.repository.DepartmentRepository;
import com.nextdocs.backend.organization.repository.TeamRepository;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.entity.UserStatus;
import com.nextdocs.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyRepository companyRepository;
    private final DepartmentRepository departmentRepository;
    private final TeamRepository teamRepository;

    @Override
    public void run(String... args) {
        createRole(RoleName.ADMIN);
        createRole(RoleName.MANAGER);
        createRole(RoleName.EMPLOYEE);

        // Création des données organisation par défaut
        createDefaultOrganization();

        // ✅ Création des utilisateurs de test
        createUsers();
    }

    private void createRole(RoleName roleName) {
        if (roleRepository.findByName(roleName).isEmpty()) {
            roleRepository.save(Role.builder().name(roleName).build());
            System.out.println(roleName + " created.");
        }
    }

    private void createDefaultOrganization() {
        try {
            // Créer une company par défaut si elle n'existe pas
            System.out.println("Checking for existing companies...");
            final Company defaultCompany;

            if (companyRepository.findAll().isEmpty()) {
                System.out.println("No companies found, creating default organization...");

                Company newCompany = new Company("NextDocs Corp", "Entreprise par défaut pour NextDocs");
                defaultCompany = companyRepository.save(newCompany);
                System.out.println("Default company created: " + defaultCompany.getName());
            } else {
                defaultCompany = companyRepository.findAll().get(0);
                System.out.println("Company already exists: " + defaultCompany.getName());
            }

            // Créer des départements par défaut seulement s'ils n'existent pas
            List<Department> existingDepartments = departmentRepository.findAll();
            Department itDepartment, hrDepartment, financeDepartment;

            if (existingDepartments.isEmpty()) {
                System.out.println("No departments found, creating default departments...");

                itDepartment = new Department("IT", "Département Informatique", defaultCompany);
                hrDepartment = new Department("RH", "Département Ressources Humaines", defaultCompany);
                financeDepartment = new Department("Finance", "Département Finance", defaultCompany);

                itDepartment = departmentRepository.save(itDepartment);
                hrDepartment = departmentRepository.save(hrDepartment);
                financeDepartment = departmentRepository.save(financeDepartment);
                System.out.println("Default departments created: IT, RH, Finance");
            } else {
                System.out.println("Departments already exist, using existing departments.");
                final Company companyForDept = defaultCompany;
                itDepartment = existingDepartments.stream()
                        .filter(d -> d.getName().equalsIgnoreCase("IT"))
                        .findFirst()
                        .orElseGet(() -> {
                            Department newDept = new Department("IT", "Département Informatique", companyForDept);
                            return departmentRepository.save(newDept);
                        });

                hrDepartment = existingDepartments.stream()
                        .filter(d -> d.getName().equalsIgnoreCase("RH"))
                        .findFirst()
                        .orElseGet(() -> {
                            Department newDept = new Department("RH", "Département Ressources Humaines", companyForDept);
                            return departmentRepository.save(newDept);
                        });

                financeDepartment = existingDepartments.stream()
                        .filter(d -> d.getName().equalsIgnoreCase("Finance"))
                        .findFirst()
                        .orElseGet(() -> {
                            Department newDept = new Department("Finance", "Département Finance", companyForDept);
                            return departmentRepository.save(newDept);
                        });
            }

            // Créer des équipes par défaut seulement si elles n'existent pas
            if (teamRepository.findAll().isEmpty()) {
                System.out.println("No teams found, creating default teams...");

                // Créer des équipes par défaut pour le département IT
                Team devTeam = new Team();
                devTeam.setName("Développement");
                devTeam.setDescription("Équipe de développement logiciel");
                devTeam.setDepartment(itDepartment);
                devTeam = teamRepository.save(devTeam);

                Team supportTeam = new Team();
                supportTeam.setName("Support");
                supportTeam.setDescription("Équipe support technique");
                supportTeam.setDepartment(itDepartment);
                supportTeam = teamRepository.save(supportTeam);

                // Créer une équipe pour RH
                Team recruitmentTeam = new Team();
                recruitmentTeam.setName("Recrutement");
                recruitmentTeam.setDescription("Équipe recrutement");
                recruitmentTeam.setDepartment(hrDepartment);
                recruitmentTeam = teamRepository.save(recruitmentTeam);

                // Créer une équipe pour Finance
                Team accountingTeam = new Team();
                accountingTeam.setName("Comptabilité");
                accountingTeam.setDescription("Équipe comptabilité");
                accountingTeam.setDepartment(financeDepartment);
                accountingTeam = teamRepository.save(accountingTeam);

                System.out.println("Default teams created: Développement, Support, Recrutement, Comptabilité");
            } else {
                System.out.println("Teams already exist, skipping team initialization.");
            }
        } catch (Exception e) {
            System.err.println("Error creating default organization: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ✅ NOUVELLE MÉTHODE : Création des utilisateurs
    private void createUsers() {
        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        Role managerRole = roleRepository.findByName(RoleName.MANAGER).orElseThrow();
        Role employeeRole = roleRepository.findByName(RoleName.EMPLOYEE).orElseThrow();

        // Départements et équipes
        Department itDept = departmentRepository.findAll().stream()
                .filter(d -> d.getName().equalsIgnoreCase("IT"))
                .findFirst().orElseThrow(() -> new RuntimeException("IT Department not found"));
        Department hrDept = departmentRepository.findAll().stream()
                .filter(d -> d.getName().equalsIgnoreCase("RH"))
                .findFirst().orElseThrow(() -> new RuntimeException("RH Department not found"));

        Team devTeam = teamRepository.findAll().stream()
                .filter(t -> t.getName().equalsIgnoreCase("Développement"))
                .findFirst().orElseThrow(() -> new RuntimeException("Dev Team not found"));
        Team recruitmentTeam = teamRepository.findAll().stream()
                .filter(t -> t.getName().equalsIgnoreCase("Recrutement"))
                .findFirst().orElseThrow(() -> new RuntimeException("Recruitment Team not found"));

        // 1. Admin Principal (Déjà présent, on vérifie juste)
        if (userRepository.findByEmail("admin@nextdocs.com").isEmpty()) {
            User admin = User.builder()
                    .firstName("System")
                    .lastName("Administrator")
                    .email("admin@nextdocs.com")
                    .password(passwordEncoder.encode("Admin@123"))
                    .status(UserStatus.ACTIVE)
                    .role(adminRole)
                    .build();
            userRepository.save(admin);
            System.out.println("Default admin created.");
        }

        // 2. Managers
        createUserIfNotExists("Alpha", "Manager", "manager1@nextdocs.com", "password123", managerRole, itDept, devTeam);
        createUserIfNotExists("Beta", "Manager", "manager2@nextdocs.com", "password123", managerRole, null, null);
        createUserIfNotExists("Sophie", "Bernard", "sophie.bernard@nextdocs.com", "password123", managerRole, null, null);

        // Assignation du manager de l'équipe Développement
        User devManager = userRepository.findByEmail("manager1@nextdocs.com").orElse(null);
        if (devManager != null) {
            devTeam.setManager(devManager);
            teamRepository.save(devTeam);
            System.out.println("Manager assigné à l'équipe Développement : " + devManager.getFirstName() + " " + devManager.getLastName());
        }

        // 3. Employés
        createUserIfNotExists("Clara", "Petit", "clara.petit@nextdocs.com", "password123", employeeRole, hrDept, recruitmentTeam);
        createUserIfNotExists("Deux", "Employé", "employee2@nextdocs.com", "password123", employeeRole, null, null);
        createUserIfNotExists("Lucas", "Moreau", "lucas.moreau@nextdocs.com", "password123", employeeRole, itDept, null);
        createUserIfNotExists("Marie", "Martin", "marie.martin@nextdocs.com", "password123", employeeRole, null, null);
        createUserIfNotExists("Jean", "Dupont", "jean.dupont@nextdocs.com", "password123", employeeRole, null, null);
        createUserIfNotExists("Leo", "Bernabio", "nextdocs60@gmail.com", "password123", employeeRole, itDept, devTeam);
        createUserIfNotExists("G H", "Automagha", "automagha@gmail.com", "password123", employeeRole, null, null);

        System.out.println("Tous les utilisateurs de test ont été créés.");
    }

    private void createUserIfNotExists(String firstName, String lastName, String email, String rawPassword, Role role, Department dept, Team team) {
        if (userRepository.findByEmail(email).isEmpty()) {
            User user = User.builder()
                    .firstName(firstName)
                    .lastName(lastName)
                    .email(email)
                    .password(passwordEncoder.encode(rawPassword))
                    .status(UserStatus.ACTIVE)
                    .role(role)
                    .department(dept)
                    .team(team)
                    .build();
            userRepository.save(user);
            System.out.println("Utilisateur créé : " + firstName + " " + lastName + " (" + email + ")");
        }
    }
}