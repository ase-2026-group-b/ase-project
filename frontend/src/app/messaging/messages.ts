import { DatePipe } from '@angular/common';
import {
  Component,
  ElementRef,
  afterRenderEffect,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EMPTY, Subject, catchError, filter, switchMap } from 'rxjs';
import { Notifications } from '../notifications/notifications';
import { Realtime } from '../realtime/realtime';
import { Conversation, MESSAGE_PAGE_SIZE, Message, MessageApi } from './message-api';

/** Chat page: list of conversations and the history of the selected one. */
@Component({
  selector: 'app-messages',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './messages.html',
  styleUrl: './messages.scss',
})
export class Messages {
  private readonly api = inject(MessageApi);
  private readonly notifications = inject(Notifications);
  private readonly reloadConversations$ = new Subject<void>();
  private readonly reloadMessages$ = new Subject<void>();

  protected readonly conversations = signal<Conversation[]>([]);
  protected readonly messages = signal<Message[]>([]);
  /** Id from the URL, null if no conversation is selected. */
  protected readonly selectedId = signal<number | null>(null);
  /** True if there may be older messages that are not loaded yet. */
  protected readonly hasOlder = signal(false);
  protected readonly sending = signal(false);
  protected readonly errorMessage = signal('');
  protected readonly draft = new FormControl('', {
    nonNullable: true,
    validators: Validators.maxLength(4000),
  });

  protected readonly selected = computed(() =>
    this.conversations().find((conversation) => conversation.id === this.selectedId()),
  );

  private readonly history = viewChild<ElementRef<HTMLElement>>('history');
  private readonly newestMessageId = computed(() => this.messages().at(-1)?.id);

  constructor() {
    const realtime = inject(Realtime);
    this.setUpLoading();

    // The URL decides which conversation is open
    inject(ActivatedRoute)
      .paramMap.pipe(takeUntilDestroyed())
      .subscribe((params) => {
        const id = params.get('conversationId');
        this.open(id === null ? null : Number(id));
      });
    this.reloadConversations$.next();

    realtime.messages$.pipe(takeUntilDestroyed()).subscribe((message) => this.receive(message));

    // Load what was missed while offline
    realtime.connected$.pipe(takeUntilDestroyed()).subscribe(() => {
      this.reloadConversations$.next();
      this.reloadMessages$.next();
    });

    // An accepted request creates a new conversation
    realtime.notifications$
      .pipe(
        filter(({ type }) => type === 'CONNECTION_ACCEPTED'),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.reloadConversations$.next());

    // Scroll down for new messages, but not when older ones are added at the top
    afterRenderEffect(() => {
      this.newestMessageId();
      const element = this.history()?.nativeElement;
      if (element) {
        element.scrollTop = element.scrollHeight;
      }
    });
  }

  /** Names of all other participants, e.g. as the title of the chat. */
  protected title(conversation: Conversation): string {
    return conversation.otherParticipants
      .map((person) => `${person.firstName} ${person.lastName}`)
      .join(', ');
  }

  /** Own messages are all messages that were not written by another participant. */
  protected isOwn(message: Message, conversation: Conversation): boolean {
    return !conversation.otherParticipants.some((person) => person.id === message.senderId);
  }

  /** Name of the sender, needed when a conversation has more than two participants. */
  protected senderName(message: Message, conversation: Conversation): string {
    const sender = conversation.otherParticipants.find((person) => person.id === message.senderId);
    return sender ? `${sender.firstName} ${sender.lastName}` : 'You';
  }

  /** An empty draft is not a form error, otherwise the field would turn red after sending. */
  protected canSend(): boolean {
    return this.draft.valid && this.draft.value.trim() !== '' && !this.sending();
  }

  /** Sends the draft; it is kept if sending fails, so the user can try again. */
  protected send(): void {
    const conversationId = this.selectedId();
    if (conversationId === null || !this.canSend()) {
      return;
    }

    this.sending.set(true);
    this.errorMessage.set('');
    const content = this.draft.value;
    this.api.sendMessage(conversationId, content).subscribe({
      next: (message) => {
        this.sending.set(false);
        // Do not delete text that was typed in the meantime
        if (this.selectedId() === conversationId && this.draft.value === content) {
          this.draft.reset();
        }
        this.receive(message);
      },
      error: () => {
        this.sending.set(false);
        this.errorMessage.set('The message could not be sent, please try again');
      },
    });
  }

