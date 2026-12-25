import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Auth } from './auth';

describe('Auth', () => {
  let auth: Auth;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    auth = TestBed.inject(Auth);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('is not logged in without a token', () => {
    expect(auth.isLoggedIn()).toBe(false);
  });

  it('stores the token after a successful login', () => {
    auth.login('anna@example.com', 'secret-password').subscribe();

    http.expectOne('/api/auth/login').flush({ accessToken: 'token-for-anna' });

    expect(auth.getToken()).toBe('token-for-anna');
    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.loggedIn()).toBe(true);
  });

  it('removes the token on logout', () => {
    localStorage.setItem('accessToken', 'token-for-anna');

    auth.logout();

    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.loggedIn()).toBe(false);
  });
});
