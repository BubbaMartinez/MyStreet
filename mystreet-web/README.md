# MyStreeT: frontend

Aplicación Angular 22 de MyStreeT. La descripción completa del proyecto, la API y las decisiones de diseño están en el [README principal](../README.md).

## Puesta en marcha

Necesita el backend en `http://localhost:8080` (la URL se configura en `src/environments/`).

```bash
npm install
npm start
```

La aplicación queda en `http://localhost:4200`.

## Comandos

| Comando | Qué hace |
|---|---|
| `npm start` | Servidor de desarrollo con recarga automática. |
| `npm run build` | Compilación de producción en `dist/`. |
| `npm run lint` | Análisis estático con ESLint. |
| `npm test` | Pruebas con Vitest. Todavía no compilan; ver la sección 7 del README principal. |

## Dónde cambiar el diseño

| Qué | Dónde |
|---|---|
| Colores, tipografías y medidas comunes | Variables al inicio de `src/styles.scss` |
| Colores de las cajas por marca | `src/app/shoe-box/box-color.ts` |
| Caja y etiqueta de producto | `src/app/shoe-box/` |
| Logo e icono de la pestaña | `public/logo.webp` y `public/favicon.ico` |
