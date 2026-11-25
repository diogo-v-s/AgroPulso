import { Component, inject, signal, viewChild, ElementRef, Injector, runInInjectionContext, afterNextRender } from '@angular/core';
import { ApiService } from '../../core/services/api.service';
import { Dashboard, IndicatorStatus, Property, RainSeries } from '../../core/models/api.models';
import { IconComponent } from '../../shared/components/icon.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { AuthService } from '../../core/services/auth.service';
import { cumulativeRain } from './dashboard-chart';
import { forkJoin } from 'rxjs';
import Chart from 'chart.js/auto';
import * as L from 'leaflet';

const PALETTE = ['#2876A8', '#2E8B57', '#E9AD35', '#D94B45', '#7B61FF', '#00A6A6'];

@Component({
  selector: 'ap-dashboard',
  standalone: true,
  imports: [IconComponent, StatusBadgeComponent],
  template: `
    <div class="page">
      <div class="top">
        <div>
          <h2>Olá, {{ auth.currentUser()?.name?.split(' ')[0] }} 👋</h2>
          <p class="muted">Visão geral das suas propriedades e talhões</p>
        </div>
        <div class="top-actions">
          <label class="filter">
            <span>Propriedade</span>
            <select [value]="selectedProperty()" (change)="onPropertyChange($any($event.target).value)">
              <option value="">Todas as propriedades</option>
              @for (p of properties(); track p.id) { <option [value]="p.id">{{ p.name }}</option> }
            </select>
          </label>
          <div class="muted small">Atualizado em {{ today }}</div>
        </div>
      </div>

      @if (loading()) { <div class="center"><span class="spinner"></span></div> }
      @else if (data(); as d) {
        <div class="grid grid-4 metrics">
          <div class="card metric-card">
            <ap-icon name="house" [size]="20" />
            <span class="card-title">Propriedades</span>
            <span class="metric">{{ d.totalProperties }}</span>
          </div>
          <div class="card metric-card">
            <ap-icon name="map" [size]="20" />
            <span class="card-title">Talhões</span>
            <span class="metric">{{ d.totalPlots }}</span>
          </div>
          <div class="card metric-card">
            <ap-icon name="bell" [size]="20" />
            <span class="card-title">Alertas abertos</span>
            <span class="metric" [class.danger]="d.openAlerts > 0">{{ d.openAlerts }}</span>
          </div>
          <div class="card metric-card">
            <ap-icon name="check-circle" [size]="20" />
            <span class="card-title">Status operacional</span>
            <ap-status-badge [status]="operational(d)" />
            <div class="risk-line"><span>Risco climático</span><ap-status-badge [status]="climateRisk(d)" /></div>
          </div>
        </div>

        @if (d.indicators.length) {
          <div class="card" style="margin-top:20px">
            <h3>Histórico por talhão</h3>
            <div class="grid grid-4" style="margin-top:16px">
              @for (ind of d.indicators; track ind.plotId) {
                <div class="indicator">
                  <div class="ind-head">
                    <span class="muted">{{ plotName(d, ind.plotId) }}</span>
                    <ap-status-badge [status]="ind.status" />
                  </div>
                  @if (ind.stageName) {
                    <div class="ind-stage" title="Estágio estimado pelo GDD acumulado">
                      <ap-icon name="sprout" [size]="14" /> {{ ind.stageName }}
                      @if (ind.nextStageName && ind.gddToNextStage != null) {
                        <small>{{ fmt(ind.gddToNextStage) }} GDD p/ {{ ind.nextStageName }}</small>
                      }
                    </div>
                  }
                  <div class="ind-row"><ap-icon name="chart-no-axes-combined" [size]="15" /> GDD <b>{{ fmt(ind.gddAccumulated) }}</b></div>
                  <div class="ind-row"><ap-icon name="cloud-rain" [size]="15" /> Chuva 14d <b>{{ fmt(ind.rain14dMm) }} mm</b></div>
                  <div class="ind-row"><ap-icon name="droplets" [size]="15" /> Dias secos <b>{{ ind.dryDays }}</b></div>
                  <div class="ind-row"><ap-icon name="thermometer" [size]="15" /> Estresse <b>{{ ind.heatStressDays }}</b></div>
                </div>
              }
            </div>
          </div>
        }

        <div class="grid grid-2" style="margin-top:20px">
          <div class="card">
            <h3>Mapa dos talhões</h3>
            <div #mapEl class="map"></div>
            <div class="legend">
              <span><i class="dot ok"></i> OK</span>
              <span><i class="dot warn"></i> Atenção</span>
              <span><i class="dot crit"></i> Crítico</span>
            </div>
          </div>
          <div class="card">
            <div class="chart-head">
              <h3>Chuva acumulada (14 dias)</h3>
              <span class="muted small">Selecione talhões para comparar</span>
            </div>
            <div class="chips">
              @for (p of d.plots; track p.plotId) {
                <label class="chip">
                  <input type="checkbox" [checked]="selectedPlotIds().includes(p.plotId)"
                         (change)="togglePlot(p.plotId)" />
                  <i class="dot" [style.background]="statusColor(p.status)"></i>{{ p.name }}
                </label>
              } @empty { <span class="muted small">Sem talhões nesta propriedade.</span> }
            </div>
            <div class="chart"><canvas #chartEl></canvas></div>
          </div>
        </div>

        <div class="card" style="margin-top:20px">
          <h3>Alertas recentes</h3>
          @if (d.recentAlerts.length) {
            <div class="alerts">
              @for (a of d.recentAlerts; track a.id) {
                <div class="alert-item">
                  <ap-icon [name]="a.type === 'HEAT_STRESS' ? 'thermometer' : a.type === 'DRY_SPELL' ? 'droplets' : 'cloud-rain'" [size]="18" />
                  <div><strong>{{ a.title }}</strong><small>{{ a.plotName }} · {{ a.alertDate }}</small></div>
                  <ap-status-badge [status]="a.severity" />
                </div>
              }
            </div>
          } @else { <p class="muted">Nenhum alerta aberto. Tudo sob controle.</p> }
        </div>
      }
    </div>
  `,
  styles: [`
    .page { max-width:1400px; }
    .top { display:flex; justify-content:space-between; align-items:flex-start; margin-bottom:24px; gap:16px; }
    .top h2 { margin-bottom:4px; } .small { font-size:12px; }
    .top-actions { display:flex; flex-direction:column; align-items:flex-end; gap:8px; }
    .filter { display:flex; align-items:center; gap:8px; font-size:12px; color:var(--color-text-secondary); }
    .filter select { padding:8px 10px; border:1px solid var(--color-border); border-radius:var(--radius-md);
      background:#fff; color:var(--color-text); font:inherit; font-size:13px; min-width:210px; }
    .center { display:grid; place-items:center; padding:60px; }
    .metric-card { display:grid; gap:6px; }
    .metric-card ap-icon { color:var(--color-primary-light); }
    .risk-line { display:flex; align-items:center; gap:8px; font-size:11px; color:var(--color-text-secondary); }
    .danger { color:var(--color-danger); }
    .indicator { background:#FAFBF9; border:1px solid var(--color-border); border-radius:var(--radius-md); padding:14px; }
    .ind-head { display:flex; justify-content:space-between; align-items:center; margin-bottom:10px; font-size:13px; }
    .ind-row { display:flex; align-items:center; gap:8px; font-size:12px; color:var(--color-text-secondary); margin:6px 0; }
    .ind-row ap-icon { color:var(--color-primary-light); }
    .ind-row b { margin-left:auto; color:var(--color-text); }
    .ind-stage { display:flex; align-items:center; gap:6px; margin:2px 0 8px; padding:5px 8px;
      background:#EDF5EF; border-radius:var(--radius-sm); font-size:12px; color:var(--color-primary); }
    .ind-stage ap-icon { flex-shrink:0; }
    .ind-stage small { margin-left:auto; font-size:10px; color:var(--color-text-secondary); }
    .map { height:320px; border-radius:var(--radius-md); margin-top:14px; z-index:0; background:#e8efe9; }
    .legend { display:flex; gap:16px; margin-top:12px; font-size:12px; color:var(--color-text-secondary); }
    .dot { display:inline-block; width:9px; height:9px; border-radius:50%; margin-right:5px; }
    .dot.ok { background:var(--color-success); } .dot.warn { background:var(--color-warning); }
    .dot.crit { background:var(--color-danger); }
    .chart-head { display:flex; justify-content:space-between; align-items:baseline; gap:10px; flex-wrap:wrap; }
    .chips { display:flex; flex-wrap:wrap; gap:8px; margin-top:10px; }
    .chip { display:inline-flex; align-items:center; gap:4px; padding:4px 8px; font-size:12px;
      border:1px solid var(--color-border); border-radius:20px; cursor:pointer; }
    .chip input { margin:0; width:13px; height:13px; accent-color:var(--color-primary); }
    .chart { height:300px; margin-top:12px; }
    .alerts { display:flex; flex-direction:column; gap:10px; }
    .alert-item { display:flex; align-items:center; gap:14px; padding:12px 14px;
      border:1px solid var(--color-border); border-radius:var(--radius-md); }
    .alert-item ap-icon { color:var(--color-danger); }
    .alert-item div { display:flex; flex-direction:column; flex:1; }
    .alert-item small { color:var(--color-text-secondary); font-size:12px; }
  `]
})
export class DashboardComponent {
  api = inject(ApiService);
  auth = inject(AuthService);
  private injector = inject(Injector);

