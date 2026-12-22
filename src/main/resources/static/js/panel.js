// Panel: pide el resumen del periodo y dibuja las gráficas sin librerías.
const pesos = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
const corto = new Intl.NumberFormat('es-CO', { notation: 'compact', maximumFractionDigits: 1 });
const fecha = iso => new Date(iso + 'T12:00:00').toLocaleDateString('es-CO', { day: 'numeric', month: 'short' });
const porId = id => document.getElementById(id);
let datos = null;
let medida = 'total';
let pedido = 0;

function el(etiqueta, clase, texto) {
  const e = document.createElement(etiqueta);
  if (clase) e.className = clase;
  if (texto !== undefined) e.textContent = texto;
  return e;
}

// Redondea el máximo del eje a 1, 2, 2.5, 5 o 10 por una potencia de diez.
function tope(valor) {
  if (valor <= 4) return 4;
  const base = 10 ** Math.floor(Math.log10(valor));
  return [1, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10].map(m => m * base).find(n => n >= valor);
}

function pintarDias() {
  const max = tope(Math.max(...datos.dias.map(d => Number(d[medida]))));
  porId('titulo-dias').textContent = medida === 'total' ? 'Vendido por día' : 'Ventas por día';
  porId('eje').replaceChildren(...[1, .75, .5, .25, 0].map(f => el('span', '', corto.format(max * f))));
  const columnas = porId('columnas');
  const globo = porId('globo');
  columnas.replaceChildren(...datos.dias.map((d, i) => {
    const b = el('button', 'columna');
    b.type = 'button';
    const resumen = fecha(d.etiqueta) + ': ' + pesos.format(d.total) + ', ' + d.cantidad + ' ventas';
    b.setAttribute('aria-label', resumen);
    const barra = el('i');
    barra.style.height = (Number(d[medida]) / max * 100) + '%';
    barra.style.animationDelay = (i * 400 / datos.dias.length) + 'ms';
    b.append(barra);
    const mostrar = () => {
      globo.replaceChildren(el('strong', 'num', medida === 'total' ? pesos.format(d.total) : d.cantidad + ' ventas'),
        el('span', '', fecha(d.etiqueta) + ' · ' + (medida === 'total' ? d.cantidad + ' ventas' : pesos.format(d.total))));
      globo.hidden = false;
      const marco = globo.parentElement.clientWidth;
      const centro = b.offsetLeft + columnas.offsetLeft + b.offsetWidth / 2;
      globo.style.left = Math.min(Math.max(centro - globo.offsetWidth / 2, 0), marco - globo.offsetWidth) + 'px';
    };
    b.addEventListener('pointerenter', mostrar);
    b.addEventListener('focus', mostrar);
    b.addEventListener('pointerleave', () => { globo.hidden = true; });
    b.addEventListener('blur', () => { globo.hidden = true; });
    return b;
  }));
  const marcas = [0, Math.floor((datos.dias.length - 1) / 2), datos.dias.length - 1];
  porId('eje-x').replaceChildren(...marcas.map(i => el('span', '', fecha(datos.dias[i].etiqueta))));
  porId('tabla-dias').replaceChildren(...[...datos.dias].reverse().map(d => {
    const fila = el('tr');
    fila.append(el('td', 'num', fecha(d.etiqueta)), el('td', 'align-right num', d.cantidad),
      el('td', 'align-right money', pesos.format(d.total)));
    return fila;
  }));
}

function pintarBarras(id, lista, valor, texto) {
  const max = Math.max(...lista.map(valor), 1);
  const filas = lista.map(p => {
    const fila = el('div', 'barra');
    const riel = el('span', 'riel');
    const relleno = el('i');
    relleno.style.width = (valor(p) / max * 100) + '%';
    riel.append(relleno);
    fila.append(el('span', 'barra-nombre', p.etiqueta), el('span', 'barra-valor num', texto(p)), riel);
    return fila;
  });
  porId(id).replaceChildren(...(filas.length ? filas : [el('p', 'auth-sub', 'Sin ventas en este periodo.')]));
}

// Hace que la cifra suba desde cero hasta su valor.
function contar(id, final, formato) {
  const nodo = porId(id);
  if (matchMedia('(prefers-reduced-motion: reduce)').matches) { nodo.textContent = formato(final); return; }
  const inicio = performance.now();
  (function paso(ahora) {
    const t = Math.min(Math.max((ahora - inicio) / 600, 0), 1);
    nodo.textContent = formato(Math.round(final * (1 - (1 - t) ** 3)));
    if (t < 1) requestAnimationFrame(paso);
  })(inicio);
}

async function cargar(dias) {
  const este = ++pedido;
  porId('error-panel').hidden = true;
  try {
    const respuesta = await fetch('/panel/datos?dias=' + dias);
    if (!respuesta.ok) throw new Error(respuesta.status);
    const nuevos = await respuesta.json();
    if (este !== pedido) return; // ya se pidió otro periodo
    datos = nuevos;
  } catch (e) {
    porId('error-panel').hidden = false;
    return;
  }
  const total = Number(datos.total);
  contar('k-total', total, v => pesos.format(v));
  contar('k-ventas', datos.ventas, String);
  contar('k-promedio', datos.ventas ? Math.round(total / datos.ventas) : 0, v => pesos.format(v));
  contar('k-unidades', datos.unidades, String);
  const antes = Number(datos.totalAnterior);
  const cambio = antes ? Math.round((total - antes) / antes * 100) : null;
  porId('k-cambio').textContent = cambio === null ? 'Sin ventas en el periodo anterior'
    : (cambio >= 0 ? '▲ ' : '▼ ') + Math.abs(cambio) + ' % frente al periodo anterior';
  pintarGanancia(datos.ganancia);
  pintarDias();
  pintarBarras('top', datos.productos, p => p.cantidad, p => p.cantidad + ' u · ' + pesos.format(p.total));
  pintarBarras('metodos', datos.metodos, p => Number(p.total),
    p => pesos.format(p.total) + ' · ' + Math.round(p.total / total * 100) + ' %');
}

// Reparte lo vendido entre lo que costó y lo que quedó de ganancia.
function pintarGanancia(g) {
  const vendido = Number(g.vendido);
  const costo = Number(g.costo);
  const ganancia = vendido - costo;
  const parte = vendido ? Math.min(costo / vendido, 1) * 100 : 0;
  if (g.conocida) contar('k-ganancia', ganancia, v => pesos.format(v));
  else porId('k-ganancia').textContent = 'Sin datos';
  porId('g-costo').style.width = parte + '%';
  porId('g-ganancia').style.width = (vendido ? 100 - parte : 0) + '%';
  porId('g-costo-texto').textContent = 'Costo ' + pesos.format(costo);
  porId('g-ganancia-texto').textContent = 'Ganancia ' + pesos.format(ganancia)
    + (vendido ? ' · ' + Math.round(ganancia / vendido * 100) + ' %' : '');
  porId('g-nota').textContent = g.unidadesSinCosto
    ? 'No incluye ' + g.unidadesSinCosto + ' unidades vendidas sin precio de compra registrado.'
    : '';
}

function elegir(grupo, boton) {
  porId(grupo).querySelectorAll('.chip').forEach(c => c.classList.toggle('is-on', c === boton));
}

porId('rango').addEventListener('click', e => {
  if (!e.target.dataset.dias) return;
  elegir('rango', e.target);
  cargar(e.target.dataset.dias);
});
porId('medida').addEventListener('click', e => {
  if (!e.target.dataset.medida || !datos) return;
  elegir('medida', e.target);
  medida = e.target.dataset.medida;
  pintarDias();
});

cargar(30);
