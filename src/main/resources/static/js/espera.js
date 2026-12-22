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
    lineas: [...ticket].map(([id, l]) => ({ id, productoId: l.productoId, nombre: l.nombre, cantidad: l.cantidad,
      precio: l.precio !== l.lista ? l.precio : null })),
    total: totalConDescuento(),
    descuento,
    metodo: porId('metodo-pago').value,
    tarjeta: porId('pago-tarjeta').value,
    transferencia: porId('pago-transferencia').value,
    cliente: porId('cliente-nombre').value,
    fiadoA: porId('cliente-fiado')?.value || '',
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
  guardarEnReloj(porId('ticket-lineas'));
  limpiarTicket();
}

// Si hay un ticket abierto, se intercambia: pasa a la espera y entra el elegido.
function retomar(id) {
  const venta = leerEspera().find(v => v.id === id);
  if (!venta) return pintarEspera(); // ya se retomó en otra pestaña
  const resto = leerEspera().filter(v => v.id !== id);
  if (ticket.size) resto.push(fotoDelTicket());

  const avisos = [];
  if (ticket.size) guardarEnReloj(porId('ticket-lineas'));
  limpiarTicket();
  venta.lineas.forEach(l => {
    const d = tarjetas.find(t => t.dataset.id === (l.productoId || l.id))?.dataset;
    const linea = d && nuevaLinea(d);
    // el nombre y el precio cambiados a mano se conservan
    if (linea && l.id.includes('~')) {
      linea.nombre = l.nombre;
      if (l.precio !== null) linea.precio = l.precio;
    }
    if (!linea || tope(linea) <= 0) {
      avisos.push(l.nombre + ' ya no está disponible');
      return;
    }
    if (l.cantidad > tope(linea)) avisos.push('de ' + linea.nombre + ' solo quedan ' + tope(linea));
    linea.cantidad = Math.min(l.cantidad, tope(linea));
    ticket.set(l.id, linea);
  });
  elegirDescuento(venta.descuento);
  porId('pago-tarjeta').value = venta.tarjeta || '';
  porId('pago-transferencia').value = venta.transferencia || '';
  ponerMetodo(venta.metodo);
  ponerCliente(venta.cliente, venta.documento);
  if (porId('cliente-fiado')) porId('cliente-fiado').value = venta.fiadoA || '';
  pintarTicket();
  guardarEspera(resto);
  sacarDelReloj(porId('ticket-lineas'));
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
