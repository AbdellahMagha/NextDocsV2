import { Routes } from '@angular/router';

import { LoginComponent } from './features/auth/login/login.component';
import { DashboardPageComponent } from './features/dashboard/dashboard-page/dashboard-page.component';
import { UsersPageComponent } from './features/users/users-page/users-page.component';
import { DocumentsPageComponent } from './features/documents/documents-page/documents-page.component';
import { SettingsPageComponent } from './features/settings/settings-page/settings-page.component';
import { ProfilePageComponent } from './features/profile/profile-page/profile-page.component';

// Import des nouveaux composants dashboards créés via les commandes
import { AdminDashboardComponent } from './features/admin/admin-dashboard/admin-dashboard.component';
import { ManagerDashboardComponent } from './features/manager/manager-dashboard/manager-dashboard.component';
import { EmployeeDashboardComponent } from './features/employee/employee-dashboard/employee-dashboard.component';

import { MainLayoutComponent } from './layout/main-layout/main-layout.component';
import { authGuard } from './guards/auth.guard';
import { adminGuard } from './guards/admin.guard';

export const routes: Routes = [

  // Redirection par défaut vers login
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },

  // Login (public)
  {
    path: 'login',
    component: LoginComponent
  },

  // Routes protégées avec layout principal (navbar + sidebar)
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuard],
    children: [
      
      // === NOUVELLES ROUTES PAR RÔLE ===
      {
        path: 'admin',
        redirectTo: 'admin/dashboard',
        pathMatch: 'full'
      },
      {
        path: 'admin/dashboard',
        component: AdminDashboardComponent,
        canActivate: [adminGuard] // Seul l'admin peut voir ça
      },
      {
        path: 'manager',
        redirectTo: 'manager/dashboard',
        pathMatch: 'full'
      },
      {
        path: 'manager/dashboard',
        component: ManagerDashboardComponent
      },
      {
        path: 'employee',
        redirectTo: 'employee/dashboard',
        pathMatch: 'full'
      },
      {
        path: 'employee/dashboard',
        component: EmployeeDashboardComponent
      },

      // === ANCIENNES ROUTES (Gardées pour compatibilité) ===
      {
        path: 'dashboard',
        component: DashboardPageComponent
      },
      {
        path: 'users',
        component: UsersPageComponent,
        canActivate: [adminGuard]
      },
      {
        path: 'documents',
        component: DocumentsPageComponent
      },
      {
        path: 'organization',
        loadComponent: () => import('./features/organization/department-page/department-page.component')
          .then(m => m.DepartmentPageComponent),
        canActivate: [adminGuard]
      },
      {
        path: 'settings',
        component: SettingsPageComponent
      },
      {
        path: 'profile',
        loadComponent: () => import('./features/profile/profile-page/profile-page.component')
          .then(m => m.ProfilePageComponent)
      }
    ]
  },

  // Route wildcard (404)
  {
    path: '**',
    redirectTo: 'login'
  }
];