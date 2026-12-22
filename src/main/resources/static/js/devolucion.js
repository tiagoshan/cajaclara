// Muestra cuánto hay que reintegrar antes de registrar la devolución.
(() => {
  const forma = document.getElementById('devolucion');
  if (!forma) return;
  const formato = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2, minimumFractionDigits: 0 });
  const salida = document.getElementById('reintegro');
  const boton = document.getElementById('btn-devolver');
  const campos = [...forma.querySelectorAll('[data-precio]')];
  const completas = [...forma.querySelectorAll('[data-completa]')].reduce((s, e) => s + Number(e.dataset.completa), 0);
  let armado = null;

  function desarmar() {
    clearTimeout(armado);
    armado = null;
    boton.textContent = 'Registrar devolución';
  }

  forma.addEventListener('input', () => {
    // igual que el servidor: sobre lo devuelto en total, menos lo ya reintegrado
    const acumulado = campos.reduce((s, c) =>
      s + Number(c.dataset.precio) * (Number(c.dataset.previas) + Number(c.value)), completas);
    const monto = Math.round(acumulado * (100 - Number(forma.dataset.descuento))) / 100 - Number(salida.dataset.devuelto);
    salida.textContent = formato.format(monto);
    boton.disabled = !campos.some(c => Number(c.value) > 0);
    desarmar();
  });

  // no se puede deshacer: pide un segundo toque
  forma.addEventListener('submit', e => {
    if (armado) return;
    e.preventDefault();
    boton.textContent = 'Toca otra vez para confirmar';
    armado = setTimeout(desarmar, 4000);
  });
})();
