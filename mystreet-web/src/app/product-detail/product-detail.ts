import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Product } from '../models/product';
import { ProductService } from '../services/product';
import { CartService } from '../services/cart';
import { boxColor } from '../shoe-box/box-color';
import { ShoeBox } from '../shoe-box/shoe-box';

@Component({
  selector: 'app-product-detail',
  imports: [CurrencyPipe, RouterLink, ShoeBox],
  templateUrl: './product-detail.html',
  styleUrl: './product-detail.scss',
})
export class ProductDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private productService = inject(ProductService);

  product = signal<Product | null>(null);
  loading = signal(true);
  error = signal<string | null>(null);

  private cart = inject(CartService);

  selectedSize = signal('');
  quantity = signal(1);
  added = signal(false);

  boxColor = boxColor;

  onSizeChange(size: string) {
    this.selectedSize.set(size);
    this.added.set(false);
  }

  changeQuantity(delta: number, max: number) {
    this.quantity.update((q) => Math.min(Math.max(1, q + delta), max));
    this.added.set(false);
  }

  addToCart(product: Product) {
    if (!this.selectedSize()) return;
    this.cart.add(product, this.selectedSize(), this.quantity());
    this.added.set(true);
  }

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.error.set('Producto no encontrado');
      this.loading.set(false);
      return;
    }

    this.productService.getById(id).subscribe({
      next: (data) => {
        this.product.set(data);
        // Conserva la talla con la que se venía filtrando el catálogo.
        const talla = this.route.snapshot.queryParamMap.get('talla');
        if (talla && data.sizes.includes(talla)) this.selectedSize.set(talla);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(
          err.status === 404 ? 'Producto no encontrado' : 'No se pudo cargar el producto'
        );
        this.loading.set(false);
      },
    });
  }
}
