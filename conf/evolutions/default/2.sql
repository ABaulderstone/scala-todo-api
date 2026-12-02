-- !Ups
CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY, 
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE, 
    name        TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL
);
CREATE UNIQUE INDEX categories_user_name_key ON categories (user_id, lower(name))

-- !Downs 
DROP TABLE categories;