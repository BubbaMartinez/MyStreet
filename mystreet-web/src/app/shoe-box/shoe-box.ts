import { CurrencyPipe } from '@angular/common';
import { Component, computed, input, linkedSignal } from '@angular/core';
import { boxColor } from './box-color';

/**
 * Caja de zapatillas con su etiqueta: la pieza visual que identifica a cada producto.
 * Si el producto tiene foto, se muestra en la cara de la caja; si no la tiene (o falla
 * al cargar), queda el cartón del color de la marca.
 */
@Component({
  selector: 'app-shoe-box',
  imports: [CurrencyPipe],
  templateUrl: './shoe-box.html',
  styleUrl: './shoe-box.scss',
  host: {
    '[style.--box]': 'color()',
    '[class.mini]': 'mini()',
    '[class.open]': 'open()',
    '[class.sold-out]': 'stockQty() === 0',
  },
})
export class ShoeBox {
  brand = input.required<string>();
  name = input('');
  imageUrl = input('');
  price = input<number | null>(null);
  sizes = input<string[]>([]);
  /** Talla elegida: se marca en la tira de tallas o se imprime en grande. */
  size = input('');
  /** Imprime la talla elegida en grande, como en la etiqueta de una caja real. */
  printSize = input(false);
  stockQty = input<number | null>(null);
  /** Versión reducida para listas: solo cartón y talla. */
  mini = input(false);
  /** Tapa levantada. */
  open = input(false);

  color = computed(() => boxColor(this.brand()));

  /** URL de la foto; las de placehold.co son relleno y no cuentan como foto. */
  photo = linkedSignal(() => {
    const url = this.imageUrl()?.trim() ?? '';
    return url.startsWith('https://placehold.co/') ? '' : url;
  });
}
