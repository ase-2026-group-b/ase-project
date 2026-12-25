import { Routes } from '@angular/router';
import { Account } from './account/account';
import { authGuard } from './auth/auth-guard';
import { Login } from './auth/login/login';
import { Register } from './auth/register/register';

export const routes: Routes = [
  { path: '', redirectTo: 'account', pathMatch: 'full' },
  { path: 'login', component: Login },
  { path: 'register', component: Register },
  { path: 'account', component: Account, canActivate: [authGuard] },
  // Loaded on demand to keep the initial download small
  {
    path: 'contacts',
    loadComponent: () => import('./contacts/contacts').then((m) => m.Contacts),
    canActivate: [authGuard],
  },
  {
    path: 'messages',
    loadComponent: () => import('./messaging/messages').then((m) => m.Messages),
    canActivate: [authGuard],
  },
  {
    path: 'messages/:conversationId',
    loadComponent: () => import('./messaging/messages').then((m) => m.Messages),
    canActivate: [authGuard],
  },
  { path: '**', redirectTo: '' },
];
