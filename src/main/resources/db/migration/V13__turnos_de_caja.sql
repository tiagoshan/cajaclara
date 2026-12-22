CREATE TABLE turnos (
    id          BIGSERIAL PRIMARY KEY,
    cajero_id   BIGINT         NOT NULL REFERENCES usuarios (id),
    abierto_en  TIMESTAMPTZ    NOT NULL,
    base        NUMERIC(12, 2) NOT NULL,
    cerrado_en  TIMESTAMPTZ,
    cerrado_por VARCHAR(255),
    -- foto del momento del cierre: anular una venta después no cambia un arqueo ya hecho
    ventas_efectivo      NUMERIC(14, 2),
    ventas_tarjeta       NUMERIC(14, 2),
    ventas_transferencia NUMERIC(14, 2),
    entradas    NUMERIC(14, 2),
    salidas     NUMERIC(14, 2),
    contado     NUMERIC(14, 2),
    nota        VARCHAR(200)
);
-- un solo turno abierto por cajero
CREATE UNIQUE INDEX turnos_abierto_unico ON turnos (cajero_id) WHERE cerrado_en IS NULL;

CREATE TABLE movimientos_caja (
    id       BIGSERIAL PRIMARY KEY,
    turno_id BIGINT         NOT NULL REFERENCES turnos (id),
    fecha    TIMESTAMPTZ    NOT NULL,
    -- positivo entra, negativo sale
    monto    NUMERIC(12, 2) NOT NULL,
    motivo   VARCHAR(120)   NOT NULL
);
