import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BackendStatus, PingService } from './ping.service';

describe('PingService', () => {
  let service: PingService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(PingService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('reports ok when the backend answers with status ok', () => {
    let result: BackendStatus | undefined;
    service.checkBackend().subscribe((status) => (result = status));

    http.expectOne('/api/ping').flush({ status: 'ok' });

    expect(result).toBe('ok');
  });

  it('reports unreachable when the request fails', () => {
    let result: BackendStatus | undefined;
    service.checkBackend().subscribe((status) => (result = status));

    http.expectOne('/api/ping').flush('error', { status: 503, statusText: 'Service Unavailable' });

    expect(result).toBe('unreachable');
  });
});
