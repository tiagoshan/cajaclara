// Efectos visuales. Nada de lo que hay aquí cambia datos: si falla, la app sigue funcionando.
const sinMovimiento = matchMedia('(prefers-reduced-motion: reduce)').matches;

// La luz de cada tarjeta de producto sigue al cursor.
document.addEventListener('pointermove', e => {
  const tarjeta = e.target.closest?.('.prod-tile');
  if (!tarjeta) return;
  const caja = tarjeta.getBoundingClientRect();
  tarjeta.style.setProperty('--x', (e.clientX - caja.left) + 'px');
  tarjeta.style.setProperty('--y', (e.clientY - caja.top) + 'px');
});

// Un "+1" viaja desde el producto hasta el tiquete.
function volarAlTicket(origen) {
  const barra = document.getElementById('barra-cobro');
  const destino = barra && getComputedStyle(barra).display !== 'none'
    ? barra : document.getElementById('ticket-lineas');
  if (sinMovimiento || !origen || !destino) return;
  const a = origen.getBoundingClientRect();
  const b = destino.getBoundingClientRect();
  const punto = document.createElement('span');
  punto.className = 'vuela';
  punto.textContent = '+1';
  punto.style.left = (a.left + a.width / 2) + 'px';
  punto.style.top = (a.top + a.height / 2) + 'px';
  document.body.append(punto);
  const dx = b.left + b.width / 2 - (a.left + a.width / 2);
  const dy = b.top + 20 - (a.top + a.height / 2);
  punto.animate([
    { transform: 'translate(0, 0) scale(1)' },
    { transform: `translate(${dx * 0.5}px, ${dy * 0.5 - 70}px) scale(1.15)`, offset: 0.5 },
    { transform: `translate(${dx}px, ${dy}px) scale(0.4)`, opacity: 0.2 }
  ], { duration: 520, easing: 'cubic-bezier(0.4, 0, 0.2, 1)' }).onfinish = () => punto.remove();
}

// Sello de "PAGADO" sobre el tiquete después de cobrar.
function sellarTicket() {
  const tiquete = document.querySelector('.ticket');
  if (!tiquete) return;
  const sello = document.createElement('div');
  sello.className = 'sello';
  sello.setAttribute('aria-hidden', 'true');
  sello.textContent = 'PAGADO';
  tiquete.append(sello);
  sello.addEventListener('animationend', () => sello.remove());
}
