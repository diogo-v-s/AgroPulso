import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-login',
  standalone: true,
  imports: [FormsModule, IconComponent],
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
          <p class="signup">Ainda não tem conta? <a href="#" (click)="goRegister($event)">Cadastre-se</a></p>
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
    .alert-error { display:flex; align-items:center; gap:8px; background:#FBEAE8; color:var(--color-danger);
      padding:10px 14px; border-radius:var(--radius-md); font-size:13px; margin-bottom:16px; }
    .signup { text-align:center; font-size:13px; margin:20px 0 0; color:var(--color-text-secondary); }
    .signup a { color:var(--color-primary-light); font-weight:600; }
    .back { display:block; text-align:center; margin-top:20px; color:#fff;
      font-size:13px; text-decoration:none; text-shadow:0 1px 4px rgba(0,0,0,.4); }
  `]
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  show = signal(false);
  loading = signal(false);
  error = signal('');

  submit(): void {
    this.loading.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigate(['/app/dashboard']),
      error: () => { this.error.set('E-mail ou senha inválidos.'); this.loading.set(false); }
    });
  }

  goRegister(e: Event): void {
    e.preventDefault();
    const name = prompt('Nome completo:');
    if (!name) return;
    this.loading.set(true);
    this.auth.register(name, this.email, this.password).subscribe({
      next: () => this.router.navigate(['/app/dashboard']),
      error: () => { this.error.set('Não foi possível cadastrar. Verifique os dados.'); this.loading.set(false); }
    });
  }
}
