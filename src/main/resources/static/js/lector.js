// Un lector de códigos es un teclado muy rápido que termina con Enter.
function escucharLector(alLeer) {
  let codigo = '', ultima = 0, campo = null, valorAntes = '';
  document.addEventListener('keydown', e => {
    const ahora = performance.now();
    if (ahora - ultima > 50) {
      codigo = '';
      campo = e.target.matches('input, textarea') ? e.target : null;
      valorAntes = campo ? campo.value : '';
    }
    ultima = ahora;
    if (e.key.length === 1) {
      codigo += e.key;
    } else if (e.key === 'Enter' && codigo.length >= 3) {
      e.preventDefault();
      e.stopImmediatePropagation();
      if (campo) {
        campo.value = valorAntes;
        campo.dispatchEvent(new Event('input', { bubbles: true }));
      }
      alLeer(codigo);
      codigo = '';
    } else if (e.key !== 'Shift') {
      codigo = '';
    }
  }, true);
}
