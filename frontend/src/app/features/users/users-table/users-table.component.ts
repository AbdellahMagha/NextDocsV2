import { Component, input, output, signal, HostListener, ElementRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { User } from '../../../models/user.model';

@Component({
  selector: 'app-users-table',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './users-table.component.html',
  styleUrl: './users-table.component.scss'
})
export class UsersTableComponent {
  users = input.required<User[]>();
  loading = input<boolean>(false);
  sortBy = input<string>('firstName');
  sortDirection = input<'asc' | 'desc'>('asc');

  sort = output<string>();
  filterByDepartment = output<string>();
  filterByTeam = output<string>();
  toggleStatus = output<User>();
  deleteUser = output<string>();

  openDropdownId = signal<string | null>(null);
  private el = inject(ElementRef);

  @HostListener('document:click', ['$event'])
  onClickOutside(event: MouseEvent) {
    const target = event.target as HTMLElement;
    if (!this.el.nativeElement.contains(target)) {
      this.openDropdownId.set(null);
    }
  }

  toggleDropdown(userId: string) {
    this.openDropdownId.set(this.openDropdownId() === userId ? null : userId);
  }

  onSort(column: string) {
    this.sort.emit(column);
  }

  onDeleteClick(userId: string) {
    this.openDropdownId.set(null);
    this.deleteUser.emit(userId);
  }

  onToggleStatus(user: User) {
    this.toggleStatus.emit(user);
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