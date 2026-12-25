import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { Router } from '@angular/router';
import { AppNotification, Notifications } from './notifications';

/** Bell in the toolbar with the number of unread notifications and a menu that lists them. */
@Component({
  selector: 'app-notification-menu',
  imports: [DatePipe, MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
  templateUrl: './notification-menu.html',
  styleUrl: './notification-menu.scss',
})
export class NotificationMenu {
  protected readonly notifications = inject(Notifications);
  private readonly router = inject(Router);

  /** Marks the notification as read and opens the page it is about. */
  protected open(notification: AppNotification): void {
    if (!notification.read) {
      this.notifications.markRead(notification.id);
    }

    switch (notification.type) {
      case 'MESSAGE':
        void this.router.navigate(['/messages', notification.referenceId]);
        break;
      case 'CONNECTION_REQUEST':
      case 'CONNECTION_ACCEPTED':
        void this.router.navigate(['/contacts']);
        break;
      case 'APPLICATION_STATUS_CHANGED':
        // There is no application page yet; link it here when the application feature is added
        break;
    }
  }
}
