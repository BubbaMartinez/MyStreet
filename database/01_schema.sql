-- MyStreeT: esquema para PostgreSQL 13 o superior.
-- Refleja las entidades JPA de mystreet-backend/src/main/java/com/mystreet/domain.
-- Es seguro repetirlo: no borra ni modifica tablas existentes.
SET client_encoding = 'UTF8';

BEGIN;

CREATE TABLE IF NOT EXISTS users (
    id            uuid         NOT NULL DEFAULT gen_random_uuid(),
    email         varchar(255) NOT NULL,
    password_hash varchar(255) NOT NULL,               -- BCrypt
    full_name     varchar(255) NOT NULL,
    is_admin      boolean      NOT NULL DEFAULT false,
    created_at    timestamp(6) with time zone NOT NULL DEFAULT now(),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS products (
    id          uuid           NOT NULL DEFAULT gen_random_uuid(),
    name        varchar(255)   NOT NULL,
    brand       varchar(255)   NOT NULL,
    description varchar(1000),
    price       numeric(10, 2) NOT NULL,
    image_url   varchar(255),
    stock_qty   integer        NOT NULL,               -- por producto, no por talla
    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT ck_products_price CHECK (price >= 0),
    CONSTRAINT ck_products_stock CHECK (stock_qty >= 0)
);

CREATE TABLE IF NOT EXISTS product_sizes (
    product_id uuid         NOT NULL,
    size_label varchar(255) NOT NULL,
    CONSTRAINT pk_product_sizes PRIMARY KEY (product_id, size_label),
    CONSTRAINT fk_product_sizes_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE TABLE IF NOT EXISTS orders (
    id             uuid           NOT NULL DEFAULT gen_random_uuid(),
    user_id        uuid           NOT NULL,
    status         varchar(255)   NOT NULL DEFAULT 'PLACED',
    payment_method varchar(255)   NOT NULL,
    total          numeric(12, 2) NOT NULL,
    created_at     timestamp(6) with time zone NOT NULL DEFAULT now(),
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_orders_status CHECK (status IN ('PLACED')),
    CONSTRAINT ck_orders_payment CHECK (payment_method IN ('CASH_ON_DELIVERY', 'MOCK_UPI')),
    CONSTRAINT ck_orders_total CHECK (total >= 0)
);

-- Sin ON DELETE CASCADE hacia products: un producto con pedidos no se puede eliminar.
CREATE TABLE IF NOT EXISTS order_items (
    id         uuid           NOT NULL DEFAULT gen_random_uuid(),
    order_id   uuid           NOT NULL,
    product_id uuid           NOT NULL,
    size_label varchar(255)   NOT NULL,
    quantity   integer        NOT NULL,
    unit_price numeric(10, 2) NOT NULL,                -- precio en el momento de la compra
    CONSTRAINT pk_order_items PRIMARY KEY (id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT ck_order_items_quantity CHECK (quantity > 0),
    CONSTRAINT ck_order_items_price CHECK (unit_price >= 0)
);

CREATE INDEX IF NOT EXISTS ix_orders_user_created ON orders (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_order_items_order ON order_items (order_id);
CREATE INDEX IF NOT EXISTS ix_order_items_product ON order_items (product_id);

COMMIT;
