// Pantalla de caja: arma el ticket en el navegador y lo envía al servidor.
// Los precios que se ven aquí son informativos; el total real lo calcula el servidor.
const ticket = new Map();
const formato = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2, minimumFractionDigits: 0 });

function agregarProductoDesdeBoton(boton) {
  const d = boton.dataset;
  const linea = ticket.get(d.id) || { nombre: d.nombre, precio: Number(d.precio), stock: Number(d.stock), cantidad: 0 };
  if (linea.cantidad >= linea.stock) {
    mostrarEstado('No hay más unidades de ' + linea.nombre + '.', false);
    return;
  }
  linea.cantidad++;
  ticket.set(d.id, linea);
  mostrarEstado('');
  pintarTicket(d.id);
  volarAlTicket(boton);
}

function fijarCantidad(id, cantidad) {
  const linea = ticket.get(id);
  const n = Math.min(Math.max(Math.trunc(cantidad) || 0, 0), linea.stock);
  if (cantidad > linea.stock) mostrarEstado('Solo hay ' + linea.stock + ' de ' + linea.nombre + '.', false);
  else mostrarEstado('');
  if (n === 0) ticket.delete(id);
  else linea.cantidad = n;
  pintarTicket();
}

function limpiarTicket() {
  ticket.clear();
  elegirDescuento(0);
  recibido.value = '';
  mostrarEstado('');
  pintarTicket();
}

// Se usa textContent (nunca innerHTML) para que un nombre de producto no pueda inyectar código.
function crear(etiqueta, texto, clase) {
  const e = document.createElement(etiqueta);
  if (texto) e.textContent = texto;
  if (clase) e.className = clase;
  return e;
}

function pintarTicket(idNuevo) {
  const contenedor = document.getElementById('ticket-lineas');
  contenedor.replaceChildren();
  let total = 0;
  ticket.forEach((linea, id) => {
    total += linea.precio * linea.cantidad;
    const fila = crear('div', '', id === idNuevo ? 'ticket-line es-nueva' : 'ticket-line');
    const paso = crear('div', '', 'cantidad');
    const menos = crear('button', '−');
    const mas = crear('button', '+');
    const campo = crear('input', '', 'num');
    menos.type = mas.type = 'button';
    menos.setAttribute('aria-label', 'Quitar una unidad de ' + linea.nombre);
    mas.setAttribute('aria-label', 'Agregar una unidad de ' + linea.nombre);
    campo.type = 'number';
    campo.value = linea.cantidad;
    campo.setAttribute('aria-label', 'Cantidad de ' + linea.nombre);
    menos.onclick = () => fijarCantidad(id, linea.cantidad - 1);
    mas.onclick = () => fijarCantidad(id, linea.cantidad + 1);
    campo.onchange = () => fijarCantidad(id, Number(campo.value));
    paso.append(menos, campo, mas);
    fila.append(crear('span', linea.nombre, 'ticket-nombre'), paso,
                crear('span', formato.format(linea.precio * linea.cantidad), 'money'));
    contenedor.append(fila);
  });
  if (ticket.size === 0) {
    contenedor.append(crear('p', 'Aún no hay artículos en el ticket.', 'auth-sub'));
  }
  subtotal = total;
  const rebaja = total - totalConDescuento();
  document.getElementById('ticket-subtotal').textContent = formato.format(total);
  document.getElementById('ticket-rebaja').textContent = (rebaja ? '− ' : '') + formato.format(rebaja);
  pintarCambio();
  const marcador = document.getElementById('ticket-total');
  marcador.textContent = formato.format(totalConDescuento());
  marcador.classList.remove('salta');
  void marcador.offsetWidth; // reinicia la animación
  marcador.classList.add('salta');
}

const recibido = document.getElementById('recibido');
let subtotal = 0;
let descuento = 0;

function totalConDescuento() {
  return Math.round(subtotal * (100 - descuento)) / 100;
}

function elegirDescuento(porcentaje) {
  descuento = porcentaje;
  document.querySelectorAll('#descuentos .chip').forEach(c =>
    c.classList.toggle('is-on', Number(c.dataset.descuento) === porcentaje));
}