  data = signal<Dashboard | null>(null);
  properties = signal<Property[]>([]);
  selectedProperty = signal('');
  selectedPlotIds = signal<string[]>([]);
  series = signal<RainSeries[]>([]);
  loading = signal(true);
  today = new Date().toLocaleDateString('pt-BR');

  mapEl = viewChild<ElementRef>('mapEl');
  chartEl = viewChild<ElementRef>('chartEl');
  private map?: L.Map;
  private chart?: Chart;

  ngOnInit(): void {
    this.api.properties().subscribe({ next: p => this.properties.set(p), error: () => {} });
    this.loadDashboard();
  }

  onPropertyChange(propertyId: string): void {
    this.selectedProperty.set(propertyId);
    this.loadDashboard();
  }

  private loadDashboard(): void {
    this.loading.set(true);
    this.api.dashboard(this.selectedProperty() || null).subscribe({
      next: d => {
        this.data.set(d);
        this.loading.set(false);
        const kept = this.selectedPlotIds().filter(id => d.plots.some(p => p.plotId === id));
        this.selectedPlotIds.set(kept.length
          ? kept
          : d.plots.slice(0, Math.min(2, d.plots.length)).map(p => p.plotId));
        // Elementos do mapa e do gráfico só existem depois do @else renderizar
        runInInjectionContext(this.injector, () => afterNextRender(() => {
          this.renderMap(d);
          this.renderChart();
        }));
        this.loadSeries();
      },
      error: () => this.loading.set(false)
    });
  }

