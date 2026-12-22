// Ventas en espera: el ticket a medias se guarda en este navegador, por usuario.
// No aparta stock ni toma número de factura; al retomarla se usan los precios y existencias actuales.
const claveEspera = 'enEspera:' + document.querySelector('.user-pill').textContent.trim();
const bandeja = document.getElementById('en-espera');
const porId = id => document.getElementById(id);

function leerEspera() {
  try {
    return JSON.parse(localStorage.getItem(claveEspera)) || [];
  } catch (e) {
    return [];
  }
}

function guardarEspera(lista) {
  localStorage.setItem(claveEspera, JSON.stringify(lista));
  pintarEspera();
}

function fotoDelTicket() {
  return {
    id: Date.now() + '-' + Math.random().toString(36).slice(2),
    hora: new Date().toLocaleTimeString('es-CO', { hour: 'numeric', minute: '2-digit' }),
    lineas: [...ticket].map(([id, l]) => ({ id, nombre: l.nombre, cantidad: l.cantidad })),
    total: totalConDescuento(),
    descuento,
    metodo: porId('metodo-pago').value,
    cliente: porId('cliente-nombre').value,
    documento: porId('cliente-documento').value
  };
}

function ponerCliente(nombre, documento) {
  porId('cliente-nombre').value = nombre;
  porId('cliente-documento').value = documento;
  porId('cliente-nombre').dispatchEvent(new Event('input'));
}

function ponerMetodo(metodo) {
  porId('metodo-pago').value = metodo;
  porId('metodo-pago').dispatchEvent(new Event('change', { bubbles: true }));
}

function dejarEnEspera() {
  if (ticket.size === 0) {
    mostrarEstado('No hay nada que dejar en espera.', false);
    return;
  }
  guardarEspera([...leerEspera(), fotoDelTicket()]);
  ponerCliente('', '');
  ponerMetodo('EFECTIVO');
  limpiarTicket();
}

// Si hay un ticket abierto, se intercambia: pasa a la espera y entra el elegido.
function retomar(id) {
  const venta = leerEspera().find(v => v.id === id);
  if (!venta) return pintarEspera(); // ya se retomó en otra pestaña
  const resto = leerEspera().filter(v => v.id !== id);
  if (ticket.size) resto.push(fotoDelTicket());

  const avisos = [];
  limpiarTicket();
  venta.lineas.forEach(l => {
    const d = tarjetas.find(t => t.dataset.id === l.id)?.dataset;
    const stock = d ? Number(d.stock) : 0;
    if (stock <= 0) {
      avisos.push(l.nombre + ' ya no está disponible');
      return;
    }
    if (l.cantidad > stock) avisos.push('de ' + d.nombre + ' solo quedan ' + stock);
    ticket.set(l.id, { nombre: d.nombre, precio: Number(d.precio), stock, cantidad: Math.min(l.cantidad, stock) });
  });
  elegirDescuento(venta.descuento);
  ponerMetodo(venta.metodo);
  ponerCliente(venta.cliente, venta.documento);
  pintarTicket();
  guardarEspera(resto);
  if (ticket.size && totalConDescuento() !== venta.total) {
    avisos.push('el total cambió de ' + formato.format(venta.total) + ' a ' + formato.format(totalConDescuento()));
  }
  if (avisos.length) mostrarEstado('Revisa la venta: ' + avisos.join('; ') + '.', false);
}

function pintarEspera() {
  const lista = leerEspera();
  bandeja.hidden = lista.length === 0;
  bandeja.replaceChildren(crear('span', 'En espera (' + lista.length + ')', 'espera-titulo'), ...lista.map(v => {
    const unidades = v.lineas.reduce((suma, l) => suma + l.cantidad, 0);
    const talon = crear('div', '', 'talon');
    const abrir = crear('button', '', 'talon-abrir');
    abrir.type = 'button';
    abrir.title = v.lineas.map(l => l.cantidad + ' × ' + l.nombre).join('\n');
    abrir.append(crear('strong', v.cliente.trim() || v.hora),
      crear('span', unidades + ' u · ' + formato.format(v.total), 'num'));
    abrir.onclick = () => retomar(v.id);
    const quitar = crear('button', '×', 'talon-quitar');
    quitar.type = 'button';
    quitar.setAttribute('aria-label', 'Descartar la venta en espera de ' + (v.cliente.trim() || v.hora));
    quitar.onclick = () => {
      if (quitar.classList.contains('seguro')) {
        guardarEspera(leerEspera().filter(o => o.id !== v.id));
        return;
      }
      // descartar pide un segundo toque
      quitar.classList.add('seguro');
      quitar.textContent = '¿Borrar?';
      setTimeout(() => { quitar.classList.remove('seguro'); quitar.textContent = '×'; }, 3000);
    };
    talon.append(abrir, quitar);
    return talon;
  }));
}

addEventListener('storage', pintarEspera);
pintarEspera();
