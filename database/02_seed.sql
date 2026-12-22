-- MyStreeT: datos iniciales. Mismos datos y mismas reglas que DataSeeder.java:
--   * el administrador se crea solo si su correo no existe;
--   * los 8 productos se insertan solo si la tabla products esta vacia.
-- Requiere 01_schema.sql. Es seguro repetirlo.
SET client_encoding = 'UTF8';

BEGIN;

-- SOLO PARA DESARROLLO: admin@mystreet.com / Admin123!  (hash BCrypt, coste 10)
INSERT INTO users (email, password_hash, full_name, is_admin)
VALUES ('admin@mystreet.com',
        '$2a$10$Bi1.SxR5duK4MeFba71NoOIS1HUgjEtY0HTmgqT3sfzIggL8dnhP2',
        'MyStreeT Admin', true)
ON CONFLICT (email) DO NOTHING;

WITH seed (name, brand, price, stock_qty, sizes) AS (
    VALUES
        ('Air Zoom Pegasus', 'Nike',        129.99, 25, ARRAY['8', '9', '10', '11']),
        ('Air Max 90',       'Nike',        139.99, 18, ARRAY['8', '9', '10']),
        ('Ultraboost Light', 'Adidas',      179.99, 12, ARRAY['9', '10', '11', '12']),
        ('Samba OG',         'Adidas',      109.99, 30, ARRAY['7', '8', '9', '10']),
        ('574 Core',         'New Balance',  99.99, 20, ARRAY['8', '9', '10', '11']),
        ('990v6',            'New Balance', 199.99,  8, ARRAY['9', '10', '11']),
        ('Classic Leather',  'Reebok',       89.99, 22, ARRAY['7', '8', '9', '10', '11']),
        ('Chuck 70 High',    'Converse',     94.99, 15, ARRAY['6', '7', '8', '9'])
),
inserted AS (
    INSERT INTO products (name, brand, description, price, image_url, stock_qty)
    SELECT name, brand, name || ' by ' || brand, price,
           'https://placehold.co/600x750/ECEEF2/182233/png?text=' || replace(name, ' ', '+'),
           stock_qty
    FROM seed
    WHERE NOT EXISTS (SELECT 1 FROM products)
    RETURNING id, name
)
INSERT INTO product_sizes (product_id, size_label)
SELECT i.id, s.size_label
FROM inserted i
JOIN seed ON seed.name = i.name
CROSS JOIN LATERAL unnest(seed.sizes) AS s (size_label);

COMMIT;
