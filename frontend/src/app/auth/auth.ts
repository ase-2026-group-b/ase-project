import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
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

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>('/api/auth/register', request);
  }

  login(email: string, password: string): Observable<void> {
    return this.http.post<TokenResponse>('/api/auth/login', { email, password }).pipe(
      map((response) => {
        localStorage.setItem(TOKEN_KEY, response.accessToken);
      }),
    );
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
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
