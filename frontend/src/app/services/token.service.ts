import { Injectable } from '@angular/core';
import { isTokenExpired } from '../utils/jwt.util';

@Injectable({
  providedIn: 'root'
})
export class TokenService {

  private readonly KEY = 'access_token';

  save(token: string): void {
    localStorage.setItem(this.KEY, token);
  }

  get(): string | null {
    return localStorage.getItem(this.KEY);
  }

  clear(): void {
    localStorage.removeItem(this.KEY);
  }

  isLoggedIn(): boolean {
    const token = this.get();

    if (!token) {
      return false;
    }

    if (isTokenExpired(token)) {
      this.clear();
      return false;
    }

    return true;
  }

}
