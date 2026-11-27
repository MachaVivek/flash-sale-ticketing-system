CREATE TABLE users (
   id                UUID         PRIMARY KEY,
   name              VARCHAR(100) NOT NULL,
   email             VARCHAR(255) NOT NULL,
   password_hash     VARCHAR(100) NOT NULL,
   role              VARCHAR(20)  NOT NULL,
   status            VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
   email_verified_at TIMESTAMPTZ  NULL,
   created_at        TIMESTAMPTZ  NOT NULL,
   updated_at        TIMESTAMPTZ  NOT NULL,

   CONSTRAINT chk_users_role   CHECK (role IN ('USER', 'ORGANIZER', 'ADMIN')),
   CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'BLOCKED'))
);

-- Case-insensitive uniqueness on email while preserving original casing
CREATE UNIQUE INDEX uq_users_email_lower
    ON users (lower(email));

-- Fast lookup for nightly cleanup of accounts unverified after 7 days
CREATE INDEX idx_users_unverified_created_at
    ON users (created_at)
    WHERE email_verified_at IS NULL;