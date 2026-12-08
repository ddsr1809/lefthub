// Reproduce los videos de YouTube dentro del sitio, en una ventana encima de
// la página, con el reproductor oficial de YouTube. Va en todas las páginas
// del dashboard, después de cuenta.js.
//
// Al tocar un video (la miniatura, el botón «Ver el video» o una fila) se
// abre la ventana y empieza a reproducirse. Se cierra con «Cerrar», con Esc,
// tocando fuera o con el botón «Atrás» del navegador o del teléfono. Al
// cerrarla, el video se detiene.
//
// Lo que no cambia:
//   - Un video que no es de YouTube (uno que el equipo movió a otra
//     plataforma) se abre como siempre, en su sitio.
//   - «Abrir en YouTube ↗» de cada tarjeta (target="_blank"), Ctrl/⌘ + clic,
//     Mayús + clic o el botón del medio abren YouTube en otra pestaña: la de
//     Voces de Izquierda sigue abierta.
//   - Debajo del video está «Abrir en YouTube», por si un canal no deja ver
//     sus videos fuera de YouTube.
//   - cuenta.js marca «Ya lo viste» al tocarlo, igual que antes.
//
// Privacidad: hasta que se toca un video no se carga nada de YouTube. El
// reproductor usa youtube-nocookie.com (el modo de privacidad mejorada de
// YouTube). La política de privacidad lo explica en #reproductor.
//
// YouTube exige que la página le diga desde dónde se reproduce (si no, sale
// el «Error 153»): el iframe va con referrerpolicy strict-origin-when-cross-origin,
// la misma política que manda Apache para todo el sitio.
(function () {
  'use strict';

  var V = window.Voces;
  var F = window.Formatos;
  // Sin <dialog> (navegadores muy viejos), los enlaces abren YouTube como antes.
  if (!V || !F || !F.idDeYouTube || typeof HTMLDialogElement === 'undefined') return;

  var EN = V.idioma === 'en';
  var t = EN ? {
    video: 'Video',
    cerrar: 'Close',
    cerrarEtiqueta: 'Close the video',
    abrirEnYouTube: 'Open on YouTube',
    nota: "If it doesn't play here, open it on YouTube.",
    reproductor: 'YouTube player: {titulo}'
  } : {
    video: 'Video',
    cerrar: 'Cerrar',
    cerrarEtiqueta: 'Cerrar el video',
    abrirEnYouTube: 'Abrir en YouTube',
    nota: 'Si no se reproduce aquí, ábrelo en YouTube.',
    reproductor: 'Reproductor de YouTube: {titulo}'
  };

  var dialogo = null;
  var titulo = null;
  var marco = null;
  var enYouTube = null;
  var cerrar = null;
  var iframe = null;
  // Si la ventana dejó una entrada en el historial (para que «Atrás» la cierre).
  var conHistoria = false;

  function el(etiqueta, clase, texto) {
    var nodo = document.createElement(etiqueta);
    if (clase) nodo.className = clase;
    if (texto != null) nodo.textContent = texto;
    return nodo;
  }

  function crear() {
    if (dialogo) return;
    dialogo = el('dialog', 'reproductor');
    dialogo.setAttribute('aria-labelledby', 'reproductor-titulo');

    var cabeza = el('div', 'reproductor-cabeza');
    titulo = el('h2');
    titulo.id = 'reproductor-titulo';
    cerrar = el('button', 'boton secundario reproductor-cerrar', '✕ ' + t.cerrar);
    cerrar.type = 'button';
    cerrar.setAttribute('aria-label', t.cerrarEtiqueta);
    cerrar.addEventListener('click', function () { dialogo.close(); });
    cabeza.appendChild(titulo);
    cabeza.appendChild(cerrar);

    marco = el('div', 'reproductor-marco');

    var pie = el('p', 'reproductor-pie');
    enYouTube = el('a', null, t.abrirEnYouTube + ' ↗');
    enYouTube.target = '_blank';
    enYouTube.rel = 'noopener';
    // En YouTube sigue el video: aquí se detiene para que no suenen los dos.
    enYouTube.addEventListener('click', function () { setTimeout(function () { dialogo.close(); }, 0); });
    pie.appendChild(enYouTube);
    pie.appendChild(el('span', null, t.nota));

    dialogo.appendChild(cabeza);
    dialogo.appendChild(marco);
    dialogo.appendChild(pie);

    // Tocar fuera del video (el fondo oscuro) también cierra.
    dialogo.addEventListener('click', function (e) {
      if (e.target === dialogo) dialogo.close();
    });
    dialogo.addEventListener('close', alCerrar);
    document.body.appendChild(dialogo);
  }

  function abrir(id, nombre, corto, url) {
    crear();
    titulo.textContent = nombre || t.video;
    enYouTube.href = url;
    dialogo.classList.toggle('vertical', !!corto);

    iframe = document.createElement('iframe');
    iframe.src = 'https://www.youtube-nocookie.com/embed/' + encodeURIComponent(id)
      + '?autoplay=1&rel=0&playsinline=1&hl=' + (EN ? 'en' : 'es');
    iframe.title = t.reproductor.replace('{titulo}', nombre || t.video);
    iframe.setAttribute('allow', 'autoplay; encrypted-media; picture-in-picture; fullscreen; web-share');
    iframe.setAttribute('allowfullscreen', '');
    iframe.setAttribute('referrerpolicy', 'strict-origin-when-cross-origin');
    marco.appendChild(iframe);

    document.documentElement.classList.add('con-reproductor');
    dialogo.showModal();
    cerrar.focus();
    try {
      history.pushState({ vocesVideo: id }, '');
      conHistoria = true;
    } catch (e) {
      conHistoria = false;
    }
  }

  function alCerrar() {
    // Quitar el iframe detiene el video.
    if (iframe) {
      iframe.remove();
      iframe = null;
    }
    document.documentElement.classList.remove('con-reproductor');
    if (conHistoria) {
      conHistoria = false;
      history.back();
    }
  }

  // «Atrás» con la ventana abierta: la cierra, sin salir de la página.
  window.addEventListener('popstate', function () {
    if (dialogo && dialogo.open) {
      conHistoria = false;
      dialogo.close();
    }
  });

  document.addEventListener('click', function (e) {
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    var a = e.target && e.target.closest ? e.target.closest('a[href]') : null;
    // Lo que se pidió abrir aparte (otra pestaña) no se reproduce aquí.
    if (!a || a.target === '_blank') return;
    var caja = a.hasAttribute('data-video') ? a : a.closest('[data-video]');
    if (!caja) return;
    var id = F.idDeYouTube(a.href);
    if (!id) return;
    e.preventDefault();
    var nombre = caja.querySelector('h3, .fila-titulo');
    abrir(id, nombre ? nombre.textContent.trim() : '', caja.hasAttribute('data-corto'), a.href);
  });
})();
