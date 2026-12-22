# MyStreeT (Foundation) — Sneaker Shopping Web Application

> **Versión de entrega:** `v1.0.1`. Los tres sprints están completados y la interfaz tiene su diseño final (ver secciones 3.10 y 8). Esta versión añade a `v1.0.0` los scripts de base de datos para PostgreSQL (carpeta `database/`).
> Los hitos anteriores se conservan en las etiquetas `sprint-2`, `sprint-3` y `v1.0.0`.

## 1. Descripción del proyecto

MyStreeT es una aplicación web full-stack de tienda de sneakers que demuestra fundamentos sólidos de desarrollo web: catálogo de productos con búsqueda y filtros, detalle de producto, carrito de compras persistente, flujo de checkout con pago simulado y un panel administrativo sencillo para la gestión del catálogo (CRUD).

**Alcance deliberadamente simple (Foundation):**

- Sin pasarelas de pago reales: se usa pago simulado ("Cash on Delivery" o "Mock UPI").
- Sin notificaciones, reportes ni reglas avanzadas de inventario: solo se decrementa `stock_qty` al crear un pedido.
- Control de acceso simplificado mediante una bandera booleana `isAdmin` en la entidad `User` (sin RBAC completo).

## 2. Arquitectura y stack tecnológico

| Capa | Tecnología | Responsabilidad principal |
|---|---|---|
| Frontend | Angular + TypeScript + SCSS | Vistas de catálogo, detalle, carrito, checkout, autenticación y panel admin; Routing, Services, Reactive Forms, HttpInterceptor y Route Guards. |
| Backend | Java 17+ y Spring Boot 3 | API REST (Controllers, Services, DTOs), validación de entradas (`@Valid`), manejo consistente de errores JSON y hashing de contraseñas con BCrypt. |
| Base de datos | PostgreSQL (prod) / H2 (dev) | Persistencia relacional con Spring Data JPA / Hibernate (`User`, `Product`, `Order`, `OrderItem`). |
| Autenticación | JWT stateless (Bearer) | Emisión y verificación de tokens firmados con claims de usuario e indicador `isAdmin`. |
| Estado del carrito | `localStorage` + `CartService` | Persistencia local en el navegador con actualización reactiva de totales. |
| Documentación y pruebas | Swagger/OpenAPI (springdoc), Postman, JUnit 5 + Mockito, JaCoCo | Contratos API documentados, colección Postman y pruebas unitarias backend (≥ 60 % de cobertura a nivel de método). |
| Calidad del frontend | ESLint con angular-eslint | Análisis estático de TypeScript y plantillas (`npm run lint`). |

## 3. Decisiones de arquitectura y trade-offs

### 3.1 Frontend en Angular

- **Decisión:** interfaz con Angular (TypeScript, Services, Routing, Reactive Forms, Guards e Interceptors).
- **Ventajas:** arquitectura estructurada y opinada de fábrica (inyección de dependencias, tipado fuerte, enrutamiento y manejo HTTP integrados), lo que reduce decisiones dispersas y facilita mantener estándares claros.
- **Trade-offs:** más archivos y boilerplate inicial que con bibliotecas más ligeras, y una curva de aprendizaje inicial (componentes standalone, servicios, signals e interceptores).

### 3.2 Backend en Spring Boot

- **Decisión:** API REST con Spring Boot 3 sobre Java 17, organizada por capas (`web` → `service` → `repository`) con DTOs de entrada y salida.
- **Ventajas:** ecosistema maduro para seguridad (Spring Security), persistencia (Spring Data JPA) y validación (Bean Validation); convenciones claras y buen soporte de pruebas con JUnit 5 y Mockito.
- **Trade-offs:** más configuración y mayor consumo de memoria al arrancar que opciones más ligeras, y el modelo de seguridad de Spring tiene curva de aprendizaje propia.

### 3.3 Autenticación con JWT stateless

