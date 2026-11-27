import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./features/landing/landing.component').then(m => m.LandingComponent) },
  { path: 'login', loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent) },
  { path: 'register', loadComponent: () => import('./features/auth/register.component').then(m => m.RegisterComponent) },
  { path: 'privacidade', loadComponent: () => import('./features/legal/privacy.component').then(m => m.PrivacyComponent) },
  { path: 'termos', loadComponent: () => import('./features/legal/terms.component').then(m => m.TermsComponent) },
  {
    path: 'app',
    canActivate: [authGuard],
    loadComponent: () => import('./shared/layout/layout.component').then(m => m.LayoutComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'properties', loadComponent: () => import('./features/properties/properties.component').then(m => m.PropertiesComponent) },
      { path: 'properties/:id/plots', loadComponent: () => import('./features/plots/plots.component').then(m => m.PlotsComponent) },
      { path: 'alerts', loadComponent: () => import('./features/alerts/alerts.component').then(m => m.AlertsComponent) },
      { path: 'forecast', loadComponent: () => import('./features/forecast/forecast.component').then(m => m.ForecastComponent) },
      { path: 'field-diary', loadComponent: () => import('./features/field-diary/field-diary.component').then(m => m.FieldDiaryComponent) }
    ]
  },
  { path: '**', redirectTo: '' }
];
