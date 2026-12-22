import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Product } from '../../models/product';
import { ProductService } from '../../services/product';
import { boxColor } from '../../shoe-box/box-color';
import { ShoeBox } from '../../shoe-box/shoe-box';

/** Minúsculas y sin acentos, para que la búsqueda no dependa de cómo se escriba. */
const normalize = (text: string) =>
  text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase();

@Component({
  selector: 'app-product-list',
  imports: [RouterLink, ShoeBox],
  templateUrl: './product-list.html',
})
export class ProductList implements OnInit {
  private productService = inject(ProductService);

  products = signal<Product[]>([]); // catálogo completo
  loading = signal(true);
  error = signal<string | null>(null);

  query = signal('');
  selectedBrands = signal<string[]>([]); // marcas elegidas (vacío = todas)
  selectedSize = signal(''); // talla elegida ('' = todas)

  brands = computed(() => [...new Set(this.products().map((p) => p.brand))].sort());
  sizes = computed(() =>
    [...new Set(this.products().flatMap((p) => p.sizes))].sort((a, b) => Number(a) - Number(b))
  );

  /**
   * Se filtra en el navegador: el catálogo llega completo en una sola petición
   * y la API solo admite una marca por consulta.
   */
  visible = computed(() => {
    const terms = normalize(this.query()).split(/\s+/).filter(Boolean);
    const brands = this.selectedBrands();
    const size = this.selectedSize();

    return this.products().filter((p) => {
      const text = normalize(`${p.brand} ${p.name}`);
      return (
        (brands.length === 0 || brands.includes(p.brand)) &&
        (!size || p.sizes.includes(size)) &&
        terms.every((term) => text.includes(term))
      );
    });
  });

  boxColor = boxColor;

  ngOnInit() {
    this.load();
  }

  load() {
    this.loading.set(true);
    this.error.set(null);

    this.productService.getAll().subscribe({
      next: (data) => {
        this.products.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el catálogo. Comprueba que la API esté en marcha.');
        this.loading.set(false);
      },
    });
  }

  onSearch(event: Event) {
    this.query.set((event.target as HTMLInputElement).value);
  }

  toggleBrand(brand: string) {
    this.selectedBrands.update((list) =>
      list.includes(brand) ? list.filter((b) => b !== brand) : [...list, brand]
    );
  }

  clearFilters() {
    this.query.set('');
    this.selectedBrands.set([]);
    this.selectedSize.set('');
  }
}
