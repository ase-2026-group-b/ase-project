import { Injectable, effect, inject } from '@angular/core';
import { Client } from '@stomp/stompjs';
import { Subject } from 'rxjs';
import { Auth } from '../auth/auth';
import type { Message } from '../messaging/message-api';
import type { AppNotification } from '../notifications/notifications';

/**
 * Real-time connection to the backend (STOMP over WebSocket).
 * It is open while the user is logged in and reconnects automatically after an interruption.
 */
@Injectable({ providedIn: 'root' })
export class Realtime {
  private readonly auth = inject(Auth);
  private readonly messagesSubject = new Subject<Message>();
  private readonly notificationsSubject = new Subject<AppNotification>();
  private readonly connectedSubject = new Subject<void>();

  /** Chat messages sent to or by the logged-in user. */
  readonly messages$ = this.messagesSubject.asObservable();
  /** New or updated notifications of the logged-in user. */
  readonly notifications$ = this.notificationsSubject.asObservable();
  /** Emits on every (re)connect: data that was missed while offline has to be loaded over REST. */
  readonly connected$ = this.connectedSubject.asObservable();

  private readonly client = new Client({
    brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/api/ws`,
    // Browsers cannot add HTTP headers to a WebSocket, so the token is sent in the CONNECT frame.
    // It is read before each attempt, because a reconnect may need a newer token.
    beforeConnect: (client) => {
      client.connectHeaders = { Authorization: `Bearer ${this.auth.getToken() ?? ''}` };
    },
    onConnect: () => this.subscribeToQueues(),
    onStompError: () => this.checkLogin(),
  });

  constructor() {
    // Connects after login and disconnects after logout
    effect(() => {
      if (this.auth.loggedIn()) {
        this.client.activate();
      } else {
        void this.client.deactivate();
      }
    });
  }

  /** Subscriptions belong to one connection and must be repeated after each reconnect. */
  private subscribeToQueues(): void {
    this.client.subscribe('/user/queue/messages', (frame) =>
      this.messagesSubject.next(JSON.parse(frame.body) as Message),
    );
    this.client.subscribe('/user/queue/notifications', (frame) =>
      this.notificationsSubject.next(JSON.parse(frame.body) as AppNotification),
    );
    this.connectedSubject.next();
  }

  /**
   * The server refuses the connection if the token has expired. A normal API request then fails with
   * status 401, and the auth interceptor logs the user out.
   */
  private checkLogin(): void {
    this.auth.getCurrentUser().subscribe({ error: () => undefined });
  }
}
