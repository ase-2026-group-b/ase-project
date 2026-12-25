import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { App } from './app';
import { BackendStatus, PingService } from './core/ping.service';

describe('App', () => {
  beforeEach(() => localStorage.clear());

  async function renderWithStatus(status: BackendStatus): Promise<HTMLElement> {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), { provide: PingService, useValue: { checkBackend: () => of(status) } }],
    }).compileComponents();

    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows ok when the backend is reachable', async () => {
    const page = await renderWithStatus('ok');
    expect(page.querySelector('[data-testid="backend-status"]')?.textContent).toContain('ok');
  });

  it('hides the navigation when nobody is logged in', async () => {
    const page = await renderWithStatus('ok');
    expect(page.querySelector('nav')).toBeNull();
  });

  it('shows unreachable when the backend is down', async () => {
    const page = await renderWithStatus('unreachable');
    expect(page.querySelector('[data-testid="backend-status"]')?.textContent).toContain('unreachable');
  });
});
