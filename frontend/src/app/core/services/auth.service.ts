import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, map, tap } from 'rxjs';
import { AuthResponse, User } from '../models/api.models';
import { apiBase } from '../api-base';

const TOKEN_KEY = 'agropulso_access_token';
const REFRESH_KEY = 'agropulso_refresh_token';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private get api(): string { return `${apiBase()}/auth`; }

  currentUser = signal<User | null>(null);

  constructor() {
    const stored = this.readStoredUser();
    if (stored) this.currentUser.set(stored);
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.api}/login`, { email, password }).pipe(
      tap(res => this.persist(res))
    );
  }

  register(data: { name: string; email: string; password: string; confirmPassword: string; phone?: string }): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.api}/register`, data).pipe(
      tap(res => this.persist(res))
    );
  }

  refresh(refreshToken: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.api}/refresh`, { refreshToken }).pipe(
      tap(res => this.persist(res))
    );
  }

  googleClientId(): Observable<string> {
    return this.http.get<{ clientId: string }>(`${this.api}/google/client-id`)
      .pipe(map(res => res.clientId ?? ''));
  }

  loginWithGoogle(idToken: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.api}/google`, { idToken }).pipe(
      tap(res => this.persist(res))
    );
  }

  logout(): void {
    this.http.post(`${this.api}/logout`, {}).subscribe({ error: () => {} });
    this.clear();
    this.router.navigate(['/login']);
  }

  isLoggedIn(): boolean {
    return !!localStorage.getItem(TOKEN_KEY) && !!localStorage.getItem(REFRESH_KEY);
  }

  get accessToken(): string | null { return localStorage.getItem(TOKEN_KEY); }
  get refreshToken(): string | null { return localStorage.getItem(REFRESH_KEY); }

  role(): string | null { return this.currentUser()?.role ?? null; }

  private persist(res: AuthResponse): void {
    localStorage.setItem(TOKEN_KEY, res.accessToken);
    localStorage.setItem(REFRESH_KEY, res.refreshToken);
    localStorage.setItem('agropulso_user', JSON.stringify(res.user));
    this.currentUser.set(res.user);
  }

  private clear(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem('agropulso_user');
    this.currentUser.set(null);
  }

  private readStoredUser(): User | null {
    const raw = localStorage.getItem('agropulso_user');
    if (!raw) return null;
    try { return JSON.parse(raw) as User; } catch { return null; }
  }
}
