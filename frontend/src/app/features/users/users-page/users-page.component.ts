import { Component, inject, signal, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, takeUntil, finalize } from 'rxjs';
import { UserService } from '../../../services/user.service';
import { User } from '../../../models/user.model';
import { CreateUserRequest } from '../../../models/create-user-request.model';
import { RoleName } from '../../../models/role.model';
import { ConfirmModalComponent } from '../../../shared/components/confirm-modal/confirm-modal.component';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-users-page',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ConfirmModalComponent, LoadingSpinnerComponent],
  templateUrl: './users-page.component.html',
  styleUrls: ['./users-page.component.scss']
})
export class UsersPageComponent implements OnInit, OnDestroy {
  private userService = inject(UserService);
  private fb = inject(FormBuilder);

  users = signal<User[]>([]);
  loading = signal<boolean>(false);
  error = signal<string | null>(null);

  currentPage = signal<number>(0);
  pageSize = signal<number>(10);
  totalElements = signal<number>(0);
  totalPages = signal<number>(0);
  sortBy = signal<string>('firstName');
  sortDirection = signal<'asc' | 'desc'>('asc');

  searchKeyword = signal<string>('');
  isSearchActive = signal<boolean>(false);
  private searchSubject = new Subject<string>();

  filterDepartment = signal<string | null>(null);
  filterTeam = signal<string | null>(null);
  filterStatus = signal<string | null>(null);