- **Decisión:** JSON Web Tokens sin estado enviados en el encabezado `Authorization: Bearer <token>`, almacenados en `localStorage` en el frontend.
- **Implementación:** el token (HS256) lleva el correo como `sub` y los claims `userId`, `name` e `isAdmin`, y expira a las 2 horas (`app.jwt.expiration-minutes`). Un filtro de Spring Security lo valida en cada petición; si falta o es inválido la API responde 401 en JSON, y sin permisos suficientes responde 403.
- **Ventajas:**
  - **Desacoplamiento cliente-servidor:** el backend no necesita almacenar sesiones para validar cada solicitud, lo que simplifica la arquitectura REST y la escalabilidad horizontal.
  - **Integración limpia en Angular:** un `HttpInterceptor` adjunta el token a cada petición protegida y los Route Guards (`authGuard`, `adminGuard`) evalúan la sesión y la bandera `isAdmin`.
- **Trade-offs:**
  - **Revocación manual limitada:** un token válido sigue aceptándose hasta su expiración aunque el usuario cierre sesión en el cliente. Revocarlo antes requeriría una lista de bloqueo (denylist) o tokens de vida corta con refresh tokens, lo cual queda fuera del alcance Foundation.
  - **Almacenamiento en `localStorage`:** sencillo para desarrollo en `localhost` y sobrevive a recargas, pero en producción real es más expuesto a ataques XSS que una cookie `HttpOnly` + `SameSite`.

### 3.4 Carrito de compras en `localStorage`

- **Decisión:** persistir el carrito del lado del cliente, gestionado por un `CartService` reactivo en Angular.
- **Implementación:** cada línea del carrito se identifica por producto + talla; la cantidad nunca supera el `stockQty` y el carrito es independiente de la sesión (iniciar o cerrar sesión no lo vacía). El precio guardado sirve solo para mostrarlo.
- **Ventajas:**
  - Permite a usuarios invitados agregar productos, cambiar tallas y cantidades y ver el total al instante sin iniciar sesión ni generar tráfico al servidor.
  - Reduce la complejidad del modelo de datos en backend (no hay tablas de carrito temporal).
- **Trade-offs:**
  - El carrito está ligado al navegador y dispositivo; no se sincroniza entre dispositivos ni sobrevive si se borran los datos del navegador.
  - Precios y disponibilidad deben validarse de nuevo en el backend al confirmar el pedido (`POST /api/orders`).

### 3.5 Control de acceso simplificado (`isAdmin`)

- **Decisión:** atributo booleano `isAdmin` en `User` (`false` por defecto; el administrador inicial se carga por seed) en lugar de un sistema RBAC completo.
- **Trade-off:** cumple el alcance mínimo viable con bajo costo de implementación, pero no soporta múltiples roles granulares ni permisos combinables sin refactorizar el modelo de seguridad.

### 3.6 Perfiles de base de datos (H2 en dev, PostgreSQL en prod)

- **Decisión:** H2 en memoria (modo compatible con PostgreSQL) en el perfil `dev` para acelerar el arranque y las pruebas locales, y PostgreSQL en el perfil `prod` para la entrega y validación final.
- **Mitigación de diferencias de dialecto:** los identificadores son UUID generados por JPA (`@GeneratedValue`), de modo que el mismo seed funciona en ambos motores sin depender de funciones SQL propias de PostgreSQL.
- **Trade-offs:**
  - Agiliza el desarrollo temprano, pero las consultas deben validarse contra PostgreSQL antes del cierre.
  - En `prod` el esquema puede crearse con los scripts de `database/` o dejarse a `ddl-auto: update`, suficiente para este alcance; un entorno real usaría migraciones versionadas (Flyway o Liquibase).

### 3.7 Filtros del catálogo con JPA Specifications

- **Decisión:** los filtros opcionales `?brand=&size=` se construyen con `Specification`, combinando solo los criterios recibidos.
- **Ventaja:** evita consultas con parámetros nulos y permite añadir filtros nuevos sin multiplicar métodos de repositorio.
- **Uso en el frontend:** el catálogo se pide completo una vez y Angular combina en el navegador la búsqueda, las marcas (una o varias) y la talla. Con un catálogo grande convendría paginar y llevar esos criterios a la API.
- **Trade-off:** es más abstracto que una consulta JPQL fija, y la búsqueda por talla depende de una colección de elementos (`product_sizes`).

### 3.8 Guards de Angular frente a la seguridad real

