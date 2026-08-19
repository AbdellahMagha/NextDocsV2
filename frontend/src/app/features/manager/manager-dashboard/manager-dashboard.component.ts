import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin, finalize, of } from 'rxjs';
import { UserService, CurrentUser } from '../../../services/user.service';
import { User } from '../../../models/user.model';
import { TeamService } from '../../../services/team.service';
import { Team } from '../../../models/team.model';
import { FolderService, Folder } from '../../../services/folder.service';

@Component({
  selector: 'app-manager-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './manager-dashboard.component.html',
  styleUrl: './manager-dashboard.component.scss'
})
export class ManagerDashboardComponent implements OnInit {
  private userService = inject(UserService);
  private teamService = inject(TeamService);
  private folderService = inject(FolderService);

  loading = signal<boolean>(true);
  errorMsg = signal<string | null>(null);

  currentUser = signal<CurrentUser | null>(null);
  teams = signal<Team[]>([]);
  teamMembers = signal<User[]>([]);
  teamFolders = signal<Folder[]>([]);

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading.set(true);
    this.errorMsg.set(null);

    forkJoin({
      currentUser: this.userService.getCurrentUser(),
      teams: this.teamService.getMyTeams(),
      members: this.userService.getMyTeam()
    })
      .subscribe({
        next: ({ currentUser, teams, members }) => {
          this.currentUser.set(currentUser);
          this.teams.set(teams ?? []);
          this.teamMembers.set(members ?? []);

          const primaryTeamId = teams && teams.length > 0 ? teams[0].id : null;
          if (primaryTeamId) {
            this.folderService.getRootFoldersByTeam(primaryTeamId)
              .pipe(finalize(() => this.loading.set(false)))
              .subscribe({
                next: (folders) => this.teamFolders.set(folders ?? []),
                error: () => this.teamFolders.set([])
              });
          } else {
            this.loading.set(false);
          }
        },
        error: () => {
          this.loading.set(false);
          this.errorMsg.set("Impossible de charger les données du tableau de bord manager.");
        }
      });
  }

  getActiveMembersCount(): number {
    return this.teamMembers().filter(m => m.status === 'ACTIVE').length;
  }
}