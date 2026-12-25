import { HttpClient } from '@angular/common/http';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { EMPTY, Subject, catchError, of, switchMap } from 'rxjs';
import { Auth } from '../auth/auth';
import { Realtime } from '../realtime/realtime';

export type NotificationType =
  'CONNECTION_REQUEST' | 'CONNECTION_ACCEPTED' | 'MESSAGE' | 'APPLICATION_STATUS_CHANGED';

/** Private notification; not called "Notification" because browsers already define that name. */
export interface AppNotification {
  id: number;
  type: NotificationType;
  text: string;
  /** Id of the contact, conversation or application, depending on the type. */
  referenceId: number;
  read: boolean;
  createdAt: string;
}

/** Holds the notifications of the logged-in user and keeps them up to date in real time. */
@Injectable({ providedIn: 'root' })
export class Notifications {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(Auth);
  private readonly reload$ = new Subject<void>();
  private readonly itemsState = signal<AppNotification[]>([]);

  /** Newest notifications first. */
  readonly items = this.itemsState.asReadonly();
  readonly unreadCount = computed(() => this.items().filter((item) => !item.read).length);

  constructor() {
    const realtime = inject(Realtime);

    // switchMap also discards a running request after logout, so no data of the old user remains
    this.reload$
      .pipe(
        switchMap(() =>
          this.auth.loggedIn()
            ? this.http.get<AppNotification[]>('/api/notifications').pipe(catchError(() => EMPTY))
            : of<AppNotification[]>([]),
        ),
      )
      .subscribe((items) => this.itemsState.set(items));

    // Load after login, clear after logout
    effect(() => {
      this.auth.loggedIn();
      this.reload();
    });

    realtime.connected$.subscribe(() => this.reload());
    // An updated notification replaces its older version and moves to the top
    realtime.notifications$.subscribe((received) =>
      this.itemsState.update((items) => [
        received,
        ...items.filter((item) => item.id !== received.id),
      ]),
    );
  }

  reload(): void {
    this.reload$.next();
  }

  markRead(id: number): void {
    this.http
      .post<void>(`/api/notifications/${id}/read`, null)
      .pipe(catchError(() => EMPTY))
      .subscribe(() => this.reload());
  }

  markAllRead(): void {
    this.http
      .post<void>('/api/notifications/read-all', null)
      .pipe(catchError(() => EMPTY))
      .subscribe(() => this.reload());
  }
}
