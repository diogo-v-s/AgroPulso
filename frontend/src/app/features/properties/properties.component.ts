import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/services/api.service';
import { Property } from '../../core/models/api.models';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-properties',
  standalone: true,
  imports: [FormsModule, RouterLink, IconComponent],
  template: `
    <div class="page">
      <div class="top">
        <div><h2>Propriedades</h2><p class="muted">Gerencie suas áreas de cultivo</p></div>
        <button class="btn btn-primary" (click)="open.set(true)"><ap-icon name="plus" [size]="16" /> Nova propriedade</button>
      </div>

      @if (open()) {
        <div class="card form">
          <h3>Nova propriedade</h3>
          <div class="grid grid-2">
            <div class="field"><label>Nome</label><input [(ngModel)]="form.name" placeholder="Fazenda Santa Cruz"></div>
            <div class="field"><label>Endereço</label><input [(ngModel)]="form.address" placeholder="Rodovia, km 10"></div>
            <div class="field"><label>Cidade</label><input [(ngModel)]="form.city" placeholder="Londrina"></div>
            <div class="field"><label>UF</label><input [(ngModel)]="form.state" maxlength="2" placeholder="PR"></div>
          </div>
          <div class="row">
            <button class="btn btn-primary" (click)="save()">Salvar</button>
            <button class="btn btn-neutral" (click)="open.set(false)">Cancelar</button>
          </div>
        </div>
      }

      @if (loading()) { <div class="center"><span class="spinner"></span></div> }
      @else {
        <div class="grid grid-3">
          @for (p of items(); track p.id) {
            <div class="card property">
              <div class="head"><ap-icon name="house" [size]="22" /><span class="muted small">{{ p.state }}</span></div>
              <h3>{{ p.name }}</h3>
              <p class="muted">{{ p.address || 'Sem endereço' }}</p>
              <p class="muted small">{{ p.city || '—' }}@if (p.latitude) { · {{ p.latitude }}, {{ p.longitude }} }</p>
              <div class="actions">
                <a [routerLink]="['/app/properties', p.id, 'plots']" class="btn btn-secondary">Ver talhões</a>
                <button class="btn btn-danger" (click)="remove(p.id)"><ap-icon name="trash-2" [size]="15" /></button>
              </div>
            </div>
          } @empty { <p class="muted">Nenhuma propriedade cadastrada.</p> }
        </div>
      }
    </div>
  `,
  styles: [`
    .page { max-width:1400px; } .top { display:flex; justify-content:space-between; margin-bottom:24px; }
    h2 { margin-bottom:4px; } .small { font-size:12px; } .center { padding:50px; display:grid; place-items:center; }
    .grid-3 { grid-template-columns:repeat(3,1fr); }
    .property .head { display:flex; justify-content:space-between; color:var(--color-primary-light); }
    .property h3 { font-size:18px; margin:12px 0 6px; }
    .property p { margin:4px 0; }
    .actions { display:flex; gap:8px; margin-top:18px; }
    .actions .btn { flex:1; height:36px; text-decoration:none; }
    .actions .btn-danger { flex:0 0 40px; padding:0; }
    .form { margin-bottom:20px; } .form h3 { margin-bottom:16px; }
    .row { display:flex; gap:10px; }
    @media (max-width:900px) { .grid-3 { grid-template-columns:1fr; } }
  `]
})
export class PropertiesComponent implements OnInit {
  private api = inject(ApiService);
  items = signal<Property[]>([]);
  loading = signal(true);
  open = signal(false);
  form = { name: '', address: '', city: '', state: '' };

  ngOnInit(): void { this.load(); }

  load(): void {
    this.api.properties().subscribe({
      next: p => { this.items.set(p); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  save(): void {
    this.api.createProperty(this.form).subscribe(() => {
      this.open.set(false);
      this.form = { name: '', address: '', city: '', state: '' };
      this.load();
    });
  }

  remove(id: string): void {
    if (confirm('Excluir esta propriedade?')) this.api.deleteProperty(id).subscribe(() => this.load());
  }
}
