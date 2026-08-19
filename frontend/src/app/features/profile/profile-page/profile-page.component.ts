import { Component, inject, signal, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { Subject, takeUntil, finalize } from 'rxjs';
import { UserService, CurrentUser } from '../../../services/user.service';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './profile-page.component.html',
  styleUrls: ['./profile-page.component.scss']
})
export class ProfilePageComponent implements OnInit, OnDestroy {
  private userService = inject(UserService);
  private fb = inject(FormBuilder);

  user = signal<CurrentUser | null>(null);
  loading = signal<boolean>(true);
  savingProfile = signal<boolean>(false);
  changingPassword = signal<boolean>(false);

  // Messages de retour
  profileSuccessMsg = signal<string | null>(null);
  profileErrorMsg = signal<string | null>(null);
  passwordSuccessMsg = signal<string | null>(null);
  passwordErrorMsg = signal<string | null>(null);

  // Visibilité des mots de passe
  showCurrentPassword = signal<boolean>(false);
  showNewPassword = signal<boolean>(false);
  showConfirmPassword = signal<boolean>(false);

  // Formulaire des coordonnées
  profileForm = this.fb.group({
    firstName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(50)]],
    lastName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(50)]],
    phone: ['', [Validators.pattern(/^[0-9+\s().-]{0,25}$/)]]
  });

  // Formulaire du mot de passe
  passwordForm = this.fb.group({
    currentPassword: ['', [Validators.required]],
    newPassword: ['', [Validators.required, Validators.minLength(8)]],
    confirmPassword: ['', [Validators.required]]
  }, { validators: this.passwordsMatchValidator });

  private destroy$ = new Subject<void>();

  ngOnInit() {
    this.loadUser();
  }

  ngOnDestroy() {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadUser() {
    this.loading.set(true);
    this.profileErrorMsg.set(null);

    this.userService.getCurrentUser()
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: (userData) => {
          this.user.set(userData);
          this.resetProfileForm();
        },
        error: (err) => {
          console.error('Erreur chargement profil :', err);
          this.profileErrorMsg.set('Impossible de charger les informations de votre profil.');
        }
      });
  }

  resetProfileForm() {
    const current = this.user();
    if (current) {
      this.profileForm.patchValue({
        firstName: current.firstName,
        lastName: current.lastName,
        phone: current.phone || ''
      });
      this.profileForm.markAsPristine();
      this.profileForm.markAsUntouched();
    }
  }

  // Validateur de concordance des mots de passe
  passwordsMatchValidator(control: AbstractControl): ValidationErrors | null {
    const newPass = control.get('newPassword')?.value;
    const confirmPass = control.get('confirmPassword')?.value;
    if (newPass && confirmPass && newPass !== confirmPass) {
      return { mismatch: true };
    }
    return null;
  }

  onSubmitProfile() {
    this.profileSuccessMsg.set(null);
    this.profileErrorMsg.set(null);

    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      return;
    }

    const currentUser = this.user();
    if (!currentUser) return;

    const payload = {
      firstName: this.profileForm.value.firstName!.trim(),
      lastName: this.profileForm.value.lastName!.trim(),
      phone: this.profileForm.value.phone?.trim() || undefined,
      email: currentUser.email,
      role: currentUser.role
    };

    this.savingProfile.set(true);
    this.userService.updateProfile(currentUser.id, payload)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.savingProfile.set(false))
      )
      .subscribe({
        next: (updatedUser) => {
          this.user.set({
            ...currentUser,
            firstName: updatedUser.firstName,
            lastName: updatedUser.lastName,
            phone: updatedUser.phone
          });
          this.profileSuccessMsg.set('Profil mis à jour avec succès.');
          this.profileForm.markAsPristine();
          setTimeout(() => this.profileSuccessMsg.set(null), 5000);
        },
        error: (err) => {
          console.error('Erreur mise à jour profil :', err);
          const errorDetail = err?.error?.error || err?.error?.message || 'Erreur lors de la mise à jour du profil.';
          this.profileErrorMsg.set(errorDetail);
        }
      });
  }

  onChangePassword() {
    this.passwordSuccessMsg.set(null);
    this.passwordErrorMsg.set(null);

    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const currentUser = this.user();
    if (!currentUser) return;

    const currentPassword = this.passwordForm.value.currentPassword!;
    const newPassword = this.passwordForm.value.newPassword!;

    this.changingPassword.set(true);
    this.userService.changePassword(currentUser.id, currentPassword, newPassword)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.changingPassword.set(false))
      )
      .subscribe({
        next: () => {
          this.passwordSuccessMsg.set('Mot de passe modifié avec succès.');
          this.passwordForm.reset();
          this.passwordForm.markAsPristine();
          this.passwordForm.markAsUntouched();
          setTimeout(() => this.passwordSuccessMsg.set(null), 5000);
        },
        error: (err) => {
          console.error('Erreur changement mot de passe :', err);
          const errorMsg = err?.error?.error || err?.error?.message || '';

          if (err.status === 400 && (errorMsg.toLowerCase().includes('incorrect') || errorMsg.toLowerCase().includes('mot de passe'))) {
            this.passwordErrorMsg.set('Mot de passe actuel incorrect.');
          } else if (err.status === 400 && errorMsg) {
            this.passwordErrorMsg.set(errorMsg);
          } else {
            this.passwordErrorMsg.set('Une erreur est survenue lors de la modification du mot de passe.');
          }
        }
      });
  }

  toggleCurrentPassword() {
    this.showCurrentPassword.set(!this.showCurrentPassword());
  }

  toggleNewPassword() {
    this.showNewPassword.set(!this.showNewPassword());
  }

  toggleConfirmPassword() {
    this.showConfirmPassword.set(!this.showConfirmPassword());
  }

  getInitials(firstName?: string, lastName?: string): string {
    const first = firstName ? firstName.charAt(0).toUpperCase() : '';
    const last = lastName ? lastName.charAt(0).toUpperCase() : '';
    return `${first}${last}` || 'U';
  }
}