// Muestra la ganancia por unidad mientras se escriben los precios.
const costo = document.getElementById('costo');
const precio = document.getElementById('precio');
const caja = document.getElementById('margen');
const moneda = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2 });

function calcular() {
  const hay = costo.value !== '' && Number(precio.value) > 0;
  const c = Number(costo.value);
  const v = Number(precio.value);
  const pierde = hay && c > v;
  const parte = hay ? Math.min(c / v, 1) * 100 : 0;
  document.getElementById('margen-texto').textContent = !hay
    ? 'Escribe el precio de compra para ver cuánto ganas.'
    : pierde ? 'Pierdes ' + moneda.format(c - v) + ' por unidad: vendes por debajo de lo que te cuesta.'
      : 'Ganas ' + moneda.format(v - c) + ' por unidad · margen del ' + Math.round((v - c) / v * 100) + ' %';
  caja.classList.toggle('pierde', pierde);
  caja.querySelector('.reparto-costo').style.width = parte + '%';
  caja.querySelector('.reparto-ganancia').style.width = (hay ? 100 - parte : 0) + '%';
  caja.querySelector('.leyenda').hidden = !hay;
}

costo.addEventListener('input', calcular);
precio.addEventListener('input', calcular);
calcular();
