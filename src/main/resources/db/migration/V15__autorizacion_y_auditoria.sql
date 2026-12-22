-- PIN con el que el administrador autoriza en la caja. Se guarda cifrado, nunca en claro.
CREATE TABLE pin_autorizacion (
    id   INT          PRIMARY KEY CHECK (id = 1),
    hash VARCHAR(100) NOT NULL
);

-- Registro de auditoría: solo se le agregan filas. Guarda el nombre, sin llave foránea.
CREATE TABLE auditoria (
    id      BIGSERIAL    PRIMARY KEY,
    fecha   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    usuario VARCHAR(255) NOT NULL,
    accion  VARCHAR(30)  NOT NULL,
    detalle VARCHAR(1000) NOT NULL
);
CREATE INDEX auditoria_accion ON auditoria (accion, id DESC);
