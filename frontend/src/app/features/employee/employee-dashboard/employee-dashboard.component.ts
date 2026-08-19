import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin, finalize } from 'rxjs';
import { UserService, CurrentUser } from '../../../services/user.service';
import { DocumentService, DocumentResponse } from '../../../services/document.service';
import { FolderService, Folder } from '../../../services/folder.service';

@Component({
  selector: 'app-employee-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './employee-dashboard.component.html',
  styleUrl: './employee-dashboard.component.scss'
})
export class EmployeeDashboardComponent implements OnInit {
  private userService = inject(UserService);
  private documentService = inject(DocumentService);
  private folderService = inject(FolderService);

  loading = signal<boolean>(true);
  errorMsg = signal<string | null>(null);

  currentUser = signal<CurrentUser | null>(null);
  favoriteDocuments = signal<DocumentResponse[]>([]);
  sharedDocuments = signal<DocumentResponse[]>([]);
  personalFolders = signal<Folder[]>([]);

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading.set(true);
    this.errorMsg.set(null);

    forkJoin({
      currentUser: this.userService.getCurrentUser(),
      favorites: this.documentService.getFavoriteDocuments(),
      shared: this.documentService.getSharedDocuments(),
      folders: this.folderService.getRootFolders()
    })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: ({ currentUser, favorites, shared, folders }) => {
          this.currentUser.set(currentUser);
          this.favoriteDocuments.set(favorites ?? []);
          this.sharedDocuments.set(shared ?? []);
          this.personalFolders.set(folders ?? []);
        },
        error: () => {
          this.errorMsg.set("Impossible de charger les données du tableau de bord employé.");
        }
      });
  }

  formatFileSize(bytes: number): string {
    if (!bytes || bytes === 0) return '0 o';
    const k = 1024;
    const sizes = ['o', 'Ko', 'Mo', 'Go'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
  }

  downloadDocument(doc: DocumentResponse, event: Event): void {
    event.stopPropagation();
    this.documentService.downloadDocument(doc.id).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const anchor = window.document.createElement('a');
        anchor.href = url;
        anchor.download = doc.originalFileName || doc.title;
        anchor.click();
        window.URL.revokeObjectURL(url);
      }
    });
  }
}