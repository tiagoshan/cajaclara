CREATE TABLE proveedores (
    id       BIGSERIAL    PRIMARY KEY,
    nombre   VARCHAR(120) NOT NULL,
    nit      VARCHAR(30),
    telefono VARCHAR(30),
    activo   BOOLEAN      NOT NULL DEFAULT true
);
CREATE UNIQUE INDEX proveedores_nombre ON proveedores (lower(nombre));

CREATE TABLE compras (
    id             BIGSERIAL     PRIMARY KEY,
    proveedor_id   BIGINT        NOT NULL REFERENCES proveedores (id),
    numero_factura VARCHAR(40),
    fecha          TIMESTAMPTZ   NOT NULL,
    usuario        VARCHAR(60)   NOT NULL,
    total          NUMERIC(14,2) NOT NULL
);
-- la misma factura de un proveedor no se puede registrar dos veces
CREATE UNIQUE INDEX compras_factura ON compras (proveedor_id, lower(numero_factura))
    WHERE numero_factura IS NOT NULL;

CREATE TABLE compra_detalles (
    id             BIGSERIAL     PRIMARY KEY,
    compra_id      BIGINT        NOT NULL REFERENCES compras (id) ON DELETE CASCADE,
    producto_id    BIGINT        NOT NULL REFERENCES productos (id),
    nombre         VARCHAR(255)  NOT NULL,
    cantidad       INTEGER       NOT NULL CHECK (cantidad > 0),
    costo_unitario NUMERIC(12,2) NOT NULL CHECK (costo_unitario >= 0)
);

ALTER TABLE movimientos_stock DROP CONSTRAINT movimientos_stock_tipo_check;
ALTER TABLE movimientos_stock ADD CONSTRAINT movimientos_stock_tipo_check
    CHECK (tipo IN ('INICIAL', 'AJUSTE', 'VENTA', 'ANULACION', 'DEVOLUCION', 'COMPRA'));
