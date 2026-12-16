import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { Auth } from '../auth';
import { Login } from './login';

describe('Login', () => {
  async function renderWith(loginResult: Observable<void>) {
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideRouter([]), { provide: Auth, useValue: { login: () => loginResult } }],
    }).compileComponents();

    const fixture = TestBed.createComponent(Login);
    await fixture.whenStable();
    return fixture;
  }

  async function submitForm(fixture: ComponentFixture<Login>) {
    const page = fixture.nativeElement as HTMLElement;
    setInput(page, 'input[type="email"]', 'anna@example.com');
    setInput(page, 'input[type="password"]', 'secret-password');
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    return page;
  }

  it('opens the account page after a successful login', async () => {
    const fixture = await renderWith(of(undefined));
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate');

    await submitForm(fixture);

    expect(navigate).toHaveBeenCalledWith(['/account']);
  });

  it('shows an error message when the login fails', async () => {
    const fixture = await renderWith(throwError(() => new Error('401')));

    const page = await submitForm(fixture);

    expect(page.querySelector('[data-testid="error"]')?.textContent).toContain('Invalid email or password');
  });
});

function setInput(page: HTMLElement, selector: string, value: string) {
  const input = page.querySelector(selector) as HTMLInputElement;
  input.value = value;
  input.dispatchEvent(new Event('input'));
}
