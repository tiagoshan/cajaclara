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

function quitarUno(id) {
  const linea = ticket.get(id);
  if (--linea.cantidad === 0) ticket.delete(id);
  pintarTicket();
}

function limpiarTicket() {
  ticket.clear();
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
    fila.append(crear('span', linea.cantidad + ' × ' + linea.nombre),
                crear('span', formato.format(linea.precio * linea.cantidad), 'money'));
    const quitar = crear('button', '−', 'btn btn-danger-soft btn-sm');
    quitar.type = 'button';
    quitar.setAttribute('aria-label', 'Quitar una unidad de ' + linea.nombre);
    quitar.onclick = () => quitarUno(id);
    fila.append(quitar);
    contenedor.append(fila);
  });
  if (ticket.size === 0) {
    contenedor.append(crear('p', 'Aún no hay artículos en el ticket.', 'auth-sub'));
  }
  const marcador = document.getElementById('ticket-total');
  marcador.textContent = formato.format(total);
  marcador.classList.remove('salta');
  void marcador.offsetWidth; // reinicia la animación
  marcador.classList.add('salta');
}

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
        lineas: [...ticket].map(([id, l]) => ({ productoId: Number(id), cantidad: l.cantidad }))
      })
    });
    const cuerpo = await respuesta.json().catch(() => ({}));
    if (!respuesta.ok) {
      mostrarEstado(cuerpo.detail || 'No se pudo registrar la venta. Recarga la página.', false);
      return;
    }
    // se recarga para ver el stock y las ventas del día actualizados
    sessionStorage.setItem('ultimaVenta', 'Venta #' + cuerpo.id + ' registrada: ' + formato.format(cuerpo.total));
    location.reload();
  } catch (e) {
    mostrarEstado('No hay conexión con el servidor.', false);
  } finally {
    boton.disabled = false;
  }
}

const buscador = document.getElementById('buscador-productos');
buscador.addEventListener('input', () => {
  const q = buscador.value.trim().toLowerCase();
  document.querySelectorAll('.prod-tile').forEach(t => {
    const texto = (t.dataset.nombre + ' ' + t.dataset.sku).toLowerCase();
    t.style.display = texto.includes(q) ? '' : 'none';
  });
  const catalogo = document.getElementById('catalogo-productos');
  catalogo.querySelector('.sin-resultados')?.remove();
  if (![...catalogo.querySelectorAll('.prod-tile')].some(t => t.style.display !== 'none')) {
    catalogo.append(crear('p', 'Ningún producto coincide con "' + buscador.value.trim() + '".', 'sin-resultados'));
  }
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
  sellarTicket();
}
