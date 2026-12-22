CREATE TABLE productos (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo  VARCHAR(30)    NOT NULL UNIQUE,
    nombre  VARCHAR(120)   NOT NULL,
    precio  NUMERIC(12, 2) NOT NULL CHECK (precio > 0),
    stock   INTEGER        NOT NULL CHECK (stock >= 0),
    activo  BOOLEAN        NOT NULL DEFAULT TRUE,
    version BIGINT         NOT NULL DEFAULT 0
);
