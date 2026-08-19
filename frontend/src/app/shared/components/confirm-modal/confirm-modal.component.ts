import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-confirm-modal',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="modal-overlay" (click)="cancel.emit()">
      <div class="modal-content" (click)="$event.stopPropagation()">
        <div class="modal-header"><h3>{{ title() || 'Confirmation' }}</h3></div>
        <div class="modal-body"><p>{{ message() }}</p></div>
        <div class="modal-footer">
          <button class="btn btn-secondary" (click)="cancel.emit()">Annuler</button>
          <button class="btn btn-danger" (click)="confirm.emit()">Confirmer</button>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .modal-overlay { position:fixed; top:0; left:0; right:0; bottom:0; background:rgba(0,0,0,0.5); display:flex; align-items:center; justify-content:center; z-index:2000; }
    .modal-content { background:#fff; border-radius:12px; max-width:500px; width:90%; padding:1.5rem; box-shadow:0 10px 40px rgba(0,0,0,0.2); }
    .modal-header h3 { margin:0 0 1rem 0; }
    .modal-body { margin-bottom:1.5rem; }
    .modal-footer { display:flex; justify-content:flex-end; gap:0.75rem; }
    .btn { padding:0.5rem 1.2rem; border:none; border-radius:6px; font-weight:500; cursor:pointer; }
    .btn-secondary { background:#e5e7eb; color:#1a202c; }
    .btn-danger { background:#dc2626; color:#fff; }
  `]
})
export class ConfirmModalComponent {
  title = input<string>('');
  message = input.required<string>();
  confirm = output<void>();
  cancel = output<void>();
}