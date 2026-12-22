import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Order, PAYMENT_LABELS, STATUS_LABELS } from '../models/order';
import { OrderService } from '../services/order';

@Component({
  selector: 'app-orders',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './orders.html',
  styleUrl: './orders.scss',
})
export class Orders implements OnInit {
  private orderService = inject(OrderService);

  orders = signal<Order[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);
  paymentLabels = PAYMENT_LABELS;
  statusLabels = STATUS_LABELS;

  ngOnInit() {
    this.orderService.mine().subscribe({
      next: (data) => {
        this.orders.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudieron cargar tus pedidos');
        this.loading.set(false);
      },
    });
  }
}
