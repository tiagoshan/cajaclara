ALTER TABLE detalles_venta ADD COLUMN cantidad_devuelta INTEGER NOT NULL DEFAULT 0
    CHECK (cantidad_devuelta BETWEEN 0 AND cantidad);
-- de lo devuelto, lo que no volvió al inventario (dañado): su costo se perdió
ALTER TABLE detalles_venta ADD COLUMN cantidad_perdida INTEGER NOT NULL DEFAULT 0
    CHECK (cantidad_perdida BETWEEN 0 AND cantidad_devuelta);
ALTER TABLE ventas ADD COLUMN devuelto NUMERIC(19, 2) NOT NULL DEFAULT 0;

CREATE TABLE devoluciones (
    id       BIGSERIAL PRIMARY KEY,
    venta_id BIGINT         NOT NULL REFERENCES ventas (id),
    fecha    TIMESTAMPTZ    NOT NULL,
    usuario  VARCHAR(50)    NOT NULL,
    motivo   VARCHAR(200)   NOT NULL,
    resumen  TEXT           NOT NULL,
    monto    NUMERIC(19, 2) NOT NULL,
    metodo   VARCHAR(15)    NOT NULL
);
CREATE INDEX idx_devoluciones_venta ON devoluciones (venta_id);

ALTER TABLE movimientos_stock DROP CONSTRAINT movimientos_stock_tipo_check;
ALTER TABLE movimientos_stock ADD CONSTRAINT movimientos_stock_tipo_check
    CHECK (tipo IN ('INICIAL', 'AJUSTE', 'VENTA', 'ANULACION', 'DEVOLUCION'));
