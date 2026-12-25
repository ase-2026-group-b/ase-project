import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Person } from '../contacts/contact-api';

/** Number of messages the backend returns per page of the history. */
export const MESSAGE_PAGE_SIZE = 50;

export interface Message {
  id: number;
  conversationId: number;
  senderId: number;
  content: string;
  /** ISO-8601 date. */
  createdAt: string;
}

export interface Conversation {
  id: number;
  /** Everybody in the conversation except the logged-in user. */
  otherParticipants: Person[];
  /** Null if nothing has been written yet. */
  lastMessage: Message | null;
  unreadCount: number;
}

/** Access to the private conversations in the backend. */
@Injectable({ providedIn: 'root' })
export class MessageApi {
  private readonly http = inject(HttpClient);

  getConversations(): Observable<Conversation[]> {
    return this.http.get<Conversation[]>('/api/conversations');
  }

  /** Loads the newest page of the history, or the page before the given message id. */
  getMessages(conversationId: number, before?: number): Observable<Message[]> {
    const params: Record<string, number> = before === undefined ? {} : { before };
    return this.http.get<Message[]>(`/api/conversations/${conversationId}/messages`, { params });
  }

  sendMessage(conversationId: number, content: string): Observable<Message> {
    return this.http.post<Message>(`/api/conversations/${conversationId}/messages`, { content });
  }

  markRead(conversationId: number): Observable<void> {
    return this.http.post<void>(`/api/conversations/${conversationId}/read`, null);
  }
}
