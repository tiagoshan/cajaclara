const tarjeta = document.getElementById('tarjeta-impresora');
const enUso = document.getElementById('impresora-en-uso');
const lista = document.getElementById('impresora');

async function revisarImpresoras() {
  try {
    const estado = await (await fetch('/configuracion/estado')).json();
    enUso.textContent = estado.enUso || 'No detectada';
    tarjeta.classList.toggle('conectado', !!estado.enUso);
    const nombres = estado.impresoras.map(i => i.nombre);
    const actuales = [...lista.options].slice(1).map(o => o.value);
    if (nombres.join('|') !== actuales.join('|')) {
      const elegida = lista.value;
      lista.length = 1;
      nombres.forEach(n => lista.add(new Option(n, n)));
      lista.value = nombres.includes(elegida) ? elegida : '';
    }
  } catch (e) {
    enUso.textContent = 'Sin conexión con el servidor';
    tarjeta.classList.remove('conectado');
  }
}
revisarImpresoras();
setInterval(revisarImpresoras, 3000);

escucharLector(codigo => {
  document.getElementById('lector-estado').textContent = 'Leído: ' + codigo;
  document.getElementById('tarjeta-lector').classList.add('conectado');
});
