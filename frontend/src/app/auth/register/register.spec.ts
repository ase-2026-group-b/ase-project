import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { throwError } from 'rxjs';
import { Auth } from '../auth';
import { Register } from './register';

describe('Register', () => {
  it('shows a message when the email is already registered', async () => {
    const conflict = new HttpErrorResponse({ status: 409 });
    await TestBed.configureTestingModule({
      imports: [Register],
      providers: [provideRouter([]), { provide: Auth, useValue: { register: () => throwError(() => conflict) } }],
    }).compileComponents();
    const fixture = TestBed.createComponent(Register);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;

    fillValidForm(page);
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    expect(page.querySelector('[data-testid="error"]')?.textContent).toContain('already registered');
  });
});

function fillValidForm(page: HTMLElement) {
  const values: Record<string, string> = {
    firstName: 'Anna',
    lastName: 'Muster',
    email: 'anna@example.com',
    password: 'secret-password',
  };
  for (const [name, value] of Object.entries(values)) {
    const input = page.querySelector(`input[formcontrolname="${name}"]`) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }
}
