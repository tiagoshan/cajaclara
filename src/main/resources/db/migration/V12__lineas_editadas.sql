-- Cambios hechos en caja solo para una factura. Si hay nombre propio, la línea es otro artículo y no mueve stock.
ALTER TABLE detalles_venta ADD COLUMN nombre_editado VARCHAR(120);
-- Precio de catálogo en el momento, solo cuando la línea se editó.
ALTER TABLE detalles_venta ADD COLUMN precio_lista NUMERIC(12, 2);
