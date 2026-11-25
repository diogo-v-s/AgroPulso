import { vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => http.verify());

  it('login guarda token e usuario no localStorage', () => {
    const resp = {
      accessToken: 'jwt', refreshToken: 'refresh', tokenType: 'Bearer', expiresIn: 900,
      user: { id: '1', name: 'Diogo', email: 'diogo@agropulso.test', role: 'ADMIN' }
    };

    service.login('diogo@agropulso.test', 'senha12345').subscribe(res => {
      expect(res.accessToken).toBe('jwt');
      expect(service.currentUser()?.role).toBe('ADMIN');
    });

    const req = http.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'diogo@agropulso.test', password: 'senha12345' });
    req.flush(resp);

    expect(localStorage.getItem('agropulso_access_token')).toBe('jwt');
    expect(localStorage.getItem('agropulso_refresh_token')).toBe('refresh');
    expect(service.isLoggedIn()).toBe(true);
  });

  it('logout limpa os dados e navega para login', () => {
    localStorage.setItem('agropulso_access_token', 'jwt');
    localStorage.setItem('agropulso_refresh_token', 'refresh');
    const nav = vi.spyOn(router, 'navigate');

    service.logout();

    http.expectOne('/api/auth/logout').flush(null);
    expect(localStorage.getItem('agropulso_access_token')).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
    expect(nav).toHaveBeenCalledWith(['/login']);
  });

  it('isLoggedIn e falso sem token', () => {
    expect(service.isLoggedIn()).toBe(false);
  });
});
