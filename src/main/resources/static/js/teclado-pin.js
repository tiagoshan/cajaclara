// Teclado de cajero para el PIN: cubre el ticket, se maneja tocando o con el teclado físico.
const tecladoPin = (() => {
  let caja = null, pin = '', ocupado = false, alEnviar, visor, puntos;

  const el = (etiqueta, clase, texto) => {
    const e = document.createElement(etiqueta);
    if (clase) e.className = clase;
    if (texto) e.textContent = texto;
    return e;
  };

  // Se ajusta al ticket, sin salirse de la pantalla.
  function ubicar() {
    const r = document.querySelector('.ticket').getBoundingClientRect();
    const alto = Math.min(Math.max(r.height, 500), innerHeight - 16);
    Object.assign(caja.style, {
      left: r.left + 'px', width: r.width + 'px', height: alto + 'px',
      top: Math.min(Math.max(r.top, 8), innerHeight - alto - 8) + 'px'
    });
  }

  function pintar() {
    puntos.replaceChildren(...Array.from({ length: Math.max(4, pin.length) },
      (_, i) => el('span', i < pin.length ? 'punto lleno' : 'punto')));
  }

  function pulsar(tecla) {
    if (!caja) return;
    const boton = caja.querySelector('[data-tecla="' + tecla + '"]');
    if (boton) {
      boton.classList.remove('hundida');
      void boton.offsetWidth; // reinicia la animación
      boton.classList.add('hundida');
    }
    if (tecla === 'cancelar') return cerrar();
    if (ocupado) return;
    caja.classList.remove('mal');
    if (tecla === 'borrar') pin = pin.slice(0, -1);
    else if (tecla === 'entrar') {
      if (pin.length < 4) return error('Son mínimo 4 números');
      ocupado = true;
      visor.textContent = 'Verificando…';
      return alEnviar(pin);
    } else if (pin.length < 8) pin += tecla;
    visor.textContent = 'Digite el PIN';
    pintar();
  }

  function escuchar(e) {
    const tecla = /^\d$/.test(e.key) ? e.key
      : { Enter: 'entrar', Backspace: 'borrar', Escape: 'cancelar' }[e.key];
    if (e.key === 'Tab') return;
    e.stopPropagation(); // que el lector y los atajos de la caja no reaccionen
    e.preventDefault();
    if (tecla) pulsar(tecla);
  }

  function abrir(motivo, enviar) {
    cerrar();
    alEnviar = enviar;
    pin = '';
    ocupado = false;
    caja = el('div', 'cajero-pin');
    caja.setAttribute('role', 'dialog');
    caja.setAttribute('aria-modal', 'true');
    caja.setAttribute('aria-label', 'PIN del administrador');

    const pantalla = el('div', 'cajero-pantalla');
    const candado = el('div', 'candado');
    candado.append(el('span', 'candado-arco'), el('span', 'candado-cuerpo'));
    visor = el('p', 'cajero-visor', 'Digite el PIN');
    visor.setAttribute('aria-live', 'assertive');
    puntos = el('div', 'cajero-puntos');
    pantalla.append(candado, el('p', 'cajero-titulo', 'Autorización requerida'),
      el('p', 'cajero-motivo', motivo), visor, puntos);

    const teclas = el('div', 'cajero-teclas');
    [['1'], ['2'], ['3'], ['cancelar', 'Cancelar'], ['4'], ['5'], ['6'], ['borrar', 'Borrar'],
      ['7'], ['8'], ['9'], ['entrar', 'Entrar'], ['0']].forEach(([tecla, texto]) => {
      const boton = el('button', 'tecla tecla-' + tecla, texto || tecla);
      boton.type = 'button';
      boton.dataset.tecla = tecla;
      boton.onclick = () => pulsar(tecla);
      teclas.append(boton);
    });

    caja.append(pantalla, teclas);
    document.body.append(caja);
    ubicar();
    pintar();
    document.activeElement?.blur();
    addEventListener('keydown', escuchar, true);
    addEventListener('resize', ubicar);
  }

  function error(mensaje) {
    if (!caja) return;
    ocupado = false;
    pin = '';
    pintar();
    visor.textContent = mensaje;
    caja.classList.remove('mal');
    void caja.offsetWidth;
    caja.classList.add('mal');
  }

  // Abre el candado y espera un momento antes de seguir.
  function exito() {
    if (!caja) return Promise.resolve();
    caja.classList.add('bien');
    visor.textContent = 'Autorizado';
    return new Promise(listo => setTimeout(listo, 1100));
  }

  function cerrar() {
    if (!caja) return;
    caja.remove();
    caja = null;
    removeEventListener('keydown', escuchar, true);
    removeEventListener('resize', ubicar);
  }

  return { abrir, error, exito, cerrar, abierto: () => caja !== null };
})();
