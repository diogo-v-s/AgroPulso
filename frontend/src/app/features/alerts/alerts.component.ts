import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../../core/services/api.service';
import { errorMessage } from '../../core/error-message';
import { Alert, AlertStatus } from '../../core/models/api.models';
import { IconComponent } from '../../shared/components/icon.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

type Filter = AlertStatus | 'ALL';

@Component({
  selector: 'ap-alerts',
  standalone: true,
  imports: [IconComponent, StatusBadgeComponent],
  template: `
    <div class="page">
      <div class="top">
        <div><h2>Alertas</h2><p class="muted">Condições que exigem sua atenção</p></div>
        <span class="badge badge-warning">{{ items().length }} {{ filterLabel() }}</span>
      </div>

      <div class="filters">
        @for (tab of tabs; track tab.value) {
          <button class="btn" [class.btn-primary]="status() === tab.value"
                  [class.btn-secondary]="status() !== tab.value" (click)="setStatus(tab.value)">
            {{ tab.label }}
          </button>
        }
      </div>

      @if (error()) {
        <div class="card error">{{ error() }} <button class="btn btn-secondary" (click)="error.set(null)">Fechar</button></div>
      }

      @if (loading()) { <div class="center"><span class="spinner"></span></div> }
      @else {
        <div class="list">
          @for (a of items(); track a.id) {
            <div class="card item" [class.critical]="a.severity === 'CRITICAL'">
              <div class="icon"><ap-icon [name]="iconFor(a.type)" [size]="22" /></div>
              <div class="body">
                <div class="title">
                  <strong>{{ a.title }}</strong>
                  <ap-status-badge [status]="a.severity" />
                  <ap-status-badge [status]="a.status" />
                </div>
                <p>{{ a.message }}</p>
                <div class="meta"><ap-icon name="map-pin" [size]="13" /> {{ a.plotName || 'Talhão' }}
                  <ap-icon name="calendar-days" [size]="13" /> {{ a.alertDate }}
                  @if (a.resolvedAt) { <span>· resolvido em {{ fmtWhen(a.resolvedAt) }}</span> }
                </div>
                @if (a.resolutionNote) { <div class="resolution">Ação registrada: {{ a.resolutionNote }}</div> }

                @if (resolvingId() === a.id) {
                  <div class="resolve-form">
                    <textarea rows="2" maxlength="240" placeholder="Ex.: Irrigação acionada (opcional)"
                              [value]="note()" (input)="note.set($any($event.target).value)"></textarea>
                    <div class="actions">
                      <button class="btn btn-primary" [disabled]="saving()" (click)="update(a.id, 'RESOLVED', note())">
                        Confirmar resolução
                      </button>
                      <button class="btn btn-secondary" (click)="cancelResolve()">Cancelar</button>
                    </div>
                  </div>
                }
              </div>
              <div class="actions">
                @if (a.status === 'OPEN') {
                  <button class="btn btn-secondary" (click)="update(a.id, 'ACKNOWLEDGED')">Reconhecer</button>
                  <button class="btn btn-primary" (click)="startResolve(a.id)">Resolver</button>
                } @else if (a.status === 'ACKNOWLEDGED') {
                  <button class="btn btn-primary" (click)="startResolve(a.id)">Resolver</button>
                  <button class="btn btn-secondary" (click)="update(a.id, 'OPEN')">Reabrir</button>
                } @else {
                  <button class="btn btn-secondary" (click)="update(a.id, 'OPEN')">Reabrir</button>
                }
              </div>
            </div>
          } @empty {
            <div class="card"><p class="muted">Nenhum alerta neste filtro. ✅</p></div>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .page { max-width:1100px; } .top { display:flex; justify-content:space-between; align-items:center; margin-bottom:20px; }
    .filters { display:flex; gap:8px; margin-bottom:20px; flex-wrap:wrap; }
    .center { padding:50px; display:grid; place-items:center; }
    .error { margin-bottom:16px; color:var(--color-danger); display:flex; justify-content:space-between; align-items:center; }
    .list { display:flex; flex-direction:column; gap:14px; }
    .item { display:flex; gap:18px; align-items:flex-start; padding:18px 20px; }
    .item.critical { border-left:4px solid var(--color-danger); }
    .icon { width:44px; height:44px; border-radius:var(--radius-md); background:#FBEAE8;
      color:var(--color-danger); display:grid; place-items:center; flex-shrink:0; }
    .body { flex:1; } .title { display:flex; align-items:center; gap:8px; flex-wrap:wrap; }
    .body p { color:var(--color-text-secondary); margin:8px 0; font-size:13px; }
    .meta { display:flex; gap:6px; align-items:center; font-size:12px; color:var(--color-text-secondary); }
    .meta ap-icon { color:var(--color-primary-light); }
    .resolution { margin-top:8px; font-size:12px; color:var(--color-success); }
    .resolve-form { margin-top:12px; }
    .resolve-form textarea { width:100%; box-sizing:border-box; border:1px solid var(--color-border);
      border-radius:var(--radius-md); padding:8px; font:inherit; font-size:13px; resize:vertical; }
    .actions { display:flex; gap:8px; } .actions .btn { height:36px; font-size:13px; }
    @media (max-width:700px) { .item { flex-wrap:wrap; } .actions { width:100%; } }
  `]
})
export class AlertsComponent implements OnInit {
  private api = inject(ApiService);

  readonly tabs: { value: Filter; label: string }[] = [
    { value: 'OPEN', label: 'Abertos' },
    { value: 'ACKNOWLEDGED', label: 'Em análise' },
    { value: 'RESOLVED', label: 'Resolvidos' },
    { value: 'ALL', label: 'Todos' }
  ];

  items = signal<Alert[]>([]);
  status = signal<Filter>('OPEN');
  loading = signal(true);
  saving = signal(false);
  resolvingId = signal<string | null>(null);
  note = signal('');
  error = signal<string | null>(null);

  ngOnInit(): void { this.load(); }

  filterLabel(): string {
    return this.tabs.find(t => t.value === this.status())?.label.toLowerCase() ?? '';
  }

  setStatus(status: Filter): void {
    this.status.set(status);
    this.resolvingId.set(null);
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.api.alerts(this.status()).subscribe({
      next: a => { this.items.set(a); this.loading.set(false); },
      error: () => { this.items.set([]); this.loading.set(false); }
    });
  }

  startResolve(id: string): void {
    this.resolvingId.set(id);
    this.note.set('');
  }

  cancelResolve(): void {
    this.resolvingId.set(null);
    this.note.set('');
  }

  update(id: string, status: AlertStatus, resolutionNote?: string): void {
    this.saving.set(true);
    this.error.set(null);
    this.api.updateAlertStatus(id, status, resolutionNote).subscribe({
      next: () => {
        this.saving.set(false);
        this.cancelResolve();
        this.load();
      },
      error: err => {
        this.saving.set(false);
        this.error.set(errorMessage(err, 'Não foi possível atualizar o alerta. Tente novamente.'));
      }
    });
  }

  fmtWhen(value: string): string {
    return new Date(value).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
  }

  iconFor(type: string): string {
    return type === 'HEAT_STRESS' ? 'thermometer' :
           type === 'DRY_SPELL' ? 'droplets' :
           type === 'COLD_STRESS' ? 'snowflake' : 'cloud-rain';
  }
}
