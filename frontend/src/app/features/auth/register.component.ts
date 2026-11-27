import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { errorMessage } from '../../core/error-message';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-register',
  standalone: true,
  imports: [FormsModule, RouterLink, IconComponent],
  template: `
    <div class="register-page">
      <div class="panel">
        <div class="card">
          <img class="logo" src="/assets/branding/agropulso-logo.png" alt="AgroPulso">
          <h2>Crie sua conta</h2>
          <p class="muted">Comece a monitorar sua lavoura agora</p>

          @if (error()) { <div class="alert-error"><ap-icon name="circle-x" [size]="16" /> {{ error() }}</div> }

          <form (ngSubmit)="submit()" #form="ngForm">
            <div class="field">
              <label for="name">Nome completo <span class="req">*</span></label>
              <input id="name" name="name" [(ngModel)]="data.name" required minlength="2" maxlength="120"
                     placeholder="Como devemos te chamar?" autocomplete="name">
              @if (form.controls['name']?.invalid && form.controls['name']?.touched) {
                <span class="error">Informe seu nome (mínimo 2 caracteres).</span>
              }
            </div>

            <div class="field">
              <label for="email">E-mail <span class="req">*</span></label>
              <input id="email" name="email" type="email" [(ngModel)]="data.email" required email maxlength="180"
                     placeholder="voce@exemplo.com" autocomplete="email">
              @if (form.controls['email']?.invalid && form.controls['email']?.touched) {
                <span class="error">Informe um e-mail válido.</span>
              }
            </div>

            <div class="grid-2">
              <div class="field">
                <label for="password">Senha <span class="req">*</span></label>
                <div class="password">
                  <input id="password" name="password" [type]="show() ? 'text' : 'password'"
                         [(ngModel)]="data.password" required minlength="8" maxlength="100"
                         placeholder="Mínimo 8 caracteres" autocomplete="new-password">
                  <button type="button" (click)="show.set(!show())" aria-label="Exibir senha">
                    <ap-icon [name]="show() ? 'x' : 'search'" [size]="16" />
                  </button>
                </div>
                @if (form.controls['password']?.invalid && form.controls['password']?.touched) {
                  <span class="error">A senha precisa de pelo menos 8 caracteres.</span>
                }
              </div>

              <div class="field">
                <label for="confirm">Confirmar senha <span class="req">*</span></label>
                <input id="confirm" name="confirm" [type]="show() ? 'text' : 'password'"
                       [(ngModel)]="data.confirmPassword" required
                       placeholder="Repita a senha" autocomplete="new-password">
                @if (data.confirmPassword && data.confirmPassword !== data.password) {
                  <span class="error">As senhas não coincidem.</span>
                }
              </div>
            </div>

            <div class="field">
              <label for="phone">Telefone <span class="optional">(opcional)</span></label>
              <input id="phone" name="phone" [(ngModel)]="data.phone" maxlength="30"
                     placeholder="(51) 99999-0000" autocomplete="tel">
              <span class="hint">Usado apenas para identificação da sua conta.</span>
            </div>

            <div class="terms">
              <label class="check">
                <input type="checkbox" [(ngModel)]="accepted" name="accepted" required>
                <span>Li e concordo com os <a href="/termos" target="_blank" rel="noopener">Termos de Uso</a> e a <a href="/privacidade" target="_blank" rel="noopener">Política de Privacidade</a>.</span>
              </label>
              @if (!accepted && submitted()) { <span class="error">Você precisa aceitar os termos.</span> }
            </div>

            <button class="btn btn-primary full" type="submit" [disabled]="loading() || !form.valid || !accepted">
              @if (loading()) { <span class="spinner"></span> } @else { Criar conta }
            </button>
          </form>

          <p class="signup">Já tem conta? <a routerLink="/login">Entrar</a></p>
        </div>
        <a routerLink="/" class="back">← Voltar para o início</a>
      </div>
    </div>
  `,
  styles: [`
    .register-page { min-height:100vh; display:grid; place-items:center; padding:24px 16px 60px;
      background:linear-gradient(135deg, rgba(16,63,45,.72) 0%, rgba(40,118,168,.45) 50%, rgba(16,63,45,.78) 100%),
                 url('/assets/images/landing/agropulso-login-background.jpg') center/cover no-repeat; }
    .panel { width:100%; max-width:560px; }
    .logo { display:block; height:60px; margin:0 auto 18px; }
    .card { background:#fff; border:1px solid var(--color-border); border-radius:var(--radius-xl);
      box-shadow:var(--shadow-md); padding:30px 32px; }
    h2 { color:var(--color-primary); margin-bottom:6px; text-align:center; }
    .card > p { margin:0 0 22px; font-size:14px; text-align:center; }
    .req { color:var(--color-danger); } .optional { color:var(--color-text-secondary); font-weight:400; font-size:12px; }
    .hint { font-size:11px; color:var(--color-text-secondary); }
    .grid-2 { display:grid; grid-template-columns:1fr 1fr; gap:14px; }
    .password { position:relative; }
    .password input { width:100%; padding-right:44px; }
    .password button { position:absolute; right:6px; top:6px; width:32px; height:30px; border:0;
      background:transparent; color:var(--color-text-secondary); cursor:pointer; }
    .terms { margin:6px 0 18px; }
    .check { display:flex; gap:8px; align-items:flex-start; font-size:12px; color:var(--color-text-secondary); cursor:pointer; }
    .check input { margin-top:2px; accent-color:var(--color-primary); }
    .check a { color:var(--color-primary-light); font-weight:600; }
    .full { width:100%; height:44px; }
    .alert-error { display:flex; align-items:center; gap:8px; background:#FBEAE8; color:var(--color-danger);
      padding:10px 14px; border-radius:var(--radius-md); font-size:13px; margin-bottom:16px; }
    .signup { text-align:center; font-size:13px; margin:18px 0 0; color:var(--color-text-secondary); }
    .signup a { color:var(--color-primary-light); font-weight:600; }
    .back { display:block; text-align:center; margin-top:18px; color:#fff; font-size:13px;
      text-decoration:none; text-shadow:0 1px 4px rgba(0,0,0,.4); }
    @media (max-width:600px) { .grid-2 { grid-template-columns:1fr; gap:0; } .card { padding:24px 20px; } }
  `]
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  data = { name: '', email: '', password: '', confirmPassword: '', phone: '' };
  show = signal(false);
  loading = signal(false);
  submitted = signal(false);
  accepted = false;
  error = signal('');

  submit(): void {
    this.submitted.set(true);
    this.error.set('');
    if (!this.accepted || this.data.password !== this.data.confirmPassword) return;

    this.loading.set(true);
    this.auth.register(this.data).subscribe({
      next: () => this.router.navigate(['/app/dashboard']),
      error: (e) => {
        this.error.set(errorMessage(e, 'Não foi possível criar a conta. Tente novamente ou contate o suporte.'));
        this.loading.set(false);
      }
    });
  }
}
