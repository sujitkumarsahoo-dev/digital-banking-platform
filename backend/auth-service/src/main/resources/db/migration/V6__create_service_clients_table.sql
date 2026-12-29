-- Our own services that may ask for a token. The secret is stored only as a hash.
CREATE TABLE service_clients (
                                 id           BIGSERIAL     PRIMARY KEY,
                                 client_id    VARCHAR(50)   NOT NULL UNIQUE,
                                 secret_hash  VARCHAR(72)   NOT NULL,
                                 scopes       VARCHAR(200)  NOT NULL,              -- separated by spaces
                                 enabled      BOOLEAN       NOT NULL DEFAULT TRUE,
                                 created_at   TIMESTAMP     NOT NULL DEFAULT NOW()
);