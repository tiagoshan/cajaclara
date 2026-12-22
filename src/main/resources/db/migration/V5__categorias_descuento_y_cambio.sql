ALTER TABLE productos ADD COLUMN categoria VARCHAR(40) NOT NULL DEFAULT 'General';

ALTER TABLE ventas ADD COLUMN descuento_porcentaje INTEGER NOT NULL DEFAULT 0
    CHECK (descuento_porcentaje BETWEEN 0 AND 50);
ALTER TABLE ventas ADD COLUMN recibido NUMERIC(19, 2);
