import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { NotificationMenu } from './notification-menu';
import { AppNotification, NotificationType, Notifications } from './notifications';

describe('NotificationMenu', () => {
  /** Opens the menu with one unread notification of the given type and clicks on it. */
  async function openNotification(type: NotificationType) {
    const notification: AppNotification = {
      id: 1,
      type,
      text: 'Some text',
      referenceId: 7,
      read: false,
      createdAt: '2026-12-24T12:00:00Z',
    };
    const markRead = vi.fn();
    TestBed.configureTestingModule({
      imports: [NotificationMenu],
      providers: [
        provideRouter([]),
        {
          provide: Notifications,
          useValue: { items: signal([notification]), unreadCount: signal(1), markRead },
        },
      ],
    });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(NotificationMenu);
    await fixture.whenStable();
    (fixture.nativeElement as HTMLElement).querySelector('button')!.click();
    await fixture.whenStable();

    // Angular Material renders the menu outside of the component
    document.querySelector<HTMLButtonElement>('[data-testid="notification"]')!.click();
    return { navigate, markRead };
  }

  it('opens the conversation of a message', async () => {
    const { navigate, markRead } = await openNotification('MESSAGE');

    expect(markRead).toHaveBeenCalledWith(1);
    expect(navigate).toHaveBeenCalledWith(['/messages', 7]);
  });

  it('opens the contacts page for a contact request', async () => {
    const { navigate } = await openNotification('CONNECTION_REQUEST');

    expect(navigate).toHaveBeenCalledWith(['/contacts']);
  });
});
