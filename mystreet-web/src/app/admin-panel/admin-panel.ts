import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Product } from '../models/product';
import { ProductService } from '../services/product';
import { boxColor } from '../shoe-box/box-color';

@Component({
  selector: 'app-admin-panel',
  imports: [CurrencyPipe, RouterLink],
  templateUrl: './admin-panel.html',
  styleUrl: './admin-panel.scss',
})
export class AdminPanel implements OnInit {
  private productService = inject(ProductService);
  private route = inject(ActivatedRoute);

  products = signal<Product[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);
  message = signal<string | null>(null);
  boxColor = boxColor;

  ngOnInit() {
    if (this.route.snapshot.queryParamMap.has('saved')) {
      this.message.set('Producto guardado');
    }
    this.load();
  }

  load() {
    this.loading.set(true);
    this.productService.getAll().subscribe({
      next: (data) => {
        this.products.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el catálogo');
        this.loading.set(false);
      },
    });
  }

  remove(product: Product) {
    if (!confirm(`¿Eliminar "${product.name}"? Esta acción no se puede deshacer.`)) {
      return;
    }
    this.error.set(null);
    this.message.set(null);

    this.productService.delete(product.id).subscribe({
      next: () => {
        this.message.set(`"${product.name}" eliminado`);
        this.load();
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(
          err.status === 409
            ? 'No se puede eliminar: el producto ya forma parte de pedidos. Puedes poner su stock en 0.'
            : 'No se pudo eliminar el producto'
        );
      },
    });
  }
}
