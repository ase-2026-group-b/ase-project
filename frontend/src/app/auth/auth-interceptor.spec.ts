import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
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

  it('sends requests without token when logged out', () => {
    httpClient.get('/api/ping').subscribe();

    const request = http.expectOne('/api/ping');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
  });
});
