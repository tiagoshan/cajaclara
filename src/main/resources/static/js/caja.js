// Pantalla de caja: arma el ticket en el navegador y lo envía al servidor.
// Los precios que se ven aquí son informativos; el total real lo calcula el servidor.
const ticket = new Map();
const formato = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2, minimumFractionDigits: 0 });

function agregarProductoDesdeBoton(boton) {
  const d = boton.dataset;
  const linea = ticket.get(d.id) || nuevaLinea(d);
  if (linea.cantidad >= tope(linea)) {
    mostrarEstado('No hay más unidades de ' + linea.nombre + '.', false);
    return;
  }
  linea.cantidad++;
  ticket.set(d.id, linea);
  mostrarEstado('');
  pintarTicket(d.id);
  volarAlTicket(boton);
}

// Lo que se cambia aquí vale solo para esta factura; el catálogo no se toca.
function nuevaLinea(d) {
  const precio = Number(d.precio);
  return { productoId: d.id, original: d.nombre, nombre: d.nombre, lista: precio, precio, stock: Number(d.stock), cantidad: 0 };
}

// Con otro nombre es otro artículo: no sale del inventario, así que su stock no lo limita.
const esOtro = linea => linea.nombre.toLowerCase() !== linea.original.toLowerCase();
const tope = linea => esOtro(linea) ? 10000 : linea.stock;
let editando = null;
let ediciones = 0;

function guardarEdicion(clave, nombre, precio) {
  const linea = ticket.get(clave);
  const nueva = { ...linea, nombre: nombre.trim() || linea.original, precio };
  const editada = esOtro(nueva) || nueva.precio !== nueva.lista;
  let destino = editada ? (clave === nueva.productoId ? nueva.productoId + '~' + Date.now() + '-' + ++ediciones : clave) : nueva.productoId;
  // si vuelve a ser igual al catálogo, se une con la línea normal
  if (destino !== clave && ticket.has(destino)) nueva.cantidad += ticket.get(destino).cantidad;
  const recortada = nueva.cantidad > tope(nueva);
  nueva.cantidad = Math.min(nueva.cantidad, tope(nueva));
  const lineas = [...ticket].filter(([k]) => k !== destino || k === clave)
    .map(([k, l]) => k === clave ? [destino, nueva] : [k, l]);
  ticket.clear();
  lineas.forEach(([k, l]) => ticket.set(k, l));
  editando = null;
  mostrarEstado(recortada ? 'Solo hay ' + nueva.stock + ' de ' + nueva.original + '.' : '', false);
  pintarTicket(destino);
}

function editor(clave, linea) {
  const caja = crear('div', '', 'ticket-line editor');
  const nombre = crear('input', '', 'input');
  const precio = crear('input', '', 'input money');
  const aviso = crear('p', '', 'editor-aviso');
  nombre.value = linea.nombre;
  nombre.maxLength = 120;
  nombre.setAttribute('aria-label', 'Nombre en esta factura');
  precio.type = 'number';
  precio.min = '0.01';
  precio.step = '0.01';
  precio.value = linea.precio;
  precio.setAttribute('aria-label', 'Precio unitario en esta factura');
  const avisar = () => {
    const otro = esOtro({ ...linea, nombre: nombre.value.trim() || linea.original });
    aviso.textContent = otro ? 'Otro artículo: no se descuenta del stock de ' + linea.original + '.'
      : 'Se descuenta del stock de ' + linea.original + '.';
    aviso.classList.toggle('otro', otro);
  };
  const guardar = () => {
    if (!(Number(precio.value) >= 0.01)) return precio.focus();
    guardarEdicion(clave, nombre.value, Math.round(Number(precio.value) * 100) / 100);
  };
  const cancelar = () => { editando = null; pintarTicket(); };
  const listo = crear('button', 'Aplicar', 'btn btn-primary btn-sm');
  const no = crear('button', 'Cancelar', 'btn btn-ghost btn-sm');
  listo.type = no.type = 'button';
  listo.onclick = guardar;
  no.onclick = cancelar;
  nombre.oninput = avisar;
  caja.onkeydown = e => {
    if (e.key === 'Enter' && e.target.tagName === 'INPUT') { e.preventDefault(); guardar(); }
    if (e.key === 'Escape') { e.stopPropagation(); cancelar(); }
  };
  avisar();
  caja.append(nombre, precio, aviso, no, listo);
  return caja;
}

