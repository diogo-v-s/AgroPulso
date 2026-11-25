import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/services/api.service';
import { Crop, Indicator, Plot } from '../../core/models/api.models';
import { IconComponent } from '../../shared/components/icon.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'ap-plots',
  standalone: true,
  imports: [FormsModule, RouterLink, IconComponent, StatusBadgeComponent],
  template: `
    <div class="page">
      <a routerLink="/app/properties" class="back">← Propriedades</a>
      <div class="top">
        <div><h2>Talhões</h2><p class="muted">Acompanhe o ciclo e os indicadores de cada talhão</p></div>
        <button class="btn btn-primary" (click)="open.set(true)"><ap-icon name="plus" [size]="16" /> Novo talhão</button>
      </div>

      @if (open()) {
        <div class="card form">
          <h3>Novo talhão</h3>
          <div class="grid grid-2">
            <div class="field"><label>Nome</label><input [(ngModel)]="form.name" placeholder="Talhão A"></div>
            <div class="field"><label>Área (ha)</label><input type="number" [(ngModel)]="form.areaHa"></div>
            <div class="field"><label>Latitude</label><input type="number" [(ngModel)]="form.latitude" placeholder="-23.3"></div>
            <div class="field"><label>Longitude</label><input type="number" [(ngModel)]="form.longitude" placeholder="-51.1"></div>
            <div class="field"><label>Cultura</label>
              <select [(ngModel)]="form.cropId">
                <option [ngValue]="null"> Selecione </option>
                @for (c of crops(); track c.id) { <option [ngValue]="c.id">{{ c.name }}</option> }
              </select>
            </div>
            <div class="field"><label>Data de plantio</label><input type="date" [(ngModel)]="form.plantingDate"></div>
          </div>
          <div class="row"><button class="btn btn-primary" (click)="save()">Salvar</button>
          <button class="btn btn-neutral" (click)="open.set(false)">Cancelar</button></div>
        </div>
      }

      @if (loading()) { <div class="center"><span class="spinner"></span></div> }
      @else {
        <div class="grid grid-3">
          @for (p of items(); track p.id) {
            <div class="card plot">
              <div class="head"><ap-icon name="map" [size]="20" /><span class="muted small">{{ p.cropName || 'Sem cultura' }}</span></div>
              <h3>{{ p.name }}</h3>
              <p class="muted">{{ p.areaHa || '—' }} ha · plantio {{ p.plantingDate || '—' }}</p>
              @if (indicators()[p.id]; as ind) {
                @if (ind.stageName) {
                  <div class="stage" title="Estágio estimado pelo GDD acumulado">
                    <ap-icon name="sprout" [size]="15" />
                    <span><b>{{ ind.stageName }}</b>
                      <small>
                        @if (ind.nextStageName && ind.gddToNextStage != null) {
                          Faltam {{ fmt(ind.gddToNextStage) }} GDD para {{ ind.nextStageName }}
                        } @else { Estimativa por GDD acumulado }
                      </small>
                    </span>
                  </div>
                }
                <div class="ind">
                  <span><small>GDD</small><b>{{ ind.gddAccumulated }}</b></span>
                  <span><small>Chuva 14d</small><b>{{ ind.rain14dMm }} mm</b></span>
                  <span><small>Dias secos</small><b>{{ ind.dryDays }}</b></span>
                  <ap-status-badge [status]="ind.status" />
                </div>
              }
              <div class="actions">
                <button class="btn btn-danger" (click)="remove(p.id)"><ap-icon name="trash-2" [size]="15" /> Excluir</button>
              </div>
            </div>
          } @empty { <p class="muted">Nenhum talhão cadastrado nesta propriedade.</p> }
        </div>
      }
    </div>
  `,
  styles: [`
    .page { max-width:1400px; } .back { color:var(--color-primary); font-size:13px; text-decoration:none; }
    .top { display:flex; justify-content:space-between; margin:16px 0 24px; }
    .grid-3 { grid-template-columns:repeat(3,1fr); } .center { padding:50px; display:grid; place-items:center; }
    .plot .head { display:flex; justify-content:space-between; color:var(--color-primary-light); }
    .plot h3 { font-size:18px; margin:12px 0 6px; } .plot p { margin:4px 0; font-size:13px; }
    .ind { display:grid; grid-template-columns:repeat(3,1fr); gap:6px; margin-top:14px; padding-top:12px;
      border-top:1px solid var(--color-border); }
    .ind span { display:flex; flex-direction:column; } .ind small { color:var(--color-text-secondary); font-size:11px; }
    .ind b { font-size:14px; color:var(--color-primary); }
    .ind ap-status-badge { grid-column:1/-1; justify-self:start; margin-top:6px; }
    .stage { display:flex; align-items:center; gap:8px; margin-top:12px; padding:8px 10px;
      background:#EDF5EF; border-radius:var(--radius-sm); color:var(--color-primary); }
    .stage span { display:flex; flex-direction:column; } .stage b { font-size:13px; }
    .stage small { font-size:10px; color:var(--color-text-secondary); }
    .actions { margin-top:14px; } .actions .btn { height:34px; width:100%; }
    .form { margin-bottom:20px; } .row { display:flex; gap:10px; }
    @media (max-width:900px) { .grid-3 { grid-template-columns:1fr; } }
  `]
})
export class PlotsComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  propertyId = this.route.snapshot.paramMap.get('id') ?? '';
  items = signal<Plot[]>([]);
  crops = signal<Crop[]>([]);
  indicators = signal<Record<string, Indicator>>({});
  loading = signal(true);
  open = signal(false);
  form: any = { name: '', areaHa: null, latitude: null, longitude: null, cropId: null, plantingDate: null };

  ngOnInit(): void {
    this.api.crops().subscribe(c => this.crops.set(c));
    this.load();
  }

  load(): void {
    this.api.plots(this.propertyId).subscribe({
      next: plots => {
        this.items.set(plots);
        plots.forEach(p => this.api.indicators(p.id).subscribe(ind => {
          if (ind.length) this.indicators.update(m => ({ ...m, [p.id]: ind[ind.length - 1] }));
        }));
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  save(): void {
    this.api.createPlot(this.propertyId, this.form).subscribe(() => {
      this.open.set(false); this.load();
    });
  }

  remove(id: string): void {
    if (confirm('Excluir este talhão?')) this.api.deletePlot(id).subscribe(() => this.load());
  }

  fmt(v: number | null): string {
    return v == null ? '—' : v.toLocaleString('pt-BR', { maximumFractionDigits: 0 });
  }
}
