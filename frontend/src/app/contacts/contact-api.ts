import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

/** Public data of another user. */
export interface Person {
  id: number;
  firstName: string;
  lastName: string;
}

/** Contact or contact request from the view of the logged-in user. */
export interface Contact {
  id: number;
  /** The other user. */
  person: Person;
  status: 'PENDING' | 'ACCEPTED';
  /** True if the logged-in user received the request. */
  incoming: boolean;
  /** Null until the request is accepted. */
  conversationId: number | null;
}

/** Access to the user search and the contacts in the backend. */
@Injectable({ providedIn: 'root' })
export class ContactApi {
  private readonly http = inject(HttpClient);

  /** Finds other users by name. */
  searchPeople(query: string): Observable<Person[]> {
    return this.http.get<Person[]>('/api/users', { params: { query } });
  }

  /** Loads accepted contacts and open requests in both directions. */
  getContacts(): Observable<Contact[]> {
    return this.http.get<Contact[]>('/api/contacts');
  }

  sendRequest(userId: number): Observable<Contact> {
    return this.http.post<Contact>('/api/contacts', { userId });
  }

  acceptRequest(contactId: number): Observable<Contact> {
    return this.http.post<Contact>(`/api/contacts/${contactId}/accept`, null);
  }

  /** Declines a received request or withdraws a sent one. */
  deleteRequest(contactId: number): Observable<void> {
    return this.http.delete<void>(`/api/contacts/${contactId}`);
  }
}
