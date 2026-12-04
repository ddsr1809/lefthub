// Cómo se dicen las cosas en el sitio: vistas, duración, «hace 2 horas»,
// grupos por tipo de cuenta, los canales del directorio y los enlaces de
// YouTube. Son las mismas reglas que la app (data/Cifras.kt,
// NovedadesPantalla.kt, Modelos.kt y Enrutador.kt), en español y en inglés.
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

  /** La dirección de una ficha. En el hito 5 pasan a /creador/<nombre>. */
  function urlDeFicha(tipo, id, idioma) {
    if (!id) return null;
    return FICHAS[es(idioma) ? 'es' : 'en'][tipo] + '?id=' + encodeURIComponent(id);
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
    urlDeFicha: urlDeFicha, enGrupos: enGrupos, tituloDeClase: tituloDeClase,
    canalesDelDirectorio: canalesDelDirectorio, enumerar: enumerar, iniciales: iniciales
  };
  if (typeof module !== 'undefined' && module.exports) module.exports = publico;
  else raiz.Formatos = publico;
})(typeof window !== 'undefined' ? window : globalThis);
