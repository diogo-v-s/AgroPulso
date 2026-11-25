import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';
import { ApiService } from '../../core/services/api.service';
import { Plot, PlotDetail, SprayClassification, SprayWindowResponse } from '../../core/models/api.models';
import { forkJoin } from 'rxjs';
import { IconComponent } from '../../shared/components/icon.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import Chart from 'chart.js/auto';
import { ElementRef, viewChild, afterNextRender, Injector, runInInjectionContext, effect } from '@angular/core';

@Component({
  selector: 'ap-forecast',
  standalone: true,
  imports: [IconComponent, StatusBadgeComponent, DatePipe, NgClass],
  template: `
    <div class="page">
      <div class="top">
        <div><h2>Previsão por talhão</h2>
          <p class="muted">Cada talhão tem sua própria previsão, de acordo com sua localização</p></div>
        <span class="badge badge-info">{{ plots().length }} talhões</span>
      </div>

      @if (loading()) { <div class="center"><span class="spinner"></span></div> }
      @else {
        <div class="layout-forecast">
          <div class="card list">
            <h3>Selecione um talhão</h3>
            @for (p of plots(); track p.id) {
              <button class="plot-btn" [class.selected]="selected()?.plot?.id === p.id" (click)="select(p.id)">
                <ap-icon name="map" [size]="18" />
                <span><strong>{{ p.name }}</strong>
                  <small>{{ p.latitude }}, {{ p.longitude }}</small></span>
                @if (p.cropName) { <span class="crop">{{ p.cropName }}</span> }
              </button>
            } @empty { <p class="muted">Nenhum talhão com coordenadas cadastrado.</p> }
          </div>

          <div class="detail">
            @if (selected(); as d) {
              <div class="card">
                <div class="detail-head">
                  <div><h3>{{ d.plot.name }}</h3>
                    <span class="muted">{{ d.plot.propertyId }} · {{ d.plot.cropName || 'Sem cultura' }}</span></div>
                  <ap-status-badge [status]="latestStatus(d)" />
                </div>

                <div class="grid grid-3" style="margin-top:18px">
                  <div class="metric-box"><ap-icon name="thermometer" [size]="18" />
                    <span class="muted">Tmáx prevista</span><b>{{ maxTemp(d) }} °C</b></div>
                  <div class="metric-box"><ap-icon name="cloud-rain" [size]="18" />
                    <span class="muted">Chuva 7d</span><b>{{ totalRain(d) }} mm</b></div>
                  <div class="metric-box"><ap-icon name="droplets" [size]="18" />
                    <span class="muted">Umidade média</span><b>{{ avgHumidity(d) }} %</b></div>
                </div>

                <h4 style="margin-top:22px">Previsão nos próximos 7 dias</h4>
                <div class="chart"><canvas #chartEl></canvas></div>

                <h4 style="margin-top:22px">Séries climáticas previstas</h4>
                <div class="table-wrap">
                  <table>
                    <thead><tr><th>Data</th><th>Temperatura</th><th>Umidade</th><th>Chuva</th><th>Vento</th><th>Chuva %</th></tr></thead>
                    <tbody>
                      @for (p of d.forecast; track p.time) {
                        <tr>
                          <td>{{ p.time | date:'dd/MM HH:mm' }}</td>
                          <td>{{ p.temp }} °C</td>
                          <td>{{ p.humidity }} %</td>
                          <td>{{ p.rainMm }} mm</td>
                          <td>{{ p.windSpeedMs ?? '—' }} m/s</td>
                          <td>{{ p.rainProbabilityPct ?? '—' }} %</td>
                        </tr>
                      }
                    </tbody>
                  </table>
                </div>
                <p class="muted small" style="margin-top:12px">Fonte da previsão: {{ d.forecastSource }}</p>

                <h4 style="margin-top:24px">Janelas de pulverização</h4>
                @if (spray(); as s) {
                  @if (s.demo) {
                    <div class="demo-warning"><ap-icon name="circle-help" [size]="16" />
                      Dados demonstrativos. Para classificar com dados reais, configure
                      <code>OPENWEATHER_API_KEY</code> e ative <code>PROACTIVE_ENABLED</code>.
                    </div>
                  }
                  <div class="window-summary">
                    @for (c of classifications; track c) {
                      <span><i [class]="'dot ' + c"></i>{{ countBy(s, c) }} {{ labelFor(c) }}</span>
                    }
                  </div>
                  <div class="windows">
                    @for (w of s.windows; track w.start) {
                      <div class="window" [class]="'w-' + w.classification">
                        <div class="when">{{ w.start | date:'dd/MM HH:mm' }} – {{ w.end | date:'HH:mm' }}</div>
                        <span class="badge" [ngClass]="badgeClass(w.classification)">{{ labelFor(w.classification) }}</span>
                        <div class="vars">
                          <span>Vento <b>{{ w.windSpeedMs ?? '—' }} m/s</b></span>
                          <span>UR <b>{{ w.humidityPct ?? '—' }}%</b></span>
                          <span>Temp <b>{{ w.tempC ?? '—' }} °C</b></span>
                          <span>Chuva <b>{{ w.rainProbabilityPct ?? '—' }}%</b></span>
                        </div>
                        @if (w.reasons.length) { <small class="reasons">{{ w.reasons.join(' · ') }}</small> }
                      </div>
                    } @empty { <p class="muted">Sem pontos de previsão para este talhão.</p> }
                  </div>
                  <p class="muted small" style="margin-top:12px">
                    Limites: vento {{ s.thresholds.windMinMs }}–{{ s.thresholds.windMaxMs }} m/s ·
                    umidade {{ s.thresholds.humidityMinPct }}–{{ s.thresholds.humidityMaxPct }}% ·
                    temperatura até {{ s.thresholds.tempMaxC }} °C ·
                    probabilidade de chuva até {{ s.thresholds.rainProbabilityMaxPct }}%.
                    Recomendação indicativa — confirme no campo e observe a recomendação do produto.
                  </p>
                } @else { <p class="muted small">Carregando janelas…</p> }
              </div>
            } @else {
              <div class="card empty"><ap-icon name="cloud-sun" [size]="36" />
                <p class="muted">Selecione um talhão para ver a previsão.</p></div>
            }
          </div>
        </div>
      }
    </div>
  `,
  styles: [`
    .page { max-width:1400px; } .top { display:flex; justify-content:space-between; align-items:center; margin-bottom:24px; }
    .center { padding:50px; display:grid; place-items:center; }
    .layout-forecast { display:grid; grid-template-columns:300px 1fr; gap:20px; align-items:start; }
    .list { padding:16px; } .list h3 { margin-bottom:14px; font-size:16px; }
    .plot-btn { display:flex; align-items:center; gap:10px; width:100%; text-align:left;
      padding:12px; margin-bottom:8px; border:1px solid var(--color-border); border-radius:var(--radius-md);
      background:#fff; cursor:pointer; color:var(--color-text); }
    .plot-btn:hover { background:#F4F8F4; }
    .plot-btn.selected { border-color:var(--color-primary-light); background:#EEF6EE; }
    .plot-btn ap-icon { color:var(--color-primary-light); flex-shrink:0; }
    .plot-btn span { display:flex; flex-direction:column; flex:1; }
    .plot-btn small { color:var(--color-text-secondary); font-size:11px; }
    .crop { font-size:11px; color:var(--color-primary); background:#E8F5EE; padding:2px 8px; border-radius:99px; }
    .detail-head { display:flex; justify-content:space-between; align-items:flex-start; }
    .detail-head h3 { margin-bottom:4px; } .detail-head span { font-size:12px; }
    .metric-box { display:flex; flex-direction:column; gap:4px; padding:14px;
      background:#F7FAF8; border:1px solid var(--color-border); border-radius:var(--radius-md); }
    .metric-box ap-icon { color:var(--color-climate-dark); }
    .metric-box span { font-size:12px; } .metric-box b { font-size:20px; color:var(--color-primary); }
    .chart { height:240px; margin-top:10px; }
    .table-wrap { overflow-x:auto; }
    table { width:100%; border-collapse:collapse; font-size:13px; }
    th { background:#F7F9F6; text-align:left; padding:10px; color:var(--color-text-secondary); font-weight:600; }
    td { padding:10px; border-bottom:1px solid var(--color-border); }
    .empty { display:grid; place-items:center; gap:14px; padding:80px; color:var(--color-text-secondary); }
    .small { font-size:12px; }
    .demo-warning { display:flex; align-items:center; gap:8px; margin-top:10px; padding:10px 12px;
      background:#FFF8E8; border:1px solid var(--color-warning); border-radius:var(--radius-md);
      font-size:12px; color:#7A5B12; }
    .demo-warning ap-icon { flex-shrink:0; }
    .window-summary { display:flex; gap:16px; margin:12px 0; font-size:12px; color:var(--color-text-secondary); }
    .window-summary .dot { width:8px; height:8px; }
    .dot.IDEAL { background:var(--color-success); } .dot.ATTENTION { background:var(--color-warning); }
    .dot.UNFAVORABLE { background:var(--color-danger); }
    .windows { display:grid; grid-template-columns:repeat(auto-fill,minmax(230px,1fr)); gap:10px; }
    .window { padding:12px; border:1px solid var(--color-border); border-left-width:4px;
      border-radius:var(--radius-md); background:#fff; }
    .window.w-IDEAL { border-left-color:var(--color-success); }
    .window.w-ATTENTION { border-left-color:var(--color-warning); }
    .window.w-UNFAVORABLE { border-left-color:var(--color-danger); }
    .when { font-size:12px; font-weight:600; margin-bottom:8px; }
    .vars { display:flex; flex-wrap:wrap; gap:4px 10px; margin-top:8px; font-size:11px;
      color:var(--color-text-secondary); }
    .vars b { color:var(--color-text); }
    .reasons { display:block; margin-top:8px; font-size:11px; color:var(--color-text-secondary); }
    .badge-ideal { background:#E7F5EC; color:#1E6B3A; }
    .badge-attention { background:#FFF3D6; color:#8A5A00; }
    .badge-unfavorable { background:#FBEAE8; color:#9E2A25; }
    @media (max-width:1000px) { .layout-forecast { grid-template-columns:1fr; } }
  `]
})
export class ForecastComponent implements OnInit {
  private api = inject(ApiService);
  private injector = inject(Injector);