  togglePlot(id: string): void {
    const ids = this.selectedPlotIds();
    this.selectedPlotIds.set(ids.includes(id) ? ids.filter(x => x !== id) : [...ids, id]);
    this.loadSeries();
  }

  private loadSeries(): void {
    const ids = this.selectedPlotIds();
    if (!ids.length) { this.series.set([]); this.renderChart(); return; }
    forkJoin(ids.map(id => this.api.rainSeries(id))).subscribe({
      next: result => { this.series.set(result); this.renderChart(); },
      error: () => { this.series.set([]); this.renderChart(); }
    });
  }

  private renderChart(): void {
    const canvas = this.chartEl()?.nativeElement as HTMLCanvasElement | undefined;
    if (!canvas) return;
    if (this.chart) { this.chart.destroy(); this.chart = undefined; }

    const data = this.series();
    const labels = data[0]?.days.map(day =>
      new Date(day.date + 'T12:00:00').toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' }))
      ?? Array.from({ length: 14 }, (_, i) => {
        const d = new Date(); d.setDate(d.getDate() - 13 + i);
        return d.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' });
      });

    this.chart = new Chart(canvas, {
      type: 'line',
      data: {
        labels,
        datasets: data.map((s, i) => ({
          label: s.plotName,
          data: cumulativeRain(s.days),
          borderColor: PALETTE[i % PALETTE.length],
          backgroundColor: PALETTE[i % PALETTE.length],
          borderWidth: 2,
          pointRadius: 2,
          tension: 0.25,
          spanGaps: false
        }))
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        interaction: { mode: 'index', intersect: false },
        plugins: {
          legend: { display: data.length > 1, position: 'bottom' },
          tooltip: { callbacks: { label: c => ` ${c.dataset.label}: ${c.parsed.y} mm acumulados` } }
        },
        scales: {
          y: { beginAtZero: true, title: { display: true, text: 'mm acumulados' } },
          x: { grid: { display: false } }
        }
      }
    });
  }

  private renderMap(d: Dashboard): void {
    const el = this.mapEl()?.nativeElement as HTMLElement | undefined;
    if (!el) return;
    if (this.map) { this.map.remove(); this.map = undefined; }

    this.map = L.map(el).setView([-23.3, -51.1], 6);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 18
    }).addTo(this.map);

