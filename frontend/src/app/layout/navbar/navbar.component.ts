import { Component, ElementRef, HostListener, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { UserService, CurrentUser } from '../../services/user.service';
import { getPrimaryRole } from '../../utils/jwt.util';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.scss'
})
export class NavbarComponent implements OnInit {
  private router = inject(Router);
  private authService = inject(AuthService);
  private userService = inject(UserService);
  private elementRef = inject(ElementRef);

  currentRole = signal<string>('EMPLOYEE');
  currentUser = signal<CurrentUser | null>(null);
  dropdownOpen = signal<boolean>(false);

  ngOnInit(): void {
    const token = localStorage.getItem('access_token');
    if (token) {
      try {
        const role = getPrimaryRole(token);
        this.currentRole.set(role);
      } catch (error) {
        console.error('Erreur lors du décodage du token dans la Navbar', error);
      }
    }

    this.userService.getCurrentUser().subscribe({
      next: (user) => {
        this.currentUser.set(user);
        if (user?.role) {
          this.currentRole.set(user.role.toUpperCase());
        }
      },
      error: () => {
        // Fallback to token decoded role
      }
    });
  }

  getDashboardLink(): string {
    const role = this.currentRole();
    if (role === 'ADMIN') return '/admin/dashboard';
    if (role === 'MANAGER') return '/manager/dashboard';
    if (role === 'EMPLOYEE') return '/employee/dashboard';
    return '/dashboard';
  }

  getUserInitials(): string {
    const u = this.currentUser();
    if (!u) return 'U';
    const f = u.firstName ? u.firstName.charAt(0).toUpperCase() : '';
    const l = u.lastName ? u.lastName.charAt(0).toUpperCase() : '';
    return f + l || 'U';
  }

  getUserFullName(): string {
    const u = this.currentUser();
    if (!u) return 'Utilisateur';
    return `${u.firstName || ''} ${u.lastName || ''}`.trim() || u.email;
  }

  getRoleLabel(): string {
    const role = this.currentRole();
    if (role === 'ADMIN') return 'Administrateur';
    if (role === 'MANAGER') return 'Manager';
    return 'Employé';
  }

  toggleDropdown(): void {
    this.dropdownOpen.update(v => !v);
  }

  closeDropdown(): void {
    this.dropdownOpen.set(false);
  }

  logout(): void {
    this.closeDropdown();
    this.authService.logout();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.elementRef.nativeElement.contains(event.target)) {
      this.closeDropdown();
    }
  }
}