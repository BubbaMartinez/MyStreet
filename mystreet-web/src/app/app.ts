import { NgOptimizedImage } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './services/auth';
import { CartService } from './services/cart';

@Component({
  imports: [NgOptimizedImage, RouterOutlet, RouterLink, RouterLinkActive],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  auth = inject(AuthService);
  cart = inject(CartService);

  // Con <base href="/">, un enlace a #contenido saldría de la página actual.
  skipToContent(event: Event, content: HTMLElement) {
    event.preventDefault();
    content.focus();
  }
}
