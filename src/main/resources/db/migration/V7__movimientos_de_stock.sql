CREATE TABLE movimientos_stock (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    producto_id      BIGINT       NOT NULL REFERENCES productos (id) ON DELETE CASCADE,
    fecha            TIMESTAMPTZ  NOT NULL,
    tipo             VARCHAR(12)  NOT NULL CHECK (tipo IN ('INICIAL', 'AJUSTE', 'VENTA', 'ANULACION')),
    cantidad         INTEGER      NOT NULL,
    stock_resultante INTEGER      NOT NULL CHECK (stock_resultante >= 0),
    usuario          VARCHAR(60)  NOT NULL,
    nota             VARCHAR(200)
);
CREATE INDEX idx_movimientos_producto ON movimientos_stock (producto_id, id DESC);
