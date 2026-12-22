# Scripts de base de datos (PostgreSQL)

| Archivo | Contenido |
|---|---|
| `00_create_database.sql` | Crea la base `mystreet`. |
| `01_schema.sql` | Tablas, claves, restricciones e índices. |
| `02_seed.sql` | Administrador de desarrollo y 8 sneakers con sus tallas. |

Solo hacen falta con el perfil `prod` (PostgreSQL 13 o superior). En `dev`, H2 crea el esquema y `DataSeeder` carga los datos al arrancar.

## Ejecución

Desde la raíz del repositorio:

```powershell
psql -U postgres -d postgres -v ON_ERROR_STOP=1 -f database/00_create_database.sql
psql -U postgres -d mystreet -v ON_ERROR_STOP=1 -f database/01_schema.sql
psql -U postgres -d mystreet -v ON_ERROR_STOP=1 -f database/02_seed.sql
```

También pueden abrirse en el Query Tool de pgAdmin, en ese orden: el primero conectado a `postgres` y los otros dos a `mystreet`.

`01_schema.sql` y `02_seed.sql` pueden repetirse sin duplicar datos. El seed sigue las mismas reglas que `DataSeeder.java`, así que el backend no vuelve a insertar nada si los scripts ya se ejecutaron. Si cambias el catálogo inicial, actualiza ambos.

## Modelo

- `users` 1 a N `orders`
- `orders` 1 a N `order_items`
- `products` 1 a N `order_items`
- `products` 1 a N `product_sizes`

> **Solo para desarrollo:** el seed crea `admin@mystreet.com` / `Admin123!`. Cambia esa contraseña antes de cualquier despliegue.

## Comprobación

```sql
SELECT p.brand, p.name, p.price, p.stock_qty,
       string_agg(s.size_label, ', ' ORDER BY s.size_label::int) AS tallas
FROM products p JOIN product_sizes s ON s.product_id = p.id
GROUP BY p.id ORDER BY p.brand, p.name;
```

Debe devolver 8 filas.
