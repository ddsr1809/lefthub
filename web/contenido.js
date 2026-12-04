// El contenido de la app en el sitio (hito 3): Novedades, En vivo, Lo más
// visto, el Directorio y las fichas de creador, medio y canal.
//
// Cada página dice qué es con data-seccion en su <main> y deja un lugar
// vacío, data-contenido, que esto llena con lo que manda /api/publico. Las
// frases y las cifras salen de formatos.js; los pedidos y los problemas, de
// sitio.js (Voces.pedir y Voces.mostrarProblema).
//
// Como en la app, el sitio no reproduce nada: cada botón lleva a YouTube (o
// a donde el equipo movió el video).
(function () {
  'use strict';

  var V = window.Voces;
  var F = window.Formatos;
  if (!V || !F) return;

  var principal = document.querySelector('[data-seccion]');
  var zona = principal && principal.querySelector('[data-contenido]');
  if (!zona) return;

  var idioma = V.idioma;
  var EN = idioma === 'en';

  var TEXTOS = {
    es: {
      cargando: 'Cargando…',
      videos: 'Videos',
      cortos: 'Videos cortos',
      hoy: 'Hoy',
      semana: 'Esta semana',
      verVideo: 'Ver el video',
      verCorto: 'Ver el video corto',
      verEnVivo: 'Ver en vivo',
      seAbreEn: 'Se abre en ',
      enVivo: 'EN VIVO',
      movido: 'Este video cambió de lugar. El botón te lleva al sitio nuevo.',
      sinNovedades: 'Sin novedades por ahora',
      sinNovedadesTexto: 'En cuanto alguien del directorio publique algo, aparece aquí.',
      sinCortos: 'Sin videos cortos por ahora',
      nadieEnVivo: 'Nadie está en vivo ahora',
      nadieEnVivoTexto: 'Cuando alguien del directorio empiece a transmitir, aparecerá aquí. Esta página se revisa sola cada minuto.',
      general: 'General',
      revisado: 'Revisado a las {hora}',
      seRevisa: 'Se vuelve a revisar solo cada minuto.',
      noSeActualizo: 'No se pudo revisar de nuevo. Se intenta otra vez en un minuto.',
      masVistoHoy: 'Lo que más se ha visto de todos los creadores del directorio en las últimas 24 horas.',
      masVistoSemana: 'Lo que más se ha visto de todos los creadores del directorio en los últimos 7 días.',
      nadaHoy: 'Nada todavía hoy',
      nadaHoyTexto: 'En las últimas 24 horas nadie del directorio ha publicado, o YouTube aún no cuenta sus vistas. Prueba con «Esta semana».',
      nadaSemana: 'Nada esta semana',
      nadaSemanaTexto: 'En los últimos 7 días nadie del directorio ha publicado, o YouTube aún no cuenta sus vistas.',
      canalesYT: 'Canales de YouTube',
      creadores: 'Creadores',
      medios: 'Medios',
      canales: 'Canales',
      cualLista: 'Qué lista ver',
      cualApartado: 'Qué videos ver',
      cualPeriodo: 'De cuándo',
      sinCreadores: 'Todavía no hay creadores',
      sinCreadoresTexto: 'Estamos sumando creadores poco a poco. Vuelve pronto.',
      canalDe: 'Canal de {quien}',
      de: 'De {quien}',
      // Fichas
      noEsta: {
        creador: ['Este creador ya no está', 'Puede que lo hayamos retirado del directorio.'],
        medio: ['Este medio ya no está', 'Puede que lo hayamos retirado del directorio.'],
        canal: ['Este canal ya no está', 'Puede que lo hayamos retirado del directorio.']
      },
      volverDirectorio: 'Ver el directorio',
      directorio: '/directorio/',
      canalPrincipal: 'Su canal principal',
      ultimosVideos: 'Sus últimos videos',
      otroCanal: 'Otro canal de YouTube',
      otrosCanales: 'Otros canales de YouTube',
      redes: 'Redes sociales',
      suMedio: 'Su medio',
      susMedios: 'Sus medios',
      susCreadores: 'Sus creadores',
      susCanales: 'Sus canales',
      conCreadores: 'Salen en este canal',
      sinEnlaces: 'Todavía no hemos agregado sus enlaces.',
      sinCanalYT: 'No tiene canal de YouTube. Puedes verlo en sus redes.',
      verEnYouTube: 'Ver en YouTube',
      verEnYouTubeSub: 'Se abre su canal',
      suscribirme: 'Suscribirme en YouTube',
      suscribirmeSub: 'YouTube te pregunta si quieres suscribirte',
      ultimosDelCanal: 'Ver los últimos videos de este canal',
      abrirVideo: 'Ver el video «{titulo}» en {donde}',
      canalDePrefijo: 'Canal de ',
      dePrefijo: 'De ',
      conPrefijo: 'Con ',
      enVivoCorto: 'En vivo'
    },
    en: {
      cargando: 'Loading…',
      videos: 'Videos',
      cortos: 'Shorts',
      hoy: 'Today',
      semana: 'This week',
      verVideo: 'Watch the video',
      verCorto: 'Watch the short',
      verEnVivo: 'Watch live',
      seAbreEn: 'Opens in ',
      enVivo: 'LIVE',
      movido: 'This video moved. The button takes you to its new place.',
      sinNovedades: 'Nothing new yet',
      sinNovedadesTexto: 'As soon as someone in the directory posts, it shows up here.',
      sinCortos: 'No shorts yet',
      nadieEnVivo: 'Nobody is live right now',
      nadieEnVivoTexto: 'When someone in the directory starts streaming, they will show up here. This page checks again on its own every minute.',
      general: 'General',
      revisado: 'Checked at {hora}',
      seRevisa: 'It checks again on its own every minute.',
      noSeActualizo: "We couldn't check again. We'll try in a minute.",
      masVistoHoy: 'The most viewed videos from every creator in the directory in the last 24 hours.',
      masVistoSemana: 'The most viewed videos from every creator in the directory in the last 7 days.',
      nadaHoy: 'Nothing yet today',
      nadaHoyTexto: "Nobody in the directory has posted in the last 24 hours, or YouTube hasn't counted the views yet. Try «This week».",
      nadaSemana: 'Nothing this week',
      nadaSemanaTexto: "Nobody in the directory has posted in the last 7 days, or YouTube hasn't counted the views yet.",
      canalesYT: 'YouTube channels',
      creadores: 'Creators',
      medios: 'Outlets',
      canales: 'Channels',
      cualLista: 'Which list to show',
      cualApartado: 'Which videos to show',
      cualPeriodo: 'From when',
      sinCreadores: 'No creators yet',
      sinCreadoresTexto: "We're adding creators little by little. Come back soon.",
      canalDe: "{quien}'s channel",
      de: 'From {quien}',
      noEsta: {
        creador: ['This creator is no longer here', 'We may have removed them from the directory.'],
        medio: ['This outlet is no longer here', 'We may have removed it from the directory.'],
        canal: ['This channel is no longer here', 'We may have removed it from the directory.']
      },
      volverDirectorio: 'See the directory',
      directorio: '/en/directory/',
      canalPrincipal: 'Main channel',
      ultimosVideos: 'Latest videos',
      otroCanal: 'Another YouTube channel',
      otrosCanales: 'Other YouTube channels',
      redes: 'Social media',
      suMedio: 'Outlet',
      susMedios: 'Outlets',
      susCreadores: 'Creators',
      susCanales: 'Channels',
      conCreadores: 'On this channel',
      sinEnlaces: "We haven't added their links yet.",
      sinCanalYT: "They don't have a YouTube channel. You can find them on social media.",
      verEnYouTube: 'Watch on YouTube',
      verEnYouTubeSub: 'Opens their channel',
      suscribirme: 'Subscribe on YouTube',
      suscribirmeSub: 'YouTube asks if you want to subscribe',
      ultimosDelCanal: "See this channel's latest videos",
      abrirVideo: 'Watch «{titulo}» on {donde}',
      canalDePrefijo: 'A channel by ',
      dePrefijo: 'From ',
      conPrefijo: 'With ',
      enVivoCorto: 'Live'
    }
  };
  var t = TEXTOS[EN ? 'en' : 'es'];

  function con(texto, valores) {
    return texto.replace(/\{(\w+)\}/g, function (_, k) { return valores[k] != null ? valores[k] : ''; });
  }

  // --- Armar elementos ----------------------------------------------------

  /** h('p', { class: 'x' }, 'texto', otroNodo): todo el texto va con textContent. */
  function h(etiqueta, atributos) {
    var el = document.createElement(etiqueta);
    if (atributos) {
      Object.keys(atributos).forEach(function (k) {
        var v = atributos[k];
        if (v == null || v === false) return;
        if (k === 'texto') el.textContent = v;
        else el.setAttribute(k, v === true ? '' : v);
      });
    }
    for (var i = 2; i < arguments.length; i++) agregar(el, arguments[i]);
    return el;
  }

  function agregar(el, hijo) {
    if (hijo == null || hijo === false) return;
    if (Array.isArray(hijo)) { hijo.forEach(function (x) { agregar(el, x); }); return; }
    el.appendChild(typeof hijo === 'string' ? document.createTextNode(hijo) : hijo);
  }

  function vaciar(el) {
    while (el.firstChild) el.removeChild(el.firstChild);
  }

  function cargando() {
    vaciar(zona);
    zona.setAttribute('aria-busy', 'true');
    zona.appendChild(h('p', { class: 'cargando', texto: t.cargando }));
  }

  function listo() {
    zona.setAttribute('aria-busy', 'false');
  }

  /** Un mensaje para cuando no hay nada: título y una frase, como Vacio en la app. */
  function vacio(titulo, texto, accion) {
    return h('div', { class: 'vacio' },
      h('p', { class: 'vacio-titulo', texto: titulo }),
      texto ? h('p', { texto: texto }) : null,
      accion || null);
  }

  /** El servidor no contestó: el mensaje de sitio.js con su botón de reintentar. */
  function problema(error, reintentar) {
    vaciar(zona);
    listo();
    var ancla = h('span', { hidden: true });
    zona.appendChild(ancla);
    V.mostrarProblema(ancla, error, reintentar);
  }

  /**
   * Una foto redonda o, si no hay o no carga, las iniciales. Las fotos son de
   * YouTube: sin referer, que a veces lo rechaza.
   */
  function avatar(url, nombre, clase) {
    var caja = h('span', { class: 'avatar' + (clase ? ' ' + clase : ''), 'aria-hidden': 'true' });
    var letras = h('span', { class: 'avatar-letras', texto: F.iniciales(nombre) });
    var segura = F.urlSegura(url);
    if (segura) {
      var img = h('img', { src: segura, alt: '', loading: 'lazy', decoding: 'async', referrerpolicy: 'no-referrer' });
      img.addEventListener('error', function () { img.remove(); caja.appendChild(letras); });
      caja.appendChild(img);
    } else {
      caja.appendChild(letras);
    }
    return caja;
  }

  /**
   * Un botón grande que lleva fuera del sitio, con lo que hace y a dónde va:
   * «Ver el video · Se abre en YouTube», como BotonGrande en la app.
   */
  function botonGrande(href, titulo, subtitulo, opciones) {
    opciones = opciones || {};
    if (!href) return null;
    return h('a', {
      class: 'boton-grande' + (opciones.secundario ? ' secundario' : ''),
      href: href,
      'aria-label': opciones.etiqueta || null
    },
      h('span', { class: 'boton-titulo', texto: titulo }),
      subtitulo ? h('span', { class: 'boton-sub', texto: subtitulo }) : null);
  }

  /**
   * Botones que eligen qué se ve (Videos o Cortos, Hoy o Esta semana). Van
   * con aria-pressed y una palomita, no solo con el color. Lo elegido queda
   * en la dirección (?ver=…), para volver atrás o compartir.
   */
  function pestanas(etiqueta, opciones, elegida, alElegir, parametro) {
    var grupo = h('div', { class: 'pestanas', role: 'group', 'aria-label': etiqueta });
    opciones.forEach(function (op) {
      var b = h('button', { type: 'button', class: 'pestana', 'aria-pressed': String(op.clave === elegida), texto: op.nombre });
      b.addEventListener('click', function () {
        if (b.getAttribute('aria-pressed') === 'true') return;
        var botones = grupo.querySelectorAll('.pestana');
        for (var i = 0; i < botones.length; i++) botones[i].setAttribute('aria-pressed', 'false');
        b.setAttribute('aria-pressed', 'true');
        recordar(parametro, op.clave === opciones[0].clave ? null : op.clave);
        alElegir(op.clave);
      });
      grupo.appendChild(b);
    });
    return grupo;
  }

  function parametro(nombre) {
    try { return new URLSearchParams(location.search).get(nombre); } catch (e) { return null; }
  }

  function recordar(nombre, valor) {
    if (!nombre || !window.history || !history.replaceState) return;
    try {
      var p = new URLSearchParams(location.search);
      if (valor) p.set(nombre, valor); else p.delete(nombre);
      var q = p.toString();
      history.replaceState(null, '', location.pathname + (q ? '?' + q : '') + location.hash);
      var idi = document.querySelector('a.idioma');
      if (idi) idi.setAttribute('href', idi.getAttribute('href').split('?')[0] + (q ? '?' + q : ''));
    } catch (e) {}
  }

  // --- Videos -------------------------------------------------------------

  function textoDelBoton(video) {
    if (video.enVivo) return t.verEnVivo;
    if (video.tipo === 'short') return t.verCorto;
    return t.verVideo;
  }

  /** La ficha de quien lo publicó: el creador o, en el canal propio de un medio, el medio. */
  function fichaDeQuien(video) {
    if (video.creadorId) return F.urlDeFicha('creador', video.creadorId, idioma);
    if (video.medioId) return F.urlDeFicha('medio', video.medioId, idioma);
    return null;
  }

  /**
   * La tarjeta de un video: miniatura, quién y cuándo, duración y vistas,
   * el título y el botón para verlo. En Lo más visto lleva su puesto.
   */
  function tarjeta(video, n) {
    var url = F.urlDeVideo(video);
    var donde = F.nombreDePlataforma(video.plataforma, idioma);
    var quien = F.firma(video);
    var cuando = video.enVivo ? '' : F.tiempoRelativo(video.publicadoEn, idioma);
    var detalle = F.detalle(video, idioma, n == null);
    var ficha = fichaDeQuien(video);
    var miniatura = F.urlSegura(video.miniaturaUrl);

    var linea = h('p', { class: 'quien' },
      quien && ficha ? h('a', { href: ficha, texto: quien }) : quien,
      quien && cuando ? ' · ' : '',
      cuando);

    return h('article', { class: 'tarjeta' + (video.enVivo ? ' al-aire' : '') },
      // La miniatura también abre el video, pero para el teclado y el lector
      // de pantalla basta con el botón.
      miniatura ? h(url ? 'a' : 'div', { class: 'miniatura', href: url, tabindex: url ? '-1' : null, 'aria-hidden': 'true' },
        h('img', { src: miniatura, alt: '', loading: 'lazy', decoding: 'async', width: '480', height: '270', referrerpolicy: 'no-referrer' }),
        video.enVivo ? h('span', { class: 'insignia-vivo', texto: t.enVivo }) : null) : null,
      h('div', { class: 'tarjeta-texto' },
        n != null ? h('p', { class: 'puesto', texto: F.puesto(n, video, idioma) }) : null,
        !miniatura && video.enVivo ? h('p', null, h('span', { class: 'insignia-vivo', texto: t.enVivo })) : null,
        linea,
        detalle ? h('p', { class: 'detalle', texto: detalle }) : null,
        h('h3', { texto: video.titulo || '' }),
        video.movido ? h('p', { class: 'movido', texto: t.movido }) : null),
      h('div', { class: 'tarjeta-boton' },
        botonGrande(url, textoDelBoton(video), t.seAbreEn + donde, {
          etiqueta: con(t.abrirVideo, { titulo: video.titulo || '', donde: donde })
        })));
  }

  function tarjetas(lista, conPuesto) {
    return h('div', { class: 'tarjetas' }, lista.map(function (v, i) { return tarjeta(v, conPuesto ? i + 1 : null); }));
  }

  /**
   * Un video en una fila: miniatura pequeña, título y cuándo salió, para las
   * fichas. Toda la fila es el enlace.
   *
   * @param sinFirmarPor el nombre de la ficha: de lo suyo no se repite quién.
   */
  function filaVideo(video, sinFirmarPor) {
    var url = F.urlDeVideo(video);
    // De lo suyo no se repite quién; si salió en el canal de otro, sí.
    var quien = [video.creadorNombre, video.medioNombre !== video.creadorNombre ? video.medioNombre : null]
      .filter(function (n) { return n && n !== sinFirmarPor; }).join(' · ');
    var detalle = [
      video.enVivo ? t.enVivoCorto : '',
      quien,
      F.tiempoRelativo(video.publicadoEn, idioma),
      F.duracion(video.enVivo ? null : video.duracionSegundos, idioma) || ''
    ].filter(Boolean).join(' · ');
    var miniatura = F.urlSegura(video.miniaturaUrl);

    return h('li', null, h(url ? 'a' : 'div', { class: 'fila-video', href: url },
      miniatura ? h('img', { src: miniatura, alt: '', loading: 'lazy', decoding: 'async', width: '160', height: '90', referrerpolicy: 'no-referrer' }) : null,
      h('span', { class: 'fila-texto' },
        h('span', { class: 'fila-titulo', texto: video.titulo || '' }),
        detalle ? h('span', { class: 'fila-sub', texto: detalle }) : null)));
  }

  function filasDeVideos(lista, sinFirmarPor) {
    return h('ul', { class: 'filas-video' }, lista.map(function (v) { return filaVideo(v, sinFirmarPor); }));
  }

  // --- Novedades ----------------------------------------------------------

  function novedades() {
    cargando();
    Promise.all([
      V.pedir('novedades'),
      // Si los cortos fallan, Novedades se ve igual, sin su botón.
      V.pedir('cortos').catch(function () { return []; })
    ]).then(function (r) {
      var videos = r[0] || [];
      var cortos = (r[1] || []).filter(function (v) { return v.tipo === 'short'; });
      vaciar(zona);
      listo();

      var lista = h('div', { class: 'lista' });
      function pintar(cual) {
        vaciar(lista);
        var cuales = cual === 'cortos' ? cortos : videos.filter(function (v) { return v.tipo !== 'short'; });
        if (!cuales.length) {
          lista.appendChild(vacio(cual === 'cortos' ? t.sinCortos : t.sinNovedades, t.sinNovedadesTexto));
        } else {
          lista.appendChild(tarjetas(cuales, false));
        }
      }

      // Si el equipo apagó los cortos, el botón no sale.
      var elegida = cortos.length && parametro('ver') === 'cortos' ? 'cortos' : 'videos';
      if (cortos.length) {
        zona.appendChild(pestanas(t.cualApartado, [
          { clave: 'videos', nombre: t.videos },
          { clave: 'cortos', nombre: t.cortos }
        ], elegida, pintar, 'ver'));
      }
      zona.appendChild(lista);
      pintar(elegida);
    }, function (error) { problema(error, novedades); });
  }

  // --- En vivo ------------------------------------------------------------

  var CADA_MINUTO = 60000;
  var enVivoHuella = null;
  var enVivoCuando = 0;
  var enVivoListo = false;

  /** «Revisado a las 5:46 p.m. Se vuelve…»: «p.m.» ya trae su punto; «PM», no. */
  function notaEnVivo(hora) {
    return con(t.revisado, { hora: hora }) + (/\.$/.test(hora) ? '' : '.') + ' ' + t.seRevisa;
  }

  /** Lo que importa de la lista: si no cambió, no se vuelve a pintar (ni se pierde el foco). */
  function huella(lista) {
    return lista.map(function (v) { return [v.videoId, v.titulo, v.miniaturaUrl, v.creadorNombre].join('|'); }).join('\n');
  }

  function enVivo(enSilencio) {
    if (!enSilencio) cargando();
    V.pedir('en-vivo').then(function (lista) {
      lista = lista || [];
      enVivoCuando = Date.now();
      var nueva = huella(lista);
      var nota = zona.querySelector('.nota-refresco');
      var hora = new Intl.DateTimeFormat(EN ? 'en-US' : 'es-MX', { hour: 'numeric', minute: '2-digit' }).format(new Date());

      if (enVivoListo && nueva === enVivoHuella && nota) {
        nota.textContent = notaEnVivo(hora);
        nota.classList.remove('fallo');
        return;
      }
      enVivoHuella = nueva;
      enVivoListo = true;
      vaciar(zona);
      listo();

      zona.appendChild(h('p', { class: 'nota-refresco', texto: notaEnVivo(hora) }));
      if (!lista.length) {
        zona.appendChild(vacio(t.nadieEnVivo, t.nadieEnVivoTexto));
        return;
      }
      // El orden ya viene del servidor: por grupo y, dentro, por nombre. Los
      // títulos solo hacen falta si hay más de un grupo.
      var grupos = F.enGrupos(lista, function (v) { return v.clase; });
      grupos.forEach(function (g) {
        var seccion = h('section', { class: 'grupo' });
        if (grupos.length > 1) seccion.appendChild(h('h2', { texto: F.tituloDeClase(g.clase, t.general, idioma) }));
        seccion.appendChild(tarjetas(g.lista, false));
        zona.appendChild(seccion);
      });
    }, function (error) {
      // Si ya había una lista, se queda a la vista y solo se avisa en la nota.
      var nota = zona.querySelector('.nota-refresco');
      if (enVivoListo && nota) {
        nota.textContent = t.noSeActualizo;
        nota.classList.add('fallo');
        return;
      }
      problema(error, function () { enVivo(false); });
    });
  }

  /**
   * Se vuelve a preguntar cada minuto, solo mientras la página se ve: en
   * otra pestaña o con la pantalla apagada no se gasta nada. Al volver, se
   * pregunta enseguida si ya pasó el minuto.
   */
  function vigilarEnVivo() {
    setInterval(function () {
      if (!document.hidden && enVivoListo) enVivo(true);
    }, CADA_MINUTO);
    document.addEventListener('visibilitychange', function () {
      if (!document.hidden && enVivoListo && Date.now() - enVivoCuando >= CADA_MINUTO) enVivo(true);
    });
  }

  // --- Lo más visto -------------------------------------------------------

  function loMasVisto() {
    var periodo = parametro('periodo') === 'semana' ? 'semana' : 'hoy';
    vaciar(zona);
    var lista = h('div', { class: 'lista' });
    var explicacion = h('p', { class: 'explicacion' });
    zona.appendChild(pestanas(t.cualPeriodo, [
      { clave: 'hoy', nombre: t.hoy },
      { clave: 'semana', nombre: t.semana }
    ], periodo, function (p) { periodo = p; cargar(); }, 'periodo'));
    zona.appendChild(explicacion);
    zona.appendChild(lista);

    function cargar() {
      var pedido = periodo;
      explicacion.textContent = periodo === 'hoy' ? t.masVistoHoy : t.masVistoSemana;
      vaciar(lista);
      lista.appendChild(h('p', { class: 'cargando', texto: t.cargando }));
      zona.setAttribute('aria-busy', 'true');
      V.pedir('lo-mas-visto?periodo=' + pedido).then(function (videos) {
        if (pedido !== periodo) return; // ya eligió el otro
        listo();
        vaciar(lista);
        // Los cortos nunca van mezclados, como en la app.
        videos = (videos || []).filter(function (v) { return v.tipo !== 'short'; });
        if (!videos.length) {
          lista.appendChild(periodo === 'hoy' ? vacio(t.nadaHoy, t.nadaHoyTexto) : vacio(t.nadaSemana, t.nadaSemanaTexto));
          return;
        }
        lista.appendChild(tarjetas(videos, true));
      }, function (error) {
        if (pedido !== periodo) return;
        listo();
        vaciar(lista);
        var ancla = h('span', { hidden: true });
        lista.appendChild(ancla);
        V.mostrarProblema(ancla, error, cargar);
      });
    }
    cargar();
  }

  // --- Directorio ---------------------------------------------------------

  /** Una fila del directorio: foto, nombre y una línea. Toda la fila lleva a la ficha. */
  function filaDirectorio(href, foto, nombre, sub) {
    return h('li', null, h('a', { class: 'fila', href: href },
      avatar(foto, nombre),
      h('span', { class: 'fila-texto' },
        h('span', { class: 'fila-titulo', texto: nombre }),
        sub ? h('span', { class: 'fila-sub', texto: sub }) : null),
      h('span', { class: 'fila-flecha', 'aria-hidden': 'true', texto: '→' })));
  }

  function enGruposConTitulo(lista, claseDe, general, fila) {
    var caja = h('div');
    F.enGrupos(lista, claseDe).forEach(function (g) {
      caja.appendChild(h('section', { class: 'grupo' },
        h('h2', { texto: F.tituloDeClase(g.clase, general, idioma) }),
        h('ul', { class: 'filas' }, g.lista.map(fila))));
    });
    return caja;
  }

  function directorio() {
    cargando();
    V.pedir('directorio').then(function (d) {
      vaciar(zona);
      listo();
      var creadores = d.creadores || [];
      var medios = d.medios || [];
      var canales = F.canalesDelDirectorio(d);

      // Solo se ofrecen las listas que tienen algo, como en la app.
      var opciones = [];
      if (canales.length) opciones.push({ clave: 'canales', nombre: t.canalesYT });
      opciones.push({ clave: 'creadores', nombre: t.creadores });
      if (medios.length) opciones.push({ clave: 'medios', nombre: t.medios });

      var pedida = parametro('lista');
      var elegida = opciones.some(function (o) { return o.clave === pedida; }) ? pedida : opciones[0].clave;
      var lista = h('div', { class: 'lista' });

      function pintar(cual) {
        vaciar(lista);
        if (cual === 'canales') {
          lista.appendChild(enGruposConTitulo(canales, function (c) { return c.clase; }, t.canales, function (c) {
            return filaDirectorio(F.urlDeFicha('canal', c.canal.id, idioma), c.fotoUrl, c.nombre,
              c.dueno && c.dueno !== c.nombre ? con(c.canal.creadorId ? t.canalDe : t.de, { quien: c.dueno }) : null);
          }));
        } else if (cual === 'medios') {
          lista.appendChild(enGruposConTitulo(medios, function (m) { return m.clase; }, t.medios, function (m) {
            return filaDirectorio(F.urlDeFicha('medio', m.id, idioma), m.logoUrl, m.nombre, m.descripcion);
          }));
        } else if (!creadores.length) {
          lista.appendChild(vacio(t.sinCreadores, t.sinCreadoresTexto));
        } else {
          lista.appendChild(enGruposConTitulo(creadores, function (c) { return c.clase; }, t.creadores, function (c) {
            return filaDirectorio(F.urlDeFicha('creador', c.id, idioma), c.fotoUrl, c.nombre, c.bio);
          }));
        }
      }

      if (opciones.length > 1) {
        // El primero no se escribe en la dirección: es el de siempre.
        zona.appendChild(pestanas(t.cualLista, opciones, elegida, pintar, 'lista'));
      }
      zona.appendChild(lista);
      pintar(elegida);
    }, function (error) { problema(error, directorio); });
  }

  // --- Fichas -------------------------------------------------------------

  function ponerTitulo(nombre) {
    var h1 = principal.querySelector('h1');
    if (h1) h1.textContent = nombre;
    document.title = nombre + ' | Voces de Izquierda';
  }

  function noEsta(tipo) {
    vaciar(zona);
    listo();
    var frases = t.noEsta[tipo];
    ponerTitulo(frases[0]);
    zona.appendChild(vacio(frases[0], frases[1],
      h('p', null, h('a', { class: 'boton', href: t.directorio, texto: t.volverDirectorio }))));
  }

  function cabecera(foto, nombre, texto) {
    return h('div', { class: 'ficha-cabecera' },
      avatar(foto, nombre, 'grande'),
      h('div', null,
        texto ? h('p', { class: 'ficha-bio', texto: texto }) : null));
  }

  function apartado(titulo, contenido) {
    if (!contenido) return null;
    return h('section', { class: 'bloque' }, h('h2', { texto: titulo }), contenido);
  }

  /**
   * Un canal en una ficha. De YouTube: «Ver en YouTube», «Suscribirme en
   * YouTube» y el enlace a su propia ficha. De otra red: un solo botón con
   * lo que se encuentra ahí («Ver fotos y reels · Instagram»).
   *
   * @param dueno "Canal de Juan" o "De Estudio X", si hace falta decirlo.
   * @param conFicha true: con el enlace a la ficha del canal; 'propia': es
   *                 esa ficha, sin enlace y sin repetir el nombre.
   */
  function bloqueCanal(canal, dueno, conFicha) {
    var nombre = F.nombreDeCanal(canal);
    // «Estudio Sur · De Estudio Sur» no dice nada nuevo.
    if (dueno && nombre && dueno.indexOf(nombre) >= 0) dueno = null;
    if (!F.esDeYouTube(canal) && canal.plataforma !== 'youtube') {
      var plataforma = F.nombreDePlataforma(canal.plataforma, idioma);
      return h('div', { class: 'canal' },
        botonGrande(F.urlDeCanal(canal), F.accionDe(canal.plataforma, idioma) + (nombre ? ' · ' + nombre : ''),
          t.seAbreEn + plataforma, { secundario: true }));
    }
    return h('div', { class: 'canal' },
      // En la ficha del propio canal, su nombre ya es el título.
      conFicha === 'propia' ? null
        : h('p', { class: 'canal-nombre' }, h('strong', { texto: nombre || 'YouTube' }), dueno ? ' · ' + dueno : ''),
      h('div', { class: 'canal-botones' },
        botonGrande(F.urlDeCanal(canal), t.verEnYouTube, t.verEnYouTubeSub,
          { etiqueta: t.verEnYouTube + (nombre ? ': ' + nombre : '') }),
        botonGrande(F.urlSuscribirse(canal), t.suscribirme, t.suscribirmeSub,
          { secundario: true, etiqueta: t.suscribirme + (nombre ? ': ' + nombre : '') })),
      conFicha === true && canal.id && F.esDeYouTube(canal)
        ? h('a', { class: 'enlace-ficha', href: F.urlDeFicha('canal', canal.id, idioma), texto: t.ultimosDelCanal })
        : null);
  }

  /** Enlaces a fichas: "Sus medios", "Sus creadores". */
  function enlaces(lista) {
    if (!lista.length) return null;
    return h('ul', { class: 'filas' }, lista);
  }

  function porId(lista) {
    var mapa = {};
    (lista || []).forEach(function (x) { mapa[x.id] = x; });
    return mapa;
  }

  /** La ficha y el directorio a la vez: del directorio salen los nombres. Si falla, la ficha sale igual. */
  function pedirFicha(tipo, ruta, pintar) {
    var id = parametro('id');
    if (!id || !/^[0-9a-f-]{36}$/i.test(id)) { noEsta(tipo); return; }
    cargando();
    Promise.all([
      V.pedir(ruta + '/' + encodeURIComponent(id)),
      V.pedir('directorio').catch(function () { return { creadores: [], medios: [] }; })
    ]).then(function (r) {
      vaciar(zona);
      listo();
      pintar(r[0], { creadores: porId(r[1].creadores), medios: porId(r[1].medios) });
    }, function (error) {
      if (error.tipo === 'no-existe') noEsta(tipo);
      else problema(error, function () { pedirFicha(tipo, ruta, pintar); });
    });
  }

  function fichaCreador(ficha, dir) {
    var c = ficha.creador;
    ponerTitulo(c.nombre);
    zona.appendChild(cabecera(c.fotoUrl, c.nombre, c.bio));

    var canales = c.canales || [];
    var deYouTube = canales.filter(function (k) { return k.plataforma === 'youtube'; });
    var redes = canales.filter(function (k) { return k.plataforma !== 'youtube'; });
    var principalCanal = deYouTube.filter(function (k) { return k.creadorId === c.id; })[0] || deYouTube[0] || null;
    var otros = deYouTube.filter(function (k) { return k !== principalCanal; });

    // De un canal ajeno se dice de quién es; de uno suyo, no.
    function duenoDe(k) {
      var otro = k.creadorId && k.creadorId !== c.id ? dir.creadores[k.creadorId] : null;
      if (otro) return con(t.canalDe, { quien: otro.nombre });
      var medio = k.medioId ? dir.medios[k.medioId] : null;
      return medio ? con(t.de, { quien: medio.nombre }) : null;
    }

    if (!canales.length) zona.appendChild(h('p', { class: 'explicacion', texto: t.sinEnlaces }));
    if (principalCanal) zona.appendChild(apartado(t.canalPrincipal, bloqueCanal(principalCanal, duenoDe(principalCanal), true)));
    else if (redes.length) zona.appendChild(h('p', { class: 'explicacion', texto: t.sinCanalYT }));

    if ((ficha.videos || []).length) zona.appendChild(apartado(t.ultimosVideos, filasDeVideos(ficha.videos, c.nombre)));

    if (otros.length) {
      zona.appendChild(apartado(otros.length === 1 ? t.otroCanal : t.otrosCanales,
        h('div', { class: 'canales' }, otros.map(function (k) { return bloqueCanal(k, duenoDe(k), true); }))));
    }
    if (redes.length) {
      zona.appendChild(apartado(t.redes, h('div', { class: 'canales' }, redes.map(function (k) { return bloqueCanal(k, null, false); }))));
    }

    // Sus medios: donde figura y los dueños de alguno de sus canales.
    var ids = (c.medios || []).slice();
    canales.forEach(function (k) { if (k.medioId && ids.indexOf(k.medioId) < 0) ids.push(k.medioId); });
    var medios = ids.map(function (id) { return dir.medios[id]; }).filter(Boolean);
    zona.appendChild(apartado(medios.length === 1 ? t.suMedio : t.susMedios, enlaces(medios.map(function (m) {
      return filaDirectorio(F.urlDeFicha('medio', m.id, idioma), m.logoUrl, m.nombre, null);
    }))));
  }

  function fichaMedio(ficha, dir) {
    var m = ficha.medio;
    ponerTitulo(m.nombre);
    zona.appendChild(cabecera(m.logoUrl, m.nombre, m.descripcion));

    if ((ficha.videos || []).length) zona.appendChild(apartado(t.ultimosVideos, filasDeVideos(ficha.videos, m.nombre)));

    // Sus creadores: los que figuran en el medio, los dueños de sus canales y
    // quienes salen en ellos.
    var ids = (m.creadores || []).slice();
    (m.canales || []).forEach(function (k) {
      [k.creadorId].concat(k.conCreadores || []).forEach(function (id) {
        if (id && ids.indexOf(id) < 0) ids.push(id);
      });
    });
    var creadores = ids.map(function (id) { return dir.creadores[id]; }).filter(Boolean);
    zona.appendChild(apartado(t.susCreadores, enlaces(creadores.map(function (c) {
      return filaDirectorio(F.urlDeFicha('creador', c.id, idioma), c.fotoUrl, c.nombre, null);
    }))));

    var canales = m.canales || [];
    zona.appendChild(apartado(t.susCanales, canales.length
      ? h('div', { class: 'canales' }, canales.map(function (k) {
        var dueno = k.creadorId ? dir.creadores[k.creadorId] : null;
        var conQuien = (k.conCreadores || []).map(function (id) { return dir.creadores[id]; }).filter(Boolean)
          .map(function (c) { return c.nombre; });
        return bloqueCanal(k, dueno ? con(t.canalDe, { quien: dueno.nombre })
          : conQuien.length ? t.conPrefijo + F.enumerar(conQuien, idioma) : null, true);
      }))
      : h('p', { class: 'explicacion', texto: t.sinEnlaces })));
  }

  function fichaCanal(ficha, dir) {
    var k = ficha.canal;
    var nombre = (k && F.nombreDeCanal(k)) || ficha.dueno || 'YouTube';
    ponerTitulo(nombre);

    var dueno = k && k.creadorId ? dir.creadores[k.creadorId] : null;
    var medio = k && k.medioId ? dir.medios[k.medioId] : null;
    var href = dueno ? F.urlDeFicha('creador', dueno.id, idioma) : medio ? F.urlDeFicha('medio', medio.id, idioma) : null;
    var quien = dueno ? dueno.nombre : medio ? medio.nombre : ficha.dueno;
    zona.appendChild(h('div', { class: 'ficha-cabecera' },
      avatar(dueno ? dueno.fotoUrl : medio ? medio.logoUrl : null, quien || nombre, 'grande'),
      quien ? h('p', { class: 'ficha-bio' },
        dueno ? t.canalDePrefijo : t.dePrefijo,
        href ? h('a', { href: href, texto: quien }) : quien) : null));

    // Arriba, los dos botones de YouTube; la ficha ya es la del canal.
    if (k) zona.appendChild(h('div', { class: 'bloque' }, bloqueCanal(k, null, 'propia')));

    if ((ficha.videos || []).length) zona.appendChild(apartado(t.ultimosVideos, filasDeVideos(ficha.videos, quien)));

    var conQuien = ((k && k.conCreadores) || []).map(function (id) { return dir.creadores[id]; }).filter(Boolean);
    zona.appendChild(apartado(t.conCreadores, enlaces(conQuien.map(function (c) {
      return filaDirectorio(F.urlDeFicha('creador', c.id, idioma), c.fotoUrl, c.nombre, null);
    }))));
  }

  // --- Arranque -----------------------------------------------------------

  var SECCIONES = {
    'novedades': novedades,
    'en-vivo': function () { enVivo(false); vigilarEnVivo(); },
    'lo-mas-visto': loMasVisto,
    'directorio': directorio,
    'creador': function () { pedirFicha('creador', 'creadores', fichaCreador); },
    'medio': function () { pedirFicha('medio', 'medios', fichaMedio); },
    'canal': function () { pedirFicha('canal', 'canales', fichaCanal); }
  };

  var arrancar = SECCIONES[principal.getAttribute('data-seccion')];
  if (arrancar) arrancar();
})();