- **Decisión:** `authGuard` y `adminGuard` controlan el acceso a rutas del frontend (`/checkout`, `/orders`, `/admin`) y redirigen a `/login` conservando la ruta de retorno.
- **Límite:** los guards mejoran la experiencia, pero no son un control de seguridad: el contenido de `localStorage` puede editarse en el navegador. La protección real está en el backend, que exige un JWT válido y el rol `ADMIN` en las operaciones de escritura sobre productos (403 en caso contrario).

### 3.9 Pedidos, precios del servidor y control de stock

- **Decisión:** `POST /api/orders` recibe solo producto, talla y cantidad. El servidor valida que el producto exista y que la talla se ofrezca, toma el precio del catálogo, calcula el total y crea el pedido (`PLACED`) en una única transacción.
- **Stock sin sobreventa:** el descuento es una sola sentencia SQL condicional (`UPDATE ... SET stock = stock - :n WHERE id = :id AND stock >= :n`). Si afecta 0 filas, la API responde 409. Al ser atómica, dos pedidos simultáneos no pueden vender la misma última unidad, y no depende de cómo cada motor (H2 o PostgreSQL) relea filas bloqueadas. Los productos se descuentan siempre ordenados por id para evitar bloqueos cruzados, y si cualquier línea falla se deshace todo el pedido.
- **Privacidad:** cada pedido solo es visible para su dueño; consultar el de otro usuario responde 404 como si no existiera.
- **Historial íntegro:** un producto que ya forma parte de algún pedido no puede eliminarse (409); para retirarlo del catálogo se pone su stock en 0.
- **Trade-offs:** el stock es por producto y no por talla; no hay cancelación de pedidos, pagos reales ni transiciones de estado (solo `PLACED`), todo ello fuera del alcance Foundation.

### 3.10 Diseño de la interfaz: cada producto es una caja

- **Decisión:** la tienda es blanca y neutra, y el color lo ponen las cajas de zapatillas. Cada producto se muestra como una caja con su etiqueta (marca, modelo, precio y tallas), dibujada con CSS en el componente `ShoeBox`.
- **Implementación:**
  - `boxColor()` asigna siempre el mismo color a la misma marca a partir de su nombre, también a las marcas nuevas que se creen desde el panel.
  - Si el producto tiene foto, se muestra en la cara de la caja; si no la tiene, no carga o es una imagen de relleno de `placehold.co`, queda el color de la marca.
  - Los colores, tipografías y medidas comunes son variables CSS en `src/styles.scss`. Las fuentes (Sofia Sans) se instalan con npm, sin depender de Google Fonts.
- **Accesibilidad:** foco visible, enlace para saltar al contenido, controles con nombre accesible y respeto por `prefers-reduced-motion`.
- **Trade-offs:** la paleta tiene 8 colores, así que con más de 8 marcas se repiten (y con menos pueden coincidir dos). Por eso la etiqueta siempre muestra también el nombre de la marca.

## 4. Estructura del repositorio

```
MyStreet/
├── mystreet-backend/      # Proyecto Spring Boot (Java 17+, JPA, JWT, Swagger)
│   └── src/main/java/com/mystreet/
│       ├── config/        # Seguridad, CORS, seed de datos
│       ├── domain/        # Entidades JPA
│       ├── dto/           # Request / Response / ApiError
│       ├── exception/     # Excepciones de negocio
│       ├── repository/    # Spring Data JPA
│       ├── security/      # JwtService, filtro JWT y respuestas 401/403
│       ├── service/       # Lógica de negocio
│       └── web/           # Controllers y manejo global de errores
├── mystreet-web/          # Proyecto Angular
│   ├── public/            # Logo e icono de la pestaña
│   ├── src/styles.scss    # Sistema de diseño: variables y estilos globales
│   └── src/app/
│       ├── guards/        # authGuard y adminGuard
│       ├── interceptors/  # authInterceptor (adjunta el JWT)
│       ├── models/        # Interfaces TypeScript
│       ├── services/      # ProductService, AuthService, CartService, OrderService
│       ├── pages/product-list/ # Catálogo con búsqueda y filtros por marca y talla
│       ├── product-detail/# Detalle de producto y "Agregar al carrito"
│       ├── shoe-box/      # Caja con etiqueta: representa a cada producto y su marca
│       ├── cart/          # Página del carrito
│       ├── checkout/      # Checkout con pago simulado
│       ├── order-detail/  # Detalle / confirmación de un pedido
│       ├── orders/        # "Mis pedidos"
│       ├── login/         # Inicio de sesión (Reactive Forms)
│       ├── register/      # Registro (Reactive Forms)
│       ├── admin-panel/   # Panel de administración: tabla de productos
│       └── product-form/  # Alta y edición de productos (Reactive Forms)
├── database/              # Scripts SQL de PostgreSQL: creación de la base, esquema y seed
├── postman/               # Colección de Postman (27 solicitudes con pruebas automáticas)
├── .vscode/tasks.json     # Tareas de arranque: backend, frontend y "dev: all"
└── README.md
```

