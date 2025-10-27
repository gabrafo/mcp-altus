import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { tap, map } from 'rxjs/operators';

export interface Message {
  from: 'USER' | 'ASSISTANT';
  text: string;
  timestamp: string;
}

export interface Conversation {
  id: string;
  userId: string;
  messages: Message[];
}

@Injectable({
  providedIn: 'root'
})
export class ChatService {
  private readonly apiUrl = 'http://localhost:8080/api/conversations';
  private readonly USER_ID_KEY = 'chatUserId';
  private readonly USER_ID_HEADER = 'X-User-Id';

  constructor(private http: HttpClient) {}

  sendMessage(message: string): Observable<Conversation> {
    const userId = this.getUserId();
    
    // Se tem userId no localStorage, envia no header
    const headers = userId 
      ? new HttpHeaders({ [this.USER_ID_HEADER]: userId })
      : new HttpHeaders();

    return this.http.post<Conversation>(this.apiUrl, {
      messageHistory: [
        {
          text: message,
          timestamp: new Date().toISOString()
        }
      ]
    }, { 
      headers,
      observe: 'response'
    }).pipe(
      tap((response: HttpResponse<Conversation>) => {
        // Captura o userId do header de resposta (primeira mensagem)
        const userIdFromResponse = response.headers.get(this.USER_ID_HEADER);
        if (userIdFromResponse && !userId) {
          this.saveUserId(userIdFromResponse);
        }
      }),
      map((response: HttpResponse<Conversation>) => response.body!)
    );
  }

  getConversation(userId: string): Observable<Conversation> {
    return this.http.get<Conversation>(`${this.apiUrl}/${userId}`);
  }

  getUserId(): string | null {
    return localStorage.getItem(this.USER_ID_KEY);
  }

  private saveUserId(userId: string): void {
    localStorage.setItem(this.USER_ID_KEY, userId);
  }

  clearUserId(): void {
    localStorage.removeItem(this.USER_ID_KEY);
  }
}
