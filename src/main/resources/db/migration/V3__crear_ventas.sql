CREATE TABLE ventas (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha     TIMESTAMPTZ    NOT NULL,
    cajero_id BIGINT         NOT NULL REFERENCES usuarios (id),
    total     NUMERIC(19, 2) NOT NULL CHECK (total > 0)
);

CREATE TABLE detalles_venta (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    venta_id        BIGINT         NOT NULL REFERENCES ventas (id),
    producto_id     BIGINT         NOT NULL REFERENCES productos (id),
    cantidad        INTEGER        NOT NULL CHECK (cantidad > 0),
    precio_unitario NUMERIC(12, 2) NOT NULL CHECK (precio_unitario > 0)
);

CREATE INDEX idx_detalles_venta_venta ON detalles_venta (venta_id);