function pintarCambio() {
  const cambio = document.getElementById('ticket-cambio');
  const diferencia = recibido.value === '' ? 0 : Number(recibido.value) - totalConDescuento();
  cambio.textContent = diferencia < 0 ? 'Faltan ' + formato.format(-diferencia) : formato.format(diferencia);
  cambio.classList.toggle('falta', diferencia < 0);
}

document.getElementById('descuentos').addEventListener('click', e => {
  if (!e.target.dataset.descuento) return;
  elegirDescuento(Number(e.target.dataset.descuento));
  pintarTicket();
});
document.getElementById('billetes').addEventListener('click', e => {
  const b = e.target.dataset.billete;
  if (!b) return;
  recibido.value = b === 'exacto' ? totalConDescuento() : b;
  pintarCambio();
});
recibido.addEventListener('input', pintarCambio);
document.getElementById('metodo-pago').addEventListener('change', e => {
  document.getElementById('bloque-efectivo').hidden = e.target.value !== 'EFECTIVO';
});

function mostrarEstado(mensaje, ok) {
  const estado = document.getElementById('estado-cobro');
  estado.replaceChildren();
  if (mensaje) estado.append(crear('div', mensaje, 'alert ' + (ok ? 'alert-ok' : 'alert-err')));
}

async function confirmarVenta() {
  if (ticket.size === 0) {
    mostrarEstado('Agrega al menos un producto.', false);
    return;
  }
  const boton = document.getElementById('btn-cobrar');
  boton.disabled = true; // evita cobrar dos veces con doble clic
  try {
    const respuesta = await fetch('/caja/ventas', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        // token CSRF que Thymeleaf ya puso en el formulario de "Salir"
        'X-CSRF-TOKEN': document.querySelector('input[name="_csrf"]').value
      },
      body: JSON.stringify({
        metodoPago: document.getElementById('metodo-pago').value,
        descuento: descuento,
        clienteNombre: document.getElementById('cliente-nombre').value,
        clienteDocumento: document.getElementById('cliente-documento').value,
        recibido: recibido.value === '' ? null : Number(recibido.value),
        lineas: [...ticket].map(([id, l]) => ({ productoId: Number(id), cantidad: l.cantidad }))
      })
    });
    const cuerpo = await respuesta.json().catch(() => ({}));
    if (!respuesta.ok) {
      mostrarEstado(cuerpo.detail || 'No se pudo registrar la venta. Recarga la página.', false);
      return;
    }
    // se recarga para ver el stock y las ventas del día actualizados
    sessionStorage.setItem('ultimoRecibo', cuerpo.id);
    sessionStorage.setItem('ultimaVenta', cuerpo.factura + ' registrada: ' + formato.format(cuerpo.total)
      + (cuerpo.cambio ? '. Entregar cambio: ' + formato.format(cuerpo.cambio) : ''));
    location.reload();
  } catch (e) {
    mostrarEstado('No hay conexión con el servidor.', false);
  } finally {
    boton.disabled = false;
  }
}

const buscador = document.getElementById('buscador-productos');
const tarjetas = [...document.querySelectorAll('.prod-tile')];
let categoria = '';

function filtrarCatalogo() {
  const q = buscador.value.trim().toLowerCase();
  tarjetas.forEach(t => {
    const coincide = (t.dataset.nombre + ' ' + t.dataset.sku).toLowerCase().includes(q)
      && (!categoria || t.dataset.categoria === categoria);
    t.style.display = coincide ? '' : 'none';
  });
  const catalogo = document.getElementById('catalogo-productos');
  catalogo.querySelector('.sin-resultados')?.remove();
  if (tarjetas.every(t => t.style.display === 'none')) {
    catalogo.append(crear('p', 'Ningún producto coincide con la búsqueda.', 'sin-resultados'));
  }
}

const filtro = document.getElementById('filtro-categorias');
['', ...[...new Set(tarjetas.map(t => t.dataset.categoria))].sort()].forEach(nombre => {
  const chip = crear('button', nombre || 'Todo', nombre ? 'chip' : 'chip is-on');
  chip.type = 'button';
  chip.onclick = () => {
    categoria = nombre;
    filtro.querySelectorAll('.chip').forEach(c => c.classList.toggle('is-on', c === chip));
    filtrarCatalogo();
  };
  filtro.append(chip);
});

