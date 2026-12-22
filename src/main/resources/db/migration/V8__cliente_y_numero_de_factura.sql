ALTER TABLE ventas ADD COLUMN numero BIGINT;
ALTER TABLE ventas ADD COLUMN cliente_nombre VARCHAR(120);
ALTER TABLE ventas ADD COLUMN cliente_documento VARCHAR(30);

-- Las ventas que ya existían se numeran en el orden en que se registraron.
UPDATE ventas v SET numero = n.numero
FROM (SELECT id, row_number() OVER (ORDER BY id) AS numero FROM ventas) n
WHERE v.id = n.id;

ALTER TABLE ventas ALTER COLUMN numero SET NOT NULL;
ALTER TABLE ventas ADD CONSTRAINT ventas_numero_unico UNIQUE (numero);

-- Contador en una tabla y no en una secuencia: así una venta rechazada no deja huecos.
CREATE TABLE consecutivos (
    nombre VARCHAR(30) PRIMARY KEY,
    ultimo BIGINT NOT NULL
);
INSERT INTO consecutivos (nombre, ultimo) SELECT 'factura', coalesce(max(numero), 0) FROM ventas;
