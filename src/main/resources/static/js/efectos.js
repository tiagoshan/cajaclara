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

// Cuánto hay que moverse para ir de un elemento al centro de un botón.
function hacia(desde, idBoton) {
  const a = desde.getBoundingClientRect();
  const b = document.getElementById(idBoton).getBoundingClientRect();
  return { x: b.left + b.width / 2 - (a.left + a.width / 2), y: b.top + b.height / 2 - (a.top + a.height / 2) };
}

function latirReloj() {
  const reloj = document.getElementById('btn-espera');
  reloj.classList.remove('recibe');
  void reloj.offsetWidth;
  reloj.classList.add('recibe');
}

// Venta en espera: el ticket se pliega y vuela hasta el reloj.
function guardarEnReloj(lineas) {
  if (sinMovimiento || !lineas || !lineas.animate) return;
  const copia = fantasma(lineas, 'fantasma-espera');
  const d = hacia(copia, 'btn-espera');
  copia.animate([
    { transform: 'translate(0, 0) scale(1, 1)' },
    { transform: 'translate(0, 0) scale(1, 0.45)', offset: 0.35 },
    { transform: `translate(${d.x}px, ${d.y}px) scale(0.05, 0.05)`, opacity: 0.5 }
  ], { duration: 700, easing: 'cubic-bezier(0.5, 0, 0.3, 1)', fill: 'forwards' }).onfinish = () => {
    copia.remove();
    latirReloj();
  };
}

// Al recuperarla, el ticket sale del reloj y se despliega en su sitio.
function sacarDelReloj(lineas) {
  if (sinMovimiento || !lineas || !lineas.animate) return;
  const d = hacia(lineas, 'btn-espera');
  latirReloj();
  lineas.animate([
    { transform: `translate(${d.x}px, ${d.y}px) scale(0.05, 0.05)`, opacity: 0.3 },
    { transform: 'translate(0, 0) scale(1, 0.45)', opacity: 1, offset: 0.65 },
    { transform: 'translate(0, 0) scale(1, 1)' }
  ], { duration: 650, delay: 150, easing: 'cubic-bezier(0.2, 0.7, 0.3, 1)', fill: 'backwards' });
}

// Una cifra sube o baja contando hasta su nuevo valor.
function contarHasta(elemento, valor, escribir) {
  cancelAnimationFrame(elemento.cuadro);
  const desde = elemento.valorVisto || 0;
  if (sinMovimiento || desde === valor) {
    elemento.valorVisto = valor;
    elemento.textContent = escribir(valor);
    return;
  }
  let inicio;
  const paso = ahora => {
    inicio ??= ahora;
    const avance = Math.min((ahora - inicio) / 450, 1);
    elemento.valorVisto = avance === 1 ? valor : Math.round(desde + (valor - desde) * (1 - (1 - avance) ** 3));
    elemento.textContent = escribir(elemento.valorVisto);
    if (avance < 1) elemento.cuadro = requestAnimationFrame(paso);
  };
  elemento.cuadro = requestAnimationFrame(paso);
}

// Copia flotante de algo que se va a borrar: los datos cambian ya, la animación ocurre encima.
function fantasma(origen, clase) {
  const r = origen.getBoundingClientRect();
  const copia = document.createElement('div');
  copia.className = 'fantasma ' + clase;
  copia.setAttribute('aria-hidden', 'true');
  copia.inert = true;
  const contenido = origen.cloneNode(true);
  contenido.removeAttribute('id');
  copia.append(contenido);
  Object.assign(copia.style, { left: r.left + 'px', top: r.top + 'px', width: r.width + 'px', height: r.height + 'px' });
  document.body.append(copia);
  return copia;
}

function haciaLaCesta(desde) {
  const a = desde.getBoundingClientRect();
  const b = document.getElementById('btn-basura').getBoundingClientRect();
  return { x: b.left + b.width / 2 - (a.left + a.width / 2), y: b.top + b.height / 2 - (a.top + a.height / 2) };
}