## 5. Prerrequisitos y orden de ejecución

**Prerrequisitos locales**

- Java 17 o superior (`java -version`)
- Maven, o el Maven Wrapper incluido en el backend (`mvnw.cmd`)
- Node.js y npm (versiones con las que se desarrolló: Node 24, Angular CLI 22)
- Angular CLI: `npm install -g @angular/cli`
- PostgreSQL (solo para el perfil `prod`; opcional durante el desarrollo con H2)
- Git y Postman

**Orden de ejecución**

1. **Base de datos:** H2 se levanta sola con el perfil `dev` (perfil activo por defecto). Para PostgreSQL, ejecuta en orden los scripts de [`database/`](database/README.md) (`00_create_database.sql`, `01_schema.sql` y `02_seed.sql`) y arranca con el perfil `prod`.

2. **Backend (Spring Boot)** desde `mystreet-backend/`:

   ```powershell
   mvn spring-boot:run
   # o, con el wrapper:
   .\mvnw.cmd spring-boot:run
   ```

   Para el perfil `prod`, define `DB_URL`, `DB_USER` y `DB_PASSWORD` y añade `-Dspring-boot.run.profiles=prod`. Define también `JWT_SECRET` (mínimo 32 caracteres): en `dev` se usa un valor por defecto que no debe reutilizarse fuera del desarrollo.

3. **Seed de datos:** se carga automáticamente al arrancar (es idempotente). `database/02_seed.sql` contiene los mismos datos para PostgreSQL; si ya lo ejecutaste, el backend no los duplica:
   - Administrador de desarrollo: `admin@mystreet.com` / `Admin123!` (`is_admin = true`).
   - 8 sneakers iniciales con imágenes de relleno (`placehold.co`), que la interfaz sustituye por la caja del color de la marca.

   > ⚠️ La contraseña del administrador es **solo para desarrollo**. No debe reutilizarse ni desplegarse tal cual.

4. **Frontend (Angular)** desde `mystreet-web/`:

   ```powershell
   npm install
   npm start
   ```

**Arranque con un solo comando en VS Code:** `Terminal → Run Task → dev: all` lanza backend y frontend en paralelo.

**URLs locales**

