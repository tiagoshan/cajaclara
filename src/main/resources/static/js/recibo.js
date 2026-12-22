// El ancho del papel se recuerda en este equipo.
const estiloPagina = document.head.appendChild(document.createElement('style'));
const chipsAncho = [...document.querySelectorAll('[data-ancho]')];

function usarAncho(ancho) {
  document.body.classList.toggle('papel-58', ancho === '58');
  estiloPagina.textContent = '@page { margin: 0; }';
  chipsAncho.forEach(c => {
    c.classList.toggle('is-on', c.dataset.ancho === ancho);
    c.setAttribute('aria-pressed', c.dataset.ancho === ancho);
  });
  localStorage.setItem('anchoRecibo', ancho);
}

chipsAncho.forEach(c => c.addEventListener('click', () => usarAncho(c.dataset.ancho)));
document.getElementById('imprimir').addEventListener('click', () => window.print());
usarAncho(localStorage.getItem('anchoRecibo') === '58' ? '58' : '80');

document.getElementById('imprimir-pos').addEventListener('click', async e => {
  const estado = document.getElementById('estado-pos');
  const respuesta = await fetch('/recibos/' + e.target.dataset.id + '/pos', {
    method: 'POST',
    headers: { 'X-CSRF-TOKEN': document.querySelector('input[name="_csrf"]').value }
  });
  const resultado = await respuesta.json().catch(() => ({}));
  estado.textContent = resultado.mensaje || 'No se pudo imprimir.';
});
