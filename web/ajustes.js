// Ajustes de lectura del dashboard: «Letra grande» y «Fondo claro».
//
// Va en el <head>, antes de pintar nada, para que la página no aparezca con
// letra chica o con el fondo equivocado y luego cambie. Lo que la persona
// elige se guarda en su propio navegador; si nunca elige fondo, manda el de
// su teléfono o computadora.
(function () {
  var raiz = document.documentElement;
  var CLARO = '#FAFAF8';
  var OSCURO = '#15171B';
  var sistemaClaro = window.matchMedia ? window.matchMedia('(prefers-color-scheme: light)') : null;

  function leer(clave) {
    try { return localStorage.getItem(clave); } catch (e) { return null; }
  }
  function guardar(clave, valor) {
    try { localStorage.setItem(clave, valor); } catch (e) {}
  }

  var tema = leer('tema');
  if (tema === 'claro' || tema === 'oscuro') raiz.setAttribute('data-tema', tema);
  if (leer('letra') === 'grande') raiz.classList.add('letra-grande');

  function temaActual() {
    var elegido = raiz.getAttribute('data-tema');
    if (elegido) return elegido;
    return sistemaClaro && sistemaClaro.matches ? 'claro' : 'oscuro';
  }

  // Los botones dicen con aria-pressed si el ajuste está puesto, y la barra
  // del navegador del teléfono toma el color del fondo.
  function pintar() {
    var claro = temaActual() === 'claro';
    var botones = document.querySelectorAll('[data-ajuste]');
    for (var i = 0; i < botones.length; i++) {
      var b = botones[i];
      var puesto = b.getAttribute('data-ajuste') === 'tema' ? claro : raiz.classList.contains('letra-grande');
      b.setAttribute('aria-pressed', puesto ? 'true' : 'false');
    }
    var color = document.querySelector('meta[name="theme-color"]');
    if (color) color.setAttribute('content', claro ? CLARO : OSCURO);
  }

  document.addEventListener('click', function (e) {
    var boton = e.target.closest ? e.target.closest('[data-ajuste]') : null;
    if (!boton) return;
    if (boton.getAttribute('data-ajuste') === 'tema') {
      var nuevo = temaActual() === 'claro' ? 'oscuro' : 'claro';
      raiz.setAttribute('data-tema', nuevo);
      guardar('tema', nuevo);
    } else {
      var grande = raiz.classList.toggle('letra-grande');
      guardar('letra', grande ? 'grande' : 'normal');
    }
    pintar();
  });

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', pintar);
  else pintar();
  if (sistemaClaro && sistemaClaro.addEventListener) sistemaClaro.addEventListener('change', pintar);
})();