    // O backend ja entrega coordenadas, nome da propriedade e status: sem N+1 de requests
    d.plots.forEach(plot => {
      if (plot.latitude == null || plot.longitude == null) return;
      L.circleMarker([plot.latitude, plot.longitude], {
        radius: 10, color: '#fff', weight: 2,
        fillColor: this.statusColor(plot.status), fillOpacity: 0.9
      })
        .bindPopup(`<strong>${this.esc(plot.name)}</strong><br>${this.esc(plot.propertyName)}<br>Status: ${plot.status}`)
        .addTo(this.map!);
    });
    this.fitMap();
  }

  statusColor(status: IndicatorStatus): string {
    return status === 'CRITICAL' ? '#D94B45' : status === 'ATTENTION' ? '#E9AD35' : '#2E8B57';
  }

  private esc(value: string | null): string {
    return (value ?? '').replace(/[&<>"']/g, c => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c] ?? c));
  }

  private fitMap(): void {
    if (!this.map) return;
    const group = L.featureGroup();
    this.map.eachLayer(layer => {
      if (layer instanceof L.CircleMarker) group.addLayer(layer);
    });
    if (group.getBounds().isValid()) this.map.fitBounds(group.getBounds().pad(0.25));
  }

  /** Status operacional vem dos alertas abertos: resolver alertas limpa esse status. */
  operational(d: Dashboard): IndicatorStatus {
    if (d.openAlerts === 0) return 'OK';
    if (d.recentAlerts.some(a => a.severity === 'CRITICAL')) return 'CRITICAL';
    return 'ATTENTION';
  }

  /** Risco técnico continua vindo dos indicadores, mesmo após a resolução dos alertas. */
  climateRisk(d: Dashboard): IndicatorStatus {
    if (d.indicators.some(i => i.status === 'CRITICAL')) return 'CRITICAL';
    if (d.indicators.some(i => i.status === 'ATTENTION')) return 'ATTENTION';
    return 'OK';
  }

  plotName(d: Dashboard, plotId: string): string {
    return d.plots.find(p => p.plotId === plotId)?.name ?? 'Talhão';
  }

  fmt(v: number | null): string { return v == null ? '—' : v.toLocaleString('pt-BR', { maximumFractionDigits: 1 }); }
}
