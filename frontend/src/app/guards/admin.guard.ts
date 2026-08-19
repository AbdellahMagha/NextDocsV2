import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { TokenService } from '../services/token.service';
import { UserService } from '../services/user.service';
import { catchError, map, of } from 'rxjs';
import { getPrimaryRole, normalizeRole } from '../utils/jwt.util';

export const adminGuard: CanActivateFn = () => {
  const tokenService = inject(TokenService);
  const userService = inject(UserService);
  const router = inject(Router);

  if (!tokenService.isLoggedIn()) {
    tokenService.clear();
    return router.createUrlTree(['/login']);
  }

  const token = tokenService.get();
  const primaryRole = getPrimaryRole(token);

  return userService.getCurrentUser().pipe(
    map((user) => {
      const normalizedRole = normalizeRole(user.role);
      
      if (normalizedRole === 'ADMIN') {
        return true;
      }

      // Redirige selon le rôle réel de l'utilisateur
      if (normalizedRole === 'MANAGER') {
        return router.createUrlTree(['/manager/dashboard']);
      }
      if (normalizedRole === 'EMPLOYEE') {
        return router.createUrlTree(['/employee/dashboard']);
      }

      return router.createUrlTree(['/dashboard']);
    }),
    catchError((err) => {
      console.error('Erreur exacte du guard admin:', err);

      if (err.status === 401 || err.status === 403) {
        tokenService.clear();
        return of(router.createUrlTree(['/login']));
      }

      // Redirige selon le rôle réel de l'utilisateur
      if (primaryRole === 'MANAGER') {
        return of(router.createUrlTree(['/manager/dashboard']));
      }
      if (primaryRole === 'EMPLOYEE') {
        return of(router.createUrlTree(['/employee/dashboard']));
      }

      return of(router.createUrlTree(['/dashboard']));
    })
  );
};
