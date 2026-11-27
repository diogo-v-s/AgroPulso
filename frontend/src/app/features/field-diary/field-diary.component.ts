import { errorMessage } from '../../core/error-message';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { ApiService } from '../../core/services/api.service';
import { FieldDiaryResponse, Plot } from '../../core/models/api.models';

@Component({
  selector: 'ap-field-diary',
  standalone: true,
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page">
      <div class="top"><div><h2>Diário de campo</h2>
        <p class="muted">Leitura do pluviômetro local e histórico de manejo por talhão</p></div></div>

      @if (loading()) { <div class="center"><span class="spinner"></span></div> }
      @else {
        <div class="card select-card">
          <label for="plot">Talhão</label>
          <select id="plot" [ngModel]="selectedId()" (ngModelChange)="select($event)">
            @for (p of plots(); track p.id) { <option [value]="p.id">{{ p.name }} @if (p.cropName) { · {{ p.cropName }} }</option> }
          </select>
        </div>

        @if (error()) { <div class="card error">{{ error() }}</div> }

        @if (diary(); as d) {
          <div class="grid grid-2" style="margin-top:20px">
            <div class="card">
              <h3>Leitura manual (pluviômetro)</h3>
              <p class="muted small">A leitura não substitui a série automática — ela fica separada para comparação.</p>
              <div class="form-row">
                <div class="field"><label>Data</label><input type="date" [(ngModel)]="rainForm.date" /></div>
                <div class="field"><label>Chuva (mm)</label><input type="number" min="0" step="0.1" [(ngModel)]="rainForm.rainMm" /></div>
                <div class="field grow"><label>Observação</label><input [(ngModel)]="rainForm.note" maxlength="240" placeholder="Ex.: leitura da manhã" /></div>
                <button class="btn btn-primary" (click)="saveRain()">Registrar</button>
              </div>

              <h4 style="margin-top:20px">Comparação com a estação</h4>
              @if (d.comparison.length) {
                <div class="table-wrap"><table>
                  <thead><tr><th>Data</th><th>Manual</th><th>Automática</th><th>Diferença</th><th></th></tr></thead>
                  <tbody>
                    @for (c of d.comparison; track c.date) {
                      <tr>
                        <td>{{ c.date | date:'dd/MM/yyyy' }}</td>
                        <td>{{ c.manualMm }} mm</td>
                        <td>{{ c.automaticMm ?? '—' }} mm</td>
                        <td [class.positive]="c.deltaMm != null && c.deltaMm > 0"
                            [class.negative]="c.deltaMm != null && c.deltaMm < 0">
                          {{ c.deltaMm == null ? '—' : (c.deltaMm > 0 ? '+' : '') + c.deltaMm + ' mm' }}
                        </td>
                        <td><button class="link danger" (click)="deleteRain(c.date, d)">Excluir</button></td>
                      </tr>
                    }
                  </tbody>
                </table></div>
                <p class="muted small" style="margin-top:10px">
                  Total manual {{ d.manualTotalMm }} mm · automático {{ d.automaticTotalMm }} mm
                  @if (d.ratio != null) { · razão {{ d.ratio }} }
                  — indicador: a série automática permanece intacta.
                </p>
              } @else { <p class="muted">Nenhuma leitura manual no período.</p> }
            </div>

            <div class="card">
              <h3>Atividade de manejo</h3>
              <div class="form-row">
                <div class="field"><label>Data</label><input type="date" [(ngModel)]="activityForm.date" /></div>
                <div class="field"><label>Tipo</label>
                  <select [(ngModel)]="activityForm.type">
                    @for (t of activityTypes; track t.value) { <option [value]="t.value">{{ t.label }}</option> }
                  </select>
                </div>
                <div class="field"><label>Produto / insumo</label><input [(ngModel)]="activityForm.product" maxlength="120" /></div>
                <div class="field grow"><label>Observação</label><input [(ngModel)]="activityForm.note" maxlength="500" /></div>
                <button class="btn btn-primary" (click)="saveActivity()">Registrar</button>
              </div>

              <h4 style="margin-top:20px">Histórico</h4>
              @if (d.activities.length) {
                <div class="timeline">
                  @for (a of d.activities; track a.id) {
                    <div class="entry">
                      <span class="type">{{ typeLabel(a.type) }}</span>
                      <div><strong>{{ a.date | date:'dd/MM/yyyy' }}</strong>
                        @if (a.product) { <span> · {{ a.product }}</span> }
                        @if (a.note) { <p>{{ a.note }}</p> }
                      </div>
                      <button class="link danger" (click)="deleteActivity(a.id)">Excluir</button>
                    </div>
                  }
                </div>
              } @else { <p class="muted">Nenhuma atividade registrada.</p> }
            </div>
          </div>
        }
      }
    </div>
  `,
  styles: [`
    .page { max-width:1400px; } .top { margin-bottom:20px; }
    .center { padding:50px; display:grid; place-items:center; }
    .select-card { display:flex; align-items:center; gap:12px; }
    .select-card label { font-size:13px; color:var(--color-text-secondary); }
    .select-card select { padding:8px 10px; border:1px solid var(--color-border);
      border-radius:var(--radius-md); font:inherit; font-size:13px; min-width:260px; }
    .error { margin-top:12px; color:var(--color-danger); }
    .form-row { display:flex; flex-wrap:wrap; gap:10px; align-items:flex-end; margin-top:14px; }
    .field { display:flex; flex-direction:column; gap:4px; }
    .field.grow { flex:1; min-width:180px; }
    .field label { font-size:11px; color:var(--color-text-secondary); }
    .field input, .field select { padding:8px; border:1px solid var(--color-border);
      border-radius:var(--radius-md); font:inherit; font-size:13px; }
    .table-wrap { overflow-x:auto; }
    table { width:100%; border-collapse:collapse; font-size:12px; }
    th { text-align:left; padding:8px; color:var(--color-text-secondary); background:#F7F9F6; }
    td { padding:8px; border-bottom:1px solid var(--color-border); }
    .positive { color:var(--color-warning); } .negative { color:var(--color-primary); }
    .timeline { display:flex; flex-direction:column; gap:8px; margin-top:10px; }
    .entry { display:flex; align-items:flex-start; gap:10px; padding:10px;
      border:1px solid var(--color-border); border-radius:var(--radius-md); font-size:12px; }
    .entry div { flex:1; } .entry p { margin:4px 0 0; color:var(--color-text-secondary); }
    .type { background:#E8F5EE; color:var(--color-primary); padding:3px 8px;
      border-radius:99px; font-size:10px; font-weight:600; flex-shrink:0; }
    .link { border:0; background:none; cursor:pointer; font-size:11px; color:var(--color-primary); }
    .link.danger { color:var(--color-danger); }
    .small { font-size:12px; }
    @media (max-width:1000px) { .grid-2 { grid-template-columns:1fr; } }
  `]
})
export class FieldDiaryComponent implements OnInit {
  private api = inject(ApiService);

  readonly activityTypes = [
    { value: 'ADUBACAO', label: 'Adubação' },
    { value: 'PULVERIZACAO', label: 'Pulverização' },
    { value: 'IRRIGACAO', label: 'Irrigação' },
    { value: 'COLHEITA', label: 'Colheita' },
    { value: 'OUTRO', label: 'Outro' }
  ];

  plots = signal<Plot[]>([]);
  selectedId = signal('');
  diary = signal<FieldDiaryResponse | null>(null);
  loading = signal(true);
  error = signal<string | null>(null);

  today = new Date().toISOString().slice(0, 10);
  rainForm = { date: this.today, rainMm: null as number | null, note: '' };
  activityForm = { date: this.today, type: 'ADUBACAO', product: '', note: '' };

  ngOnInit(): void {
    this.api.properties().subscribe(properties => {
      const ids = properties.map(p => p.id);
      if (!ids.length) { this.loading.set(false); return; }
      let pending = ids.length;
      const all: Plot[] = [];
      ids.forEach(id => this.api.plots(id).subscribe(list => {
        all.push(...list);
        if (--pending === 0) {
          this.plots.set(all);
          this.loading.set(false);
          if (all.length) this.select(all[0].id);
        }
      }));
    });
  }

  select(id: string): void {
    this.selectedId.set(id);
    this.load();
  }

  private load(): void {
    const id = this.selectedId();
    if (!id) return;
    this.api.fieldDiary(id).subscribe({
      next: d => this.diary.set(d),
      error: e => this.error.set(e?.error?.message ?? 'Não foi possível carregar o diário.')
    });
  }

  private handle(action: { subscribe: (handlers: { next: () => void, error: (e: any) => void }) => void }): void {
    this.error.set(null);
    action.subscribe({
      next: () => this.load(),
      error: e => this.error.set(e?.error?.message ?? 'Não foi possível salvar.')
    });
  }

  saveRain(): void {
    const id = this.selectedId();
    if (!id || this.rainForm.rainMm == null) { this.error.set('Informe a leitura em mm.'); return; }
    this.handle(this.api.saveRainReading(id, {
      date: this.rainForm.date, rainMm: this.rainForm.rainMm, note: this.rainForm.note
    }));
    this.rainForm = { date: this.today, rainMm: null, note: '' };
  }

  saveActivity(): void {
    const id = this.selectedId();
    if (!id) return;
    this.handle(this.api.addFieldActivity(id, { ...this.activityForm }));
    this.activityForm = { date: this.today, type: 'ADUBACAO', product: '', note: '' };
  }

  deleteRain(date: string, d: FieldDiaryResponse): void {
    const reading = d.readings.find(r => r.date === date);
    const id = this.selectedId();
    if (!reading || !id || !confirm('Excluir esta leitura?')) return;
    this.handle(this.api.deleteRainReading(id, reading.id));
  }

  deleteActivity(id: string): void {
    const plotId = this.selectedId();
    if (!plotId || !confirm('Excluir esta atividade?')) return;
    this.handle(this.api.deleteFieldActivity(plotId, id));
  }

  typeLabel(type: string): string {
    return this.activityTypes.find(t => t.value === type)?.label ?? type;
  }
}
