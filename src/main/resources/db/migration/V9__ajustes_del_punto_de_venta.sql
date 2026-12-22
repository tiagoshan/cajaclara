CREATE TABLE ajustes_pos (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    impresora VARCHAR(200),
    columnas INTEGER NOT NULL CHECK (columnas IN (32, 48)),
    imprimir_al_cobrar BOOLEAN NOT NULL,
    abrir_cajon BOOLEAN NOT NULL
);
INSERT INTO ajustes_pos VALUES (1, NULL, 48, TRUE, TRUE);
