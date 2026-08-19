import { Component, inject, input, output, signal, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Subject, takeUntil, finalize } from 'rxjs';
import { TeamService } from '../../../services/team.service';
import { UserService } from '../../../services/user.service';
import { Team } from '../../../models/team.model';
import { User } from '../../../models/user.model';
import { ConfirmModalComponent } from '../../../shared/components/confirm-modal/confirm-modal.component';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-team-member-modal',
  standalone: true,
  imports: [CommonModule, FormsModule, ConfirmModalComponent, LoadingSpinnerComponent],
  templateUrl: './team-member-modal.component.html',
  styleUrls: ['./team-member-modal.component.scss']
})
export class TeamMemberModalComponent implements OnInit, OnDestroy {
  teamId = input.required<string>();
  close = output<void>();
  refresh = output<void>();

  private teamService = inject(TeamService);
  private userService = inject(UserService);

  team = signal<Team | null>(null);
  allUsers = signal<User[]>([]);
  selectedUserId = signal<string>('');
  selectedManagerId = signal<string>('');
  loading = signal<boolean>(false);
  showConfirm = signal<boolean>(false);
  showManagerSelect = signal<boolean>(false);
  confirmAction = signal<{ type: 'remove'; userId: string } | null>(null);

  private destroy$ = new Subject<void>();

  ngOnInit() {
    this.loadData();
  }

  ngOnDestroy() {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadData() {
    this.loading.set(true);
    this.teamService.getTeamById(this.teamId())
      .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
      .subscribe({
        next: (team) => this.team.set(team),
        error: (err) => console.error('Erreur chargement équipe :', err)
      });

    this.userService.getUsers()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (users) => this.allUsers.set(users),
        error: (err) => console.error('Erreur chargement utilisateurs :', err)
      });
  }

  getMemberIds(): string[] {
    return this.team()?.memberIds || [];
  }

  isMember(userId: string): boolean {
    return this.getMemberIds().includes(userId);
  }

  getManagerName(): string {
    const managerId = this.team()?.managerId;
    if (!managerId) return 'Aucun';
    const user = this.allUsers().find(u => u.id === managerId);
    return user ? `${user.firstName} ${user.lastName}` : 'Inconnu';
  }

  // Liste des utilisateurs disponibles pour être manager (uniquement MANAGER ou ADMIN, non membres)
  getAvailableManagers(): User[] {
    const memberIds = this.getMemberIds();
    return this.allUsers().filter(u =>
      !memberIds.includes(u.id) &&
      u.email !== 'admin@nextdocs.com' &&
      (u.role === 'MANAGER' || u.role === 'ADMIN')
    );
  }

  // Liste des utilisateurs disponibles pour être ajoutés comme membres (tous les utilisateurs non membres, sauf admin principal)
  getAvailableMembers(): User[] {
    const memberIds = this.getMemberIds();
    return this.allUsers().filter(u =>
      !memberIds.includes(u.id) &&
      u.email !== 'admin@nextdocs.com'
    );
  }

  addMember() {
    const userId = this.selectedUserId();
    if (!userId) return;
    this.loading.set(true);
    this.teamService.addMember(this.teamId(), userId)
      .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
      .subscribe({
        next: (team) => {
          this.team.set(team);
          this.selectedUserId.set('');
          alert('Membre ajouté avec succès.');
        },
        error: (err) => console.error('Erreur ajout membre :', err)
      });
  }

  removeMember(userId: string) {
    this.confirmAction.set({ type: 'remove', userId });
    this.showConfirm.set(true);
  }

  confirmRemove() {
    const action = this.confirmAction();
    if (!action) return;
    this.loading.set(true);
    this.teamService.removeMember(this.teamId(), action.userId)
      .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
      .subscribe({
        next: (team) => {
          this.team.set(team);
          this.showConfirm.set(false);
          this.confirmAction.set(null);
          alert('Membre retiré avec succès.');
        },
        error: (err) => console.error('Erreur retrait membre :', err)
      });
  }

  updateManager() {
    const userId = this.selectedManagerId();
    this.loading.set(true);
    this.teamService.assignManager(this.teamId(), userId || null)
      .pipe(takeUntil(this.destroy$), finalize(() => this.loading.set(false)))
      .subscribe({
        next: (team) => {
          this.team.set(team);
          this.showManagerSelect.set(false);
          this.selectedManagerId.set('');
          alert('Manager mis à jour.');
        },
        error: (err) => console.error('Erreur changement manager :', err)
      });
  }

  closeModal() {
    this.close.emit();
    this.refresh.emit();
  }
}