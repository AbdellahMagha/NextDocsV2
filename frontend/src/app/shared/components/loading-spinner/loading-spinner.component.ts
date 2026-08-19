import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-loading-spinner',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="spinner-container">
      <div class="spinner"></div>
      <span class="spinner-text">Chargement...</span>
    </div>
  `,
  styles: [`
    .spinner-container {
      display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 2rem;
    }
    .spinner {
      width: 40px; height: 40px; border: 4px solid #e5e7eb; border-top: 4px solid #2563eb;
      border-radius: 50%; animation: spin 0.8s linear infinite;
    }
    .spinner-text { margin-top: 1rem; color: #6b7280; font-size: 0.9rem; }
    @keyframes spin { to { transform: rotate(360deg); } }
  `]
})
export class LoadingSpinnerComponent {}