import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Department, DepartmentRequest } from '../models/department.model';

import { ApiService } from './api.service';

@Injectable({
  providedIn: 'root'
})
export class DepartmentService {
  private http = inject(HttpClient);
  private api = inject(ApiService);

  private get baseUrl(): string {
    return `${this.api.api}/departments`;
  }

  getAllDepartments(): Observable<Department[]> {
    console.log('➡️ DepartmentService.getAllDepartments appelé');
    return this.http.get<Department[]>(this.baseUrl);
  }

  createDepartment(request: DepartmentRequest): Observable<Department> {
    console.log('➡️ DepartmentService.createDepartment :', request);
    return this.http.post<Department>(this.baseUrl, request);
  }

  updateDepartment(id: string, request: DepartmentRequest): Observable<Department> {
    return this.http.put<Department>(`${this.baseUrl}/${id}`, request);
  }

  deleteDepartment(id: string): Observable<void> {
    console.log('➡️ DepartmentService.deleteDepartment ID :', id);
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}