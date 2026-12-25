import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterOutlet } from '@angular/router';
import { Auth } from './auth/auth';
import { PingService } from './core/ping.service';
import { NotificationMenu } from './notifications/notification-menu';

@Component({
  imports: [RouterLink, RouterOutlet, MatButtonModule, MatToolbarModule, NotificationMenu],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  /** Controls whether the navigation and the notification menu are shown. */
  protected readonly loggedIn = inject(Auth).loggedIn;
  protected readonly backendStatus = toSignal(inject(PingService).checkBackend());
}