  /** Enter sends the message, Shift+Enter starts a new line. */
  protected onEnter(event: Event): void {
    const { shiftKey, isComposing } = event as KeyboardEvent;
    // Enter also confirms a suggestion of an input method (e.g. Japanese), which must not send
    if (!shiftKey && !isComposing) {
      event.preventDefault();
      this.send();
    }
  }

  protected loadOlder(): void {
    const conversationId = this.selectedId();
    const oldest = this.messages().at(0);
    if (conversationId === null || !oldest) {
      return;
    }

    this.api.getMessages(conversationId, oldest.id).subscribe({
      next: (page) => {
        // Ignore the answer if another conversation was opened in the meantime
        if (this.selectedId() === conversationId) {
          this.messages.update((current) => mergeMessages(page, current));
          this.hasOlder.set(page.length === MESSAGE_PAGE_SIZE);
        }
      },
      error: () => this.errorMessage.set('Older messages could not be loaded'),
    });
  }

  /** Defines how data is loaded; switchMap ignores answers to outdated requests. */
  private setUpLoading(): void {
    this.reloadConversations$
      .pipe(
        switchMap(() =>
          this.api.getConversations().pipe(
            catchError(() => {
              this.errorMessage.set('Conversations could not be loaded');
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((conversations) => this.conversations.set(conversations));

    this.reloadMessages$
      .pipe(
        switchMap(() => {
          const conversationId = this.selectedId();
          if (conversationId === null) {
            return EMPTY;
          }
          return this.api.getMessages(conversationId).pipe(
            catchError(() => {
              this.errorMessage.set('Messages could not be loaded');
              return EMPTY;
            }),
          );
        }),
        takeUntilDestroyed(),
      )
      .subscribe((page) => this.showNewestPage(page));
  }

  /** Switches to another conversation and loads its stored history. */
  private open(conversationId: number | null): void {
    this.selectedId.set(conversationId);
    this.messages.set([]);
    this.hasOlder.set(false);
    this.errorMessage.set('');
    this.draft.reset();
    this.reloadMessages$.next();
  }

  /** Shows the loaded page and keeps live messages that arrived while it was loading. */
  private showNewestPage(page: Message[]): void {
    const newestId = page.at(-1)?.id ?? 0;
    this.messages.update((current) =>
      mergeMessages(
        page,
        current.filter((message) => message.id > newestId),
      ),
    );
    this.hasOlder.set(page.length === MESSAGE_PAGE_SIZE);
    this.markRead();
  }

  /** Handles a message from the real-time connection or the answer to an own request. */
  private receive(message: Message): void {
    const conversation = this.conversations().find(({ id }) => id === message.conversationId);
    const isOpen = message.conversationId === this.selectedId();
    if (isOpen) {
      this.messages.update((current) => mergeMessages(current, [message]));
    }

    if (!conversation) {
      this.reloadConversations$.next();
    } else if (message.id > (conversation.lastMessage?.id ?? 0)) {
      // Own messages arrive twice (answer and real-time connection), only the first one counts
      const isUnread = !isOpen && !this.isOwn(message, conversation);
      const updated: Conversation = {
        ...conversation,
        lastMessage: message,
        unreadCount: conversation.unreadCount + (isUnread ? 1 : 0),
      };
      // The most recently used conversation is shown first
      this.conversations.update((all) => [updated, ...all.filter(({ id }) => id !== updated.id)]);
    }

    if (isOpen && !(conversation && this.isOwn(message, conversation))) {
      this.markRead();
    }
  }

  /** Tells the backend that the open conversation was read and updates both counters. */
  private markRead(): void {
    const conversationId = this.selectedId();
    if (conversationId === null) {
      return;
    }
    this.api.markRead(conversationId).subscribe({
      next: () => {
        this.conversations.update((all) =>
          all.map((item) => (item.id === conversationId ? { ...item, unreadCount: 0 } : item)),
        );
        this.notifications.reload();
      },
      // Not critical: the messages just stay unread until the conversation is opened again
      error: () => undefined,
    });
  }
}

/** Combines two lists without duplicates, ordered by id and therefore by time. */
function mergeMessages(first: Message[], second: Message[]): Message[] {
  const byId = new Map([...first, ...second].map((message) => [message.id, message]));
  return [...byId.values()].sort((a, b) => a.id - b.id);
}
