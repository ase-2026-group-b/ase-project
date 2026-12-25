import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Client, IFrame, IMessage } from '@stomp/stompjs';
import { NEVER } from 'rxjs';
import { vi } from 'vitest';
import { Auth } from '../auth/auth';
import { Realtime } from './realtime';

describe('Realtime', () => {
  const loggedIn = signal(true);
  const getToken = vi.fn(() => 'first-token');
  const getCurrentUser = vi.fn(() => NEVER);
  let client: Client;
  let realtime: Realtime;
  let deliver: Map<string, (frame: IMessage) => void>;

  beforeEach(() => {
    loggedIn.set(true);
    getCurrentUser.mockClear();
    deliver = new Map();
    // No real WebSocket: only the calls to the STOMP client are checked
    const activate = vi.spyOn(Client.prototype, 'activate').mockImplementation(() => undefined);
    vi.spyOn(Client.prototype, 'deactivate').mockResolvedValue(undefined);
    vi.spyOn(Client.prototype, 'subscribe').mockImplementation((destination, callback) => {
      deliver.set(destination, callback);
      return { id: destination, unsubscribe: () => undefined };
    });
    TestBed.configureTestingModule({
      providers: [{ provide: Auth, useValue: { loggedIn, getToken, getCurrentUser } }],
    });
    realtime = TestBed.inject(Realtime);
    TestBed.tick();
    client = activate.mock.contexts[0] as Client;
  });

  afterEach(() => vi.restoreAllMocks());

  it('connects after login and disconnects after logout', () => {
    expect(client.activate).toHaveBeenCalledTimes(1);
    vi.mocked(client.deactivate).mockClear();

    loggedIn.set(false);
    TestBed.tick();

    expect(client.deactivate).toHaveBeenCalledTimes(1);
  });

  it('reads the current token before each connection attempt', async () => {
    await client.beforeConnect(client);
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer first-token' });

    getToken.mockReturnValueOnce('second-token');
    await client.beforeConnect(client);
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer second-token' });
  });

  it('delivers messages and notifications from the matching queue', () => {
    const received: unknown[] = [];
    realtime.connected$.subscribe(() => received.push('connected'));
    realtime.messages$.subscribe((message) => received.push(message));
    realtime.notifications$.subscribe((notification) => received.push(notification));

    client.onConnect({} as IFrame);
    deliver.get('/user/queue/messages')!({ body: '{"id":1,"content":"Hello"}' } as IMessage);
    deliver.get('/user/queue/notifications')!({ body: '{"id":2,"text":"New"}' } as IMessage);

    expect(received).toEqual(['connected', { id: 1, content: 'Hello' }, { id: 2, text: 'New' }]);
  });

  it('checks the login when the server refuses the connection', () => {
    client.onStompError({} as IFrame);

    expect(getCurrentUser).toHaveBeenCalledTimes(1);
  });
});
