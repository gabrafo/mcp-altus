import { Component, OnInit, ViewChild, ElementRef, AfterViewChecked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ChatService, Message } from '../../services/chat';

@Component({
  selector: 'app-chat',
  imports: [CommonModule, FormsModule],
  templateUrl: './chat.html',
  styleUrl: './chat.css'
})
export class ChatComponent implements OnInit, AfterViewChecked {
  @ViewChild('messagesContainer') private messagesContainer!: ElementRef;
  
  messages: Message[] = [];
  newMessage = '';
  loading = false;
  private shouldScrollToBottom = false;

  constructor(
    private chatService: ChatService
  ) {}

  ngOnInit(): void {
    this.loadConversation();
  }

  ngAfterViewChecked(): void {
    if (this.shouldScrollToBottom) {
      this.scrollToBottom();
      this.shouldScrollToBottom = false;
    }
  }

  loadConversation(): void {
    const userId = this.chatService.getUserId();
    
    // Se não tem userId, não há conversa anterior
    if (!userId) {
      return;
    }

    this.chatService.getConversation(userId).subscribe({
      next: (conversation) => {
        if (conversation && conversation.messages) {
          this.messages = conversation.messages;
          this.shouldScrollToBottom = true;
        }
      },
      error: (error) => {
        console.log('Nenhuma conversa anterior', error);
      }
    });
  }

  sendMessage(): void {
    if (!this.newMessage.trim() || this.loading) {
      return;
    }

    const userMessage = this.newMessage.trim();
    this.newMessage = '';
    
    this.messages.push({
      from: 'USER',
      text: userMessage,
      timestamp: new Date().toISOString()
    });
    
    this.shouldScrollToBottom = true;
    this.loading = true;

    this.chatService.sendMessage(userMessage).subscribe({
      next: (conversation) => {
        this.messages = conversation.messages;
        this.shouldScrollToBottom = true;
        this.loading = false;
      },
      error: (error) => {
        console.error('Erro ao enviar mensagem:', error);
        this.messages.push({
          from: 'ASSISTANT',
          text: 'Desculpe, ocorreu um erro. Tente novamente.',
          timestamp: new Date().toISOString()
        });
        this.shouldScrollToBottom = true;
        this.loading = false;
      }
    });
  }

  handleKeyPress(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.sendMessage();
    }
  }


  private scrollToBottom(): void {
    try {
      this.messagesContainer.nativeElement.scrollTop = 
        this.messagesContainer.nativeElement.scrollHeight;
    } catch (err) {
      console.error('Erro ao fazer scroll:', err);
    }
  }
}
