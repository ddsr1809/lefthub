// Cómo se dicen las cosas en el sitio: vistas, duración, «hace 2 horas»,
// grupos por tipo de cuenta, los canales del directorio, los filtros, la
// búsqueda y los enlaces de YouTube. Son las mismas reglas que la app
// (data/Cifras.kt, NovedadesPantalla.kt, Modelos.kt y Enrutador.kt), en
// español y en inglés.
//
// Aquí no hay pantalla ni red: entra lo que manda /api/publico y sale texto o
// listas ya ordenadas. contenido.js lo pinta. Las pruebas no necesitan
// navegador:
//
//   node web/formatos.test.js
(function (raiz) {
  'use strict';

  var CLASES = ['general', 'television_publica', 'politica'];

  var PLATAFORMAS = {
    youtube: 'YouTube', tiktok: 'TikTok', twitch: 'Twitch', instagram: 'Instagram',
    x: 'X', facebook: 'Facebook', threads: 'Threads', telegram: 'Telegram',
    spotify: 'Spotify', patreon: 'Patreon'
  };

  var ACCIONES = {
    es: {
      youtube: 'Ver videos largos', tiktok: 'Ver videos cortos', twitch: 'Ver transmisiones en vivo',
      instagram: 'Ver fotos y reels', x: 'Ver lo que escribe en X', facebook: 'Ver su página de Facebook',
      threads: 'Ver lo que escribe en Threads', telegram: 'Entrar a su canal de Telegram',
      spotify: 'Escuchar el pódcast', patreon: 'Apoyar al creador', otra: 'Abrir su página'
    },
    en: {
      youtube: 'Watch long videos', tiktok: 'Watch short videos', twitch: 'Watch live streams',
      instagram: 'See photos and reels', x: 'Read their posts on X', facebook: 'See their Facebook page',
      threads: 'Read their posts on Threads', telegram: 'Join their Telegram channel',
      spotify: 'Listen to the podcast', patreon: 'Support the creator', otra: 'Open their page'
    }
  };

  function es(idioma) { return idioma !== 'en'; }

  // --- Cifras -------------------------------------------------------------

  /** 1500 entre 1000 → "1.5"; 12_300 → "12"; 2000 → "2". */
  function abreviar(n, unidad) {
    var enteros = Math.floor(n / unidad);
    if (enteros >= 10) return String(enteros);
    var decima = Math.floor((n % unidad) * 10 / unidad);
    return decima === 0 ? String(enteros) : enteros + '.' + decima;
  }

  /** "1.2 mil vistas", "1 millón de vistas"; en inglés "1.2K views". */
  function vistas(n, idioma) {
    n = Number(n) || 0;
    if (es(idioma)) {
      if (n <= 0) return 'Sin vistas todavía';
      if (n === 1) return '1 vista';
      if (n < 1000) return n + ' vistas';
      if (n < 1000000) return abreviar(n, 1000) + ' mil vistas';
      if (n < 2000000 && Math.floor(n / 100000) === 10) return '1 millón de vistas';
      return abreviar(n, 1000000) + ' millones de vistas';
    }
    if (n <= 0) return 'No views yet';
    if (n === 1) return '1 view';
    if (n < 1000) return n + ' views';
    if (n < 1000000) return abreviar(n, 1000) + 'K views';
    return abreviar(n, 1000000) + 'M views';
  }

  /**
   * "Dura 45 s", "Dura 13 min", "Dura 1 h 5 min". Los minutos se redondean al
   * más cercano: 12:34 es "13 min". null si no se sabe.
   */
  function duracion(segundos, idioma) {
    segundos = Number(segundos);
    if (!segundos || segundos <= 0) return null;
    var e = es(idioma);
    if (segundos < 60) return e ? 'Dura ' + segundos + ' s' : segundos + ' sec long';
    var minutos = Math.floor((segundos + 30) / 60);
    var horas = Math.floor(minutos / 60);
    var resto = minutos % 60;
    if (horas === 0) return e ? 'Dura ' + minutos + ' min' : minutos + ' min long';
    if (resto === 0) return e ? 'Dura ' + horas + ' h' : horas + ' hr long';
    return e ? 'Dura ' + horas + ' h ' + resto + ' min' : horas + ' hr ' + resto + ' min long';
  }

  /**
   * La línea de la tarjeta: "Dura 13 min · 1.2 mil vistas". Un directo al aire
   * no dice duración. Sin las vistas donde ya van junto al puesto.
   */
  function detalle(video, idioma, conVistas) {
    var partes = [];
    if (!video.enVivo) {
      var d = duracion(video.duracionSegundos, idioma);
      if (d) partes.push(d);
    }
    if (conVistas !== false && video.vistas != null) partes.push(vistas(video.vistas, idioma));
    return partes.length ? partes.join(' · ') : null;
  }

  /** "Número 3 · 12 mil vistas", para Lo más visto. */
  function puesto(n, video, idioma) {
    var partes = [(es(idioma) ? 'Número ' : 'No. ') + n];
    if (video.vistas != null) partes.push(vistas(video.vistas, idioma));
    return partes.join(' · ');
  }

  // --- Fechas -------------------------------------------------------------

  /**
   * "hace 2 horas", "ayer", "3 de marzo". Se entiende de un vistazo; una
   * marca como 09/09/2026 15:04 obliga a hacer la resta.
   *
   * @param ahora milisegundos; por defecto, ahora mismo (las pruebas lo fijan).
   */
  function tiempoRelativo(marca, idioma, ahora) {
    if (!marca) return '';
    var fecha = new Date(marca);
    if (isNaN(fecha.getTime())) return '';
    var minutos = Math.floor(((ahora == null ? Date.now() : ahora) - fecha.getTime()) / 60000);
    var e = es(idioma);
    if (minutos < 2) return e ? 'hace un momento' : 'just now';
    if (minutos < 60) return e ? 'hace ' + minutos + ' minutos' : minutos + ' minutes ago';
    if (minutos < 120) return e ? 'hace una hora' : 'an hour ago';
    if (minutos < 1440) return e ? 'hace ' + Math.floor(minutos / 60) + ' horas' : Math.floor(minutos / 60) + ' hours ago';
    if (minutos < 2880) return e ? 'ayer' : 'yesterday';
    if (minutos < 10080) return e ? 'hace ' + Math.floor(minutos / 1440) + ' días' : Math.floor(minutos / 1440) + ' days ago';
    return new Intl.DateTimeFormat(e ? 'es-MX' : 'en-US', { day: 'numeric', month: 'long' }).format(fecha);
  }

  // --- Quién y a dónde ----------------------------------------------------

  /** Quién lo publicó y, si su canal es de un medio, cuál: "Ana · Estudio X". */
  function firma(video) {
    var partes = [];
    if (video.creadorNombre) partes.push(video.creadorNombre);
    if (video.medioNombre && video.medioNombre !== video.creadorNombre) partes.push(video.medioNombre);
    return partes.join(' · ');
  }

  /** Solo enlaces http(s): lo que venga raro de la base no se vuelve un enlace. */
  function urlSegura(url) {
    if (typeof url !== 'string') return null;
    var limpia = url.trim();
    return /^https?:\/\//i.test(limpia) ? limpia : null;
  }

  /** A dónde lleva un video: su url (o a donde lo movió el equipo) o el de YouTube. */
  function urlDeVideo(video) {
    var url = urlSegura(video.url);
    if (url) return url;
    if (video.plataforma === 'youtube' && video.videoId) {
      return 'https://www.youtube.com/watch?v=' + encodeURIComponent(video.videoId);
    }
    return null;
  }

  var ID_DE_YOUTUBE = /^[A-Za-z0-9_-]{11}$/;

  /**
   * El id de un video de YouTube en su enlace, para reproducirlo en el sitio
   * (reproductor.js): youtube.com/watch?v=…, youtu.be/…, /shorts/…, /live/…
   * o /embed/…. Cualquier otro enlace (un video movido a otra plataforma, un
   * canal), null: ese se abre como siempre.
   */
  function idDeYouTube(url) {
    if (typeof url !== 'string' || typeof URL === 'undefined') return null;
    var u;
    try { u = new URL(url.trim()); } catch (e) { return null; }
    if (u.protocol !== 'https:' && u.protocol !== 'http:') return null;
    var host = u.hostname.toLowerCase().replace(/^(www|m)\./, '');
    var partes = u.pathname.split('/');
    var id = null;
    if (host === 'youtu.be') id = partes[1];
    else if (host === 'youtube.com' || host === 'youtube-nocookie.com') {
      if (partes[1] === 'watch') id = u.searchParams.get('v');
      else if (partes[1] === 'shorts' || partes[1] === 'live' || partes[1] === 'embed') id = partes[2];
    }
    return id && ID_DE_YOUTUBE.test(id) ? id : null;
  }

  function nombreDePlataforma(plataforma, idioma) {
    return PLATAFORMAS[plataforma] || (es(idioma) ? 'su página' : 'their page');
  }

  function accionDe(plataforma, idioma) {
    var a = ACCIONES[es(idioma) ? 'es' : 'en'];
    return a[plataforma] || a.otra;
  }

  /** Es un canal de YouTube del que se sabe el id: se puede suscribir y tiene ficha. */
  function esDeYouTube(canal) {
    return !!canal && canal.plataforma === 'youtube' && !!canal.channelId;
  }

  /** "Suscribirme en YouTube": YouTube abre la ventana de suscribirse al llegar. */
  function urlSuscribirse(canal) {
    if (!canal || canal.plataforma !== 'youtube') return null;
    if (canal.channelId) {
      return 'https://www.youtube.com/channel/' + encodeURIComponent(canal.channelId) + '?sub_confirmation=1';
    }
    if (canal.handle) {
      return 'https://www.youtube.com/@' + encodeURIComponent(String(canal.handle).replace(/^@/, '')) + '?sub_confirmation=1';
    }
    return null;
  }

  /** La página del canal: su url o, si falta, la de YouTube por su id. */
  function urlDeCanal(canal) {
    var url = urlSegura(canal && canal.url);
    if (url) return url;
    if (canal && canal.plataforma === 'youtube' && canal.channelId) {
      return 'https://www.youtube.com/channel/' + encodeURIComponent(canal.channelId);
    }
    return null;
  }

  /** Su nombre en YouTube si ya se sabe; si no, el que le puso el equipo, o su @. */
  function nombreDeCanal(canal) {
    if (!canal) return '';
    return (canal.titulo && canal.titulo.trim()) || (canal.nombre && canal.nombre.trim())
      || (canal.handle ? String(canal.handle).replace(/^@/, '') : '');
  }

  var FICHAS = {
    es: { creador: '/creador/', medio: '/medio/', canal: '/canal/' },
    en: { creador: '/en/creator/', medio: '/en/outlet/', canal: '/en/channel/' }
  };

  /** Lo que acepta una dirección de ficha: como Direcciones.VALIDA en el servidor. */
  var SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

  /**
   * La dirección de una ficha. Los creadores y los medios tienen la suya
   * (/creador/juan-perez), que es la que se comparte y la que encuentra
   * Google; sin ella, o en un canal, la de siempre con ?id=.
   */
  function urlDeFicha(tipo, id, idioma, slug) {
    var base = FICHAS[es(idioma) ? 'es' : 'en'][tipo];
    if (tipo !== 'canal' && slug && SLUG.test(slug)) return base + slug;
    if (!id) return null;
    return base + '?id=' + encodeURIComponent(id);
  }

  /**
   * La dirección propia que trae la ruta (/creador/juan-perez → juan-perez),
   * o null si es la página de siempre (/creador/?id=…).
   */
  function slugDeRuta(ruta, tipo) {
    var bases = [FICHAS.es[tipo], FICHAS.en[tipo]];
    for (var i = 0; i < bases.length; i++) {
      if (bases[i] && ruta.indexOf(bases[i]) === 0) {
        var resto = ruta.slice(bases[i].length).replace(/\/$/, '');
        return SLUG.test(resto) ? resto : null;
      }
    }
    return null;
  }

  // --- Listas -------------------------------------------------------------

  /**
   * Una lista en grupos por tipo de cuenta, en el orden de la app: lo
   * general, la televisión pública y la política. Lo que no tiene clase o
   * trae una desconocida va con lo general. Dentro de cada grupo se respeta
   * el orden en que llegó. Los grupos vacíos no salen.
   */
  function enGrupos(lista, claseDe) {
    var grupos = CLASES.map(function (c) { return { clase: c, lista: [] }; });
    (lista || []).forEach(function (x) {
      var i = CLASES.indexOf(claseDe(x));
      grupos[i < 0 ? 0 : i].lista.push(x);
    });
    return grupos.filter(function (g) { return g.lista.length > 0; });
  }

  /** El título de un grupo; el de lo general es el de la lista ("Creadores"). */
  function tituloDeClase(clase, general, idioma) {
    if (clase === 'television_publica') return es(idioma) ? 'Televisión pública' : 'Public television';
    if (clase === 'politica') return es(idioma) ? 'Política y gobierno' : 'Politics and government';
    return general;
  }

  /**
   * Los canales de YouTube del directorio, una vez cada uno, con de quién son
   * y su foto. Como canalesDelDirectorio de la app.
   */
  function canalesDelDirectorio(directorio) {
    var creadores = {};
    var medios = {};
    (directorio.creadores || []).forEach(function (c) { creadores[c.id] = c; });
    (directorio.medios || []).forEach(function (m) { medios[m.id] = m; });

    var vistos = {};
    var lista = [];
    var todos = [];
    (directorio.creadores || []).forEach(function (c) { todos = todos.concat(c.canales || []); });
    (directorio.medios || []).forEach(function (m) { todos = todos.concat(m.canales || []); });

    todos.forEach(function (canal) {
      if (!esDeYouTube(canal) || !canal.id || vistos[canal.id]) return;
      vistos[canal.id] = true;
      var dueno = canal.creadorId ? creadores[canal.creadorId] : null;
      var medio = canal.medioId ? medios[canal.medioId] : null;
      lista.push({
        canal: canal,
        nombre: nombreDeCanal(canal) || (dueno ? dueno.nombre : medio ? medio.nombre : ''),
        dueno: dueno ? dueno.nombre : medio ? medio.nombre : '',
        fotoUrl: (dueno && dueno.fotoUrl) || (medio && medio.logoUrl) || null,
        clase: canal.clase
      });
    });

    var orden = typeof Intl !== 'undefined' ? new Intl.Collator('es', { sensitivity: 'base' }) : null;
    return lista.sort(function (a, b) {
      return orden ? orden.compare(a.nombre, b.nombre) : a.nombre.localeCompare(b.nombre);
    });
  }

  // --- Filtros y búsqueda -------------------------------------------------
  // Solo dentro de lo que ya mandó /api/publico: el directorio es cerrado y
  // el sitio no busca en YouTube, igual que la app.

  /** "Política  Y Gobierno" → "politica y gobierno": sin acentos, mayúsculas ni espacios de más. */
  function normalizar(texto) {
    var s = String(texto == null ? '' : texto).toLowerCase();
    if (s.normalize) s = s.normalize('NFD').replace(/[̀-ͯ]/g, '');
    return s.replace(/\s+/g, ' ').trim();
  }

  /** Las palabras de un texto ya normalizado: letras, números y la @ de un canal. */
  function palabrasDe(texto) {
    return normalizar(texto).split(/[^a-z0-9@]+/).filter(Boolean);
  }

  /**
   * Si cada palabra de la búsqueda es el principio de alguna palabra de los
   * textos, en cualquier orden: «perez juan» encuentra a «Juan Carlos
   * Pérez» y «econ» a «Economía», pero «ana» no encuentra «Canal Once». Una
   * búsqueda vacía encuentra todo.
   */
  function coincide(textos, busqueda) {
    var buscadas = palabrasDe(busqueda);
    if (!buscadas.length) return true;
    var hay = palabrasDe((textos || []).filter(function (x) { return x != null; }).join(' '));
    return buscadas.every(function (b) {
      return hay.some(function (p) { return p.indexOf(b) === 0; });
    });
  }

  /** La clase de algo, como la cuenta enGrupos: sin clase o desconocida es lo general. */
  function claseConocida(clase) {
    return CLASES.indexOf(clase) >= 0 ? clase : 'general';
  }

  /** Los tipos de cuenta que hay en una lista, en el orden de la app. */
  function clasesPresentes(lista, claseDe) {
    var hay = {};
    (lista || []).forEach(function (x) { hay[claseConocida(claseDe(x))] = true; });
    return CLASES.filter(function (c) { return hay[c]; });
  }

  function contiene(ids, id) {
    return !!id && (ids || []).indexOf(id) >= 0;
  }

  /** Si una etiqueta lleva a este creador. */
  function etiquetaLlevaCreador(e, creador) { return contiene(e.creadores, creador && creador.id); }
  /** Si una etiqueta lleva a este medio. */
  function etiquetaLlevaMedio(e, medio) { return contiene(e.medios, medio && medio.id); }
  /** Si una etiqueta lleva a este canal (una entrada de canalesDelDirectorio o un canal). */
  function etiquetaLlevaCanal(e, x) { return contiene(e.canales, x && (x.canal ? x.canal.id : x.id)); }

  /**
   * Si una etiqueta lleva a un video: la lleva su canal, quien lo publicó o
   * el medio donde salió.
   */
  function etiquetaLlevaVideo(e, v) {
    return !!v && (contiene(e.canales, v.canalId) || contiene(e.creadores, v.creadorId) || contiene(e.medios, v.medioId));
  }

  // --- La cuenta en el sitio (hito 6) ---------------------------------------
  // Lo que sigue una cuenta llega de /api/web/cuenta como { creadores, medios,
  // canales }: la misma forma que una etiqueta, así que valen sus reglas.

  /**
   * Si la cuenta sigue a este creador, medio o canal. Un creador del
   * directorio que en realidad es un medio se guarda como medio, como en la
   * app: por eso un «creador» cuenta también si está en los medios.
   */
  function sigueA(seguidos, tipo, id) {
    if (!seguidos || !id) return false;
    if (tipo === 'creador') return contiene(seguidos.creadores, id) || contiene(seguidos.medios, id);
    if (tipo === 'medio') return contiene(seguidos.medios, id);
    if (tipo === 'canal') return contiene(seguidos.canales, id);
    return false;
  }

  /** Si un video es de alguien que la cuenta sigue: su canal, quien lo publicó o su medio. */
  function deQuienSigo(seguidos, video) {
    return !!seguidos && etiquetaLlevaVideo(seguidos, video);
  }

  /** A cuántos sigue, entre creadores, medios y canales. */
  function cuantosSigue(seguidos) {
    if (!seguidos) return 0;
    return (seguidos.creadores || []).length + (seguidos.medios || []).length + (seguidos.canales || []).length;
  }

  /** Cuántos días cuenta un video como «sin ver» en la lista de lo que sigues. */
  var DIAS_SIN_VER = 7;

  /**
   * «Lo que sigues» en la barra del sitio: cada creador, medio o canal que
   * la cuenta sigue, con su foto, cuándo publicó por última vez y cuántos
   * videos suyos de la última semana todavía no abre (sin los cortos, como
   * las tarjetas del Inicio). Primero quien publicó más reciente; quien no
   * sale en `videos`, después y por nombre.
   *
   * @param seguidos   la cuenta: { creadores, medios, canales }
   * @param directorio lo que devuelve /api/publico/directorio
   * @param videos     lo último publicado (/api/publico/novedades)
   * @param vistos     { videoId: true } de los que ya abrió
   * @param ahora      ms, para saber qué es «la última semana»
   * @return [{ tipo, id, slug, nombre, foto, ultimo (ms o null), sinVer }]
   */
  function loQueSigo(seguidos, directorio, videos, vistos, ahora) {
    if (!seguidos || !directorio) return [];
    vistos = vistos || {};
    var desde = (ahora || Date.now()) - DIAS_SIN_VER * 86400000;
    var lista = [];
    (directorio.creadores || []).forEach(function (c) {
      if (sigueA(seguidos, 'creador', c.id)) lista.push({ tipo: 'creador', id: c.id, slug: c.slug || null, nombre: c.nombre || '', foto: c.fotoUrl || null });
    });
    (directorio.medios || []).forEach(function (m) {
      if (sigueA(seguidos, 'medio', m.id)) lista.push({ tipo: 'medio', id: m.id, slug: m.slug || null, nombre: m.nombre || '', foto: m.logoUrl || null });
    });
    canalesDelDirectorio(directorio).forEach(function (x) {
      if (sigueA(seguidos, 'canal', x.canal.id)) lista.push({ tipo: 'canal', id: x.canal.id, slug: null, nombre: x.nombre || '', foto: x.fotoUrl || null });
    });

    var campo = { creador: 'creadorId', medio: 'medioId', canal: 'canalId' };
    lista.forEach(function (s) {
      s.ultimo = null;
      s.sinVer = 0;
      (videos || []).forEach(function (v) {
        if (!v || v[campo[s.tipo]] !== s.id) return;
        var cuando = Date.parse(v.publicadoEn);
        if (isNaN(cuando)) return;
        if (s.ultimo === null || cuando > s.ultimo) s.ultimo = cuando;
        if (v.tipo !== 'short' && cuando >= desde && !(v.videoId && vistos[v.videoId])) s.sinVer++;
      });
    });

    var orden = typeof Intl !== 'undefined' ? new Intl.Collator('es', { sensitivity: 'base' }) : null;
    return lista.sort(function (a, b) {
      if (a.ultimo !== b.ultimo) {
        if (a.ultimo === null) return 1;
        if (b.ultimo === null) return -1;
        return b.ultimo - a.ultimo;
      }
      return orden ? orden.compare(a.nombre, b.nombre) : a.nombre.localeCompare(b.nombre);
    });
  }

  /** El número de la insignia: hasta 99; más, «99+». Sin nada, vacío. */
  function cuantosSinVer(n) {
    if (!n || n < 1) return '';
    return n > 99 ? '99+' : String(n);
  }

  /**
   * A dónde volver después de entrar (?volver=…): solo una ruta de este
   * mismo sitio. Lo demás (otro dominio, «//otro.com», «javascript:») da
   * null, para que nadie use el enlace de entrar para mandar a otra parte.
   */
  function volverSeguro(valor) {
    if (typeof valor !== 'string' || valor.length > 300) return null;
    if (!/^\/(?![\/\\])/.test(valor)) return null;
    if (/[\u0000-\u001f\\]/.test(valor)) return null;
    return valor;
  }

  /** Las etiquetas que llevan a algo de la lista. Una sin nadie no se ofrece, como en la app. */
  function etiquetasCon(etiquetas, lista, lleva) {
    return (etiquetas || []).filter(function (e) {
      return (lista || []).some(function (x) { return lleva(e, x); });
    });
  }

  /**
   * Lo que pasa los tres filtros a la vez, en el mismo orden.
   *
   * @param filtro { busqueda, tipo, etiqueta }: tipo es una clase o null;
   *               etiqueta, el objeto de la etiqueta o null.
   * @param como   { textos(x) → [textos donde buscar], clase(x), lleva(etiqueta, x) }
   */
  function filtrar(lista, filtro, como) {
    filtro = filtro || {};
    return (lista || []).filter(function (x) {
      if (filtro.tipo && claseConocida(como.clase(x)) !== filtro.tipo) return false;
      if (filtro.etiqueta && !como.lleva(filtro.etiqueta, x)) return false;
      return coincide(como.textos(x), filtro.busqueda);
    });
  }

  /** Dónde se busca en cada cosa: nombres, títulos y lo que el equipo escribió de ella. */
  var BUSCAR_EN = {
    video: function (v) { return [v.titulo, v.creadorNombre, v.medioNombre]; },
    creador: function (c) { return [c.nombre, c.bio, c.categoria]; },
    medio: function (m) { return [m.nombre, m.descripcion, m.categoria]; },
    canal: function (x) { return [x.nombre, x.dueno, x.canal && x.canal.handle, x.canal && x.canal.nombre]; }
  };

  /** "Ana", "Ana y Luis", "Ana, Luis y Juan" ("and" en inglés). */
  function enumerar(nombres, idioma) {
    if (!nombres.length) return '';
    if (nombres.length === 1) return nombres[0];
    return nombres.slice(0, -1).join(', ') + (es(idioma) ? ' y ' : ' and ') + nombres[nombres.length - 1];
  }

  /** Dos letras para cuando no hay foto: "Juan Pérez" → "JP". */
  function iniciales(nombre) {
    var palabras = String(nombre || '').trim().split(/\s+/).filter(Boolean);
    if (!palabras.length) return '?';
    var letras = palabras[0].charAt(0) + (palabras.length > 1 ? palabras[palabras.length - 1].charAt(0) : '');
    return letras.toUpperCase();
  }

  var publico = {
    CLASES: CLASES, vistas: vistas, duracion: duracion, detalle: detalle, puesto: puesto,
    tiempoRelativo: tiempoRelativo, firma: firma, urlSegura: urlSegura, urlDeVideo: urlDeVideo,
    nombreDePlataforma: nombreDePlataforma, accionDe: accionDe, esDeYouTube: esDeYouTube,
    urlSuscribirse: urlSuscribirse, urlDeCanal: urlDeCanal, nombreDeCanal: nombreDeCanal,
    urlDeFicha: urlDeFicha, slugDeRuta: slugDeRuta, enGrupos: enGrupos, tituloDeClase: tituloDeClase,
    canalesDelDirectorio: canalesDelDirectorio, enumerar: enumerar, iniciales: iniciales,
    normalizar: normalizar, coincide: coincide, claseConocida: claseConocida, clasesPresentes: clasesPresentes,
    etiquetaLlevaCreador: etiquetaLlevaCreador, etiquetaLlevaMedio: etiquetaLlevaMedio,
    etiquetaLlevaCanal: etiquetaLlevaCanal, etiquetaLlevaVideo: etiquetaLlevaVideo,
    etiquetasCon: etiquetasCon, filtrar: filtrar, BUSCAR_EN: BUSCAR_EN,
    sigueA: sigueA, deQuienSigo: deQuienSigo, cuantosSigue: cuantosSigue, volverSeguro: volverSeguro,
    loQueSigo: loQueSigo, idDeYouTube: idDeYouTube, cuantosSinVer: cuantosSinVer, DIAS_SIN_VER: DIAS_SIN_VER
  };
  if (typeof module !== 'undefined' && module.exports) module.exports = publico;
  else raiz.Formatos = publico;
})(typeof window !== 'undefined' ? window : globalThis);
