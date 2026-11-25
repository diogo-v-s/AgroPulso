import { Component, input } from '@angular/core';
import { NgClass } from '@angular/common';

@Component({
  selector: 'ap-status-badge',
  standalone: true,
  imports: [NgClass],
  template: `<span class="badge" [ngClass]="cssClass()">{{ label() }}</span>`
})
export class StatusBadgeComponent {
  status = input.required<string>();

  label(): string {
    const map: Record<string, string> = {
      OK: 'OK', ATTENTION: 'Atenção', CRITICAL: 'Crítico',
      OPEN: 'Aberto', ACKNOWLEDGED: 'Reconhecido', RESOLVED: 'Resolvido',
      INFO: 'Informativo', WARNING: 'Atenção'
    };
    return map[this.status()] ?? this.status();
  }

  cssClass(): string {
    const s = this.status().toUpperCase();
    if (['OK', 'RESOLVED'].includes(s)) return 'badge-ok';
    if (['ATTENTION', 'WARNING', 'ACKNOWLEDGED'].includes(s)) return 'badge-warning';
    if (['CRITICAL'].includes(s)) return 'badge-critical';
    if (['INFO', 'OPEN'].includes(s)) return 'badge-info';
    return 'badge-neutral';
  }
}
