import { Component, input, output, EventEmitter } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-accordion',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="accordion">
      <div class="accordion-header" (click)="toggle.emit()">
        <span class="chevron">{{ expanded() ? '▼' : '▶' }}</span>
        <span class="title">{{ title() }}</span>
        <span class="badge">{{ badge() }}</span>
        <div class="actions">
          <ng-content select="[actions]"></ng-content>
        </div>
      </div>
      @if (expanded()) {
        <div class="accordion-body">
          <ng-content></ng-content>
        </div>
      }
    </div>
  `,
  styles: [`
    .accordion {
      border: 1px solid #e5e7eb;
      border-radius: 8px;
      margin-bottom: 12px;
      background: #fff;
      box-shadow: 0 1px 3px rgba(0,0,0,0.05);
    }
    .accordion-header {
      display: flex;
      align-items: center;
      padding: 14px 20px;
      cursor: pointer;
      gap: 12px;
      transition: background 0.2s;
    }
    .accordion-header:hover {
      background: #f9fafb;
    }
    .chevron {
      font-size: 12px;
      color: #6b7280;
      width: 16px;
    }
    .title {
      font-weight: 600;
      color: #1a202c;
      flex: 1;
    }
    .badge {
      background: #e5e7eb;
      padding: 2px 10px;
      border-radius: 12px;
      font-size: 12px;
      color: #374151;
    }
    .actions {
      display: flex;
      gap: 6px;
    }
    .accordion-body {
      padding: 0 20px 20px 20px;
    }
  `]
})
export class AccordionComponent {
  title = input.required<string>();
  badge = input<string>('');
  expanded = input<boolean>(false);
  toggle = output<void>();
}