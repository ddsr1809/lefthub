// Lo común del dashboard: a qué servidor se pide, cómo se piden los datos de
// la API pública (/api/publico) y qué ve la persona cuando el servidor no
// contesta. Aquí se pintan las cifras del Inicio; las secciones y las fichas
// las llena contenido.js con Voces.pedir().
(function () {
  'use strict';

  var raiz = document.documentElement;
  var idioma = raiz.lang === 'en' ? 'en' : 'es';

  // El mismo sitio se sirve en los tres ambientes; el nombre del dominio dice
  // a qué servidor preguntar.
  var host = location.hostname;
  var local = host === 'localhost' || host === '127.0.0.1' || host === '[::1]';
  var pruebas = local || host.indexOf('testweb.') === 0;
  var SERVIDOR = local ? 'http://localhost:8080'
    : pruebas ? 'https://testapp.vocesdeizquierda.com'
    : 'https://leftapp.vocesdeizquierda.com';

  var TEXTOS = {
    es: {
      pruebas: 'Sitio de pruebas: las cifras son de testing, no las reales.',
      local: 'Sitio local: lee el servidor de tu computadora (localhost:8080).',
      red: 'No pudimos conectarnos. Revisa tu conexión a internet y vuelve a intentar.',
      servidor: 'El servidor tuvo un problema. Vuelve a intentar en un momento.',
      ocupado: 'Hay mucha gente consultando en este momento. Vuelve a intentar en un minuto.',
      mantenimiento: 'Estamos dando mantenimiento al servicio. Vuelve en un rato.',
      noExiste: 'No encontramos lo que buscas.',
      reintentar: 'Volver a intentar',
      actualizado: 'Cifras actualizadas a las '
    },
    en: {
      pruebas: 'Test site: these numbers come from testing, not the real ones.',
      local: 'Local site: reading the server on your computer (localhost:8080).',
      red: "We couldn't connect. Check your internet connection and try again.",
      servidor: 'The server had a problem. Please try again in a moment.',
      ocupado: 'A lot of people are checking right now. Please try again in a minute.',
      mantenimiento: "We're doing maintenance on the service. Please come back in a little while.",
      noExiste: "We couldn't find what you're looking for.",
      reintentar: 'Try again',
      actualizado: 'Numbers updated at '
    }
  };
  var t = TEXTOS[idioma];

  /**
   * Pide una ruta de la API pública, p. ej. pedir('totales'). Si algo sale
   * mal, rechaza con un Error cuyo `tipo` es 'red', 'servidor', 'ocupado',
   * 'mantenimiento' o 'no-existe' (una ficha que ya no está), y cuyo
   * `message` ya se le puede mostrar a la persona.
   */
  function pedir(ruta) {
    var control = window.AbortController ? new AbortController() : null;
    var plazo = control ? setTimeout(function () { control.abort(); }, 15000) : null;
    return fetch(SERVIDOR + '/api/publico/' + ruta, {
      headers: { Accept: 'application/json' },
      credentials: 'omit',
      signal: control ? control.signal : undefined
    }).then(function (r) {
      if (plazo) clearTimeout(plazo);
      if (r.ok) return r.json();
      return r.json().catch(function () { return {}; }).then(function (cuerpo) {
        // El 503 del modo mantenimiento trae `mantenimiento: true`; un 503
        // sin eso es Apache diciendo que el servidor está caído.
        if (r.status === 503 && cuerpo.mantenimiento) {
          throw fallo('mantenimiento', idioma === 'es' && cuerpo.message ? cuerpo.message : t.mantenimiento);
        }
        if (r.status === 429) throw fallo('ocupado', t.ocupado);
        if (r.status === 404) throw fallo('no-existe', t.noExiste);
        throw fallo('servidor', t.servidor);
      });
    }, function () {
      if (plazo) clearTimeout(plazo);
      throw fallo('red', t.red);
    });
  }

  var pedidas = {};

  /**
   * Como pedir(), pero una sola vez por página: quien pida la misma ruta
   * después recibe la misma respuesta. Así el Inicio y la barra de «Lo que
   * sigues» comparten las novedades y el directorio. Si falla, se olvida,
   * para que «Volver a intentar» pregunte otra vez.
   */
  function compartido(ruta) {
    if (!pedidas[ruta]) {
      pedidas[ruta] = pedir(ruta).then(null, function (e) {
        delete pedidas[ruta];
        throw e;
      });
    }
    return pedidas[ruta];
  }

  function fallo(tipo, mensaje) {
    var e = new Error(mensaje);
    e.tipo = tipo;
    return e;
  }

  var numero = new Intl.NumberFormat(idioma === 'es' ? 'es-MX' : 'en-US');
  var hora = new Intl.DateTimeFormat(idioma === 'es' ? 'es-MX' : 'en-US', { hour: 'numeric', minute: '2-digit' });

  /**
   * Muestra un problema debajo de `despues`, con un botón para volver a
   * intentar. Devuelve la caja, para quitarla al reintentar.
   */
  function mostrarProblema(despues, error, reintentar) {
    var caja = document.createElement('div');
    caja.className = 'problema';
    caja.setAttribute('role', 'alert');
    var p = document.createElement('p');
    p.textContent = error.message || t.servidor;
    caja.appendChild(p);
    var boton = document.createElement('button');
    boton.type = 'button';
    boton.className = 'boton';
    boton.textContent = t.reintentar;
    boton.addEventListener('click', function () {
      caja.remove();
      reintentar();
    });
    caja.appendChild(boton);
    despues.insertAdjacentElement('afterend', caja);
    return caja;
  }

  // --- Cifras del Inicio ---------------------------------------------------
  function cargarCifras() {
    var lista = document.querySelector('[data-totales]');
    if (!lista) return;
    var nota = document.querySelector('[data-actualizado]');
    lista.setAttribute('aria-busy', 'true');
    pedir('totales').then(function (totales) {
      var celdas = lista.querySelectorAll('[data-cifra]');
      for (var i = 0; i < celdas.length; i++) {
        var valor = totales[celdas[i].getAttribute('data-cifra')];
        celdas[i].textContent = typeof valor === 'number' ? numero.format(valor) : '—';
      }
      lista.setAttribute('aria-busy', 'false');
      if (nota && totales.generadoEn) {
        // «5:42 p.m.» ya termina en punto; «5:42 PM», no.
        var cuando = hora.format(new Date(totales.generadoEn));
        nota.textContent = t.actualizado + cuando + (/\.$/.test(cuando) ? '' : '.');
        nota.hidden = false;
      }
    }, function (error) {
      lista.setAttribute('aria-busy', 'false');
      // Arriba de las tarjetas: debajo, en el teléfono quedaría fuera de la
      // pantalla y solo se verían rayas.
      mostrarProblema(lista.previousElementSibling || lista, error, cargarCifras);
    });
  }

  function avisoDePruebas() {
    if (!pruebas) return;
    var aviso = document.createElement('p');
    aviso.className = 'aviso-pruebas';
    aviso.textContent = local ? t.local : t.pruebas;
    var saltar = document.querySelector('.saltar');
    if (saltar) saltar.insertAdjacentElement('afterend', aviso);
    else document.body.insertBefore(aviso, document.body.firstChild);
  }

  // El enlace al otro idioma lleva la misma consulta: la ficha de quién se
  // está viendo (?id=…) o la lista elegida.
  function idiomaConConsulta() {
    var enlace = document.querySelector('a.idioma');
    if (enlace && location.search) enlace.setAttribute('href', enlace.getAttribute('href').split('?')[0] + location.search);
  }

  function iniciar() {
    avisoDePruebas();
    idiomaConConsulta();
    cargarCifras();
  }

  window.Voces = { servidor: SERVIDOR, idioma: idioma, pedir: pedir, compartido: compartido, mostrarProblema: mostrarProblema, numero: numero };

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar);
  else iniciar();
})();
