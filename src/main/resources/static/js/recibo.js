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
