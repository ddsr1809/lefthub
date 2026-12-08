// El contenido de la app en el sitio (hito 3): Novedades, En vivo, Lo más
// visto, el Directorio y las fichas de creador, medio y canal. Y la parte de
// dashboard (hito 4): las tarjetas del Inicio, y los filtros por tipo de
// cuenta y por tema, con la búsqueda.
//
// Cada página dice qué es con data-seccion en su <main> y deja un lugar
// vacío, data-contenido, que esto llena con lo que manda /api/publico. El
// Inicio deja uno por tarjeta (data-panel). Las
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
  if (!principal) return;
  // El Inicio no tiene un solo lugar sino sus tarjetas (data-panel).
  var zona = principal.querySelector('[data-contenido]');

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
      seVeAqui: 'Se reproduce aquí',
      abrirEnYouTube: 'Abrir en YouTube',
      enYouTubeAparte: 'Ver «{titulo}» en YouTube, en otra pestaña',
      otraPestana: ' (se abre en otra pestaña)',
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
      verAqui: 'Ver el video «{titulo}» aquí mismo',
      canalDePrefijo: 'Canal de ',
      dePrefijo: 'De ',
      conPrefijo: 'Con ',
      enVivoCorto: 'En vivo',
      // Filtros y búsqueda
      buscarVideos: 'Busca por título, creador o medio',
      buscarDirectorio: 'Busca un canal, creador o medio',
      buscar: 'Buscar',
      borrar: 'Borrar',
      tipoDeCuenta: 'Tipo de cuenta',
      temas: 'Temas',
      todos: 'Todos',
      resultado: 'Encontramos {n} de {total}.',
      nadaConFiltros: 'No encontramos nada con esos filtros',
      nadaConFiltrosTexto: 'Prueba con otra palabra o quita los filtros.',
      quitarFiltros: 'Quitar los filtros',
      verEnLista: 'Ver {n} en {lista}',
      mostrarMas: 'Mostrar más videos',
      // Tarjetas del Inicio
      masEnVivo: 'Y {n} más en vivo.',
      unoMasEnVivo: 'Y 1 más en vivo.',
      nadieEnVivoPanel: 'Nadie está en vivo ahora. Esta tarjeta se revisa sola cada minuto.',
      sinNovedadesPanel: 'Todavía no hay videos nuevos.',
      nadaSemanaPanel: 'Nada esta semana todavía.'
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
      seVeAqui: 'Plays right here',
      abrirEnYouTube: 'Open on YouTube',
      enYouTubeAparte: 'Watch «{titulo}» on YouTube, in a new tab',
      otraPestana: ' (opens in a new tab)',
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
      verAqui: 'Watch «{titulo}» right here',
      canalDePrefijo: 'A channel by ',
      dePrefijo: 'From ',
      conPrefijo: 'With ',
      enVivoCorto: 'Live',
      buscarVideos: 'Search by title, creator or outlet',
      buscarDirectorio: 'Search for a channel, creator or outlet',
      buscar: 'Search',
      borrar: 'Clear',
      tipoDeCuenta: 'Type of account',
      temas: 'Topics',
      todos: 'All',
      resultado: 'Showing {n} of {total}.',
      nadaConFiltros: 'Nothing matches those filters',
      nadaConFiltrosTexto: 'Try another word or remove the filters.',
      quitarFiltros: 'Remove the filters',
      verEnLista: 'See {n} in {lista}',
      mostrarMas: 'Show more videos',
      masEnVivo: 'And {n} more live.',
      unoMasEnVivo: 'And 1 more live.',
      nadieEnVivoPanel: 'Nobody is live right now. This card checks again on its own every minute.',
      sinNovedadesPanel: 'No new videos yet.',
      nadaSemanaPanel: 'Nothing this week yet.'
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
   * Un botón grande, con lo que hace y a dónde va: «Ver el video · Se
   * reproduce aquí», como BotonGrande en la app.
   *
   * opciones.fuera: lleva a otro sitio (YouTube, otra red). Se abre en otra
   * pestaña para que Voces de Izquierda siga abierto, y el lector de pantalla
   * lo dice.
   */
  function botonGrande(href, titulo, subtitulo, opciones) {
    opciones = opciones || {};
    if (!href) return null;
    var etiqueta = opciones.etiqueta || null;
    if (opciones.fuera) etiqueta = (etiqueta || titulo + (subtitulo ? '. ' + subtitulo : '')) + t.otraPestana;
    return h('a', {
      class: 'boton-grande' + (opciones.secundario ? ' secundario' : ''),
      href: href,
      target: opciones.fuera ? '_blank' : null,
      rel: opciones.fuera ? 'noopener' : null,
      'aria-label': etiqueta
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
      var b = h('button', { type: 'button', class: 'pestana', 'data-clave': op.clave, 'aria-pressed': String(op.clave === elegida), texto: op.nombre });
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

  // --- Filtros y búsqueda (hito 4) ------------------------------------------
  // Filtran lo que ya llegó, sin volver a preguntar al servidor. El
  // directorio es cerrado: se busca entre lo que eligió el equipo, nunca en
  // todo YouTube. Las reglas están en formatos.js (filtrar, coincide).

  var COMO_VIDEO = {
    textos: F.BUSCAR_EN.video,
    clase: function (v) { return v.clase; },
    lleva: F.etiquetaLlevaVideo
  };

  var buscadores = 0;

  /** El nombre de un tipo de cuenta en los botones: «General», «Televisión pública»… */
  function nombreDeClase(clase) {
    return F.tituloDeClase(clase, t.general, idioma);
  }

  /**
   * La barra de filtros: el buscador, el tipo de cuenta y los temas (las
   * etiquetas que el equipo enciende en el panel). Lo elegido queda en la
   * dirección (?q=, ?tipo=, ?etiqueta=), para volver atrás o compartir.
   *
   * Cada cambio llama a alCambiar. Quien la usa vuelve a pintar solo su
   * lista, no la barra: así el buscador no pierde el foco mientras se
   * escribe.
   */
  function barraDeFiltros(textoBuscar, alCambiar) {
    var tipoPedido = parametro('tipo');
    var estado = {
      busqueda: parametro('q') || '',
      tipo: F.CLASES.indexOf(tipoPedido) >= 0 ? tipoPedido : null,
      etiqueta: parametro('etiqueta') || null
    };
    var clases = [];
    var etiquetas = [];

    var id = 'buscar-' + (++buscadores);
    var entrada = h('input', {
      type: 'search', id: id, class: 'buscar-entrada', name: 'q',
      autocomplete: 'off', spellcheck: 'false', enterkeyhint: 'search'
    });
    entrada.value = estado.busqueda;
    var borrar = h('button', { type: 'button', class: 'buscar-borrar', texto: t.borrar, hidden: !estado.busqueda });
    // Filtra mientras se escribe; el botón está para quien espera tener que
    // pulsar algo.
    var formulario = h('form', { class: 'buscador', role: 'search' },
      h('label', { for: id, texto: textoBuscar }),
      h('div', { class: 'buscador-fila' }, entrada,
        h('button', { type: 'submit', class: 'boton', texto: t.buscar }), borrar));
    var filaTipo = h('div', { class: 'filtro', hidden: true });
    var filaTema = h('div', { class: 'filtro', hidden: true });
    // Dice cuántos quedan; el lector de pantalla lo anuncia sin mover el foco.
    var cuenta = h('p', { class: 'resultado', role: 'status' });
    var caja = h('div', { class: 'filtros' }, formulario, filaTipo, filaTema, cuenta);

    // Se busca al dejar de escribir un momento, no en cada letra.
    var espera = null;
    function buscar() {
      clearTimeout(espera);
      var valor = entrada.value;
      if (valor === estado.busqueda) return;
      estado.busqueda = valor;
      borrar.hidden = !valor;
      recordar('q', valor.trim() || null);
      alCambiar();
    }
    entrada.addEventListener('input', function () {
      clearTimeout(espera);
      espera = setTimeout(buscar, 250);
    });
    formulario.addEventListener('submit', function (e) {
      e.preventDefault();
      buscar();
    });
    borrar.addEventListener('click', function () {
      entrada.value = '';
      buscar();
      entrada.focus();
    });

    function etiquetaElegida() {
      return etiquetas.filter(function (e) { return e.id === estado.etiqueta; })[0] || null;
    }

    /** Una fila de botones con su título visible. Con una sola opción no sale: no filtraría nada. */
    function fila(contenedor, titulo, opciones, elegida, nombreParametro, alElegir) {
      vaciar(contenedor);
      contenedor.hidden = opciones.length < 2;
      if (contenedor.hidden) return;
      contenedor.appendChild(h('p', { class: 'filtro-titulo', texto: titulo }));
      contenedor.appendChild(pestanas(titulo, opciones, elegida, alElegir, nombreParametro));
    }

    function pintarFilas() {
      fila(filaTipo, t.tipoDeCuenta,
        clases.length > 1 ? [{ clave: 'todos', nombre: t.todos }].concat(clases.map(function (c) {
          return { clave: c, nombre: nombreDeClase(c) };
        })) : [],
        estado.tipo || 'todos', 'tipo',
        function (c) { estado.tipo = c === 'todos' ? null : c; alCambiar(); });
      fila(filaTema, t.temas,
        etiquetas.length ? [{ clave: 'todos', nombre: t.todos }].concat(etiquetas.map(function (e) {
          return { clave: e.id, nombre: e.nombre };
        })) : [],
        estado.etiqueta || 'todos', 'etiqueta',
        function (k) { estado.etiqueta = k === 'todos' ? null : k; alCambiar(); });
    }

    /**
     * Qué tipos de cuenta y qué temas se ofrecen: solo los que llevan a algo
     * de la lista que se ve, como en la app. Si lo elegido ya no está, se
     * vuelve a «Todos».
     */
    function ofrecer(clasesDeLista, etiquetasDeLista) {
      clases = clasesDeLista || [];
      etiquetas = etiquetasDeLista || [];
      if (estado.tipo && clases.indexOf(estado.tipo) < 0) { estado.tipo = null; recordar('tipo', null); }
      if (estado.etiqueta && !etiquetaElegida()) { estado.etiqueta = null; recordar('etiqueta', null); }
      pintarFilas();
    }

    function activo() {
      return !!(estado.busqueda.trim() || estado.tipo || etiquetaElegida());
    }

    return {
      elemento: caja,
      estado: estado,
      ofrecer: ofrecer,
      activo: activo,
      filtro: function () {
        return { busqueda: estado.busqueda, tipo: estado.tipo, etiqueta: etiquetaElegida() };
      },
      /** «Encontramos 5 de 40.» Solo con algún filtro puesto. */
      contar: function (n, total) {
        cuenta.textContent = activo() ? con(t.resultado, { n: V.numero.format(n), total: V.numero.format(total) }) : '';
      },
      /** Todo a «Todos» y el buscador vacío; el foco vuelve al buscador. */
      limpiar: function () {
        clearTimeout(espera);
        entrada.value = '';
        borrar.hidden = true;
        estado.busqueda = '';
        estado.tipo = null;
        estado.etiqueta = null;
        recordar('q', null);
        recordar('tipo', null);
        recordar('etiqueta', null);
        pintarFilas();
        alCambiar();
        entrada.focus();
      }
    };
  }

  /**
   * Nada pasó los filtros: dilo con una frase y ofrece quitarlos. `otras`:
   * botones a otras listas donde sí hay algo («Ver 3 en Medios»).
   */
  function sinResultados(barra, otras) {
    var quitar = h('button', { type: 'button', class: 'boton', texto: t.quitarFiltros });
    quitar.addEventListener('click', function () { barra.limpiar(); });
    return vacio(t.nadaConFiltros, t.nadaConFiltrosTexto,
      h('div', { class: 'vacio-acciones' }, otras || null, quitar));
  }

  /** «Mostrar más videos»: el foco pasa al primer video nuevo. */
  function botonMostrarMas(lista, antes, alPulsar) {
    var boton = h('button', { type: 'button', class: 'boton secundario', texto: t.mostrarMas });
    boton.addEventListener('click', function () {
      alPulsar();
      var botones = lista.querySelectorAll('.tarjeta .boton-grande');
      if (botones[antes]) botones[antes].focus();
    });
    return h('p', { class: 'mostrar-mas' }, boton);
  }

  // --- Videos -------------------------------------------------------------

  function textoDelBoton(video) {
    if (video.enVivo) return t.verEnVivo;
    if (video.tipo === 'short') return t.verCorto;
    return t.verVideo;
  }

  /** La ficha de quien lo publicó: el creador o, en el canal propio de un medio, el medio. */
  function fichaDeQuien(video) {
    if (video.creadorId) return F.urlDeFicha('creador', video.creadorId, idioma, video.creadorSlug);
    if (video.medioId) return F.urlDeFicha('medio', video.medioId, idioma, video.medioSlug);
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

    // Los de YouTube se reproducen dentro del sitio (reproductor.js).
    var aqui = !!F.idDeYouTube(url);

    // data-video: cuenta.js marca «Ya lo viste» y apunta el video al abrirlo;
    // data-corto: reproductor.js lo enseña en vertical.
    return h('article', { class: 'tarjeta' + (video.enVivo ? ' al-aire' : ''), 'data-video': video.videoId || null, 'data-corto': video.tipo === 'short' ? '' : null },
      // La miniatura también abre el video, pero para el teclado y el lector
      // de pantalla basta con el botón.
      miniatura ? h(url ? 'a' : 'div', { class: 'miniatura', href: url, target: url && !aqui ? '_blank' : null, rel: url && !aqui ? 'noopener' : null, tabindex: url ? '-1' : null, 'aria-hidden': 'true' },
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
        botonGrande(url, textoDelBoton(video), aqui ? t.seVeAqui : t.seAbreEn + donde, {
          etiqueta: aqui ? con(t.verAqui, { titulo: video.titulo || '' }) : con(t.abrirVideo, { titulo: video.titulo || '', donde: donde }),
          // Un video movido a otra plataforma no se reproduce aquí: va aparte.
          fuera: !aqui
        }),
        // La otra opción: verlo en YouTube, en otra pestaña, sin cerrar Voces.
        aqui ? h('a', {
          class: 'abrir-fuera',
          href: url,
          target: '_blank',
          rel: 'noopener',
          'aria-label': con(t.enYouTubeAparte, { titulo: video.titulo || '' }),
          texto: t.abrirEnYouTube + ' ↗'
        }) : null));
  }

  function tarjetas(lista, conPuesto) {
    return h('div', { class: 'tarjetas' }, lista.map(function (v, i) { return tarjeta(v, conPuesto ? i + 1 : null); }));
  }

  /** Tarjetas de Lo más visto ya filtradas: cada una con su puesto de la lista completa. */
  function tarjetasConPuesto(pares) {
    return h('div', { class: 'tarjetas' }, pares.map(function (x) { return tarjeta(x.video, x.puesto); }));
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

    return h('li', null, h(url ? 'a' : 'div', { class: 'fila-video', href: url, target: url && !F.idDeYouTube(url) ? '_blank' : null, rel: url && !F.idDeYouTube(url) ? 'noopener' : null, 'data-video': video.videoId || null, 'data-corto': video.tipo === 'short' ? '' : null },
      miniatura ? h('img', { src: miniatura, alt: '', loading: 'lazy', decoding: 'async', width: '160', height: '90', referrerpolicy: 'no-referrer' }) : null,
      h('span', { class: 'fila-texto' },
        h('span', { class: 'fila-titulo', texto: video.titulo || '' }),
        detalle ? h('span', { class: 'fila-sub', texto: detalle }) : null)));
  }

  function filasDeVideos(lista, sinFirmarPor) {
    return h('ul', { class: 'filas-video' }, lista.map(function (v) { return filaVideo(v, sinFirmarPor); }));
  }

  // --- Novedades ----------------------------------------------------------

  /** Cuántas tarjetas se ven de una vez; «Mostrar más» agrega otras tantas. */
  var DE_UNA_VEZ = 30;

  function novedades() {
    cargando();
    Promise.all([
      // Las 60 más recientes, para que los filtros tengan de dónde escoger.
      V.pedir('novedades?limite=60'),
      // Si los cortos fallan, Novedades se ve igual, sin su botón.
      V.pedir('cortos?limite=60').catch(function () { return []; }),
      // Del directorio salen los temas; si falla, no hay fila de temas.
      V.pedir('directorio').catch(function () { return {}; })
    ]).then(function (r) {
      var videos = (r[0] || []).filter(function (v) { return v.tipo !== 'short'; });
      var cortos = (r[1] || []).filter(function (v) { return v.tipo === 'short'; });
      var etiquetas = (r[2] && r[2].etiquetas) || [];
      vaciar(zona);
      listo();

      // Si el equipo apagó los cortos, el botón no sale.
      var cual = cortos.length && parametro('ver') === 'cortos' ? 'cortos' : 'videos';
      var cuantos = DE_UNA_VEZ;
      var lista = h('div', { class: 'lista' });
      var barra = barraDeFiltros(t.buscarVideos, function () { cuantos = DE_UNA_VEZ; pintar(); });

      function actuales() { return cual === 'cortos' ? cortos : videos; }

      function ofrecer() {
        var l = actuales();
        barra.ofrecer(F.clasesPresentes(l, COMO_VIDEO.clase), F.etiquetasCon(etiquetas, l, F.etiquetaLlevaVideo));
      }

      function pintar() {
        vaciar(lista);
        var todos = actuales();
        var quedan = F.filtrar(todos, barra.filtro(), COMO_VIDEO);
        barra.contar(quedan.length, todos.length);
        if (!todos.length) {
          lista.appendChild(vacio(cual === 'cortos' ? t.sinCortos : t.sinNovedades, t.sinNovedadesTexto));
          return;
        }
        if (!quedan.length) {
          lista.appendChild(sinResultados(barra));
          return;
        }
        lista.appendChild(tarjetas(quedan.slice(0, cuantos), false));
        if (quedan.length > cuantos) {
          var antes = cuantos;
          lista.appendChild(botonMostrarMas(lista, antes, function () { cuantos += DE_UNA_VEZ; pintar(); }));
        }
      }

      if (cortos.length) {
        zona.appendChild(pestanas(t.cualApartado, [
          { clave: 'videos', nombre: t.videos },
          { clave: 'cortos', nombre: t.cortos }
        ], cual, function (c) { cual = c; cuantos = DE_UNA_VEZ; ofrecer(); pintar(); }, 'ver'));
      }
      zona.appendChild(barra.elemento);
      zona.appendChild(lista);
      ofrecer();
      pintar();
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

  var COMO_PUESTO = {
    textos: function (x) { return F.BUSCAR_EN.video(x.video); },
    clase: function (x) { return x.video.clase; },
    lleva: function (e, x) { return F.etiquetaLlevaVideo(e, x.video); }
  };

  function loMasVisto() {
    var periodo = parametro('periodo') === 'semana' ? 'semana' : 'hoy';
    var pares = [];
    var etiquetas = [];
    vaciar(zona);
    var lista = h('div', { class: 'lista' });
    var explicacion = h('p', { class: 'explicacion' });
    var barra = barraDeFiltros(t.buscarVideos, pintar);
    zona.appendChild(pestanas(t.cualPeriodo, [
      { clave: 'hoy', nombre: t.hoy },
      { clave: 'semana', nombre: t.semana }
    ], periodo, function (p) { periodo = p; cargar(); }, 'periodo'));
    zona.appendChild(explicacion);
    zona.appendChild(barra.elemento);
    zona.appendChild(lista);
    barra.elemento.hidden = true;

    // Los temas salen del directorio, una sola vez; si falla, no hay fila de temas.
    var temas = V.pedir('directorio').then(function (d) { return (d && d.etiquetas) || []; }, function () { return []; });

    /** Con filtros, cada video conserva su puesto de la lista completa: «Número 7». */
    function pintar() {
      vaciar(lista);
      var quedan = F.filtrar(pares, barra.filtro(), COMO_PUESTO);
      barra.contar(quedan.length, pares.length);
      if (!pares.length) {
        lista.appendChild(periodo === 'hoy' ? vacio(t.nadaHoy, t.nadaHoyTexto) : vacio(t.nadaSemana, t.nadaSemanaTexto));
      } else if (!quedan.length) {
        lista.appendChild(sinResultados(barra));
      } else {
        lista.appendChild(tarjetasConPuesto(quedan));
      }
    }

    function cargar() {
      var pedido = periodo;
      explicacion.textContent = periodo === 'hoy' ? t.masVistoHoy : t.masVistoSemana;
      vaciar(lista);
      lista.appendChild(h('p', { class: 'cargando', texto: t.cargando }));
      zona.setAttribute('aria-busy', 'true');
      Promise.all([V.pedir('lo-mas-visto?periodo=' + pedido + '&limite=30'), temas]).then(function (r) {
        if (pedido !== periodo) return; // ya eligió el otro
        listo();
        // Los cortos nunca van mezclados, como en la app.
        var videos = (r[0] || []).filter(function (v) { return v.tipo !== 'short'; });
        pares = videos.map(function (v, i) { return { video: v, puesto: i + 1 }; });
        etiquetas = r[1];
        barra.elemento.hidden = !pares.length;
        barra.ofrecer(F.clasesPresentes(pares, COMO_PUESTO.clase), F.etiquetasCon(etiquetas, pares, COMO_PUESTO.lleva));
        pintar();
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
      var etiquetas = d.etiquetas || [];

      var LISTAS = {
        canales: {
          nombre: t.canalesYT, cosas: canales, general: t.canales,
          como: { textos: F.BUSCAR_EN.canal, clase: function (c) { return c.clase; }, lleva: F.etiquetaLlevaCanal },
          fila: function (c) {
            return filaDirectorio(F.urlDeFicha('canal', c.canal.id, idioma), c.fotoUrl, c.nombre,
              c.dueno && c.dueno !== c.nombre ? con(c.canal.creadorId ? t.canalDe : t.de, { quien: c.dueno }) : null);
          }
        },
        creadores: {
          nombre: t.creadores, cosas: creadores, general: t.creadores,
          como: { textos: F.BUSCAR_EN.creador, clase: function (c) { return c.clase; }, lleva: F.etiquetaLlevaCreador },
          fila: function (c) { return filaDirectorio(F.urlDeFicha('creador', c.id, idioma, c.slug), c.fotoUrl, c.nombre, c.bio); }
        },
        medios: {
          nombre: t.medios, cosas: medios, general: t.medios,
          como: { textos: F.BUSCAR_EN.medio, clase: function (m) { return m.clase; }, lleva: F.etiquetaLlevaMedio },
          fila: function (m) { return filaDirectorio(F.urlDeFicha('medio', m.id, idioma, m.slug), m.logoUrl, m.nombre, m.descripcion); }
        }
      };

      // Solo se ofrecen las listas que tienen algo, como en la app.
      var opciones = [];
      if (canales.length) opciones.push({ clave: 'canales', nombre: t.canalesYT });
      opciones.push({ clave: 'creadores', nombre: t.creadores });
      if (medios.length) opciones.push({ clave: 'medios', nombre: t.medios });

      var lista = h('div', { class: 'lista' });
      var botonesListas = null;
      var barra = barraDeFiltros(t.buscarDirectorio, pintar);

      var pedida = parametro('lista');
      var valida = opciones.some(function (o) { return o.clave === pedida; });
      var elegida = valida ? pedida : opciones[0].clave;
      // Llega con una búsqueda (del Inicio) y sin decir la lista: la primera
      // lista donde hay algo, aunque no sea la de siempre.
      if (!valida && barra.activo()) {
        var conAlgo = opciones.filter(function (o) {
          var L = LISTAS[o.clave];
          return F.filtrar(L.cosas, { busqueda: barra.estado.busqueda, tipo: barra.estado.tipo }, L.como).length;
        })[0];
        if (conAlgo) elegida = conAlgo.clave;
      }

      function ofrecer() {
        var L = LISTAS[elegida];
        barra.ofrecer(F.clasesPresentes(L.cosas, L.como.clase), F.etiquetasCon(etiquetas, L.cosas, L.como.lleva));
      }

      /** Las otras listas donde sí hay algo con los mismos filtros. */
      function enOtrasListas() {
        if (!botonesListas) return null;
        var filtro = barra.filtro();
        return opciones.filter(function (o) { return o.clave !== elegida; }).map(function (o) {
          var L = LISTAS[o.clave];
          var n = F.filtrar(L.cosas, filtro, L.como).length;
          if (!n) return null;
          var b = h('button', { type: 'button', class: 'boton secundario', texto: con(t.verEnLista, { n: V.numero.format(n), lista: L.nombre }) });
          b.addEventListener('click', function () {
            var pestana = botonesListas.querySelector('[data-clave="' + o.clave + '"]');
            if (pestana) { pestana.click(); pestana.focus(); }
          });
          return b;
        }).filter(Boolean);
      }

      function pintar() {
        vaciar(lista);
        var L = LISTAS[elegida];
        var quedan = F.filtrar(L.cosas, barra.filtro(), L.como);
        barra.contar(quedan.length, L.cosas.length);
        if (elegida === 'creadores' && !creadores.length) {
          lista.appendChild(vacio(t.sinCreadores, t.sinCreadoresTexto));
        } else if (!quedan.length) {
          lista.appendChild(sinResultados(barra, enOtrasListas()));
        } else {
          lista.appendChild(enGruposConTitulo(quedan, L.como.clase, L.general, L.fila));
        }
      }

      if (opciones.length > 1) {
        // El primero no se escribe en la dirección: es el de siempre.
        botonesListas = pestanas(t.cualLista, opciones, elegida, function (c) { elegida = c; ofrecer(); pintar(); }, 'lista');
        zona.appendChild(botonesListas);
        // Si se eligió una lista que no es la de siempre, que quede en la dirección.
        if (elegida !== opciones[0].clave) recordar('lista', elegida);
      }
      zona.appendChild(barra.elemento);
      zona.appendChild(lista);
      ofrecer();
      pintar();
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

  /**
   * El lugar del botón «Seguir» en una ficha. Lo llena cuenta.js, que sabe
   * si la persona entró con su cuenta (hito 6).
   */
  function lugarParaSeguir(tipo, id, nombre) {
    if (!id) return null;
    return h('div', { class: 'seguir', 'data-seguir': tipo, 'data-seguir-id': id, 'data-seguir-nombre': nombre || null });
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
          t.seAbreEn + plataforma, { secundario: true, fuera: true }));
    }
    return h('div', { class: 'canal' },
      // En la ficha del propio canal, su nombre ya es el título.
      conFicha === 'propia' ? null
        : h('p', { class: 'canal-nombre' }, h('strong', { texto: nombre || 'YouTube' }), dueno ? ' · ' + dueno : ''),
      h('div', { class: 'canal-botones' },
        botonGrande(F.urlDeCanal(canal), t.verEnYouTube, t.verEnYouTubeSub,
          { etiqueta: t.verEnYouTube + (nombre ? ': ' + nombre : ''), fuera: true }),
        botonGrande(F.urlSuscribirse(canal), t.suscribirme, t.suscribirmeSub,
          { secundario: true, etiqueta: t.suscribirme + (nombre ? ': ' + nombre : ''), fuera: true })),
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

  /**
   * La ficha y el directorio a la vez: del directorio salen los nombres. Si
   * falla, la ficha sale igual.
   *
   * A quién se muestra: en /creador/juan-perez el servidor deja el id en el
   * main (data-id) y, mientras llega la ficha, un resumen que se queda a la
   * vista. En /creador/?id=… viene en la dirección. Si la página llegó por
   * la dirección propia sin data-id (no la armó el servidor), se busca en el
   * directorio.
   */
  var resumenVisto = false;

  function pedirFicha(tipo, ruta, pintar) {
    var id = principal.getAttribute('data-id') || parametro('id');
    if (id && !/^[0-9a-f-]{36}$/i.test(id)) id = null;
    var slug = tipo === 'canal' ? null : F.slugDeRuta(location.pathname, tipo);
    if (!id && !slug) { noEsta(tipo); return; }

    // El resumen del servidor solo la primera vez: al reintentar, «Cargando».
    if (id && !resumenVisto && principal.hasAttribute('data-id') && zona.firstChild) zona.setAttribute('aria-busy', 'true');
    else cargando();
    resumenVisto = true;

    var directorio = V.pedir('directorio');
    var cual = id ? Promise.resolve(id) : directorio.then(function (dir) {
      var lista = (tipo === 'medio' ? dir.medios : dir.creadores) || [];
      var hallado = lista.filter(function (x) { return x.slug === slug; })[0];
      return hallado ? hallado.id : null;
    });

    cual.then(function (quien) {
      if (!quien) { noEsta(tipo); return null; }
      return Promise.all([
        V.pedir(ruta + '/' + encodeURIComponent(quien)),
        directorio.catch(function () { return { creadores: [], medios: [] }; })
      ]).then(function (r) {
        vaciar(zona);
        listo();
        pintar(r[0], { creadores: porId(r[1].creadores), medios: porId(r[1].medios) });
        direccionPropia(tipo, r[0]);
      });
    }).then(null, function (error) {
      if (error && error.tipo === 'no-existe') noEsta(tipo);
      else problema(error, function () { pedirFicha(tipo, ruta, pintar); });
    });
  }

  /**
   * Quien llegó por /creador/?id=… ve en la barra la dirección propia, que
   * es la que conviene copiar y compartir. El enlace al otro idioma, igual.
   */
  function direccionPropia(tipo, ficha) {
    var x = tipo === 'creador' ? ficha.creador : tipo === 'medio' ? ficha.medio : null;
    var aqui = x && x.slug ? F.urlDeFicha(tipo, x.id, idioma, x.slug) : null;
    if (!aqui || aqui.indexOf('?') >= 0) return;
    var otro = document.querySelector('a.idioma');
    if (otro) otro.setAttribute('href', F.urlDeFicha(tipo, x.id, EN ? 'es' : 'en', x.slug));
    if (F.slugDeRuta(location.pathname, tipo) || !window.history || !history.replaceState) return;
    try { history.replaceState(null, '', aqui + location.hash); } catch (e) {}
  }

  function fichaCreador(ficha, dir) {
    var c = ficha.creador;
    ponerTitulo(c.nombre);
    zona.appendChild(cabecera(c.fotoUrl, c.nombre, c.bio));
    agregar(zona, lugarParaSeguir('creador', c.id, c.nombre));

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
    if (principalCanal) agregar(zona, apartado(t.canalPrincipal, bloqueCanal(principalCanal, duenoDe(principalCanal), true)));
    else if (redes.length) zona.appendChild(h('p', { class: 'explicacion', texto: t.sinCanalYT }));

    if ((ficha.videos || []).length) agregar(zona, apartado(t.ultimosVideos, filasDeVideos(ficha.videos, c.nombre)));

    if (otros.length) {
      agregar(zona, apartado(otros.length === 1 ? t.otroCanal : t.otrosCanales,
        h('div', { class: 'canales' }, otros.map(function (k) { return bloqueCanal(k, duenoDe(k), true); }))));
    }
    if (redes.length) {
      agregar(zona, apartado(t.redes, h('div', { class: 'canales' }, redes.map(function (k) { return bloqueCanal(k, null, false); }))));
    }

    // Sus medios: donde figura y los dueños de alguno de sus canales.
    var ids = (c.medios || []).slice();
    canales.forEach(function (k) { if (k.medioId && ids.indexOf(k.medioId) < 0) ids.push(k.medioId); });
    var medios = ids.map(function (id) { return dir.medios[id]; }).filter(Boolean);
    agregar(zona, apartado(medios.length === 1 ? t.suMedio : t.susMedios, enlaces(medios.map(function (m) {
      return filaDirectorio(F.urlDeFicha('medio', m.id, idioma, m.slug), m.logoUrl, m.nombre, null);
    }))));
  }

  function fichaMedio(ficha, dir) {
    var m = ficha.medio;
    ponerTitulo(m.nombre);
    zona.appendChild(cabecera(m.logoUrl, m.nombre, m.descripcion));
    agregar(zona, lugarParaSeguir('medio', m.id, m.nombre));

    if ((ficha.videos || []).length) agregar(zona, apartado(t.ultimosVideos, filasDeVideos(ficha.videos, m.nombre)));

    // Sus creadores: los que figuran en el medio, los dueños de sus canales y
    // quienes salen en ellos.
    var ids = (m.creadores || []).slice();
    (m.canales || []).forEach(function (k) {
      [k.creadorId].concat(k.conCreadores || []).forEach(function (id) {
        if (id && ids.indexOf(id) < 0) ids.push(id);
      });
    });
    var creadores = ids.map(function (id) { return dir.creadores[id]; }).filter(Boolean);
    agregar(zona, apartado(t.susCreadores, enlaces(creadores.map(function (c) {
      return filaDirectorio(F.urlDeFicha('creador', c.id, idioma, c.slug), c.fotoUrl, c.nombre, null);
    }))));

    var canales = m.canales || [];
    agregar(zona, apartado(t.susCanales, canales.length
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
    var href = dueno ? F.urlDeFicha('creador', dueno.id, idioma, dueno.slug)
      : medio ? F.urlDeFicha('medio', medio.id, idioma, medio.slug) : null;
    var quien = dueno ? dueno.nombre : medio ? medio.nombre : ficha.dueno;
    zona.appendChild(h('div', { class: 'ficha-cabecera' },
      avatar(dueno ? dueno.fotoUrl : medio ? medio.logoUrl : null, quien || nombre, 'grande'),
      quien ? h('p', { class: 'ficha-bio' },
        dueno ? t.canalDePrefijo : t.dePrefijo,
        href ? h('a', { href: href, texto: quien }) : quien) : null));

    // Solo un canal de YouTube se puede seguir por sí solo, como en la app.
    if (k && k.id && F.esDeYouTube(k)) agregar(zona, lugarParaSeguir('canal', k.id, nombre));

    // Arriba, los dos botones de YouTube; la ficha ya es la del canal.
    if (k) zona.appendChild(h('div', { class: 'bloque' }, bloqueCanal(k, null, 'propia')));

    if ((ficha.videos || []).length) agregar(zona, apartado(t.ultimosVideos, filasDeVideos(ficha.videos, quien)));

    var conQuien = ((k && k.conCreadores) || []).map(function (id) { return dir.creadores[id]; }).filter(Boolean);
    agregar(zona, apartado(t.conCreadores, enlaces(conQuien.map(function (c) {
      return filaDirectorio(F.urlDeFicha('creador', c.id, idioma, c.slug), c.fotoUrl, c.nombre, null);
    }))));
  }

  // --- Inicio: las tarjetas del dashboard (hito 4) -------------------------
  // Quién está en vivo, lo último publicado y lo más visto de la semana. Las
  // cifras las pinta sitio.js. Cada tarjeta pide lo suyo y, si falla, solo
  // ella dice que hubo un problema. Piden las mismas direcciones que sus
  // secciones, así que al abrir la sección el navegador ya las tiene.

  var EN_LA_TARJETA = 5;
  /** En vivo va en dos columnas: cuatro llenan dos renglones. */
  var EN_VIVO_EN_LA_TARJETA = 4;

  /**
   * Un video en una tarjeta del Inicio: miniatura, título y una línea. Toda
   * la fila abre el video.
   *
   * @param linea lo de abajo del título: quién y cuándo, o el puesto y las vistas.
   */
  function filaPanel(video, linea, enVivoAhora) {
    var url = F.urlDeVideo(video);
    var miniatura = F.urlSegura(video.miniaturaUrl);
    return h('li', null, h(url ? 'a' : 'div', { class: 'fila-video', href: url, target: url && !F.idDeYouTube(url) ? '_blank' : null, rel: url && !F.idDeYouTube(url) ? 'noopener' : null, 'data-video': video.videoId || null, 'data-corto': video.tipo === 'short' ? '' : null },
      miniatura ? h('img', { src: miniatura, alt: '', loading: 'lazy', decoding: 'async', width: '160', height: '90', referrerpolicy: 'no-referrer' }) : null,
      h('span', { class: 'fila-texto' },
        enVivoAhora ? h('span', null, h('span', { class: 'insignia-vivo', texto: t.enVivo })) : null,
        h('span', { class: 'fila-titulo', texto: video.titulo || '' }),
        linea ? h('span', { class: 'fila-sub', texto: linea }) : null)));
  }

  /**
   * Una tarjeta del Inicio: pide su ruta y pinta lo que devuelve `pintar`.
   * Devuelve la función para volver a pedir. En silencio (En vivo, cada
   * minuto) no enseña «Cargando…», y si falla se queda lo que había. Si
   * `pintar` devuelve null, no cambió nada y no se toca (ni se pierde el foco).
   */
  function tarjetaDelInicio(nombre, ruta, pintar) {
    var caja = principal.querySelector('[data-panel="' + nombre + '"]');
    var dentro = caja && caja.querySelector('[data-panel-contenido]');
    if (!dentro) return null;
    function cargar(enSilencio) {
      if (!enSilencio) {
        vaciar(dentro);
        dentro.setAttribute('aria-busy', 'true');
        dentro.appendChild(h('p', { class: 'cargando', texto: t.cargando }));
      }
      // La primera vez, compartida con la barra de «Lo que sigues» (cuenta.js);
      // la revisión de cada minuto de En vivo, siempre fresca.
      (enSilencio ? V.pedir : V.compartido)(ruta).then(function (datos) {
        var nuevo = pintar(datos);
        if (nuevo === null) return;
        vaciar(dentro);
        dentro.setAttribute('aria-busy', 'false');
        dentro.appendChild(nuevo);
      }, function (error) {
        if (enSilencio) return;
        vaciar(dentro);
        dentro.setAttribute('aria-busy', 'false');
        var ancla = h('span', { hidden: true });
        dentro.appendChild(ancla);
        V.mostrarProblema(ancla, error, function () { cargar(false); });
      });
    }
    cargar(false);
    return cargar;
  }

  function quienYCuando(video) {
    return [F.firma(video), F.tiempoRelativo(video.publicadoEn, idioma)].filter(Boolean).join(' · ');
  }

  function inicio() {
    var huellaVivo = null;
    var revisarVivo = tarjetaDelInicio('en-vivo', 'en-vivo', function (lista) {
      lista = lista || [];
      var nueva = huella(lista);
      if (nueva === huellaVivo) return null;
      huellaVivo = nueva;
      if (!lista.length) return h('p', { class: 'panel-vacio', texto: t.nadieEnVivoPanel });
      var resto = lista.length - EN_VIVO_EN_LA_TARJETA;
      return h('div', null,
        h('ul', { class: 'filas-video' }, lista.slice(0, EN_VIVO_EN_LA_TARJETA).map(function (v) {
          return filaPanel(v, F.firma(v), true);
        })),
        resto > 0 ? h('p', { class: 'panel-nota', texto: resto === 1 ? t.unoMasEnVivo : con(t.masEnVivo, { n: resto }) }) : null);
    });

    tarjetaDelInicio('novedades', 'novedades?limite=60', function (lista) {
      var videos = (lista || []).filter(function (v) { return v.tipo !== 'short'; }).slice(0, EN_LA_TARJETA);
      if (!videos.length) return h('p', { class: 'panel-vacio', texto: t.sinNovedadesPanel });
      return h('ul', { class: 'filas-video' }, videos.map(function (v) { return filaPanel(v, quienYCuando(v)); }));
    });

    tarjetaDelInicio('lo-mas-visto', 'lo-mas-visto?periodo=semana&limite=30', function (lista) {
      var videos = (lista || []).filter(function (v) { return v.tipo !== 'short'; }).slice(0, EN_LA_TARJETA);
      if (!videos.length) return h('p', { class: 'panel-vacio', texto: t.nadaSemanaPanel });
      return h('ol', { class: 'filas-video' }, videos.map(function (v, i) {
        return filaPanel(v, [F.puesto(i + 1, v, idioma), F.firma(v)].filter(Boolean).join(' · '));
      }));
    });

    // En vivo se revisa cada minuto, como su sección, y solo mientras se ve.
    if (revisarVivo) {
      var cuando = Date.now();
      setInterval(function () {
        if (!document.hidden) { cuando = Date.now(); revisarVivo(true); }
      }, CADA_MINUTO);
      document.addEventListener('visibilitychange', function () {
        if (!document.hidden && Date.now() - cuando >= CADA_MINUTO) { cuando = Date.now(); revisarVivo(true); }
      });
    }
  }

  // --- Para cuenta.js -----------------------------------------------------
  // «Mi cuenta», la tarjeta «Lo nuevo de quien sigues» del Inicio y la barra
  // de «Lo que sigues» pintan videos y fichas igual que las secciones.

  window.VocesContenido = {
    h: h,
    vacio: vacio,
    avatar: avatar,
    filasDeVideos: filasDeVideos,
    filaDirectorio: filaDirectorio,
    filaPanel: filaPanel,
    quienYCuando: quienYCuando
  };

  // --- Arranque -----------------------------------------------------------

  var SECCIONES = {
    'inicio': inicio,
    'novedades': novedades,
    'en-vivo': function () { enVivo(false); vigilarEnVivo(); },
    'lo-mas-visto': loMasVisto,
    'directorio': directorio,
    'creador': function () { pedirFicha('creador', 'creadores', fichaCreador); },
    'medio': function () { pedirFicha('medio', 'medios', fichaMedio); },
    'canal': function () { pedirFicha('canal', 'canales', fichaCanal); }
  };

  var seccion = principal.getAttribute('data-seccion');
  var arrancar = SECCIONES[seccion];
  // Todas menos el Inicio llenan su data-contenido.
  if (arrancar && (zona || seccion === 'inicio')) arrancar();
})();
