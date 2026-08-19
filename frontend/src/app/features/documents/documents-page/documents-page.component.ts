import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin, of } from 'rxjs';

import { FolderService, Folder, FolderCreateRequest } from '../../../services/folder.service';
import { DocumentResponse, DocumentService, DocumentUploadRequest } from '../../../services/document.service';
import { TeamService } from '../../../services/team.service';
import { UserService } from '../../../services/user.service';
import { User } from '../../../models/user.model';
import { Team } from '../../../models/team.model';
import { DepartmentService } from '../../../services/department.service';
import { Department } from '../../../models/department.model';

type UserRole = 'ADMIN' | 'MANAGER' | 'EMPLOYEE';
type DocumentView = 'personal' | 'team' | 'shared' | 'favorites' | 'trash';
type ValidationErrors = Record<string, string>;

@Component({
  selector: 'app-documents-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './documents-page.component.html',
  styleUrls: ['./documents-page.component.scss']
})
export class DocumentsPageComponent implements OnInit {
  private folderService = inject(FolderService);
  private documentService = inject(DocumentService);
  private teamService = inject(TeamService);
  private userService = inject(UserService);
  private departmentService = inject(DepartmentService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  userRole = signal<UserRole>('EMPLOYEE');
  teams = signal<Team[]>([]);
  currentTeamIndex = signal(0);

  departments = signal<Department[]>([]);
  currentDepartmentIndex = signal(0);
  allTeams = signal<Team[]>([]);
  selectedAdminTeamId = signal<string | null>(null);

  currentView = signal<DocumentView>('personal');
  currentFolderId = signal<string | null>(null);
  breadcrumbPath = signal<{ id: string | null; name: string }[]>([{ id: null, name: 'Mon espace' }]);

  folders = signal<Folder[]>([]);
  documents = signal<DocumentResponse[]>([]);
  loading = signal(false);
  infoMessage = signal<string | null>(null);
  pageError = signal<string | null>(null);

  // Modale Dossier
  showFolderModal = signal(false);
  folderModalError = signal<string | null>(null);
  folderValidationErrors = signal<ValidationErrors>({});
  newFolderName = '';
  newFolderDesc = '';

  // Modale Upload
  showUploadModal = signal(false);
  uploadModalError = signal<string | null>(null);
  uploadValidationErrors = signal<ValidationErrors>({});
  uploadTitle = '';
  uploadDesc = '';
  selectedFile: File | null = null;
  selectedCategoryId: string | null = null;
  selectedUploadFolderId = signal<string | null>(null);

  // Modale Partage
  showShareModal = signal(false);
  shareDocTarget = signal<DocumentResponse | null>(null);
  shareLoading = signal(false);
  shareSaving = signal(false);
  employeesList = signal<User[]>([]);
  selectedShareUserIds = signal<Set<string>>(new Set());
  shareSearchQuery = signal<string>('');
  shareModalError = signal<string | null>(null);
  shareModalSuccess = signal<string | null>(null);

  filteredEmployees = computed(() => {
    const query = this.shareSearchQuery().toLowerCase().trim();
    const list = this.employeesList();
    if (!query) return list;
    return list.filter(u =>
      (u.firstName && u.firstName.toLowerCase().includes(query)) ||
      (u.lastName && u.lastName.toLowerCase().includes(query)) ||
      (u.email && u.email.toLowerCase().includes(query)) ||
      (u.teamName && u.teamName.toLowerCase().includes(query))
    );
  });

  currentTeam = computed(() => {
    const index = this.currentTeamIndex();
    const teamsList = this.teams();
    return teamsList.length > 0 ? teamsList[index] : null;
  });

  managerHasTeams = computed(() => this.userRole() === 'MANAGER' && this.teams().length > 0);

  currentDepartment = computed(() => {
    const index = this.currentDepartmentIndex();
    const list = this.departments();
    return list.length > 0 ? list[index] : null;
  });

  adminTeamsForCurrentDepartment = computed(() => {
    const deptId = this.currentDepartment()?.id;
    if (!deptId) return [];
    return this.allTeams().filter(t => t.departmentId === deptId);
  });

  adminSelectedTeam = computed(() => {
    const teamId = this.selectedAdminTeamId();
    return this.adminTeamsForCurrentDepartment().find(team => team.id === teamId) ?? null;
  });

  canManageCurrentSpace = computed(() => this.currentView() === 'personal' || this.currentView() === 'team');

  uploadContextLabel = computed(() => {
    const path = this.breadcrumbPath();
    return path[path.length - 1]?.name ?? 'Dossier';
  });

  ngOnInit(): void {
    this.loadUserContext();

    this.route.queryParams.subscribe(params => {
      const viewParam = params['view'] as DocumentView | undefined;
      if (viewParam && ['personal', 'team', 'shared', 'favorites', 'trash'].includes(viewParam)) {
        if (this.currentView() !== viewParam) {
          this.switchView(viewParam, false);
        }
      }
    });
  }

  private loadUserContext(): void {
    this.loading.set(true);
    this.pageError.set(null);

    this.userService.getCurrentUser()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (user) => {
          this.userRole.set(user.role.toUpperCase() as UserRole);
          this.infoMessage.set(null);

          const requestedView = this.route.snapshot.queryParams['view'] as DocumentView;

          if (this.userRole() === 'ADMIN') {
            this.currentView.set(requestedView || 'team');
            this.loadAdminContext();
            return;
          }

          if (this.userRole() === 'MANAGER') {
            this.loadManagerContext();
            return;
          }

          this.currentView.set(requestedView || 'personal');
          this.currentFolderId.set(null);
          this.setRootBreadcrumb();
          this.loadData();
        },
        error: (error: HttpErrorResponse) => {
          this.handlePageError(error, 'Impossible de charger le profil utilisateur.');
        }
      });
  }

  private loadManagerContext(): void {
    this.loading.set(true);
    this.teamService.getMyTeams()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (teams) => {
          this.teams.set(teams ?? []);
          this.currentTeamIndex.set(0);

          const requestedView = this.route.snapshot.queryParams['view'] as DocumentView;
          if (requestedView) {
            this.currentView.set(requestedView);
          } else if (this.teams().length > 0) {
            this.currentView.set('team');
          } else {
            this.currentView.set('personal');
            this.infoMessage.set("Vous n'êtes assigné à aucune équipe. Veuillez contacter l'administrateur.");
          }

          this.currentFolderId.set(null);
          this.setRootBreadcrumb();
          this.loadData();
        },
        error: (error: HttpErrorResponse) => {
          this.handlePageError(error, "Impossible de charger les équipes du manager.");
        }
      });
  }

  private loadAdminContext(): void {
    this.loading.set(true);
    forkJoin({
      departments: this.departmentService.getAllDepartments(),
      teams: this.teamService.getAllTeams()
    })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: ({ departments, teams }) => {
          this.departments.set(departments ?? []);
          this.allTeams.set(teams ?? []);
          this.selectFirstAdminContext();
          this.currentFolderId.set(null);
          this.setRootBreadcrumb();
          this.loadData();
        },
        error: (error: HttpErrorResponse) => {
          this.handlePageError(error, "Impossible de charger le contexte d'administration.");
        }
      });
  }

  private selectFirstAdminContext(): void {
    const depts = this.departments();
    if (depts.length === 0) {
      this.selectedAdminTeamId.set(null);
      this.infoMessage.set("Aucun département disponible.");
      return;
    }

    const deptIndex = depts.findIndex(department => this.allTeams().some(team => team.departmentId === department.id));
    const safeIndex = deptIndex >= 0 ? deptIndex : 0;
    this.currentDepartmentIndex.set(safeIndex);
    const teamsForDept = this.allTeams().filter(team => team.departmentId === depts[safeIndex].id);
    this.selectedAdminTeamId.set(teamsForDept.length > 0 ? teamsForDept[0].id : null);
  }

  private setRootBreadcrumb(): void {
    const view = this.currentView();

    if (view === 'personal') {
      this.breadcrumbPath.set([{ id: null, name: 'Mon espace' }]);
      return;
    }

    if (view === 'team') {
      if (this.userRole() === 'MANAGER') {
        this.breadcrumbPath.set([{ id: null, name: this.currentTeam()?.name ?? "Espace de l'équipe" }]);
        return;
      }

      if (this.userRole() === 'ADMIN') {
        const departmentName = this.currentDepartment()?.name ?? 'Département';
        const teamName = this.adminSelectedTeam()?.name ?? 'Équipe';
        this.breadcrumbPath.set([{ id: null, name: `${departmentName} / ${teamName}` }]);
        return;
      }
    }

    if (view === 'shared') {
      this.breadcrumbPath.set([{ id: null, name: 'Partagés avec moi' }]);
    }

    if (view === 'favorites') {
      this.breadcrumbPath.set([{ id: null, name: 'Favoris' }]);
    }

    if (view === 'trash') {
      this.breadcrumbPath.set([{ id: null, name: 'Corbeille' }]);
    }
  }

  private switchToTeamByIndex(index: number): void {
    if (index < 0 || index >= this.teams().length) return;

    this.currentTeamIndex.set(index);
    this.currentView.set('team');
    this.currentFolderId.set(null);
    this.setRootBreadcrumb();
    this.loadData();
  }

  nextTeam(): void {
    this.switchToTeamByIndex(this.currentTeamIndex() + 1);
  }

  previousTeam(): void {
    this.switchToTeamByIndex(this.currentTeamIndex() - 1);
  }

  nextDepartment(): void {
    if (this.currentDepartmentIndex() < this.departments().length - 1) {
      this.currentDepartmentIndex.update(index => index + 1);
      this.selectFirstTeamForCurrentDepartment();
      this.currentFolderId.set(null);
      this.setRootBreadcrumb();
      this.loadData();
    }
  }

  previousDepartment(): void {
    if (this.currentDepartmentIndex() > 0) {
      this.currentDepartmentIndex.update(index => index - 1);
      this.selectFirstTeamForCurrentDepartment();
      this.currentFolderId.set(null);
      this.setRootBreadcrumb();
      this.loadData();
    }
  }

  private selectFirstTeamForCurrentDepartment(): void {
    const teamsForDepartment = this.adminTeamsForCurrentDepartment();
    this.selectedAdminTeamId.set(teamsForDepartment.length > 0 ? teamsForDepartment[0].id : null);
  }

  onAdminTeamChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.selectedAdminTeamId.set(value || null);
    this.currentFolderId.set(null);
    this.setRootBreadcrumb();
    this.loadData();
  }

  loadData(): void {
    this.loading.set(true);
    this.pageError.set(null);
    this.folders.set([]);
    this.documents.set([]);

    if (this.currentView() === 'shared') {
      this.documentService.getSharedDocuments()
        .pipe(finalize(() => this.loading.set(false)))
        .subscribe({
          next: (documents) => this.documents.set(documents ?? []),
          error: (error: HttpErrorResponse) => this.handlePageError(error, 'Impossible de charger les documents partagés.')
        });
      return;
    }

    if (this.currentView() === 'favorites') {
      this.documentService.getFavoriteDocuments()
        .pipe(finalize(() => this.loading.set(false)))
        .subscribe({
          next: (documents) => this.documents.set(documents ?? []),
          error: (error: HttpErrorResponse) => this.handlePageError(error, 'Impossible de charger les favoris.')
        });
      return;
    }

    if (this.currentView() === 'trash') {
      this.documentService.getTrashedDocuments()
        .pipe(finalize(() => this.loading.set(false)))
        .subscribe({
          next: (documents) => this.documents.set(documents ?? []),
          error: (error: HttpErrorResponse) => this.handlePageError(error, 'Impossible de charger la corbeille.')
        });
      return;
    }

    if (this.currentFolderId()) {
      const folderId = this.currentFolderId()!;
      forkJoin({
        folders: this.folderService.getChildFolders(folderId),
        documents: this.documentService.getDocumentsByFolder(folderId)
      })
        .pipe(finalize(() => this.loading.set(false)))
        .subscribe({
          next: ({ folders, documents }) => {
            this.folders.set(folders ?? []);
            this.documents.set(documents ?? []);
          },
          error: (error: HttpErrorResponse) => this.handlePageError(error, 'Impossible de charger le contenu du dossier.')
        });
      return;
    }

    this.getRootFoldersObservable()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (folders) => this.folders.set(folders ?? []),
        error: (error: HttpErrorResponse) => this.handlePageError(error, 'Impossible de charger les dossiers.')
      });
  }

  switchView(view: DocumentView, updateUrl: boolean = true): void {
    if (view === 'team' && this.userRole() === 'MANAGER' && this.teams().length === 0) {
      this.infoMessage.set("Vous n'êtes assigné à aucune équipe. Veuillez contacter l'administrateur.");
      view = 'personal';
    }

    this.currentView.set(view);
    this.currentFolderId.set(null);
    this.setRootBreadcrumb();

    if (updateUrl) {
      this.router.navigate([], {
        relativeTo: this.route,
        queryParams: { view },
        queryParamsHandling: 'merge'
      });
    }

    this.loadData();
  }

  navigateToFolder(folder: Folder): void {
    this.currentFolderId.set(folder.id);
    this.breadcrumbPath.update(path => [...path, { id: folder.id, name: folder.name }]);
    this.loadData();
  }

  goToBreadcrumb(index: number): void {
    const newPath = this.breadcrumbPath().slice(0, index + 1);
    this.breadcrumbPath.set(newPath);
    this.currentFolderId.set(newPath[newPath.length - 1]?.id ?? null);
    this.loadData();
  }

  openCreateFolderModal(): void {
    this.newFolderName = '';
    this.newFolderDesc = '';
    this.folderModalError.set(null);
    this.folderValidationErrors.set({});
    this.showFolderModal.set(true);
  }

  closeFolderModal(): void {
    this.showFolderModal.set(false);
    this.folderModalError.set(null);
    this.folderValidationErrors.set({});
  }

  confirmCreateFolder(): void {
    const trimmedName = this.newFolderName.trim();
    const trimmedDescription = this.newFolderDesc.trim();

    this.folderModalError.set(null);
    this.folderValidationErrors.set({});

    if (!trimmedName) {
      this.folderValidationErrors.set({ name: 'Le nom du dossier est obligatoire' });
      return;
    }

    const request: FolderCreateRequest = {
      name: trimmedName,
      description: trimmedDescription || undefined,
      parentFolderId: this.currentFolderId()
    };

    if (!this.currentFolderId() && this.currentView() === 'team') {
      const teamId = this.userRole() === 'MANAGER'
        ? this.currentTeam()?.id ?? null
        : this.selectedAdminTeamId();

      if (!teamId) {
        this.folderModalError.set("Aucune équipe n'est sélectionnée pour créer ce dossier.");
        return;
      }

      request.teamId = teamId;
    }

    this.folderService.createFolder(request).subscribe({
      next: () => {
        this.closeFolderModal();
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        const parsedError = this.extractHttpError(error, 'Erreur lors de la création du dossier.');
        this.folderValidationErrors.set(parsedError.fieldErrors);
        this.folderModalError.set(Object.keys(parsedError.fieldErrors).length === 0 ? parsedError.message : null);
      }
    });
  }

  deleteFolder(folder: Folder, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }
    const confirmed = confirm(`Êtes-vous sûr de vouloir supprimer le dossier "${folder.name}" ? Cela supprimera également tous les fichiers et sous-dossiers qu'il contient.`);
    if (!confirmed) {
      return;
    }

    this.folderService.deleteFolder(folder.id).subscribe({
      next: () => {
        this.folders.update(fs => fs.filter(f => f.id !== folder.id));
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        this.handlePageError(error, 'Impossible de supprimer le dossier.');
      }
    });
  }

  openUploadModal(): void {
    this.uploadTitle = '';
    this.uploadDesc = '';
    this.selectedFile = null;
    this.selectedCategoryId = null;
    this.selectedUploadFolderId.set(
      this.currentFolderId() || (this.folders().length > 0 ? this.folders()[0].id : null)
    );
    this.uploadModalError.set(null);
    this.uploadValidationErrors.set({});
    this.showUploadModal.set(true);
  }

  closeUploadModal(): void {
    this.showUploadModal.set(false);
    this.uploadModalError.set(null);
    this.uploadValidationErrors.set({});
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files?.[0] ?? null;

    if (this.selectedFile) {
      if (!this.uploadTitle) {
        this.uploadTitle = this.selectedFile.name.replace(/\.[^/.]+$/, '');
      }
      const { file, ...remainingErrors } = this.uploadValidationErrors();
      this.uploadValidationErrors.set(remainingErrors);
    }
  }

  confirmUploadDocument(): void {
    const trimmedTitle = this.uploadTitle.trim();
    const trimmedDescription = this.uploadDesc.trim();
    const errors: ValidationErrors = {};
    const targetFolderId = this.currentFolderId() || this.selectedUploadFolderId();

    if (!trimmedTitle) {
      errors['title'] = 'Le titre du document est obligatoire';
    }

    if (!this.selectedFile) {
      errors['file'] = 'Le fichier est obligatoire';
    }

    if (!targetFolderId) {
      errors['folderId'] = "Veuillez d'abord créer ou sélectionner un dossier de destination";
    }

    this.uploadModalError.set(null);
    this.uploadValidationErrors.set(errors);

    if (Object.keys(errors).length > 0) {
      return;
    }

    const request: DocumentUploadRequest = {
      title: trimmedTitle,
      description: trimmedDescription || undefined,
      folderId: targetFolderId!,
      categoryId: this.selectedCategoryId
    };

    this.documentService.uploadDocument(request, this.selectedFile!).subscribe({
      next: () => {
        this.closeUploadModal();
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        const parsedError = this.extractHttpError(error, "Erreur lors de l'upload du document.");
        this.uploadValidationErrors.set(parsedError.fieldErrors);
        this.uploadModalError.set(Object.keys(parsedError.fieldErrors).length === 0 ? parsedError.message : null);
      }
    });
  }

  downloadDocument(document: DocumentResponse, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }
    this.documentService.downloadDocument(document.id).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const anchor = window.document.createElement('a');
        anchor.href = url;
        anchor.download = document.originalFileName || document.title;
        anchor.click();
        window.URL.revokeObjectURL(url);
      },
      error: (error: HttpErrorResponse) => {
        this.handlePageError(error, 'Impossible de télécharger le document.');
      }
    });
  }

  deleteDocument(document: DocumentResponse, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }
    if (!confirm(`Voulez-vous vraiment placer "${document.title}" dans la corbeille ?`)) {
      return;
    }

    this.documents.update(docs => docs.filter(d => d.id !== document.id));

    this.documentService.deleteDocument(document.id).subscribe({
      next: () => {
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        this.handlePageError(error, 'Impossible de supprimer le document.');
        this.loadData();
      }
    });
  }

  restoreDocument(document: DocumentResponse, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }

    this.documents.update(docs => docs.filter(d => d.id !== document.id));

    this.documentService.restoreDocument(document.id).subscribe({
      next: () => {
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        this.handlePageError(error, 'Impossible de restaurer le document.');
        this.loadData();
      }
    });
  }

  toggleFavorite(document: DocumentResponse, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }

    const previousState = document.favorite;
    document.favorite = !previousState;

    if (this.currentView() === 'favorites' && !document.favorite) {
      this.documents.update(docs => docs.filter(d => d.id !== document.id));
    }

    this.documentService.toggleFavorite(document.id).subscribe({
      next: (isFav) => {
        document.favorite = isFav;
      },
      error: (error: HttpErrorResponse) => {
        document.favorite = previousState;
        this.handlePageError(error, 'Impossible de modifier le favori.');
      }
    });
  }

  openShareModal(document: DocumentResponse, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }
    this.shareDocTarget.set(document);
    this.selectedShareUserIds.set(new Set());
    this.shareSearchQuery.set('');
    this.shareModalError.set(null);
    this.shareModalSuccess.set(null);
    this.showShareModal.set(true);
    this.shareLoading.set(true);

    forkJoin({
      users: this.userService.getUsers(),
      sharedIds: this.documentService.getSharedUserIds(document.id)
    })
      .pipe(finalize(() => this.shareLoading.set(false)))
      .subscribe({
        next: ({ users, sharedIds }) => {
          this.employeesList.set(users ?? []);
          this.selectedShareUserIds.set(new Set(sharedIds ?? []));
        },
        error: () => {
          this.shareModalError.set("Impossible de charger la liste des utilisateurs pour le partage.");
        }
      });
  }

  closeShareModal(): void {
    this.showShareModal.set(false);
    this.shareDocTarget.set(null);
    this.shareModalError.set(null);
    this.shareModalSuccess.set(null);
  }

  toggleUserShare(userId: string): void {
    const current = new Set(this.selectedShareUserIds());
    if (current.has(userId)) {
      current.delete(userId);
    } else {
      current.add(userId);
    }
    this.selectedShareUserIds.set(current);
  }

  confirmShare(): void {
    const doc = this.shareDocTarget();
    if (!doc) return;

    this.shareSaving.set(true);
    this.shareModalError.set(null);

    const userIds = Array.from(this.selectedShareUserIds());
    this.documentService.shareDocument(doc.id, userIds)
      .pipe(finalize(() => this.shareSaving.set(false)))
      .subscribe({
        next: () => {
          this.shareModalSuccess.set("Partage mis à jour avec succès.");
          setTimeout(() => {
            this.closeShareModal();
          }, 1200);
        },
        error: (error: HttpErrorResponse) => {
          const parsed = this.extractHttpError(error, "Erreur lors du partage du document.");
          this.shareModalError.set(parsed.message);
        }
      });
  }

  deleteDocumentPermanently(document: DocumentResponse, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }
    const confirmed = confirm(`Voulez-vous vraiment supprimer définitivement "${document.title}" ? Cette action est irréversible.`);
    if (!confirmed) {
      return;
    }

    this.documents.update(docs => docs.filter(d => d.id !== document.id));

    this.documentService.deleteDocumentPermanently(document.id).subscribe({
      next: () => {
        this.loadData();
      },
      error: (error: HttpErrorResponse) => {
        this.handlePageError(error, 'Impossible de supprimer définitivement le document.');
        this.loadData();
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

  getFileExtension(fileName: string): string {
    if (!fileName) return 'DOC';
    const parts = fileName.split('.');
    return parts.length > 1 ? parts[parts.length - 1].toUpperCase() : 'DOC';
  }

  getFileTypeColor(fileType: string): string {
    if (!fileType) return '#64748b';
    const lower = fileType.toLowerCase();
    if (lower.includes('pdf')) return '#ef4444';
    if (lower.includes('word') || lower.includes('doc')) return '#2563eb';
    if (lower.includes('sheet') || lower.includes('excel') || lower.includes('xls') || lower.includes('csv')) return '#10b981';
    if (lower.includes('presentation') || lower.includes('powerpoint') || lower.includes('ppt')) return '#f97316';
    if (lower.includes('image') || lower.includes('png') || lower.includes('jpg') || lower.includes('jpeg')) return '#8b5cf6';
    if (lower.includes('zip') || lower.includes('tar') || lower.includes('rar') || lower.includes('7z')) return '#0ea5e9';
    return '#64748b';
  }

  private getRootFoldersObservable() {
    if (this.currentView() === 'personal') {
      return this.folderService.getRootFolders();
    }

    if (this.currentView() === 'team') {
      if (this.userRole() === 'MANAGER') {
        const teamId = this.currentTeam()?.id ?? null;
        return teamId ? this.folderService.getRootFoldersByTeam(teamId) : of([]);
      }

      if (this.userRole() === 'ADMIN') {
        const teamId = this.selectedAdminTeamId();
        if (!teamId) {
          this.infoMessage.set("Aucune équipe disponible dans ce département.");
          return of([]);
        }

        return this.folderService.getRootFoldersByTeam(teamId);
      }
    }

    return of([]);
  }

  private handlePageError(error: HttpErrorResponse, fallbackMessage: string): void {
    const parsedError = this.extractHttpError(error, fallbackMessage);
    this.pageError.set(parsedError.message);
  }

  private extractHttpError(error: HttpErrorResponse, fallbackMessage: string): { message: string; fieldErrors: ValidationErrors } {
    const fieldErrors: ValidationErrors = {};
    let message = fallbackMessage;
    const payload = error.error;

    if (typeof payload === 'string' && payload.trim()) {
      message = payload;
    } else if (payload && typeof payload === 'object') {
      for (const [key, value] of Object.entries(payload as Record<string, unknown>)) {
        if (typeof value !== 'string' || !value.trim()) {
          continue;
        }

        if (key === 'message' || key === 'error') {
          message = value;
          continue;
        }

        if (key === 'timestamp' || key === 'status' || key === 'path') {
          continue;
        }

        fieldErrors[key] = value;
      }

      if (Object.keys(fieldErrors).length > 0 && !('message' in (payload as Record<string, unknown>))) {
        message = fallbackMessage;
      }
    } else if (error.message) {
      message = error.message;
    }

    return { message, fieldErrors };
  }
}
