import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { jwtDecode } from "jwt-decode";

import { AuthService } from '../../../services/auth.service';
import { LoginRequest } from '../../../models/login-request.model';
import { TokenService } from '../../../services/token.service';
import { getPrimaryRole } from '../../../utils/jwt.util';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {

  private authService = inject(AuthService);
  private tokenService = inject(TokenService);
  private router = inject(Router);

  request: LoginRequest = {
    email: '',
    password: ''
  };

  error = '';
  loading = false;
  showPassword = false;
  rememberMe = false;

  login(): void {
    this.error = '';
    this.loading = true;

    this.authService.login(this.request).subscribe({
      next: (response) => {
        // 1. Sauvegarde du token
        this.tokenService.save(response.token);

        // 2. Décodage du token pour récupérer le rôle
        const role = getPrimaryRole(response.token);

        // 🚨 [DEBUG] Affiche le rôle exact que le front-end a trouvé
        console.log("🎯 [DEBUG] Rôle extrait par le front-end :", role);

        this.loading = false;

        // 3. Redirection selon le rôle
        this.redirectBasedOnRole(role);
      },
      error: () => {
        this.error = 'Identifiants incorrects';
        this.loading = false;
      }
    });
  }

  private redirectBasedOnRole(role: string) {
    switch (role) {
      case 'ADMIN':
        this.router.navigate(['/admin/dashboard']);
        break;
      case 'MANAGER':
        this.router.navigate(['/manager/dashboard']);
        break;
      case 'EMPLOYEE':
        this.router.navigate(['/employee/dashboard']);
        break;
      default:
        console.warn("Rôle inconnu, redirection par défaut vers dashboard");
        this.router.navigate(['/dashboard']);
    }
  }
}