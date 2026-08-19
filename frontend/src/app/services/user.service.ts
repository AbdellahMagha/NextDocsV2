import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';

import { ApiService } from './api.service';
import { User } from '../models/user.model';
import { PageResponse } from '../models/page-response.model';
import { CreateUserRequest } from '../models/create-user-request.model';
import { UpdateUserRequest } from '../models/update-user-request.model';
import { UpdateUserStatusRequest } from '../models/update-user-status-request.model';
import { normalizeRole } from '../utils/jwt.util';

export interface CurrentUser {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  role: string;
  status: string;
  createdAt: string;
  phone?: string;
  departmentName?: string;
  teamName?: string;
  managerFirstName?: string;
  managerLastName?: string;
  managerEmail?: string;
}

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private http = inject(HttpClient);
  private api = inject(ApiService);

  getCurrentUser(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>(`${this.api.api}/users/me`).pipe(
      map(user => ({
        ...user,
        role: normalizeRole(user.role)
      }))
    );
  }

  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.api.api}/users`);
  }

  getInactiveUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.api.api}/users/inactive`);
  }

  getUserById(id: string): Observable<User> {
    return this.http.get<User>(`${this.api.api}/users/${id}`);
  }

  createUser(request: CreateUserRequest): Observable<User> {
    return this.http.post<User>(`${this.api.api}/users`, request);
  }

  updateUser(id: string, request: UpdateUserRequest): Observable<User> {
    return this.http.put<User>(`${this.api.api}/users/${id}`, request);
  }

  updateUserStatus(id: string, request: UpdateUserStatusRequest): Observable<User> {
    return this.http.patch<User>(`${this.api.api}/users/${id}/status`, request);
  }

  changePassword(id: string, currentPassword: string, newPassword: string): Observable<void> {
    return this.http.patch<void>(`${this.api.api}/users/${id}/password`, { currentPassword, newPassword });
  }

  updateProfile(id: string, data: { firstName: string; lastName: string; phone?: string; email?: string; role?: string }): Observable<User> {
    return this.http.put<User>(`${this.api.api}/users/${id}`, data);
  }

  searchUsers(keyword: string): Observable<User[]> {
    const params = new HttpParams().set('keyword', keyword).set('page', 0).set('size', 100);
    return this.http.get<PageResponse<User>>(`${this.api.api}/users/page`, { params })
      .pipe(map((response) => response.content));
  }

  getUsersPage(
    page: number, size: number, sortBy: string = 'firstName', direction: string = 'asc',
    keyword?: string, departmentId?: string, teamId?: string, status?: string
  ): Observable<PageResponse<User>> {
    let params = new HttpParams().set('page', page).set('size', size).set('sortBy', sortBy).set('direction', direction);
    if (keyword) params = params.set('keyword', keyword);
    if (departmentId) params = params.set('departmentId', departmentId);
    if (teamId) params = params.set('teamId', teamId);
    if (status) params = params.set('status', status);
    return this.http.get<PageResponse<User>>(`${this.api.api}/users/page`, { params });
  }

  deleteUser(id: string): Observable<void> {
    return this.http.delete<void>(`${this.api.api}/users/${id}`);
  }

  // ✅ NOUVEAU : Récupère les membres de l'équipe du manager connecté
  getMyTeam(): Observable<User[]> {
    return this.http.get<User[]>(`${this.api.api}/users/my-team`);
  }
}