| Servicio | URL |
|---|---|
| Aplicación Angular | http://localhost:4200 |
| API REST | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Consola H2 (dev) | http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:mystreet`, usuario `sa`, sin contraseña) |

## 6. Resumen de endpoints (API contract)

La documentación interactiva está disponible en Swagger UI una vez iniciado el backend.

| Módulo | Método y ruta | Autorización | Descripción | Estado |
|---|---|---|---|---|
| Auth | `POST /api/auth/register` | Pública | Registra un nuevo usuario y devuelve JWT (201 Created). | ✅ Sprint 2 |
| Auth | `POST /api/auth/login` | Pública | Autentica credenciales y devuelve JWT (200 OK). | ✅ Sprint 2 |
| Products | `GET /api/products` | Pública | Lista sneakers (filtros opcionales `?brand=&size=`). | ✅ Sprint 1 |
| Products | `GET /api/products/{id}` | Pública | Devuelve el detalle de un producto. | ✅ Sprint 1 |
| Products | `POST /api/products` | JWT + `isAdmin` | Crea un producto nuevo. | ✅ Sprint 2 (solo admin) |
| Products | `PUT /api/products/{id}` | JWT + `isAdmin` | Actualiza un producto existente. | ✅ Sprint 2 (solo admin) |
| Products | `DELETE /api/products/{id}` | JWT + `isAdmin` | Elimina un producto (409 si ya forma parte de pedidos). | ✅ Sprint 2 (solo admin) |
| Orders | `POST /api/orders` | JWT (User) | Crea un pedido `PLACED` con precios del servidor y decrementa stock de forma atómica (409 si no alcanza). | ✅ Sprint 3 |
| Orders | `GET /api/orders/mine` | JWT (User) | Lista los pedidos del usuario autenticado, del más reciente al más antiguo. | ✅ Sprint 3 |
| Orders | `GET /api/orders/{id}` | JWT (User) | Muestra el detalle de un pedido propio (el de otro usuario responde 404). | ✅ Sprint 3 |

> Las operaciones de escritura sobre productos exigen un JWT de administrador: sin token responden 401 y con un usuario normal responden 403.

**Formato de errores:** las respuestas de error son JSON con `timestamp`, `status`, `error`, `message` y, en validaciones, `fieldErrors` por campo. Códigos usados: 400 (validación), 401 (sin credenciales válidas), 403 (sin permisos), 404 (no encontrado) y 409 (correo ya registrado, stock insuficiente o producto con pedidos).

**Ejemplo de pedido** (`POST /api/orders`; `paymentMethod` acepta `CASH_ON_DELIVERY` o `MOCK_UPI`):

```json
{
  "paymentMethod": "CASH_ON_DELIVERY",
  "items": [{ "productId": "<uuid>", "size": "9", "quantity": 2 }]
}
```

### Rutas del frontend

| Ruta | Acceso | Descripción |
|---|---|---|
| `/` | Pública | Catálogo con búsqueda, filtro por una o varias marcas y por talla. |
| `/products/:id` | Pública | Detalle de producto y botón "Agregar al carrito". |
| `/cart` | Pública | Carrito de compras (invitado o con sesión). |
| `/login`, `/register` | Pública | Inicio de sesión y registro. |
| `/checkout` | `authGuard` | Resumen del carrito y confirmación del pedido con pago simulado. |
| `/orders` | `authGuard` | "Mis pedidos". |
| `/orders/:id` | `authGuard` | Detalle y confirmación de un pedido. |
| `/admin` | `adminGuard` | Panel de administración: tabla de productos con editar y eliminar. |
| `/admin/products/new`, `/admin/products/:id/edit` | `adminGuard` | Formulario de alta y edición de productos. |

## 7. Pruebas, rendimiento y calidad

- **Pruebas backend:** JUnit 5 + Mockito sobre la capa de servicios, pruebas de seguridad JWT y pruebas de integración de la API con MockMvc y H2 (incluye una prueba de concurrencia de pedidos). Ejecución: `mvn test`. Estado actual: 55 pruebas en verde. Cobertura medida con JaCoCo (`target/site/jacoco`) sobre 52 pruebas: 97 % de instrucciones, 86 % de ramas y 95 % de métodos (139 de 147), por encima del objetivo del 60 %.
- **Pruebas manuales y de API:** Swagger UI y la colección de Postman en `/postman` (27 solicitudes con comprobaciones automáticas: catálogo, autenticación, administración, pedidos y reglas de negocio). **Ejecutada con Newman** (el ejecutor de línea de comandos de Postman: `npx newman run postman/MyStreeT.postman_collection.json`) contra el backend en perfil `dev`: 27 solicitudes y 70 aserciones, 0 fallos, con un tiempo de respuesta medio de 22 ms (máximo 85 ms). También puede importarse en Postman y correrse con Collection Runner. La misma matriz de seguridad y de pedidos ya está automatizada en la suite de integración del backend, y el flujo completo de compra y administración se verificó manualmente en el navegador.
- **Concurrencia y SLAs locales:** `OrderConcurrencyTest` lanza 10 pedidos simultáneos de 1 unidad sobre un producto con 5 en stock y verifica que se aceptan exactamente 5, se rechazan 5 (409) y el stock final es 0. El SLA de < 1 s por llamada API lo comprueba cada solicitud de la colección: en la última ejecución el tiempo máximo fue de 85 ms. La carga inicial < 5 s en `localhost` se comprueba manualmente.
- **Frontend:** `npm run lint` y `npm run build` terminan sin errores. La búsqueda y los filtros se comprobaron en un navegador automatizado, en tamaños de escritorio y móvil y con respuestas simuladas de la API: selección y deselección de varias marcas, combinación con talla y texto, y limpieza de filtros.
- **Limitación conocida:** `ng test` no compila todavía, porque varios `.spec.ts` generados por Angular CLI importan nombres que ya no existen (por ejemplo, `Auth` en lugar de `AuthService`).
- **Flujo Git:** rama `main` estable, desarrollo en ramas `feature/*`, revisión mediante Pull Requests y etiquetas para los hitos (`sprint-2`, `sprint-3`, `v1.0.0` y `v1.0.1`).

## 8. Plan por sprints

| Sprint | Alcance | Estado |
|---|---|---|
| **Sprint 1** | Proyecto Spring Boot, entidades JPA, CRUD de productos con filtros y seed; catálogo Angular conectado a la API con filtros por marca y talla, "Limpiar filtros" y detalle de producto. | ✅ Completado |
| **Sprint 2** | Registro y login con JWT y BCrypt, `isAdmin`, interceptor y guards, `CartService` en `localStorage` con página de carrito, validación de entradas y protección de endpoints de administración. | ✅ Completado |
| **Sprint 3** | `POST /api/orders` con decremento de stock, `GET /api/orders/mine`, checkout con pago simulado, panel admin, colección Postman, pruebas ≥ 60 % y README final. | ✅ Completado |
| **Cierre (`v1.0.0`)** | ESLint, diseño final de la interfaz con cajas por marca, búsqueda y selección de varias marcas en el catálogo, logo en todas las páginas y documentación de entrega. | ✅ Completado |
| **Scripts de base de datos (`v1.0.1`)** | Scripts de PostgreSQL en `database/`: creación de la base, esquema y datos iniciales. | ✅ Completado |

## 9. Registro de uso de IA generativa (prompts)

| Fase / Sprint | Herramienta | Propósito | Resumen del prompt utilizado |
|---|---|---|---|
| Fase 0 | Gemini | Planificación y documentación | Creación del plan de actividades paso a paso y borrador inicial del README acoplado a Angular y JWT. |
| Sprint 1 | Claude | Backend, frontend y documentación | Revisión del README y ajuste del stack; scaffold del backend Spring Boot (entidades, CRUD de productos, seed, pruebas unitarias); conexión del catálogo Angular a la API, filtros por marca y talla, detalle de producto; configuración del monorepo en VS Code; primer commit y actualización de este README. |
| Sprint 2 | Claude | Backend, frontend y pruebas | Diseño e implementación de la autenticación JWT con Spring Security (registro, login, filtro y reglas por rol), pruebas unitarias con Mockito, y en Angular `AuthService`, interceptor, login y registro con Reactive Forms, guards, barra de navegación y `CartService` con página de carrito; apoyo para diagnosticar errores de pruebas y de ejecución. |
| Sprint 3 | Claude | Backend, frontend, pruebas y documentación | Pedidos en el backend con precios del servidor y descuento atómico de stock, regla de borrado de productos con pedidos, pruebas unitarias, de integración y de concurrencia; en Angular, checkout, detalle y lista de pedidos, y panel de administración con formulario de alta y edición; colección de Postman; análisis de la cobertura de JaCoCo; apoyo para diagnosticar errores de compilación, de Git y de ejecución. |
| Cierre | Claude | Frontend y documentación | Rediseño de todas las pantallas con el skill `frontend-design` (concepto de caja de zapatillas y color por marca); a partir de la revisión del resultado: marcas en lugar de tallas como selector principal, selección múltiple, barra de búsqueda, unificación de tamaños e integración del logo; comprobaciones en navegador, actualización del README y preparación de la versión de entrega. |
| Scripts de base de datos | Claude | Base de datos y documentación | Creación de los scripts SQL de PostgreSQL (esquema y seed) a partir de las entidades JPA y de `DataSeeder`, comprobación en PostgreSQL 16 y actualización de este README. |
