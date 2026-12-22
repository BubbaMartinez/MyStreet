import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ProductRequest } from '../models/product';
import { ProductService } from '../services/product';
import { ShoeBox } from '../shoe-box/shoe-box';

const parseSizes = (raw: string): string[] => [
  ...new Set(
    raw
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
  ),
];

const sizesValidator = (control: AbstractControl): ValidationErrors | null =>
  parseSizes(control.value ?? '').length > 0 ? null : { sizes: true };

@Component({
  selector: 'app-product-form',
  imports: [ReactiveFormsModule, RouterLink, ShoeBox],
  templateUrl: './product-form.html',
  styleUrl: './product-form.scss',
})
export class ProductForm implements OnInit {
  private fb = inject(FormBuilder);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private products = inject(ProductService);

  productId: string | null = null;

  loading = signal(false);
  submitting = signal(false);
  error = signal<string | null>(null);
  fieldErrors = signal<string[]>([]);

  form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    brand: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(1000)]],
    price: [0, [Validators.required, Validators.min(0.01)]],
    imageUrl: [''],
    sizes: ['', [sizesValidator]],
    stockQty: [0, [Validators.required, Validators.min(0), Validators.pattern(/^\d+$/)]],
  });

  previewSizes() {
    return parseSizes(this.form.controls.sizes.value);
  }

  ngOnInit() {
    this.productId = this.route.snapshot.paramMap.get('id');
    if (!this.productId) return;

    this.loading.set(true);
    this.products.getById(this.productId).subscribe({
      next: (p) => {
        this.form.patchValue({
          name: p.name,
          brand: p.brand,
          description: p.description ?? '',
          price: p.price,
          imageUrl: p.imageUrl ?? '',
          sizes: p.sizes.join(', '),
          stockQty: p.stockQty,
        });
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el producto');
        this.loading.set(false);
      },
    });
  }

  submit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.fieldErrors.set([]);

    const raw = this.form.getRawValue();
    const request: ProductRequest = {
      name: raw.name.trim(),
      brand: raw.brand.trim(),
      description: raw.description.trim(),
      price: raw.price,
      imageUrl:
        raw.imageUrl.trim() ||
       'https://placehold.co/600x750/ECEEF2/182233/png?text=' + encodeURIComponent(raw.name.trim()),
      sizes: parseSizes(raw.sizes),
      stockQty: raw.stockQty,
    };

    const save$ = this.productId
      ? this.products.update(this.productId, request)
      : this.products.create(request);

    save$.subscribe({
      next: () => this.router.navigate(['/admin'], { queryParams: { saved: 1 } }),
      error: (err: HttpErrorResponse) => {
        if (err.status === 400 && err.error?.fieldErrors) {
          this.fieldErrors.set(
            Object.entries(err.error.fieldErrors).map(([field, msg]) => `${field}: ${msg}`)
          );
          this.error.set('El servidor rechazó algunos datos:');
        } else if (err.status === 403) {
          this.error.set('No tienes permisos para esta acción');
        } else if (err.status === 404) {
          this.error.set('El producto ya no existe');
        } else {
          this.error.set('No se pudo guardar el producto');
        }
        this.submitting.set(false);
      },
    });
  }
}
