import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';

export type BackendStatus = 'ok' | 'unreachable';

interface PingResponse {
  status: string;
}

/** Checks whether the backend API is reachable. */
@Injectable({ providedIn: 'root' })
export class PingService {
  private readonly http = inject(HttpClient);

  checkBackend(): Observable<BackendStatus> {
    return this.http.get<PingResponse>('/api/ping').pipe(
      map((response) => (response.status === 'ok' ? 'ok' : 'unreachable') as BackendStatus),
      catchError(() => of<BackendStatus>('unreachable')),
    );
  }
}
