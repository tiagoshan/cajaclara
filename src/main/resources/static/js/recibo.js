// El ancho inicial sale de Configuración.
const estiloPagina = document.head.appendChild(document.createElement('style'));
const chipsAncho = [...document.querySelectorAll('button[data-ancho]')];

function usarAncho(ancho) {
  document.body.classList.toggle('papel-58', ancho === '58');
  estiloPagina.textContent = '@page { margin: 0; }';
  chipsAncho.forEach(c => {
    c.classList.toggle('is-on', c.dataset.ancho === ancho);
    c.setAttribute('aria-pressed', c.dataset.ancho === ancho);
  });
}

chipsAncho.forEach(c => c.addEventListener('click', () => usarAncho(c.dataset.ancho)));
document.getElementById('imprimir').addEventListener('click', () => window.print());
usarAncho(document.body.dataset.anchoPapel);
