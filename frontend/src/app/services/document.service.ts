import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface DocumentResponse {
  id: string;
  title: string;
  description: string;
  originalFileName: string;
  fileType: string;
  fileSize: number;
  status: string;
  folderId: string;
  categoryId: string | null;
  categoryName: string | null;
  createdById: string;
  createdByName: string;
  favorite: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface DocumentUploadRequest {
  title: string;
  description?: string;
  folderId: string;
  categoryId?: string | null;
}

export interface DocumentShareRequest {
  userIds: string[];
  permission?: 'VIEW' | 'MANAGE_ACCESS';
}

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private http = inject(HttpClient);
  private api = inject(ApiService);

  getDocumentsByFolder(folderId: string): Observable<DocumentResponse[]> {
    return this.http.get<DocumentResponse[]>(`${this.api.api}/documents/folder/${folderId}`);
  }

  getTrashedDocuments(): Observable<DocumentResponse[]> {
    return this.http.get<DocumentResponse[]>(`${this.api.api}/documents/trash`);
  }

  getSharedDocuments(): Observable<DocumentResponse[]> {
    return this.http.get<DocumentResponse[]>(`${this.api.api}/documents/shared`);
  }

  getFavoriteDocuments(): Observable<DocumentResponse[]> {
    return this.http.get<DocumentResponse[]>(`${this.api.api}/documents/favorites`);
  }

  downloadDocument(documentId: string): Observable<Blob> {
    return this.http.get(`${this.api.api}/documents/${documentId}/download`, {
      responseType: 'blob'
    });
  }

  deleteDocument(documentId: string): Observable<void> {
    return this.http.delete<void>(`${this.api.api}/documents/${documentId}`);
  }

  restoreDocument(documentId: string): Observable<void> {
    return this.http.patch<void>(`${this.api.api}/documents/${documentId}/restore`, {});
  }

  // ✅ Tâche 3 : Favori
  toggleFavorite(documentId: string): Observable<boolean> {
    return this.http.post<boolean>(`${this.api.api}/documents/${documentId}/favorite`, {});
  }

  // ✅ Tâche 4 : Partage
  shareDocument(documentId: string, userIds: string[]): Observable<void> {
    return this.http.post<void>(`${this.api.api}/documents/${documentId}/share`, { userIds, permission: 'VIEW' });
  }

  getSharedUserIds(documentId: string): Observable<string[]> {
    return this.http.get<string[]>(`${this.api.api}/documents/${documentId}/shares`);
  }

  // ✅ Tâche 5 : Suppression définitive
  deleteDocumentPermanently(documentId: string): Observable<void> {
    return this.http.delete<void>(`${this.api.api}/documents/${documentId}/permanent`);
  }

  uploadDocument(request: DocumentUploadRequest, file: File): Observable<DocumentResponse> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append(
      'metadata',
      new Blob([JSON.stringify(request)], { type: 'application/json' })
    );

    return this.http.post<DocumentResponse>(`${this.api.api}/documents`, formData);
  }
}
