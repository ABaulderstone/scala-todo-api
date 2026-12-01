-- !Ups

CREATE TABLE users(
    id              BIGSERIAL PRIMARY KEY,
    email           TEXT NOT NULL CHECK (length(email) <= 254),
    password_hash   TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL
);
CREATE UNIQUE INDEX users_email_key ON users (lower(email));
-- !Downs
DROP TABLE users; 