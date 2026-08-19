import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { getPrimaryRole } from '../../utils/jwt.util';
import { UserService } from '../../services/user.service';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss'
})
export class SidebarComponent implements OnInit {
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private userService = inject(UserService);

  currentRole = signal<string>('EMPLOYEE');
  currentUrl = signal<string>('');
  currentDocView = signal<string>('');

  ngOnInit(): void {
    this.loadRole();
    this.currentUrl.set(this.router.url);

    this.router.events.pipe(
      filter(event => event instanceof NavigationEnd)
    ).subscribe((event: any) => {
      this.currentUrl.set(event.urlAfterRedirects || event.url);
      this.updateDocViewFromUrl(event.urlAfterRedirects || event.url);
    });

    this.updateDocViewFromUrl(this.router.url);
  }

  loadRole(): void {
    const token = localStorage.getItem('access_token');
    if (token) {
      try {
        const role = getPrimaryRole(token);
        this.currentRole.set(role);
      } catch (error) {
        console.error('Erreur de décodage du token dans la Sidebar', error);
      }
    }

    this.userService.getCurrentUser().subscribe({
      next: (user) => {
        if (user?.role) {
          this.currentRole.set(user.role.toUpperCase());
        }
      },
      error: () => {}
    });
  }

  private updateDocViewFromUrl(url: string): void {
    if (url.includes('/documents')) {
      const match = url.match(/[?&]view=([^&]+)/);
      if (match) {
        this.currentDocView.set(match[1]);
      } else {
        // Default view per role
        if (this.currentRole() === 'ADMIN') {
          this.currentDocView.set('team');
        } else {
          this.currentDocView.set('personal');
        }
      }
    } else {
      this.currentDocView.set('');
    }
  }

  getDashboardLink(): string {
    const role = this.currentRole();
    if (role === 'ADMIN') return '/admin/dashboard';
    if (role === 'MANAGER') return '/manager/dashboard';
    if (role === 'EMPLOYEE') return '/employee/dashboard';
    return '/dashboard';
  }

  isDashboardActive(): boolean {
    const url = this.currentUrl();
    return url.includes('/dashboard');
  }

  isDocumentsActive(): boolean {
    return this.currentUrl().includes('/documents');
  }

  isProfileActive(): boolean {
    return this.currentUrl().includes('/profile');
  }

  isUsersActive(): boolean {
    return this.currentUrl().includes('/users');
  }

  isOrgActive(): boolean {
    return this.currentUrl().includes('/organization');
  }

  scrollToSection(sectionId: string, event: Event): void {
    event.preventDefault();
    const dashboardRoute = this.getDashboardLink();
    const currentPath = this.router.url.split('?')[0].split('#')[0];

    if (currentPath === dashboardRoute) {
      this.doScroll(sectionId);
    } else {
      this.router.navigate([dashboardRoute]).then(() => {
        setTimeout(() => {
          this.doScroll(sectionId);
        }, 150);
      });
    }
  }

  private doScroll(sectionId: string): void {
    const element = document.getElementById(sectionId);
    if (element) {
      element.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }
}