import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CartService } from '../services/cart';
import { ShoeBox } from '../shoe-box/shoe-box';

@Component({
  selector: 'app-cart',
  imports: [CurrencyPipe, RouterLink, ShoeBox],
  templateUrl: './cart.html',
  styleUrl: './cart.scss',
})
export class Cart {
  cart = inject(CartService);
}
