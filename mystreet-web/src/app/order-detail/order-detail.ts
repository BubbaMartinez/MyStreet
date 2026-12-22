import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Order, PAYMENT_LABELS, STATUS_LABELS } from '../models/order';
import { OrderService } from '../services/order';

@Component({
  selector: 'app-order-detail',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './order-detail.html',
  styleUrl: './order-detail.scss',
})
export class OrderDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private orders = inject(OrderService);

  order = signal<Order | null>(null);
  loading = signal(true);
  error = signal<string | null>(null);
  justPlaced = signal(false);
  paymentLabels = PAYMENT_LABELS;
  statusLabels = STATUS_LABELS;

  ngOnInit() {
    this.justPlaced.set(this.route.snapshot.queryParamMap.has('placed'));

    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.error.set('Pedido no encontrado');
      this.loading.set(false);
      return;
    }

    this.orders.getById(id).subscribe({
      next: (order) => {
        this.order.set(order);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(
          err.status === 404 ? 'Pedido no encontrado' : 'No se pudo cargar el pedido'
        );
        this.loading.set(false);
      },
    });
  }
}
