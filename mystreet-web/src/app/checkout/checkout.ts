import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { PAYMENT_LABELS, PaymentMethod } from '../models/order';
import { CartService } from '../services/cart';
import { OrderService } from '../services/order';
import { ShoeBox } from '../shoe-box/shoe-box';

@Component({
  selector: 'app-checkout',
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink, ShoeBox],
  templateUrl: './checkout.html',
  styleUrl: './checkout.scss',
})
export class Checkout {
  cart = inject(CartService);
  private orders = inject(OrderService);
  private router = inject(Router);
  private fb = inject(FormBuilder);

  paymentOptions = Object.entries(PAYMENT_LABELS) as [PaymentMethod, string][];

  form = this.fb.nonNullable.group({
    paymentMethod: ['CASH_ON_DELIVERY' as PaymentMethod],
  });

  submitting = signal(false);
  error = signal<string | null>(null);

  placeOrder() {
    if (this.cart.cartItems().length === 0 || this.submitting()) return;
    this.submitting.set(true);
    this.error.set(null);

    this.orders
      .create({
        paymentMethod: this.form.getRawValue().paymentMethod,
        items: this.cart.cartItems().map((i) => ({
          productId: i.productId,
          size: i.size,
          quantity: i.quantity,
        })),
      })
      .subscribe({
        next: (order) => {
          this.cart.clear();
          this.router.navigate(['/orders', order.id], { queryParams: { placed: 1 } });
        },
        error: (err: HttpErrorResponse) => {
          this.error.set(this.messageFor(err));
          this.submitting.set(false);
        },
      });
  }

  private messageFor(err: HttpErrorResponse): string {
    switch (err.status) {
      case 409:
        return 'Uno de los productos ya no tiene stock suficiente.';
      case 404:
        return 'Uno de los productos ya no está disponible.';
      case 400:
        return 'Hay un problema con la talla o la cantidad de algún producto.';
      default:
        return 'No se pudo crear el pedido. Inténtalo de nuevo.';
    }
  }
}
