// Conteo del cierre: suma billetes y dice al instante si la caja cuadra.
(() => {
  const forma = document.querySelector('.conteo');
  if (!forma) return;
  const formato = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2, minimumFractionDigits: 0 });
  const esperado = Number(forma.dataset.esperado);
  const contado = document.getElementById('contado');
  const veredicto = document.getElementById('veredicto');
  const boton = document.getElementById('btn-cerrar');
  const billetes = [...forma.querySelectorAll('[data-valor]')];

  function juzgar() {
    const diferencia = Math.round((Number(contado.value) - esperado) * 100) / 100;
    const estado = contado.value === '' ? '' : diferencia === 0 ? 'cuadra' : diferencia > 0 ? 'sobra' : 'falta';
    const texto = { '': 'Cuenta el efectivo', cuadra: '✓ La caja cuadra',
      sobra: 'Sobran ' + formato.format(diferencia), falta: 'Faltan ' + formato.format(-diferencia) }[estado];
    if (veredicto.dataset.estado !== estado) {
      veredicto.classList.remove('salta');
      void veredicto.offsetWidth; // reinicia la animación
      veredicto.classList.add('salta');
    }
    veredicto.dataset.estado = estado;
    veredicto.textContent = texto;
    desarmar();
  }

  // cerrar no se puede deshacer: pide un segundo toque
  let armado = null;
  function desarmar() {
    clearTimeout(armado);
    armado = null;
    boton.textContent = 'Cerrar turno';
  }
  forma.addEventListener('submit', e => {
    if (armado) return;
    e.preventDefault();
    boton.textContent = 'Toca otra vez para cerrar';
    armado = setTimeout(desarmar, 4000);
  });

  billetes.forEach(b => b.addEventListener('input', () => {
    contado.value = billetes.reduce((suma, c) => suma + Number(c.value) * Number(c.dataset.valor), 0);
    juzgar();
  }));
  contado.addEventListener('input', juzgar);
  // Enter en un billete no debe cerrar el turno
  forma.addEventListener('keydown', e => { if (e.key === 'Enter' && e.target.tagName === 'INPUT') e.preventDefault(); });
})();