function fijarCantidad(id, cantidad) {
  const linea = ticket.get(id);
  const n = Math.min(Math.max(Math.trunc(cantidad) || 0, 0), tope(linea));
  if (cantidad > tope(linea)) mostrarEstado('Solo hay ' + linea.stock + ' de ' + linea.nombre + '.', false);
  else mostrarEstado('');
  if (n === 0) {
    botarLinea(document.querySelector('.ticket-line[data-clave="' + id + '"]'));
    ticket.delete(id);
  } else linea.cantidad = n;
  pintarTicket();
}

function limpiarTicket() {
  ticket.clear();
  editando = null;
  elegirDescuento(0);
  recibido.value = '';
  pagoTarjeta.value = pagoTransferencia.value = '';
  const fiado = document.getElementById('cliente-fiado');
  if (fiado) fiado.value = '';
  mostrarEstado('');
  pintarTicket();
}

// El botón de la cesta: igual que limpiar, pero a la vista de todos.
function botarTicket() {
  if (ticket.size > 0) arrugarTicket(document.getElementById('ticket-lineas'));
  limpiarTicket();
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
    if (id === editando) {
      contenedor.append(editor(id, linea));
      return;
    }
    const fila = crear('div', '', id === idNuevo ? 'ticket-line es-nueva' : 'ticket-line');
    fila.dataset.clave = id;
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
    const nombre = crear('button', linea.nombre, 'ticket-nombre');
    nombre.type = 'button';
    nombre.title = 'Cambiar nombre o precio solo en esta factura';
    nombre.onclick = () => {
      editando = id;
      pintarTicket();
      contenedor.querySelector('.editor input').select();
    };
    if (esOtro(linea) || linea.precio !== linea.lista) {
      nombre.append(crear('small', esOtro(linea) ? 'No descuenta stock' : 'Precio cambiado', 'editada'));
    }
    fila.append(nombre, paso,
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
  pintarCupo();
  const marcador = document.getElementById('ticket-total');
  marcador.textContent = formato.format(totalConDescuento());
  marcador.classList.remove('salta');
  void marcador.offsetWidth; // reinicia la animación
  marcador.classList.add('salta');
}

// Cuánto debe el cliente elegido y si el ticket le cabe en el cupo.
function pintarCupo() {
  const opcion = document.getElementById('cliente-fiado')?.selectedOptions[0];
  const aviso = document.getElementById('fiado-cupo');
  if (!aviso) return;
  const datos = opcion?.dataset || {};
  aviso.textContent = opcion?.value
    ? 'Debe ' + formato.format(Number(datos.debe)) + ' · disponible ' + formato.format(Number(datos.disponible)) : '';
  aviso.classList.toggle('pasado', Boolean(opcion?.value) && totalConDescuento() > Number(datos.disponible));
}
document.getElementById('cliente-fiado')?.addEventListener('change', pintarCupo);

const recibido = document.getElementById('recibido');
const pagoTarjeta = document.getElementById('pago-tarjeta');
const pagoTransferencia = document.getElementById('pago-transferencia');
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

const esMixto = () => document.getElementById('metodo-pago').value === 'MIXTO';

// En un pago mixto, el efectivo es lo que no se paga con tarjeta ni transferencia.
function parteEnEfectivo() {
  if (!esMixto()) return totalConDescuento();
  return Math.round((totalConDescuento() - Number(pagoTarjeta.value) - Number(pagoTransferencia.value)) * 100) / 100;
}

function pintarMixto() {
  const resto = parteEnEfectivo();
  const marca = document.getElementById('mixto-efectivo');
  marca.textContent = resto < 0 ? 'Sobran ' + formato.format(-resto) : formato.format(resto);
  marca.classList.toggle('falta', resto < 0);
  pintarBarraMixta(resto);
}

// La barra reparte el total entre los tres métodos; en rojo si lo escrito se pasa.
function pintarBarraMixta(resto) {
  const barra = document.getElementById('barra-mixto');
  const total = Math.max(totalConDescuento(), Number(pagoTarjeta.value) + Number(pagoTransferencia.value));
  [Number(pagoTarjeta.value), Number(pagoTransferencia.value), Math.max(resto, 0)].forEach((parte, i) =>
    barra.children[i].style.width = (total > 0 ? Math.max(parte, 0) / total * 100 : 0) + '%');
  barra.classList.toggle('sobra', resto < 0);
}

function pintarCambio() {
  pintarMixto();
  const cambio = document.getElementById('ticket-cambio');
  const diferencia = recibido.value === '' ? 0 : Number(recibido.value) - Math.max(parteEnEfectivo(), 0);
  contarHasta(cambio, diferencia, v => v < 0 ? 'Faltan ' + formato.format(-v) : formato.format(v));
  cambio.classList.toggle('falta', diferencia < 0);
  // el cambio por devolver se resalta cada vez que cambia
  if (cambio.porDevolver !== diferencia) {
    cambio.porDevolver = diferencia;
    cambio.classList.remove('por-devolver');
    void cambio.offsetWidth;
    cambio.classList.toggle('por-devolver', diferencia > 0);
  }
}

document.getElementById('descuentos').addEventListener('click', e => {
  if (!e.target.dataset.descuento) return;
  elegirDescuento(Number(e.target.dataset.descuento));
  pintarTicket();
});
document.getElementById('billetes').addEventListener('click', e => {
  const b = e.target.dataset.billete;
  if (!b) return;
  recibido.value = b === 'exacto' ? Math.max(parteEnEfectivo(), 0) : b;
  pintarCambio();
});
recibido.addEventListener('input', pintarCambio);
// Las tarjetas escriben en el selector oculto y se marcan según lo que este diga.
document.querySelectorAll('.metodo').forEach(boton => boton.addEventListener('click', () => {
  const selector = document.getElementById('metodo-pago');
  selector.value = boton.dataset.metodo;
  selector.dispatchEvent(new Event('change', { bubbles: true }));
}));

document.getElementById('metodo-pago').addEventListener('change', e => {
  document.querySelectorAll('.metodo').forEach(boton =>
    boton.setAttribute('aria-pressed', String(boton.dataset.metodo === e.target.value)));
  document.getElementById('bloque-efectivo').hidden = !['EFECTIVO', 'MIXTO'].includes(e.target.value);
  document.getElementById('bloque-mixto').hidden = !esMixto();
  const fiado = e.target.value === 'FIADO';
  document.getElementById('bloque-fiado').hidden = !fiado;
  // en un fiado, los datos salen del cliente registrado
  document.querySelector('.cliente').hidden = fiado;
  pintarCupo();
  pintarCambio();
});
pagoTarjeta.addEventListener('input', pintarCambio);
pagoTransferencia.addEventListener('input', pintarCambio);

function mostrarEstado(mensaje, ok) {
  const estado = document.getElementById('estado-cobro');
  estado.replaceChildren();
  if (mensaje) estado.append(crear('div', mensaje, 'alert ' + (ok ? 'alert-ok' : 'alert-err')));
}

// Lo que el servidor necesita para cobrar o cotizar este ticket.
function datosDelTicket() {
  return {
    metodoPago: document.getElementById('metodo-pago').value,
    descuento: descuento,
    clienteNombre: document.getElementById('cliente-nombre').value,
    clienteDocumento: document.getElementById('cliente-documento').value,
    clienteId: Number(document.getElementById('cliente-fiado')?.value) || null,
    recibido: recibido.value === '' ? null : Number(recibido.value),
    tarjeta: esMixto() ? Number(pagoTarjeta.value) : null,
    transferencia: esMixto() ? Number(pagoTransferencia.value) : null,
    lineas: [...ticket.values()].map(l => ({
      productoId: Number(l.productoId),
      cantidad: l.cantidad,
      nombre: esOtro(l) ? l.nombre : null,
      precio: l.precio !== l.lista ? l.precio : null
    }))
  };
}

// Imprime el ticket como cotización: no cobra, no descuenta stock y el ticket se queda como está.
async function cotizar() {
  if (ticket.size === 0) {
    mostrarEstado('Agrega al menos un producto.', false);
    return;
  }
  const pedir = ruta => fetch(ruta, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': document.querySelector('input[name="_csrf"]').value },
    body: JSON.stringify({ ...datosDelTicket(), recibido: null })
  });
  try {
    const respuesta = await pedir('/caja/cotizacion/pos');
    const resultado = await respuesta.json().catch(() => ({}));
    if (!respuesta.ok) {
      mostrarEstado(resultado.detail || 'No se pudo cotizar. Recarga la página.', false);
    } else if (resultado.sinImpresora) {
      const pagina = await pedir('/caja/cotizacion');
      if (!pagina.ok) return mostrarEstado('No se pudo cotizar. Recarga la página.', false);
      imprimirPagina(await pagina.text());
    } else {
      mostrarEstado(resultado.mensaje, resultado.impreso);
    }
  } catch (e) {
    mostrarEstado('No hay conexión con el servidor.', false);
  }
}

