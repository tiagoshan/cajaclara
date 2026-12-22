// Renglones del formulario de compra: agregar, quitar y sumar el total.
(() => {
  const lista = document.getElementById('renglones');
  if (!lista) return;
  const modelo = lista.firstElementChild.cloneNode(true);
  const pesos = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 2 });

  const sumar = () => {
    const total = [...lista.children].reduce((suma, r) =>
      suma + (Number(r.querySelector('[name=cantidad]').value) || 0)
           * (Number(r.querySelector('[name=costo]').value) || 0), 0);
    document.getElementById('total').textContent = '$ ' + pesos.format(total);
  };

  document.getElementById('otro').addEventListener('click', () => {
    const nuevo = modelo.cloneNode(true);
    lista.append(nuevo);
    nuevo.querySelector('select').focus();
  });

  lista.addEventListener('click', (e) => {
    if (!e.target.closest('.quitar') || lista.children.length === 1) return;
    e.target.closest('.compra-renglon').remove();
    sumar();
  });

  lista.addEventListener('input', sumar);

  // al elegir un producto se propone su costo actual
  lista.addEventListener('change', (e) => {
    if (e.target.name !== 'productoId') return;
    const costo = e.target.closest('.compra-renglon').querySelector('[name=costo]');
    const actual = e.target.selectedOptions[0].dataset.costo;
    costo.value = actual ? Number(actual) : '';
    sumar();
  });
})();
