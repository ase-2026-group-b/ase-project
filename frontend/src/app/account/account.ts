import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { Router } from '@angular/router';
import { Auth, User } from '../auth/auth';

@Component({
  selector: 'app-account',
  imports: [MatButtonModule, MatCardModule],
  templateUrl: './account.html',
  styleUrl: './account.scss',
})
export class Account {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  protected readonly user = signal<User | null>(null);

  constructor() {
    this.auth.getCurrentUser().subscribe({
      next: (user) => this.user.set(user),
      // e.g. the token has expired
      error: () => this.logout(),
    });
  }

  protected logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }
}
