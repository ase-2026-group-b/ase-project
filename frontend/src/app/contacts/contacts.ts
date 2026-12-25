import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { RouterLink } from '@angular/router';
import { Observable, catchError, debounceTime, filter, merge, of, switchMap } from 'rxjs';
import { Realtime } from '../realtime/realtime';
import { Contact, ContactApi, Person } from './contact-api';

/** Page for finding people, answering contact requests and opening chats with contacts. */
@Component({
  selector: 'app-contacts',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './contacts.html',
  styleUrl: './contacts.scss',
})
export class Contacts {
  private readonly api = inject(ContactApi);

  protected readonly search = new FormControl('', { nonNullable: true });
  protected readonly errorMessage = signal('');
  private readonly contacts = signal<Contact[]>([]);
  private readonly searchResults = signal<Person[]>([]);

  // The three sections of the page
  protected readonly received = computed(() =>
    this.contacts().filter((contact) => contact.status === 'PENDING' && contact.incoming),
  );
  protected readonly sent = computed(() =>
    this.contacts().filter((contact) => contact.status === 'PENDING' && !contact.incoming),
  );
  protected readonly accepted = computed(() =>
    this.contacts().filter((contact) => contact.status === 'ACCEPTED'),
  );

  /** People who are already listed in one of the sections cannot be requested again. */
  protected readonly newPeople = computed(() => {
    const knownIds = new Set(this.contacts().map((contact) => contact.person.id));
    return this.searchResults().filter((person) => !knownIds.has(person.id));
  });

  constructor() {
    const realtime = inject(Realtime);
    this.load();

    // Keep the page up to date when the other user sends or accepts a request
    const contactChanges$ = realtime.notifications$.pipe(
      filter(({ type }) => type === 'CONNECTION_REQUEST' || type === 'CONNECTION_ACCEPTED'),
    );
    merge(contactChanges$, realtime.connected$)
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.load());

    // Search while typing; switchMap drops the results of outdated queries
    this.search.valueChanges
      .pipe(
        debounceTime(300),
        switchMap((query) =>
          query.trim().length < 2
            ? of<Person[]>([])
            : this.api.searchPeople(query.trim()).pipe(catchError(() => of<Person[]>([]))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((people) => this.searchResults.set(people));
  }

  protected sendRequest(person: Person): void {
    this.run(this.api.sendRequest(person.id));
  }

  protected accept(contact: Contact): void {
    this.run(this.api.acceptRequest(contact.id));
  }

  /** Used for declining received requests and for withdrawing sent ones. */
  protected remove(contact: Contact): void {
    this.run(this.api.deleteRequest(contact.id));
  }

  /** Executes an action and reloads in any case, because a failure usually means outdated data. */
  private run(action: Observable<unknown>): void {
    this.errorMessage.set('');
    action.subscribe({
      next: () => this.load(),
      error: () => {
        this.errorMessage.set('This action is not possible any more');
        this.load();
      },
    });
  }

  private load(): void {
    this.api.getContacts().subscribe({
      next: (contacts) => this.contacts.set(contacts),
      error: () => this.errorMessage.set('Contacts could not be loaded'),
    });
  }
}
