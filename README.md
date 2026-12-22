# CajaClara

Sistema de inventario y caja para una tienda pequeña. El administrador gestiona el inventario y revisa las cifras; el cajero registra las ventas y el stock se descuenta solo.

![Pantalla de caja](docs/caja.png)

## Qué se puede hacer

| Sección | Opciones |
|---|---|
| **Clientes** | Fiado con cupo por cliente, abonos, deuda total por cobrar e historial de cada cuenta |
| **Turno** | Apertura con base, entradas y salidas de efectivo, conteo por billetes y cierre imprimible |
| **Caja** | Cobro mixto (una factura repartida entre efectivo, tarjeta y transferencia; el cierre de caja suma cada parte), imprimir cotización, animaciones al borrar un artículo o el ticket, cambiar nombre o precio en una sola factura, ventas en espera, filtro por categoría, cantidades editables, descuento, cálculo del cambio y recibo para impresora térmica, datos del cliente y lector de códigos. Animaciones al dejar y recuperar ventas en espera, en el cambio a devolver y en el reparto del pago mixto. |
| **Ventas** | Devoluciones parciales, filtros por fecha, método y estado; anulación con devolución del stock; exportación a CSV |
| **Compras** | Proveedores y facturas de compra: suman la mercancía al stock y recalculan el costo promedio |
| **Productos** | Precio de compra y margen, búsqueda, filtros, orden por columna, ajuste de stock e historial de movimientos |
| **Auditoría** | Quién cambió precios, anuló, devolvió, cerró turnos o falló el PIN (solo administrador) |
| **Configuración** | PIN de autorización, datos del comercio, elección de la impresora, prueba de impresión y cajón |
| **Panel** | Ganancia del periodo, ventas por día, productos más vendidos, métodos de pago y productos por reponer |

![Panel con gráficas de ventas](docs/panel.png)

Además de la interfaz web, incluye una API REST documentada:

![Documentación de la API en Swagger](docs/screenshot.png)

## Tecnologías

Java 17 · Spring Boot · Spring Security (JWT) · Spring Data JPA · Thymeleaf · PostgreSQL · Flyway · Swagger · JUnit y Testcontainers · Docker · GitHub Actions

## Reglas del negocio

| Regla | Cómo se cumple |
|---|---|
| Un cajero no cambia precios solo | Cambiar nombre o precio, o dar más del 5 % de descuento, pide el PIN del administrador; 5 fallos lo bloquean 5 minutos |
| Lo delicado queda registrado | La auditoría guarda usuario, fecha y valores, y la app no permite editarla |
| No se vende más de lo que hay | La venta se rechaza con `409 Conflict` |
| La caja se cuadra por turno | Base + ventas en efectivo + entradas − salidas; las ventas anuladas no cuentan |
| Un cierre no cambia | Guarda sus cifras: anular una venta después no altera el arqueo |
| Se puede devolver parte de una venta | El reintegro respeta el descuento, el stock vuelve salvo que esté dañado y el efectivo sale del turno abierto |
| Lo devuelto no se anula dos veces | Una venta con devoluciones ya no se puede anular: se devuelve lo que falte |
| Cotizar no es vender | No guarda la venta, no descuenta stock ni gasta número de factura |
| Con otro nombre es otro artículo | No descuenta stock del producto base, ni lo devuelve al anular |
| Un cambio en caja no toca el catálogo | La línea guarda el nombre y precio cobrados, y el detalle muestra los originales |
| Una venta es todo o nada | Toda la venta ocurre en una transacción |
| Dos cajeros no venden la misma última unidad | Se bloquean las filas de los productos (`SELECT ... FOR UPDATE`), siempre en el mismo orden |
| Cambiar un precio no altera ventas pasadas | Cada línea guarda el precio y el costo del momento |
| El precio de compra es solo del administrador | El cajero no lo recibe en pantalla ni por la API |
| No se inventa ganancia | El costo es opcional; lo vendido sin costo no cuenta y el panel avisa cuántas unidades son |
| La numeración de facturas no tiene huecos | El consecutivo (`FAC-000001`) se toma dentro de la misma transacción de la venta |
| Anular una venta devuelve el stock una sola vez | La venta se bloquea y queda marcada con quién la anuló y por qué |
| Todo cambio de stock deja rastro | Ventas, anulaciones y ajustes se guardan como movimientos |

Cada regla tiene su prueba en [`VentaTests`](src/test/java/com/tiagoshan/cajaclara/ventas/VentaTests.java).

## PIN de autorización