  readonly classifications: SprayClassification[] = ['IDEAL', 'ATTENTION', 'UNFAVORABLE'];

  plots = signal<Plot[]>([]);
  selected = signal<PlotDetail | null>(null);
  spray = signal<SprayWindowResponse | null>(null);
  loading = signal(true);
  chartEl = viewChild<ElementRef>('chartEl');
  private chart?: Chart;

  constructor() {
    // Reage sempre que um talhao e selecionado e renderiza o grafico apos o DOM atualizar.
    effect(() => {
      const d = this.selected();
      if (!d) return;
      runInInjectionContext(this.injector, () => {
        afterNextRender(() => this.renderChart(d));
      });
    });
  }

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
    this.spray.set(null);
    forkJoin({
      detail: this.api.plotDetail(id),
      spray: this.api.sprayWindows(id)
    }).subscribe({
      next: ({ detail, spray }) => { this.selected.set(detail); this.spray.set(spray); },
      error: () => this.spray.set(null)
    });
  }

  labelFor(c: SprayClassification): string {
    return c === 'IDEAL' ? 'Ideal' : c === 'ATTENTION' ? 'Atenção' : 'Desfavorável';
  }

  badgeClass(c: SprayClassification): string {
    return c === 'IDEAL' ? 'badge-ideal' : c === 'ATTENTION' ? 'badge-attention' : 'badge-unfavorable';
  }

  countBy(s: SprayWindowResponse, c: SprayClassification): number {
    return s.windows.filter(w => w.classification === c).length;
  }

  private renderChart(d: PlotDetail): void {
    const canvas = this.chartEl()?.nativeElement as HTMLCanvasElement | undefined;
    if (!canvas) return;
    if (this.chart) { this.chart.destroy(); this.chart = undefined; }
    this.chart = new Chart(canvas, {
      type: 'line',
      data: {
        labels: d.forecast.map(p => new Date(p.time).toLocaleDateString('pt-BR', { weekday: 'short', day: '2-digit' })),
        datasets: [
          { label: 'Temperatura (°C)', data: d.forecast.map(p => p.temp), borderColor: '#E9A23B',
            backgroundColor: 'rgba(233,162,59,.1)', tension: 0.3, yAxisID: 'y', fill: true },
          { label: 'Chuva (mm)', data: d.forecast.map(p => p.rainMm), borderColor: '#55A9D6',
            backgroundColor: 'rgba(85,169,214,.2)', tension: 0.3, yAxisID: 'y1', fill: true }
        ]
      },
      options: {
        responsive: true, maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' } },
        scales: {
          y: { type: 'linear', position: 'left', title: { display: true, text: '°C' } },
          y1: { type: 'linear', position: 'right', title: { display: true, text: 'mm' }, grid: { drawOnChartArea: false } }
        }
      }
    });
  }

  maxTemp(d: PlotDetail): string {
    const v = Math.max(...d.forecast.map(p => p.temp ?? 0));
    return v.toFixed(1).replace('.', ',');
  }
  totalRain(d: PlotDetail): string {
    return d.forecast.reduce((s, p) => s + (p.rainMm ?? 0), 0).toFixed(0);
  }
  avgHumidity(d: PlotDetail): string {
    const v = d.forecast.reduce((s, p) => s + (p.humidity ?? 0), 0) / (d.forecast.length || 1);
    return v.toFixed(0);
  }
  latestStatus(d: PlotDetail): string {
    return d.indicators.length ? d.indicators[d.indicators.length - 1].status : 'OK';
  }
}
