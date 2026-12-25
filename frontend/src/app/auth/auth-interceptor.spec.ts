import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { authInterceptor } from './auth-interceptor';

describe('authInterceptor', () => {
  let httpClient: HttpClient;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    httpClient = TestBed.inject(HttpClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('adds the token to requests when logged in', () => {
    localStorage.setItem('accessToken', 'token-for-anna');

    httpClient.get('/api/me').subscribe();

    const request = http.expectOne('/api/me');
    expect(request.request.headers.get('Authorization')).toBe('Bearer token-for-anna');
    request.flush({});
  });

  it('logs out and opens the login page when the token is rejected', () => {
    localStorage.setItem('accessToken', 'expired-token');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    httpClient.get('/api/me').subscribe({ error: () => undefined });
    http.expectOne('/api/me').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(localStorage.getItem('accessToken')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('sends requests without token when logged out', () => {
    httpClient.get('/api/ping').subscribe();

    const request = http.expectOne('/api/ping');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
  });
});
