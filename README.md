# CajaClara

API REST de inventario y caja para una tienda pequeña. **En construcción.**

## Requisitos

Java 17, Maven y Docker.

## Cómo ejecutarlo

```bash
docker compose up -d --wait
mvn spring-boot:run
```

- Estado: http://localhost:8080/actuator/health
- Swagger: http://localhost:8080/swagger-ui.html

## Pruebas

```bash
mvn verify
```

Las pruebas levantan su propio PostgreSQL con Testcontainers, así que Docker debe estar encendido.

## Avance

- [x] Base del proyecto, PostgreSQL y CI
- [ ] Productos
- [ ] Usuarios y JWT
- [ ] Ventas y stock
- [ ] Datos de ejemplo y capturas
