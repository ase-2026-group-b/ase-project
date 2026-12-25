import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { BehaviorSubject, Observable, Subject, of, throwError } from 'rxjs';
import { Notifications } from '../notifications/notifications';
import { Realtime } from '../realtime/realtime';
import { Conversation, Message, MessageApi } from './message-api';
import { Messages } from './messages';

describe('Messages', () => {
  const OWN_ID = 1;
  const conversations: Conversation[] = [
    {
      id: 7,
      otherParticipants: [{ id: 2, firstName: 'Ben', lastName: 'Beispiel' }],
      lastMessage: null,
      unreadCount: 0,
    },
    {
      id: 8,
      otherParticipants: [{ id: 3, firstName: 'Clara', lastName: 'Neu' }],
      lastMessage: null,
      unreadCount: 0,
    },
  ];

  function message(id: number, content: string, senderId = 2, conversationId = 7): Message {
    return { id, content, senderId, conversationId, createdAt: '2026-12-24T12:00:00Z' };
  }

  /** Renders conversation 7 with a fake backend and a controllable real-time connection. */
  async function render(history: Message[] = []) {
    const api = {
      getConversations: vi.fn(() => of(conversations)),
      getMessages: vi.fn((_id: number, _before?: number): Observable<Message[]> => of(history)),
      sendMessage: vi.fn((_id: number, content: string): Observable<Message> =>
        of(message(100, content, OWN_ID)),
      ),
      markRead: vi.fn(() => of(undefined)),
    };
    const realtime = {
      messages$: new Subject<Message>(),
      notifications$: new Subject(),
      connected$: new Subject<void>(),
    };
    const params = new BehaviorSubject(convertToParamMap({ conversationId: '7' }));
    TestBed.configureTestingModule({
      imports: [Messages],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { paramMap: params } },
        { provide: MessageApi, useValue: api },
        { provide: Realtime, useValue: realtime },
        { provide: Notifications, useValue: { reload: vi.fn() } },
      ],
    });
    const fixture = TestBed.createComponent(Messages);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const shownMessages = () =>
      [...page.querySelectorAll('[data-testid="message"] p')].map((p) => p.textContent);
    return { fixture, page, api, realtime, params, shownMessages };
  }

  /** Types a text and submits the form. */
  async function send(page: HTMLElement, text: string, whenStable: () => Promise<unknown>) {
    const input = page.querySelector('textarea')!;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await whenStable();
  }

  it('shows the stored history and marks it as read', async () => {
    const { page, api, shownMessages } = await render([
      message(1, 'Hello Anna'),
      message(2, 'Hello Ben', OWN_ID),
    ]);

    expect(shownMessages()).toEqual(['Hello Anna', 'Hello Ben']);
    expect(page.querySelectorAll('.own').length).toBe(1);
    expect(api.markRead).toHaveBeenCalledWith(7);
  });

  it('shows new messages of the open conversation immediately', async () => {
    const { fixture, realtime, shownMessages } = await render([message(1, 'First')]);

    realtime.messages$.next(message(2, 'Second'));
    await fixture.whenStable();

    expect(shownMessages()).toEqual(['First', 'Second']);
  });

  it('counts messages of other conversations as unread', async () => {
    const { fixture, page, realtime, shownMessages } = await render();

    realtime.messages$.next(message(5, 'Hi from Clara', 3, 8));
    await fixture.whenStable();

    expect(shownMessages()).toEqual([]);
    const first = page.querySelector('[data-testid="conversation"]');
    expect(first?.textContent).toContain('Clara Neu');
    expect(first?.querySelector('[data-testid="unread"]')?.textContent).toBe('1');
  });

  it('shows a sent message only once although it also arrives in real time', async () => {
    const { fixture, page, api, realtime, shownMessages } = await render();

    await send(page, 'Hello Ben', () => fixture.whenStable());
    realtime.messages$.next(message(100, 'Hello Ben', OWN_ID));
    await fixture.whenStable();

    expect(api.sendMessage).toHaveBeenCalledWith(7, 'Hello Ben');
    expect(shownMessages()).toEqual(['Hello Ben']);
    expect(page.querySelector('textarea')?.value).toBe('');
  });

  it('keeps the text when sending fails', async () => {
    const { fixture, page, api } = await render();
    api.sendMessage.mockReturnValue(throwError(() => new Error('503')));

    await send(page, 'Hello Ben', () => fixture.whenStable());

    expect(page.querySelector('textarea')?.value).toBe('Hello Ben');
    expect(page.querySelector('[data-testid="error"]')).not.toBeNull();
  });

  it('does not send messages that contain only spaces', async () => {
    const { fixture, page, api } = await render();

    await send(page, '   ', () => fixture.whenStable());

    expect(api.sendMessage).not.toHaveBeenCalled();
  });

  it('loads older messages on request', async () => {
    const fullPage = Array.from({ length: 50 }, (_, i) => message(i + 10, `Message ${i + 10}`));
    const { fixture, page, api, shownMessages } = await render(fullPage);
    api.getMessages.mockReturnValue(of([message(9, 'Older')]));

    page.querySelector<HTMLButtonElement>('.history button')!.click();
    await fixture.whenStable();

    expect(api.getMessages).toHaveBeenLastCalledWith(7, 10);
    expect(shownMessages()[0]).toBe('Older');
    expect(shownMessages().length).toBe(51);
    expect(page.querySelector('.history button')).toBeNull();
  });

  it('loads missed messages after a reconnect', async () => {
    const { fixture, api, realtime, shownMessages } = await render([message(1, 'First')]);
    api.getMessages.mockReturnValue(of([message(1, 'First'), message(2, 'Missed')]));

    realtime.connected$.next();
    await fixture.whenStable();

    expect(shownMessages()).toEqual(['First', 'Missed']);
  });

  it('replaces the history when another conversation is opened', async () => {
    const { fixture, api, params, shownMessages } = await render([message(1, 'From Ben')]);
    api.getMessages.mockReturnValue(of([message(2, 'From Clara', 3, 8)]));

    params.next(convertToParamMap({ conversationId: '8' }));
    await fixture.whenStable();

    expect(shownMessages()).toEqual(['From Clara']);
  });
});
