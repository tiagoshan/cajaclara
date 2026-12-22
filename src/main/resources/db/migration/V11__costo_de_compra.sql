-- Precio de compra. Nulo significa "no se sabe", que no es lo mismo que cero.
ALTER TABLE productos ADD COLUMN costo NUMERIC(12, 2) CHECK (costo >= 0);
-- Copia del costo al vender: cambiarlo después no altera la ganancia de ventas pasadas.
ALTER TABLE detalles_venta ADD COLUMN costo_unitario NUMERIC(12, 2);
