import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin, finalize } from 'rxjs';
import { UserService, CurrentUser } from '../../../services/user.service';
import { User } from '../../../models/user.model';
import { DepartmentService } from '../../../services/department.service';
import { Department } from '../../../models/department.model';
import { TeamService } from '../../../services/team.service';
import { Team } from '../../../models/team.model';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './admin-dashboard.component.html',
  styleUrl: './admin-dashboard.component.scss'
})
export class AdminDashboardComponent implements OnInit {
  private userService = inject(UserService);
  private departmentService = inject(DepartmentService);
  private teamService = inject(TeamService);

  loading = signal<boolean>(true);
  errorMsg = signal<string | null>(null);

  currentUser = signal<CurrentUser | null>(null);
  users = signal<User[]>([]);
  departments = signal<Department[]>([]);
  teams = signal<Team[]>([]);

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading.set(true);
    this.errorMsg.set(null);

    forkJoin({
      currentUser: this.userService.getCurrentUser(),
      users: this.userService.getUsers(),
      departments: this.departmentService.getAllDepartments(),
      teams: this.teamService.getAllTeams()
    })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: ({ currentUser, users, departments, teams }) => {
          this.currentUser.set(currentUser);
          this.users.set(users ?? []);
          this.departments.set(departments ?? []);
          this.teams.set(teams ?? []);
        },
        error: () => {
          this.errorMsg.set("Impossible de charger les données du tableau de bord administrateur.");
        }
      });
  }

  getActiveUsersCount(): number {
    return this.users().filter(u => u.status === 'ACTIVE').length;
  }

  getEmployeeCount(): number {
    return this.users().filter(u => u.role === 'EMPLOYEE' || u.role === 'ROLE_EMPLOYEE').length;
  }

  getManagerCount(): number {
    return this.users().filter(u => u.role === 'MANAGER' || u.role === 'ROLE_MANAGER').length;
  }

  getAdminCount(): number {
    return this.users().filter(u => u.role === 'ADMIN' || u.role === 'ROLE_ADMIN').length;
  }

  getRecentUsers(): User[] {
    return this.users().slice(0, 5);
  }

  getTeamsCountForDepartment(deptId: string): number {
    return this.teams().filter(t => t.departmentId === deptId).length;
  }
}
