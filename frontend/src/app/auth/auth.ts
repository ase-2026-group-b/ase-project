import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, map } from 'rxjs';

export interface User {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
}

interface TokenResponse {
  accessToken: string;
}

const TOKEN_KEY = 'accessToken';

@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly loggedInState = signal(this.isLoggedIn());

  /** Login state as a signal, so the UI and background services can react to login and logout. */
  readonly loggedIn = this.loggedInState.asReadonly();

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>('/api/auth/register', request);
  }

  login(email: string, password: string): Observable<void> {
    return this.http.post<TokenResponse>('/api/auth/login', { email, password }).pipe(
      map((response) => {
        localStorage.setItem(TOKEN_KEY, response.accessToken);
        this.loggedInState.set(true);
      }),
    );
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    this.loggedInState.set(false);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  isLoggedIn(): boolean {
    return this.getToken() !== null;
  }

  getCurrentUser(): Observable<User> {
    return this.http.get<User>('/api/me');
  }
}
