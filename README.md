# CajaClara

Sistema de inventario y caja para una tienda pequeña. El administrador gestiona los productos, el cajero registra las ventas y el stock se descuenta solo.

![Pantalla de caja](docs/caja.png)

Incluye una interfaz web y una API REST documentada:

![Documentación de la API en Swagger](docs/screenshot.png)

## Tecnologías

Java 17 · Spring Boot · Spring Security (JWT) · Spring Data JPA · Thymeleaf · PostgreSQL · Flyway · Swagger · JUnit y Testcontainers · Docker · GitHub Actions

## Reglas del negocio

| Regla | Cómo se cumple |
|---|---|
| No se vende más de lo que hay | La venta se rechaza con `409 Conflict` |
| Una venta es todo o nada | Toda la venta ocurre en una transacción |
| Dos cajeros no venden la misma última unidad | Se bloquean las filas de los productos (`SELECT ... FOR UPDATE`), siempre en el mismo orden |
| Cambiar un precio no altera ventas pasadas | Cada línea guarda el precio del momento |

Cada regla tiene su prueba en [`VentaTests`](src/test/java/com/tiagoshan/cajaclara/ventas/VentaTests.java).

## Cómo ejecutarlo

Requisitos: Java 17, Maven y Docker.

```bash
docker compose up -d --wait
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Abre http://localhost:8080 para la interfaz web, o http://localhost:8080/swagger-ui.html para la API.

El perfil `demo` crea productos de ejemplo y dos usuarios **solo para pruebas en tu equipo**:

| Usuario | Contraseña | Puede |
|---|---|---|
| `admin` | `demo-admin-local` | Gestionar productos, vender y consultar ventas |
| `cajero` | `demo-cajero-local` | Consultar productos y vender |

Para probar la API: ejecuta `POST /api/auth/login`, copia el `token`, pulsa **Authorize** y pégalo.

Sin el perfil `demo` no se crea ningún usuario; define `ADMIN_PASSWORD`, `CAJERO_PASSWORD` y `JWT_SECRET` (mínimo 32 caracteres) como variables de entorno.

## Rutas

| Ruta | Rol | Qué hace |
|---|---|---|
| `POST /api/auth/login` | Público | Devuelve el token |
| `GET /api/productos` | Ambos | Lista y busca (`?q=`) |
| `POST`, `PUT`, `DELETE /api/productos` | Admin | Crea, edita y desactiva |
| `POST /api/ventas` | Ambos | Registra una venta |
| `GET /api/ventas` | Admin | Consulta las ventas |

## Pruebas

```bash
mvn verify
```

Las pruebas levantan su propio PostgreSQL con Testcontainers, así que Docker debe estar encendido.

## Pendiente

- Despliegue
