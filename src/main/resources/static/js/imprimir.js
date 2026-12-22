// Imprime un recibo sin salir de la pantalla: directo a la térmica o, si no hay, con el diálogo del navegador.
async function imprimirRecibo(id, avisar, automatico = false) {
  let resultado = {};
  try {
    const respuesta = await fetch('/recibos/' + id + '/pos?automatico=' + automatico, {
      method: 'POST',
      headers: { 'X-CSRF-TOKEN': document.querySelector('input[name="_csrf"]').value }
    });
    resultado = await respuesta.json();
  } catch (e) {
    resultado = { mensaje: 'No se pudo imprimir. Revisa la conexión y que la sesión siga abierta.' };
  }
  if (resultado.sinImpresora && !automatico) {
    imprimirConElNavegador(id);
    avisar('No hay impresora POS detectada: se abrió el diálogo de impresión.');
  } else if (resultado.mensaje) {
    avisar(resultado.mensaje);
  }
}

function imprimirConElNavegador(id) {
  document.getElementById('marco-recibo')?.remove();
  const marco = document.createElement('iframe');
  marco.id = 'marco-recibo';
  marco.title = 'Recibo para imprimir';
  marco.style.cssText = 'position:fixed;width:0;height:0;border:0;visibility:hidden';
  marco.onload = () => marco.contentWindow.print();
  marco.src = '/recibos/' + Number(id);
  document.body.append(marco);
}
