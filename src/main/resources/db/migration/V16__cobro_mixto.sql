-- Una venta MIXTO guarda cuánto se pagó con cada método; las demás dejan estas columnas vacías.
ALTER TABLE ventas DROP CONSTRAINT ventas_metodo_pago_check;
ALTER TABLE ventas ADD CONSTRAINT ventas_metodo_pago_check
    CHECK (metodo_pago IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'MIXTO'));
ALTER TABLE ventas ADD COLUMN pago_efectivo NUMERIC(12, 2);
ALTER TABLE ventas ADD COLUMN pago_tarjeta NUMERIC(12, 2);
ALTER TABLE ventas ADD COLUMN pago_transferencia NUMERIC(12, 2);