buscador.addEventListener('input', filtrarCatalogo);
buscador.addEventListener('keydown', e => {
  if (e.key !== 'Enter') return;
  const primera = tarjetas.find(t => t.style.display !== 'none' && !t.disabled);
  if (primera) agregarProductoDesdeBoton(primera);
});

document.addEventListener('keydown', e => {
  if (e.key === '/' && document.activeElement !== buscador) {
    e.preventDefault();
    buscador.focus();
  }
});

const ultima = sessionStorage.getItem('ultimaVenta');
if (ultima) {
  sessionStorage.removeItem('ultimaVenta');
  mostrarEstado(ultima, true);
  const enlace = crear('a', 'Imprimir recibo', 'btn btn-ghost btn-sm');
  enlace.href = '/recibos/' + Number(sessionStorage.getItem('ultimoRecibo'));
  enlace.target = '_blank';
  document.querySelector('#estado-cobro .alert').append(document.createElement('br'), enlace);
  sellarTicket();
  document.body.classList.add('ticket-abierto');
  imprimirEnPos(Number(sessionStorage.getItem('ultimoRecibo')));
}

// En pantallas angostas el ticket se abre como panel desde abajo.
document.addEventListener('click', e => {
  const boton = e.target.closest('[data-ticket]');
  if (boton) document.body.classList.toggle('ticket-abierto', boton.dataset.ticket === 'abrir');
});
document.addEventListener('keydown', e => {
  if (e.key === 'Escape') document.body.classList.remove('ticket-abierto');
});

// La barra inferior repite el total y las unidades del ticket.
function pintarBarra() {
  const unidades = [...document.querySelectorAll('#ticket-lineas .cantidad input')]
    .reduce((suma, campo) => suma + Number(campo.value), 0);
  document.getElementById('barra-unidades').textContent =
    unidades ? unidades + (unidades === 1 ? ' unidad' : ' unidades') : 'Ticket vacío';
  document.getElementById('barra-total').textContent = document.getElementById('ticket-total').textContent;
}
new MutationObserver(pintarBarra).observe(document.querySelector('.ticket'),
  { childList: true, subtree: true, characterData: true });

// El nombre del cliente se muestra en el resumen para verlo sin abrir el panel.
const cliente = document.querySelector('.cliente');
document.getElementById('cliente-nombre').addEventListener('input', e => {
  const nombre = e.target.value.trim();
  document.getElementById('cliente-resumen').textContent =
    nombre ? 'Cliente: ' + nombre : '+ Datos del cliente (opcional)';
});
document.getElementById('cliente-listo').addEventListener('click', () => cliente.open = false);
cliente.addEventListener('keydown', e => {
  if (e.key === 'Enter' || e.key === 'Escape') {
    e.preventDefault();
    e.stopPropagation();
    cliente.open = false;
    cliente.querySelector('summary').focus();
  }
});
document.addEventListener('click', e => { if (!cliente.contains(e.target)) cliente.open = false; });

// Si hay impresora térmica y el ajuste está activo, el recibo sale solo.
async function imprimirEnPos(id) {
  const respuesta = await fetch('/recibos/' + id + '/pos?automatico=true', {
    method: 'POST',
    headers: { 'X-CSRF-TOKEN': document.querySelector('input[name="_csrf"]').value }
  });
  const resultado = await respuesta.json().catch(() => ({}));
  if (resultado.mensaje) {
    document.querySelector('#estado-cobro .alert').append(document.createElement('br'), resultado.mensaje);
  }
}

escucharLector(codigo => {
  const tarjeta = tarjetas.find(t => t.dataset.sku.toLowerCase() === codigo.toLowerCase());
  if (!tarjeta) mostrarEstado('No hay un producto con el código ' + codigo + '.', false);
  else if (tarjeta.disabled) mostrarEstado(tarjeta.dataset.nombre + ' está agotado.', false);
  else agregarProductoDesdeBoton(tarjeta);
});
