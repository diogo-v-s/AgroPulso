import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-landing',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <div class="landing">
      <header class="nav">
        <img class="logo" src="assets/branding/agropulso-logo.png" alt="AgroPulso">
        <nav>
          <a href="#funcionalidades">Funcionalidades</a>
          <a href="#sobre">Sobre</a>
          <a routerLink="/login" class="btn btn-primary"><ap-icon name="users" [size]="16" /> Entrar</a>
        </nav>
      </header>

      <section class="hero">
        <div class="hero-content">
          <h1>Decisões mais assertivas para uma lavoura <em>mais forte.</em></h1>
          <p>Monitore o clima, acompanhe seus talhões e receba alertas inteligentes para cuidar melhor da sua produção.</p>
          <div class="actions">
            <a routerLink="/login" class="btn btn-primary"><ap-icon name="arrow-right" [size]="16" /> Acessar Plataforma</a>
            <a href="#funcionalidades" class="btn btn-secondary"><ap-icon name="play" [size]="14" /> Conhecer Funcionalidades</a>
          </div>
          <div class="highlights">
            <span><ap-icon name="cloud-rain" /> Dados climáticos em tempo real</span>
            <span><ap-icon name="chart-no-axes-combined" /> Indicadores agronômicos</span>
            <span><ap-icon name="bell" /> Alertas inteligentes</span>
            <span><ap-icon name="map-pin" /> Gestão por talhão</span>
          </div>
        </div>
      </section>

      <section id="funcionalidades" class="features">
        <div class="feature">
          <ap-icon name="sprout" [size]="32" />
          <h3>Acompanhe seu plantio</h3>
          <p>Gerencie propriedades e talhões com facilidade.</p>
        </div>
        <div class="feature">
          <ap-icon name="cloud-sun" [size]="32" />
          <h3>Fique de olho no clima</h3>
          <p>Acesse dados históricos e previsões precisas.</p>
        </div>
        <div class="feature">
          <ap-icon name="bell" [size]="32" />
          <h3>Receba alertas</h3>
          <p>Seja avisado sobre riscos e condições críticas.</p>
        </div>
        <div class="feature">
          <ap-icon name="check-circle" [size]="32" />
          <h3>Produza melhor</h3>
          <p>Tome decisões com informações confiáveis.</p>
        </div>
      </section>

      <footer id="sobre">
        <span>AgroPulso — Tecnologia a favor do campo.</span>
        <small>Monitoramento Vital do Solo e Clima</small>
      </footer>
    </div>
  `,
  styles: [`
    .landing { min-height:100vh; background:var(--color-background-brand); }
    .nav { height:76px; display:flex; align-items:center; justify-content:space-between;
      padding:0 6%; background:rgba(255,255,255,.9); position:relative; z-index:2; }
    .logo { height:56px; }
    .nav nav { display:flex; align-items:center; gap:28px; }
    .nav nav > a:not(.btn) { color:var(--color-text); text-decoration:none; font-weight:500; }
    .hero { position:relative; min-height:560px; display:flex; align-items:center;
      background:linear-gradient(90deg, rgba(247,245,236,.98) 0%, rgba(247,245,236,.9) 28%, rgba(247,245,236,.25) 58%, rgba(247,245,236,0) 100%),
                 url('/assets/images/landing/agropulso-hero-background.jpg') center/cover no-repeat; }
    .hero-content { max-width:640px; padding:60px 6%; }
    h1 { font-size:52px; line-height:1.12; color:var(--color-primary); margin-bottom:22px; }
    h1 em { color:var(--color-climate-dark); font-style:normal; }
    .hero p { font-size:18px; line-height:1.6; color:#3d4d45; margin-bottom:30px; }
    .actions { display:flex; gap:14px; flex-wrap:wrap; }
    .btn { text-decoration:none; height:48px; padding:0 26px; }
    .highlights { display:flex; flex-wrap:wrap; gap:24px; margin-top:48px; }
    .highlights span { display:flex; align-items:center; gap:8px; font-size:13px;
      color:var(--color-text-secondary); }
    .highlights ap-icon { color:var(--color-primary-light); }
    .features { display:grid; grid-template-columns:repeat(4,1fr); gap:0; padding:56px 6%;
      background:#fff; }
    .feature { padding:0 32px; border-right:1px solid var(--color-border); text-align:center; }
    .feature:last-child { border:0; }
    .feature ap-icon { color:var(--color-primary-light); }
    .feature h3 { font-size:18px; margin:14px 0 8px; color:var(--color-primary); }
    .feature p { color:var(--color-text-secondary); font-size:14px; margin:0; }
    footer { background:var(--color-primary); color:#fff; padding:28px 6%;
      display:flex; justify-content:space-between; align-items:center; }
    footer span { font-family:var(--font-heading); font-weight:600; }
    footer small { color:rgba(255,255,255,.6); }
    @media (max-width:900px) {
      h1 { font-size:36px; } .features { grid-template-columns:repeat(2,1fr); row-gap:32px; }
      .feature:nth-child(2) { border:0; }
      .nav nav > a:not(.btn) { display:none; }
    }
    @media (max-width:560px) {
      .features { grid-template-columns:1fr; } .feature { border:0; }
      .hero-content { padding:40px 6%; } h1 { font-size:30px; }
      footer { flex-direction:column; gap:8px; text-align:center; }
    }
  `]
})
export class LandingComponent {}
