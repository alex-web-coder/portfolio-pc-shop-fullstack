import { Component, ElementRef, effect, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ChatMessage, ChatService, MAX_QUESTION_LENGTH } from '../../services/chat.service';
import { TranslationService } from '../../services/translation.service';
import { TranslationKey } from '../../services/translations.data';
import { ChatTextPart, parseChatText } from '../../utils/chat-text';

/**
 * The shopping assistant: a floating button that expands into a chat window. The
 * header's "AI assistant" menu item opens the same window through ChatService.
 */
@Component({
  imports: [FormsModule, RouterLink, MatButtonModule, MatIconModule],
  selector: 'app-chat-panel',
  styleUrl: './chat-panel.component.scss',
  templateUrl: './chat-panel.component.html',
})
export class ChatPanel {
  protected readonly chat = inject(ChatService);
  protected readonly i18n = inject(TranslationService);

  protected readonly maxLength = MAX_QUESTION_LENGTH;
  protected readonly suggestions: TranslationKey[] = ['chat.suggestion1', 'chat.suggestion2', 'chat.suggestion3'];
  protected readonly question = signal('');

  private readonly messageList = viewChild<ElementRef<HTMLElement>>('messageList');
  private readonly input = viewChild<ElementRef<HTMLTextAreaElement>>('input');

  constructor() {
    // Keep the newest text in view while an answer streams in.
    effect(() => {
      this.chat.messages();
      this.chat.error();
      const list = this.messageList()?.nativeElement;
      if (list) setTimeout(() => (list.scrollTop = list.scrollHeight));
    });
    effect(() => {
      if (this.chat.isOpen()) setTimeout(() => this.input()?.nativeElement.focus());
    });
  }

  protected parts(message: ChatMessage): ChatTextPart[] {
    return message.role === 'assistant' ? parseChatText(message.content) : [{ text: message.content }];
  }

  /** True while the answer has no text yet, i.e. the model is still calling tools. */
  protected isThinking(): boolean {
    const messages = this.chat.messages();
    return this.chat.isAnswering() && messages[messages.length - 1]?.content === '';
  }

  protected ask(question: string): void {
    this.question.set('');
    void this.chat.send(question);
  }

  /** Enter sends, Shift+Enter starts a new line. */
  protected onEnter(event: Event): void {
    if ((event as KeyboardEvent).shiftKey) return;
    event.preventDefault();
    this.ask(this.question());
  }
}