async function confirmarVenta(pin) {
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
      body: JSON.stringify({ ...datosDelTicket(), pin: pin || null })
    });
    const cuerpo = await respuesta.json().catch(() => ({}));
    if (cuerpo.pinRequerido) {
      // el servidor decide cuándo hace falta; aquí solo se pregunta y se reintenta el cobro
      if (tecladoPin.abierto()) tecladoPin.error(cuerpo.detail);
      else tecladoPin.abrir(cuerpo.detail.replace(/^.*autorizar: /, ''), confirmarVenta);
      return;
    }
    if (!respuesta.ok) {
      tecladoPin.cerrar();
      mostrarEstado(cuerpo.detail || 'No se pudo registrar la venta. Recarga la página.', false);
      return;
    }
    await tecladoPin.exito();
    // se recarga para ver el stock y las ventas del día actualizados
    sessionStorage.setItem('ultimoRecibo', cuerpo.id);
    sessionStorage.setItem('ultimaVenta', cuerpo.factura + ' registrada: ' + formato.format(cuerpo.total)
      + (cuerpo.cambio ? '. Entregar cambio: ' + formato.format(cuerpo.cambio) : ''));
    location.reload();
  } catch (e) {
    tecladoPin.cerrar();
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
  if (e.key === '/' && !e.target.matches('input, textarea')) {
    e.preventDefault();
    buscador.focus();
  }
});