El administrador lo crea en **Configuración** (4 a 8 números); se guarda cifrado. También se puede definir un valor inicial con la variable `APP_PIN_AUTORIZACION`. Con el perfil `demo` es `4321`. En la caja se digita en un teclado tipo cajero que aparece sobre el ticket.

## Fiado y clientes

El administrador registra al cliente en **Clientes** y le da un cupo. En la caja, el método **Fiado** pide elegir el cliente y rechaza la venta si supera lo disponible. El cajero puede consultar las deudas y recibir abonos; los abonos en efectivo entran al turno abierto de quien los recibe.

La deuda se calcula a partir de las ventas fiadas, menos devoluciones y abonos. Devolver artículos de una venta fiada descuenta la deuda en vez de entregar dinero, y anularla la retira.

## Cobro mixto

Con el método **Mixto** se escribe lo pagado con tarjeta y por transferencia; el resto es efectivo, y el cambio se calcula sobre esa parte. Deben intervenir al menos dos métodos. Si luego hay devoluciones, el panel las reparte en proporción.

## Compras

El administrador registra cada factura del proveedor con sus productos, cantidades y costo por unidad. La mercancía entra al stock, queda en el historial del producto y en la auditoría, y el costo pasa a ser el promedio entre lo que había y lo que llega: con 10 unidades a $ 1.000 y 30 nuevas a $ 2.000, el costo queda en $ 1.750. No se puede repetir el número de factura de un mismo proveedor. Una compra registrada no se puede anular: si hubo un error, se corrige con un ajuste de stock y editando el costo del producto.

## Ventas en espera

El botón del reloj (**Poner en espera**) aparta el ticket a medias para atender a otra persona. Al tocarlo se retoma, y si había otro ticket abierto, los dos se intercambian.

Se guardan en el navegador de esa caja, separadas por usuario. No apartan stock ni consumen número de factura: al retomar se usan los precios y existencias del momento, y la caja avisa si algo cambió.

## Recibo e impresión POS

Al cobrar, o desde el detalle de una venta, **Imprimir recibo** lo imprime en 80 mm o 58 mm, según lo elegido en **Configuración**. La hoja del recibo también está en `/recibos/{id}`. El cajero solo puede imprimir los recibos de sus ventas.

Cada venta recibe un número consecutivo que se conserva aunque se anule. El nombre y el documento del cliente son opcionales; sin ellos el recibo dice "Consumidor final".

Los datos del comercio se editan en **Configuración**; mientras no se guarden, se usan `NEGOCIO_NOMBRE`, `NEGOCIO_NIT`, `NEGOCIO_DIRECCION` y `NEGOCIO_TELEFONO`.

**Imprimir recibo** no cambia de pantalla: envía el recibo a la impresora POS o, si no se detecta una, abre el diálogo de impresión del navegador.

> El recibo **no es una factura electrónica**: la numeración es interna, no está autorizada ni se envía a la DIAN.

### Dispositivos POS

La aplicación debe ejecutarse en el mismo computador al que se conectan los equipos.

| Dispositivo | Cómo funciona |
|---|---|
| Impresora térmica ESC/POS | Se instala en el sistema operativo y se detecta sola si su nombre es el de una impresora de recibos; si no, se elige en **Configuración** |
| Cajón monedero | Conectado a la impresora; se abre en las ventas en efectivo |
| Lector de códigos de barras | Funciona como teclado, sin configuración. El código debe coincidir con el SKU del producto |

No hay integración con datáfonos, que depende de cada proveedor de pagos. La impresión directa está probada con pruebas automáticas, **no con un equipo físico**.

## Cómo ejecutarlo

Requisitos: Java 17, Maven y Docker.

```bash
docker compose up -d --wait
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Abre http://localhost:8080 para la interfaz web, o http://localhost:8080/swagger-ui.html para la API.

El perfil `demo` crea productos de ejemplo, un historial de ventas inventado para el panel y dos usuarios **solo para pruebas en tu equipo**:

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
| `POST /api/ventas/{id}/anulacion` | Admin | Anula una venta |
| `POST /api/productos/{id}/ajustes` | Admin | Suma o resta stock con un motivo |
| `GET /api/productos/{id}/movimientos` | Admin | Historial de stock |

## Pruebas

```bash
mvn verify
```

Las pruebas levantan su propio PostgreSQL con Testcontainers, así que Docker debe estar encendido.

## Pendiente

- Probar con impresora, cajón y lector físicos
- Integración con datáfono
- Facturación electrónica a través de un proveedor autorizado por la DIAN
- Despliegue
