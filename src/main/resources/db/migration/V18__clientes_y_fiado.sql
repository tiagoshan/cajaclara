CREATE TABLE clientes (
    id        BIGSERIAL     PRIMARY KEY,
    nombre    VARCHAR(120)  NOT NULL,
    documento VARCHAR(30),
    telefono  VARCHAR(30),
    cupo      NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (cupo >= 0),
    activo    BOOLEAN       NOT NULL DEFAULT true
);
CREATE UNIQUE INDEX clientes_documento ON clientes (lower(documento)) WHERE documento IS NOT NULL;

-- la deuda no se guarda: sale de las ventas fiadas menos los abonos
ALTER TABLE ventas ADD COLUMN cliente_id BIGINT REFERENCES clientes (id);
CREATE INDEX idx_ventas_cliente ON ventas (cliente_id) WHERE cliente_id IS NOT NULL;
ALTER TABLE ventas DROP CONSTRAINT ventas_metodo_pago_check;
ALTER TABLE ventas ADD CONSTRAINT ventas_metodo_pago_check
    CHECK (metodo_pago IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'MIXTO', 'FIADO'));

CREATE TABLE abonos (
    id         BIGSERIAL     PRIMARY KEY,
    cliente_id BIGINT        NOT NULL REFERENCES clientes (id),
    fecha      TIMESTAMPTZ   NOT NULL,
    usuario    VARCHAR(255)  NOT NULL,
    monto      NUMERIC(12,2) NOT NULL CHECK (monto > 0),
    metodo     VARCHAR(15)   NOT NULL
);
CREATE INDEX idx_abonos_cliente ON abonos (cliente_id);
