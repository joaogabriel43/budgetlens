import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register/register.component').then(m => m.RegisterComponent)
  },
  {
    path: 'upload',
    loadComponent: () => import('./features/upload/upload.component').then(m => m.UploadComponent),
    canActivate: [authGuard]
  },
  {
    path: 'dashboard/:statementId',
    loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent),
    canActivate: [authGuard]
  },
  {
    path: 'insights/:statementId',
    loadComponent: () => import('./features/insights/insights.component').then(m => m.InsightsComponent),
    canActivate: [authGuard]
  },
  {
    path: '',
    redirectTo: '/upload',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: '/upload'
  }
];
