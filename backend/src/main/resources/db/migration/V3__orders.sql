-- Order numbers are DEMO-100000, DEMO-100001 … like the mock's, but without collisions.
create sequence order_number_seq start with 100000;

-- "order" is a reserved word in SQL.
create table orders (
    id                   varchar(32)  primary key,
    created_at           timestamptz  not null,
    contact_full_name    varchar(200) not null,
    contact_email        varchar(254) not null,
    shipping_street      varchar(200) not null,
    shipping_postal_code varchar(5)   not null,
    shipping_city        varchar(200) not null,
    shipping_country     varchar(2)   not null,
    payment_method       varchar(16)  not null check (payment_method in ('card', 'paypal', 'invoice')),
    subtotal_cents       int          not null,
    shipping_cents       int          not null,
    total_cents          int          not null
);

-- A line is a snapshot of what was ordered, so a placed order stays exactly as it
-- was even if the product changes later. product_id therefore has no foreign key,
-- and configured PCs (config-… ids) only ever exist in the browser anyway.
create table order_line (
    id          bigserial    primary key,
    order_id    varchar(32)  not null references orders (id),
    position    int          not null,
    product_id  varchar(64)  not null,
    name_de     varchar(200) not null,
    name_en     varchar(200) not null,
    price_cents int          not null,
    quantity    int          not null,
    specs       jsonb        not null,
    unique (order_id, position)
);
