import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { Auth } from '../auth/auth';
import { Realtime } from '../realtime/realtime';
import { AppNotification, Notifications } from './notifications';

describe('Notifications', () => {
  const loggedIn = signal(true);
  let realtime: { notifications$: Subject<AppNotification>; connected$: Subject<void> };
  let notifications: Notifications;
  let http: HttpTestingController;

  function notification(id: number, read = false): AppNotification {
    return {
      id,
      type: 'MESSAGE',
      text: `Text ${id}`,
      referenceId: 7,
      read,
      createdAt: '2026-12-24T12:00:00Z',
    };
  }

  beforeEach(() => {
    loggedIn.set(true);
    realtime = { notifications$: new Subject(), connected$: new Subject() };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Auth, useValue: { loggedIn } },
        { provide: Realtime, useValue: realtime },
      ],
    });
    notifications = TestBed.inject(Notifications);
    http = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  afterEach(() => http.verify());

  it('loads the notifications after login and counts the unread ones', () => {
    http.expectOne('/api/notifications').flush([notification(1), notification(2, true)]);

    expect(notifications.items().length).toBe(2);
    expect(notifications.unreadCount()).toBe(1);
  });

  it('replaces an updated notification instead of showing it twice', () => {
    http.expectOne('/api/notifications').flush([notification(2), notification(1)]);

    realtime.notifications$.next({ ...notification(1), text: 'Updated' });

    expect(notifications.items().map((item) => item.text)).toEqual(['Updated', 'Text 2']);
  });

  it('removes all notifications after logout', () => {
    http.expectOne('/api/notifications').flush([notification(1)]);

    loggedIn.set(false);
    TestBed.tick();

    expect(notifications.items()).toEqual([]);
  });
});
