import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Auth, User } from '../auth/auth';
import { Account } from './account';

describe('Account', () => {
  it('shows the logged-in user', async () => {
    const anna: User = { id: 1, email: 'anna@example.com', firstName: 'Anna', lastName: 'Muster' };
    await TestBed.configureTestingModule({
      imports: [Account],
      providers: [provideRouter([]), { provide: Auth, useValue: { getCurrentUser: () => of(anna) } }],
    }).compileComponents();

    const fixture = TestBed.createComponent(Account);
    await fixture.whenStable();

    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('[data-testid="name"]')?.textContent).toContain('Anna Muster');
    expect(page.querySelector('[data-testid="email"]')?.textContent).toContain('anna@example.com');
  });
});
