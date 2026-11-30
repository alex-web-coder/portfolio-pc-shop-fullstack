create table category (
    id              varchar(64)  primary key,
    slug            varchar(64)  not null unique,
    name_de         varchar(200) not null,
    name_en         varchar(200) not null,
    filter_spec_key varchar(64),
    image_url       varchar(255),
    sort_order      int          not null
);

-- Spec labels live in one place, like SPEC_LABELS in the frontend mocks.
create table spec_definition (
    key      varchar(64)  primary key,
    label_de varchar(200) not null,
    label_en varchar(200) not null
);

create table product (
    id             varchar(64)  primary key,
    category_id    varchar(64)  not null references category (id),
    name_de        varchar(200) not null,
    name_en        varchar(200) not null,
    description_de text         not null,
    description_en text         not null,
    manufacturer   varchar(200) not null,
    price_cents    int          not null check (price_cents >= 0),
    image_url      varchar(255),
    available      boolean      not null,
    sort_order     int          not null
);

create index product_category_id_idx on product (category_id);

create table product_spec (
    product_id varchar(64)  not null references product (id),
    position   int          not null,
    spec_key   varchar(64)  not null references spec_definition (key),
    value      varchar(200) not null,
    primary key (product_id, position)
);