const ultima = sessionStorage.getItem('ultimaVenta');
if (ultima) {
  sessionStorage.removeItem('ultimaVenta');
  mostrarEstado(ultima, true);
  const idRecibo = Number(sessionStorage.getItem('ultimoRecibo'));
  const aviso = crear('span', '', 'aviso-impresion');
  const boton = crear('button', 'Imprimir recibo', 'btn btn-ghost btn-sm');
  boton.type = 'button';
  const avisar = texto => { aviso.textContent = texto; };
  boton.onclick = async () => {
    boton.disabled = true;
    await imprimirRecibo(idRecibo, avisar);
    boton.disabled = false;
  };
  document.querySelector('#estado-cobro .alert').append(document.createElement('br'), boton, aviso);
  sellarTicket();
  document.body.classList.add('ticket-abierto');
  imprimirRecibo(idRecibo, avisar, true);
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

escucharLector(codigo => {
  if (tecladoPin.abierto()) return;
  const tarjeta = tarjetas.find(t => t.dataset.sku.toLowerCase() === codigo.toLowerCase());
  if (!tarjeta) mostrarEstado('No hay un producto con el código ' + codigo + '.', false);
  else if (tarjeta.disabled) mostrarEstado(tarjeta.dataset.nombre + ' está agotado.', false);
  else agregarProductoDesdeBoton(tarjeta);
});