  showForm = signal<boolean>(false);
  readonly RoleName = RoleName;
  userForm = this.fb.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    role: [RoleName.EMPLOYEE, Validators.required]
  });

  showConfirmModal = signal<boolean>(false);
  confirmMessage = signal<string>('');
  confirmAction = signal<{ type: 'toggleStatus' | 'delete'; userId: string; newStatus?: string } | null>(null);

  // Menu déroulant ?
  openDropdownId = signal<string | null>(null);

  private destroy$ = new Subject<void>();

  ngOnInit() {
    this.setupSearch();
    this.loadUsers();
  }

  ngOnDestroy() {
    this.destroy$.next();
    this.destroy$.complete();
  }

  toggleDropdown(userId: string) {
    this.openDropdownId.set(this.openDropdownId() === userId ? null : userId);
  }

  private setupSearch() {
    this.searchSubject.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntil(this.destroy$)
    ).subscribe(keyword => {
      const trimmed = keyword.trim();
      this.searchKeyword.set(trimmed);
      this.isSearchActive.set(trimmed.length > 0);
      this.currentPage.set(0);
      this.loadUsers();
    });
  }

  loadUsers() {
    this.loading.set(true);
    this.error.set(null);

    const keyword = this.searchKeyword();
    const page = this.currentPage();
    const size = this.pageSize();
    const sort = this.sortBy();
    const direction = this.sortDirection();

    this.userService.getUsersPage(
      page, size, sort, direction,
      keyword || undefined,
      this.filterDepartment() || undefined,
      this.filterTeam() || undefined,
      this.filterStatus() || undefined
    )
      .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
      .subscribe({
        next: (response) => {
          const filteredContent = response.content.filter(u => u.email !== 'admin@nextdocs.com');
          this.users.set(filteredContent);
          this.totalElements.set(response.totalElements - 1);
          this.totalPages.set(Math.ceil(this.totalElements() / this.pageSize()));
          this.currentPage.set(response.number);
        },
        error: (err) => {
          this.error.set('Erreur lors du chargement des utilisateurs.');
          console.error(err);
        }
      });
  }

  filterByDepartment(departmentId?: string) {
    if (!departmentId) return;
    this.filterDepartment.set(departmentId);
    this.filterTeam.set(null);
    this.currentPage.set(0);
    this.loadUsers();
  }

  filterByTeam(teamId?: string) {
    if (!teamId) return;
    this.filterTeam.set(teamId);
    this.currentPage.set(0);
    this.loadUsers();
  }

  toggleStatusFilter() {
    if (this.filterStatus() === 'ACTIVE') this.filterStatus.set('INACTIVE');
    else if (this.filterStatus() === 'INACTIVE') this.filterStatus.set(null);
    else this.filterStatus.set('ACTIVE');
    this.currentPage.set(0);
    this.loadUsers();
  }

  clearFilters() {
    this.filterDepartment.set(null);
    this.filterTeam.set(null);
    this.filterStatus.set(null);
    this.searchKeyword.set('');
    this.isSearchActive.set(false);
    this.currentPage.set(0);
    this.loadUsers();
  }

  onSearch(event: Event) {
    const input = event.target as HTMLInputElement;
    this.searchSubject.next(input.value);
  }

  goToPage(page: number) {
    if (page < 0 || page >= this.totalPages()) return;
    this.currentPage.set(page);
    this.loadUsers();
  }

  previousPage() { this.goToPage(this.currentPage() - 1); }
  nextPage() { this.goToPage(this.currentPage() + 1); }

  onSort(column: string) {
    if (this.isSearchActive()) return;
    if (this.sortBy() === column) this.sortDirection.set(this.sortDirection() === 'asc' ? 'desc' : 'asc');
    else { this.sortBy.set(column); this.sortDirection.set('asc'); }
    this.currentPage.set(0);
    this.loadUsers();
  }

  createUser() {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      return;
    }
    const request: CreateUserRequest = {
      firstName: this.userForm.value.firstName!,
      lastName: this.userForm.value.lastName!,
      email: this.userForm.value.email!,
      role: this.userForm.value.role!
    };
    this.loading.set(true);
    this.error.set(null);
    this.userService.createUser(request)
      .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
      .subscribe({
        next: () => {
          this.showForm.set(false);
          this.userForm.reset({ firstName: '', lastName: '', email: '', role: RoleName.EMPLOYEE });
          this.loadUsers();
        },
        error: (err) => {
          this.error.set("Erreur lors de la création de l'utilisateur.");
          console.error(err);
        }
      });
  }

  toggleUserStatus(user: User) {
    const newStatus = user.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.confirmAction.set({ type: 'toggleStatus', userId: user.id, newStatus });
    this.confirmMessage.set('Voulez-vous vraiment modifier le statut de cet utilisateur ?');
    this.showConfirmModal.set(true);
  }

  onDeleteUser(userId: string) {
    this.confirmAction.set({ type: 'delete', userId });
    this.confirmMessage.set('Êtes-vous sûr(e) de vouloir supprimer cet utilisateur ? Cette action est irréversible.');
    this.showConfirmModal.set(true);
  }

  confirmActionHandler() {
    const action = this.confirmAction();
    if (!action) return;

    if (action.type === 'toggleStatus') {
      this.loading.set(true);
      this.userService.updateUserStatus(action.userId, { status: action.newStatus! })
        .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
        .subscribe({
          next: () => {
            this.showConfirmModal.set(false);
            this.confirmAction.set(null);
            this.loadUsers();
          },
          error: (err) => {
            this.error.set("Erreur lors de la mise à jour du statut.");
            console.error(err);
          }
        });
    } else if (action.type === 'delete') {
      this.loading.set(true);
      this.userService.deleteUser(action.userId)
        .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
        .subscribe({
          next: () => {
            this.showConfirmModal.set(false);
            this.confirmAction.set(null);
            this.loadUsers();
          },
          error: (err) => {
            this.error.set("Erreur lors de la suppression de l'utilisateur.");
            console.error(err);
          }
        });
    }
  }

  getStatusBadgeClass(status: string): string {
    return status === 'ACTIVE' ? 'badge-active' : 'badge-inactive';
  }

  getRoleBadgeClass(role: string): string {
    switch (role) {
      case 'ADMIN': return 'badge-admin';
      case 'MANAGER': return 'badge-manager';
      default: return 'badge-employee';
    }
  }
}