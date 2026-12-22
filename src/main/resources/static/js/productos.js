// Filtra y ordena el inventario sin recargar la página.
const cuerpo = document.querySelector('#inventario tbody');
const filas = [...cuerpo.querySelectorAll('tr[data-sku]')];
const buscar = document.getElementById('buscar');
const categoria = document.getElementById('categoria');
let estado = '';

function filtrar() {
  const q = buscar.value.trim().toLowerCase();
  let visibles = 0;
  filas.forEach(f => {
    const d = f.dataset;
    f.hidden = !((d.nombre + ' ' + d.sku).toLowerCase().includes(q)
      && (!categoria.value || d.categoria === categoria.value)
      && (!estado || d.estado === estado));
    if (!f.hidden) visibles++;
  });
  document.getElementById('sin-filas').hidden = visibles > 0;
}

buscar.addEventListener('input', filtrar);
categoria.addEventListener('change', filtrar);
document.getElementById('estados').addEventListener('click', e => {
  const chip = e.target.closest('.chip');
  if (!chip) return;
  estado = chip.dataset.estado;
  chip.parentElement.querySelectorAll('.chip').forEach(c => c.classList.toggle('is-on', c === chip));
  filtrar();
});

document.querySelectorAll('.ordenar').forEach(boton => boton.addEventListener('click', () => {
  const clave = boton.dataset.orden;
  const sentido = boton.dataset.sentido === 'asc' ? 'desc' : 'asc';
  document.querySelectorAll('.ordenar').forEach(b => delete b.dataset.sentido);
  boton.dataset.sentido = sentido;
  const numero = clave === 'precio' || clave === 'stock';
  filas.sort((a, b) => {
    const [x, y] = [a.dataset[clave], b.dataset[clave]];
    const r = numero ? x - y : x.localeCompare(y, 'es');
    return sentido === 'asc' ? r : -r;
  }).forEach(f => cuerpo.insertBefore(f, document.getElementById('sin-filas')));
}));
