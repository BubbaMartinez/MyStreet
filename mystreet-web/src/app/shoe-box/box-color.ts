/** Colores de cartón disponibles. Son propios de MyStreeT, no los de cada marca. */
const BOX_COLORS = [
  '#6d3a63', // ciruela
  '#c99f6e', // kraft
  '#f3a9bd', // rosa
  '#2f4cff', // cobalto
  '#9acaea', // cielo
  '#e8573a', // tomate
  '#f6c945', // mantequilla
  '#8fd1b4', // menta
];

/**
 * Asigna siempre el mismo color a la misma marca, también a las que se creen
 * después desde el panel. Con más de 8 marcas, los colores se repiten.
 */
export function boxColor(brand: string): string {
  const key = brand.trim().toLowerCase();
  const hash = [...key].reduce((acc, char) => (acc * 517 + char.charCodeAt(0)) % 9973, 7);
  return BOX_COLORS[hash % BOX_COLORS.length];
}
