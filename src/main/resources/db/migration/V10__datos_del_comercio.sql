CREATE TABLE comercio (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    nombre VARCHAR(80) NOT NULL,
    nit VARCHAR(30) NOT NULL,
    direccion VARCHAR(120) NOT NULL,
    telefono VARCHAR(40) NOT NULL
);
