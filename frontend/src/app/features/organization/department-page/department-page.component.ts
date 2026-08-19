import { Component, inject, signal, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Subject, takeUntil, finalize } from 'rxjs';
import { DepartmentService } from '../../../services/department.service';
import { TeamService } from '../../../services/team.service';
import { UserService } from '../../../services/user.service';
import { Department } from '../../../models/department.model';
import { Team } from '../../../models/team.model';
import { User } from '../../../models/user.model';
import { TeamMemberModalComponent } from '../team-member-modal/team-member-modal.component';
import { AccordionComponent } from '../../../shared/components/accordion/accordion.component'; // Import essentiel

@Component({
  selector: 'app-department-page',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    TeamMemberModalComponent,
    AccordionComponent // ✅ Présent pour faire fonctionner <app-accordion>
  ],
  templateUrl: './department-page.component.html',
  styleUrls: ['./department-page.component.scss']
})
export class DepartmentPageComponent implements OnInit, OnDestroy {
  private departmentService = inject(DepartmentService);
  private teamService = inject(TeamService);
  private userService = inject(UserService);
  private fb = inject(FormBuilder);

  departments = signal<Department[]>([]);
  expandedDeptIds = signal<Set<string>>(new Set());
  loading = signal<boolean>(false);
  users = signal<User[]>([]);

  // Modale Département
  showDeptModal = signal<boolean>(false);
  editingDept = signal<Department | null>(null);
  deptModalError = signal<string | null>(null);

  deptForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
    description: ['']
  });

  // Modale Équipe
  showTeamModal = signal<boolean>(false);
  teamTargetDeptId = signal<string | null>(null);
  teamTargetDeptName = signal<string>('');
  newTeamName = '';
  newTeamDesc = '';
  teamModalError = signal<string | null>(null);

  // Modale Gestion des Membres
  showMemberModal = signal<boolean>(false);
  selectedTeamId = signal<string | null>(null);

  pageError = signal<string | null>(null);

  private destroy$ = new Subject<void>();

  ngOnInit(): void {
    this.loadDepartments();
    this.loadUsers();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadDepartments(): void {
    this.loading.set(true);
    this.pageError.set(null);
    this.departmentService.getAllDepartments()
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: (data) => {
          this.departments.set(data ?? []);
          // Expansion automatique de tous les départements par défaut pour une vue d'ensemble claire
          const allIds = new Set((data ?? []).map(d => d.id));
          this.expandedDeptIds.set(allIds);
        },
        error: () => {
          this.pageError.set("Impossible de charger les départements.");
        }
      });
  }

  loadUsers(): void {
    this.userService.getUsers()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (users) => this.users.set(users ?? []),
        error: () => {}
      });
  }

  isExpanded(deptId: string): boolean {
    return this.expandedDeptIds().has(deptId);
  }

  toggleDepartment(id: string): void {
    const current = new Set(this.expandedDeptIds());
    if (current.has(id)) {
      current.delete(id);
    } else {
      current.add(id);
    }
    this.expandedDeptIds.set(current);
  }

  openCreateDept(): void {
    this.editingDept.set(null);
    this.deptModalError.set(null);
    this.deptForm.reset({ name: '', description: '' });
    this.showDeptModal.set(true);
  }

  editDepartment(dept: Department, event?: Event): void {
    if (event) event.stopPropagation();
    this.editingDept.set(dept);
    this.deptModalError.set(null);
    this.deptForm.patchValue({ name: dept.name, description: dept.description || '' });
    this.showDeptModal.set(true);
  }

  closeDeptModal(): void {
    this.showDeptModal.set(false);
    this.editingDept.set(null);
    this.deptModalError.set(null);
  }

  saveDepartment(): void {
    if (this.deptForm.invalid) {
      this.deptForm.markAllAsTouched();
      return;
    }

    const request = {
      name: this.deptForm.value.name!.trim(),
      description: this.deptForm.value.description?.trim() || ''
    };

    const obs = this.editingDept()
      ? this.departmentService.updateDepartment(this.editingDept()!.id, request)
      : this.departmentService.createDepartment(request);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.closeDeptModal();
        this.loadDepartments();
      },
      error: (err) => {
        this.deptModalError.set(err.error?.message || "Erreur lors de l'enregistrement du département.");
      }
    });
  }

  deleteDepartment(id: string, event?: Event): void {
    if (event) event.stopPropagation();
    if (!confirm('Êtes-vous sûr de vouloir supprimer ce département ?')) return;

    this.departmentService.deleteDepartment(id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.loadDepartments();
        },
        error: (err) => {
          if (err.status === 400) {
            alert('Impossible de supprimer ce département car il contient encore des équipes.\nSupprimez d\'abord les équipes.');
          } else {
            alert('Erreur lors de la suppression du département.');
          }
        }
      });
  }

  // Équipes
  openCreateTeamModal(dept: Department, event?: Event): void {
    if (event) event.stopPropagation();
    this.teamTargetDeptId.set(dept.id);
    this.teamTargetDeptName.set(dept.name);
    this.newTeamName = '';
    this.newTeamDesc = '';
    this.teamModalError.set(null);
    this.showTeamModal.set(true);
  }

  closeTeamModal(): void {
    this.showTeamModal.set(false);
    this.teamTargetDeptId.set(null);
    this.teamModalError.set(null);
  }

  confirmCreateTeam(): void {
    const name = this.newTeamName.trim();
    const deptId = this.teamTargetDeptId();
    if (!name || !deptId) return;

    const request = {
      name: name,
      description: this.newTeamDesc.trim(),
      departmentId: deptId
    };

    this.teamService.createTeam(request)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.closeTeamModal();
          this.loadDepartments();
        },
        error: (err) => {
          this.teamModalError.set(err.error?.message || "Échec de la création de l'équipe.");
        }
      });
  }

  deleteTeam(team: Team, event?: Event): void {
    if (event) event.stopPropagation();
    if (!confirm(`Êtes-vous sûr de vouloir supprimer l'équipe "${team.name}" ?`)) return;

    this.teamService.deleteTeam(team.id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.loadDepartments();
        },
        error: (err) => {
          alert(err.error?.message || "Impossible de supprimer l'équipe. Vérifiez qu'elle ne contient plus de membres.");
        }
      });
  }

  // Modale Membres
  openMemberModal(teamId: string, event?: Event): void {
    if (event) event.stopPropagation();
    this.selectedTeamId.set(teamId);
    this.showMemberModal.set(true);
  }

  closeMemberModal(): void {
    this.showMemberModal.set(false);
    this.selectedTeamId.set(null);
    this.loadDepartments();
    this.loadUsers();
  }

  getTeamsForDepartment(deptId: string): Team[] {
    const dept = this.departments().find(d => d.id === deptId);
    return dept?.teams || [];
  }

  getManagerName(team: Team): string {
    if (team.managerName && team.managerName.trim()) {
      return team.managerName;
    }
    if (team.managerId) {
      const user = this.users().find(u => u.id === team.managerId);
      if (user) return `${user.firstName} ${user.lastName}`;
    }
    return 'Aucun';
  }

  getMemberCount(team: Team): number {
    if (team.memberIds && team.memberIds.length > 0) {
      return team.memberIds.length;
    }
    if (team.members && team.members.length > 0) {
      return team.members.length;
    }
    return this.users().filter(u => u.teamId === team.id).length;
  }
}