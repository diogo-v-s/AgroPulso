import { Component, OnInit, inject, signal, viewChild, ElementRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { errorMessage } from '../../core/error-message';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-login',
  standalone: true,
  imports: [FormsModule, IconComponent, RouterLink],
  template: `
    <div class="login-page">
      <div class="panel">
        <div class="card">
          <img class="logo" src="/assets/branding/agropulso-logo.png" alt="AgroPulso">
          <h2>Acesse sua conta</h2>
          <p class="muted">Monitore suas propriedades e talhões</p>

          @if (error()) { <div class="alert-error"><ap-icon name="circle-x" [size]="16" /> {{ error() }}</div> }

          <form (ngSubmit)="submit()">
            <div class="field">
              <label for="email">E-mail</label>
              <input id="email" type="email" [(ngModel)]="email" name="email"
                     placeholder="voce@exemplo.com" required autocomplete="email">
            </div>
            <div class="field">
              <label for="password">Senha</label>
              <div class="password">
                <input id="password" [type]="show() ? 'text' : 'password'"
                       [(ngModel)]="password" name="password" placeholder="Sua senha"
                       required autocomplete="current-password">
                <button type="button" (click)="show.set(!show())" aria-label="Exibir senha">
                  <ap-icon [name]="show() ? 'x' : 'search'" [size]="16" />
                </button>
              </div>
            </div>
            <button class="btn btn-primary full" type="submit" [disabled]="loading()">
              @if (loading()) { <span class="spinner"></span> } @else { Entrar }
            </button>
          </form>

          @if (googleAvailable()) {
            <div class="divider"><span>ou</span></div>
            <div #googleBtn class="google-btn"></div>
          }

          <p class="signup">Ainda não tem conta? <a routerLink="/register">Cadastre-se</a></p>
        </div>
        <a routerLink="/" class="back">← Voltar para o início</a>
      </div>
    </div>
  `,
  styles: [`
    .login-page { min-height:100vh; display:grid; place-items:center; padding:24px;
      background:linear-gradient(135deg, rgba(16,63,45,.72) 0%, rgba(40,118,168,.45) 50%, rgba(16,63,45,.78) 100%),
                 url('/assets/images/landing/agropulso-login-background.jpg') center/cover no-repeat; }
    .panel { width:100%; max-width:420px; }
    .logo { display:block; height:62px; margin:0 auto 20px; }
    .card { background:#fff; border:1px solid var(--color-border); border-radius:var(--radius-xl);
      box-shadow:var(--shadow-md); padding:32px; }
    h2 { color:var(--color-primary); margin-bottom:6px; text-align:center; }
    .card > p { margin:0 0 24px; font-size:14px; text-align:center; }
    .full { width:100%; height:44px; margin-top:8px; }
    .password { position:relative; }
    .password input { width:100%; padding-right:44px; }
    .password button { position:absolute; right:6px; top:6px; width:32px; height:30px;
      border:0; background:transparent; color:var(--color-text-secondary); cursor:pointer; }
    .divider { display:flex; align-items:center; gap:12px; margin:20px 0 16px; color:var(--color-text-secondary); font-size:12px; }
    .divider::before, .divider::after { content:''; flex:1; height:1px; background:var(--color-border); }
    .google-btn { display:flex; justify-content:center; min-height:40px; }
    .alert-error { display:flex; align-items:center; gap:8px; background:#FBEAE8; color:var(--color-danger);
      padding:10px 14px; border-radius:var(--radius-md); font-size:13px; margin-bottom:16px; }
    .signup { text-align:center; font-size:13px; margin:20px 0 0; color:var(--color-text-secondary); }
    .signup a { color:var(--color-primary-light); font-weight:600; }
    .back { display:block; text-align:center; margin-top:20px; color:#fff;
      font-size:13px; text-decoration:none; text-shadow:0 1px 4px rgba(0,0,0,.4); }
  `]
})
export class LoginComponent implements OnInit {
  private auth = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  show = signal(false);
  loading = signal(false);
  error = signal('');
  googleAvailable = signal(false);
  googleBtn = viewChild<ElementRef>('googleBtn');

  ngOnInit(): void {
    this.auth.googleClientId().subscribe(clientId => {
      if (clientId) {
        this.googleAvailable.set(true);
        this.loadGoogleButton(clientId);
      }
    });
  }

  private loadGoogleButton(clientId: string): void {
    const render = () => {
      const el = this.googleBtn()?.nativeElement as HTMLElement | undefined;
      if (!el || !window.google) return;
      (window.google as any).accounts.id.initialize({
        client_id: clientId,
        callback: (res: any) => this.onGoogleToken(res.credential)
      });
      (window.google as any).accounts.id.renderButton(el, {
        theme: 'outline', size: 'large', width: 356, text: 'signin_with', shape: 'rectangular'
      });
    };

    const existing = document.getElementById('gsi-script');
    if (existing) { render(); return; }
    const script = document.createElement('script');
    script.id = 'gsi-script';
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.defer = true;
    script.onload = render;
    document.head.appendChild(script);
  }

  private onGoogleToken(idToken: string): void {
    this.loading.set(true);
    this.error.set('');
    this.auth.loginWithGoogle(idToken).subscribe({
      next: () => this.router.navigate(['/app/dashboard']),
      error: (e) => {
        this.error.set(errorMessage(e, 'Não foi possível entrar com Google. Tente novamente ou contate o suporte.'));
        this.loading.set(false);
      }
    });
  }

  submit(): void {
    this.loading.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigate(['/app/dashboard']),
      error: () => { this.error.set('E-mail ou senha inválidos.'); this.loading.set(false); }
    });
  }
}
