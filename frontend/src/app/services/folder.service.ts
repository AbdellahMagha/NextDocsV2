import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, of } from 'rxjs';
import { ApiService } from './api.service';

export interface Folder {
  id: string;
  name: string;
  description: string | null;
  parentFolderId: string | null;
  documentSpaceId: string | null;
}

export interface FolderCreateRequest {
  name: string;
  description?: string;
  parentFolderId?: string | null;
  documentSpaceId?: string | null;
  teamId?: string | null;
}

export interface FolderUpdateRequest {
  name: string;
  description?: string;
}

interface FolderApiResponse {
  id: string;
  name: string;
  description?: string | null;
  parentFolder?: { id: string } | null;
  documentSpace?: { id: string } | null;
  parentFolderId?: string | null;
  documentSpaceId?: string | null;
}

@Injectable({
  providedIn: 'root'
})
export class FolderService {
  private http = inject(HttpClient);
  private api = inject(ApiService);

  getRootFolders(): Observable<Folder[]> {
    return this.http
      .get<FolderApiResponse[]>(`${this.api.api}/folders/root`)
      .pipe(map((folders) => (folders ?? []).map((folder) => this.mapFolder(folder))));
  }

  getRootFoldersByTeam(teamId: string | null): Observable<Folder[]> {
    if (!teamId) return of([]);
    return this.http
      .get<FolderApiResponse[]>(`${this.api.api}/folders/root/team/${teamId}`)
      .pipe(map((folders) => (folders ?? []).map((folder) => this.mapFolder(folder))));
  }

  getChildFolders(folderId: string): Observable<Folder[]> {
    return this.http
      .get<FolderApiResponse[]>(`${this.api.api}/folders/${folderId}/children`)
      .pipe(map((folders) => (folders ?? []).map((folder) => this.mapFolder(folder))));
  }

  getFolderById(folderId: string): Observable<Folder> {
    return this.http
      .get<FolderApiResponse>(`${this.api.api}/folders/${folderId}`)
      .pipe(map((folder) => this.mapFolder(folder)));
  }

  createFolder(request: FolderCreateRequest): Observable<Folder> {
    return this.http
      .post<FolderApiResponse>(`${this.api.api}/folders`, request)
      .pipe(map((folder) => this.mapFolder(folder)));
  }

  updateFolder(folderId: string, request: FolderUpdateRequest): Observable<Folder> {
    return this.http
      .put<FolderApiResponse>(`${this.api.api}/folders/${folderId}`, request)
      .pipe(map((folder) => this.mapFolder(folder)));
  }

  // ✅ Tâche 2 : Suppression de dossier
  deleteFolder(folderId: string): Observable<void> {
    return this.http.delete<void>(`${this.api.api}/folders/${folderId}`);
  }

  private mapFolder(folder: FolderApiResponse): Folder {
    return {
      id: folder.id,
      name: folder.name,
      description: folder.description ?? null,
      parentFolderId: folder.parentFolderId ?? folder.parentFolder?.id ?? null,
      documentSpaceId: folder.documentSpaceId ?? folder.documentSpace?.id ?? null
    };
  }
}
