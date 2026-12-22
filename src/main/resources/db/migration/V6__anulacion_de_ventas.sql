ALTER TABLE ventas ADD COLUMN anulada_en TIMESTAMPTZ;
ALTER TABLE ventas ADD COLUMN anulada_por VARCHAR(60);
ALTER TABLE ventas ADD COLUMN motivo_anulacion VARCHAR(200);
CREATE INDEX idx_ventas_fecha ON ventas (fecha);