// La cesta abre la tapa, se sacude al recibir y suelta trocitos de papel.
function recibirEnCesta(cuando, trozos) {
  const cesta = document.getElementById('btn-basura');
  cesta.classList.add('abierta');
  setTimeout(() => {
    cesta.classList.remove('abierta', 'traga');
    void cesta.offsetWidth;
    cesta.classList.add('traga');
    const r = cesta.getBoundingClientRect();
    const colores = ['#14533b', '#d9822b', '#b3362c', '#e9e2cf'];
    for (let i = 0; i < trozos; i++) {
      const trozo = document.createElement('span');
      trozo.className = 'trozo';
      trozo.style.left = (r.left + r.width / 2) + 'px';
      trozo.style.top = (r.top + r.height / 2) + 'px';
      trozo.style.background = colores[i % colores.length];
      document.body.append(trozo);
      const angulo = Math.PI * 2 * i / trozos;
      const lejos = 28 + Math.random() * 40;
      trozo.animate([
        { transform: 'translate(0, 0) rotate(0)', opacity: 1 },
        { transform: `translate(${Math.cos(angulo) * lejos}px, ${Math.sin(angulo) * lejos + 24}px) rotate(${360 + i * 40}deg)`, opacity: 0 }
      ], { duration: 650, easing: 'cubic-bezier(0.2, 0.8, 0.3, 1)' }).onfinish = () => trozo.remove();
    }
  }, cuando);
}

// Un artículo: se tacha en rojo y sale girando hacia la cesta.
function botarLinea(fila) {
  if (sinMovimiento || !fila || !fila.animate) return;
  const copia = fantasma(fila, 'fantasma-linea');
  const d = haciaLaCesta(copia);
  copia.animate([
    { transform: 'translate(0, 0) rotate(0) scale(1)' },
    { transform: 'translate(-14px, 0) rotate(-2deg) scale(1.04)', offset: 0.3 },
    { transform: 'translate(-14px, 0) rotate(-2deg) scale(1.04)', offset: 0.45 },
    { transform: `translate(${d.x}px, ${d.y}px) rotate(32deg) scale(0.06)`, opacity: 0.4 }
  ], { duration: 750, easing: 'cubic-bezier(0.5, 0, 0.3, 1)', fill: 'forwards' }).onfinish = () => copia.remove();
  recibirEnCesta(700, 8);
}

// El ticket completo: se arruga hasta quedar hecho una bola y cae en la cesta.
function arrugarTicket(lineas) {
  if (sinMovimiento || !lineas || !lineas.animate) return;
  const copia = fantasma(lineas, 'fantasma-ticket');
  const alto = Math.max(copia.offsetHeight, 170);
  copia.style.height = alto + 'px';
  const d = haciaLaCesta(copia);
  const bola = Math.min(1, 90 / copia.offsetWidth);
  const altoBola = Math.min(1, 90 / alto);
  const liso = 'polygon(0% 0%, 25% 0%, 50% 0%, 75% 0%, 100% 0%, 100% 50%, 100% 100%, 75% 100%, 50% 100%, 25% 100%, 0% 100%, 0% 50%)';
  const doblado = 'polygon(6% 9%, 24% 1%, 49% 13%, 77% 2%, 93% 11%, 87% 48%, 97% 92%, 72% 86%, 52% 99%, 27% 88%, 4% 96%, 13% 52%)';
  const hecho = 'polygon(18% 16%, 33% 3%, 52% 11%, 71% 2%, 84% 20%, 99% 49%, 83% 79%, 70% 97%, 49% 88%, 28% 98%, 14% 78%, 2% 47%)';
  copia.animate([
    { clipPath: liso, transform: 'translate(0, 0) rotate(0) scale(1, 1)' },
    { clipPath: doblado, transform: 'translate(0, 0) rotate(-4deg) scale(0.85, 0.8)', offset: 0.18 },
    { clipPath: hecho, transform: `translate(0, 0) rotate(14deg) scale(${bola * 1.5}, ${altoBola * 1.5})`, offset: 0.4 },
    { clipPath: doblado, transform: `translate(0, 14px) rotate(-30deg) scale(${bola}, ${altoBola})`, offset: 0.52 },
    { clipPath: hecho, transform: `translate(${d.x * 0.45}px, ${Math.min(d.y, 0) - 90}px) rotate(260deg) scale(${bola}, ${altoBola})`, offset: 0.76 },
    { clipPath: hecho, transform: `translate(${d.x}px, ${d.y}px) rotate(560deg) scale(${bola * 0.25}, ${altoBola * 0.25})` }
  ], { duration: 1150, easing: 'ease-in-out', fill: 'forwards' }).onfinish = () => copia.remove();
  copia.firstElementChild.animate([{ opacity: 1 }, { opacity: 0, offset: 0.4 }, { opacity: 0 }], { duration: 1150, fill: 'forwards' });
  recibirEnCesta(1100, 18);
}
