import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Team, TeamRequest } from '../models/team.model';
import { ApiService } from './api.service';

@Injectable({
  providedIn: 'root'
})
export class TeamService {
  private http = inject(HttpClient);
  private api = inject(ApiService);

  private get baseUrl(): string {
    return `${this.api.api}/teams`;
  }

  getAllTeams(): Observable<Team[]> {
    return this.http.get<Team[]>(this.baseUrl);
  }

  getMyTeams(): Observable<Team[]> {
    return this.http.get<Team[]>(`${this.baseUrl}/my`);
  }

  getTeamById(id: string): Observable<Team> {
    return this.http.get<Team>(`${this.baseUrl}/${id}`);
  }

  createTeam(request: TeamRequest): Observable<Team> {
    return this.http.post<Team>(this.baseUrl, request);
  }

  updateTeam(id: string, request: TeamRequest): Observable<Team> {
    return this.http.put<Team>(`${this.baseUrl}/${id}`, request);
  }

  deleteTeam(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  assignManager(teamId: string, userId: string | null): Observable<Team> {
    let params = new HttpParams();
    if (userId) {
      params = params.set('userId', userId);
    }
    return this.http.patch<Team>(`${this.baseUrl}/${teamId}/manager`, null, { params });
  }

  addMember(teamId: string, userId: string): Observable<Team> {
    return this.http.post<Team>(`${this.baseUrl}/${teamId}/members`, null, {
      params: new HttpParams().set('userId', userId)
    });
  }

  removeMember(teamId: string, userId: string): Observable<Team> {
    return this.http.delete<Team>(`${this.baseUrl}/${teamId}/members/${userId}`);
  }
}
