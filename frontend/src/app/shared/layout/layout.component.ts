import { Component, inject, signal, OnInit } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive, Router, NavigationEnd } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { IconComponent } from '../components/icon.component';

@Component({
  selector: 'ap-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent],
  template: `
    <div class="layout">
      <aside class="sidebar" [class.open]="menuOpen()">
        <div class="brand">
          <img src="assets/branding/agropulso-logo.png" alt="AgroPulso">
        </div>
        <nav>
          <a routerLink="/app/dashboard" routerLinkActive="active" (click)="close()">
            <ap-icon name="layout-dashboard" /> Dashboard
          </a>
          <a routerLink="/app/properties" routerLinkActive="active" (click)="close()">
            <ap-icon name="house" /> Propriedades
          </a>
          <a routerLink="/app/alerts" routerLinkActive="active" (click)="close()">
            <ap-icon name="bell" /> Alertas
          </a>
          <a routerLink="/app/forecast" routerLinkActive="active" (click)="close()">
            <ap-icon name="cloud-sun" /> Previsão
          </a>
          <a routerLink="/app/field-diary" routerLinkActive="active" (click)="close()">
            <ap-icon name="pencil" /> Diário de campo
          </a>
          <div class="divider"></div>
          <span class="section">Sistema</span>
          <a href="#" (click)="logout($event)"><ap-icon name="log-out" /> Sair</a>
        </nav>
        <div class="sidebar-footer">AgroPulso v1.0<br><small>Tecnologia a favor do campo</small></div>
      </aside>

      <div class="main">
        <header class="header">
          <button class="icon-btn mobile-only" (click)="menuOpen.set(!menuOpen())">
            <ap-icon [name]="menuOpen() ? 'x' : 'menu'" />
          </button>
          <div class="breadcrumb">AgroPulso / <strong>{{ title() }}</strong></div>
          <div class="user">
            <span class="avatar">{{ initial() }}</span>
            <div class="user-info">
              <strong>{{ auth.currentUser()?.name }}</strong>
              <small>{{ auth.role() }}</small>
            </div>
          </div>
        </header>
        <main class="content"><router-outlet /></main>
      </div>
      @if (menuOpen()) { <div class="overlay" (click)="close()"></div> }
    </div>
  `,
  styles: [`
    .layout { display:flex; min-height:100vh; }
    .sidebar { width:240px; flex-shrink:0; background:var(--color-primary); color:#fff;
      display:flex; flex-direction:column; z-index:30; }
    .brand { padding:20px 24px; border-bottom:1px solid rgba(255,255,255,.12); }
    .brand img { width:100%; max-width:180px; display:block; filter:brightness(0) invert(1); }
    nav { padding:16px 12px; display:flex; flex-direction:column; gap:4px; }
    nav a { display:flex; align-items:center; gap:12px; padding:11px 14px; border-radius:var(--radius-md);
      color:rgba(255,255,255,.82); text-decoration:none; font-size:14px; font-weight:500; }
    nav a:hover { background:rgba(255,255,255,.08); color:#fff; }
    nav a.active { background:var(--color-primary-light); color:#fff; }
    .divider { height:1px; background:rgba(255,255,255,.12); margin:14px 8px; }
    .section { font-size:11px; text-transform:uppercase; letter-spacing:.08em; color:rgba(255,255,255,.45);
      padding:0 14px 6px; }
    .sidebar-footer { margin-top:auto; padding:20px 24px; font-size:12px; color:rgba(255,255,255,.6); }
    .sidebar-footer small { font-size:11px; }
    .main { flex:1; min-width:0; display:flex; flex-direction:column; }
    .header { height:64px; background:#fff; border-bottom:1px solid var(--color-border);
      display:flex; align-items:center; justify-content:space-between; padding:0 24px; }
    .breadcrumb { color:var(--color-text-secondary); font-size:14px; }
    .breadcrumb strong { color:var(--color-text); }
    .user { display:flex; align-items:center; gap:10px; }
    .avatar { width:34px; height:34px; border-radius:50%; background:var(--color-primary-light);
      color:#fff; display:grid; place-items:center; font-weight:700; }
    .user-info { display:flex; flex-direction:column; line-height:1.2; }
    .user-info strong { font-size:13px; }
    .user-info small { font-size:11px; color:var(--color-text-secondary); text-transform:capitalize; }
    .content { padding:24px; flex:1; }
    .mobile-only { display:none; }
    .icon-btn { border:0; background:transparent; cursor:pointer; color:var(--color-text); }
    .overlay { display:none; }
    @media (max-width:900px) {
      .sidebar { position:fixed; top:0; bottom:0; left:0; transform:translateX(-100%); transition:transform .2s; }
      .sidebar.open { transform:translateX(0); }
      .mobile-only { display:inline-flex; }
      .overlay { display:block; position:fixed; inset:0; background:rgba(0,0,0,.35); z-index:20; }
      .user-info { display:none; }
    }
  `]
})
export class LayoutComponent implements OnInit {
  auth = inject(AuthService);
  router = inject(Router);
  menuOpen = signal(false);
  title = signal('Dashboard');

  private labels: Record<string, string> = {
    dashboard: 'Dashboard', properties: 'Propriedades', plots: 'Talhões',
    alerts: 'Alertas', forecast: 'Previsão', 'field-diary': 'Diário de campo'
  };

  ngOnInit(): void {
    this.update();
    this.router.events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => this.update());
  }

  private update(): void {
    const segments = this.router.url.split('?')[0].split('/').filter(Boolean);
    const key = segments[1] ?? 'dashboard';
    this.title.set(this.labels[key] ?? 'AgroPulso');
  }

  initial(): string { return (this.auth.currentUser()?.name ?? '?').charAt(0).toUpperCase(); }
  close(): void { this.menuOpen.set(false); }
  logout(e: Event): void { e.preventDefault(); this.auth.logout(); }
}
