// La cuenta en el sitio (hito 6): entrar con Google, con la misma cuenta del
// teléfono, seguir a creadores, medios y canales desde sus fichas, y ver qué
// videos ya se vieron. Habla con /api/web del servidor (cuentaweb/CuentaWeb).
//
// Lo que hace en cada página:
//   - «Mi cuenta» (data-cuenta): el botón de Google o, con la sesión abierta,
//     lo nuevo de quien sigue, a quién sigue, salir y borrar la cuenta.
//   - Con la sesión abierta, en cualquier página: «Lo que sigues» en la barra
//     de la izquierda (en la computadora) y, en el Inicio, la tarjeta «Lo
//     nuevo de quien sigues» arriba de todas.
//   - Fichas: llena el lugar que deja contenido.js (data-seguir) con el
//     botón «Seguir». Sin sesión, el botón lleva a «Mi cuenta» y vuelve.
//   - Videos (data-video): «Ya lo viste» y, al abrir uno, lo apunta.
//
// Privacidad: quien no entra no carga nada de Google ni de reCAPTCHA. Este
// navegador solo recuerda que entró (localStorage, voces.cuenta = 1). La
// sesión va en una cookie que el servidor pone HttpOnly: este archivo no la
// ve ni la puede leer.
(function () {
  'use strict';

  var V = window.Voces;
  var F = window.Formatos;
  if (!V || !F || !window.fetch || !window.Promise) return;
  var C = window.VocesContenido || null;

  var idioma = V.idioma;
  var EN = idioma === 'en';
  var host = location.hostname;
  var local = host === 'localhost' || host === '127.0.0.1' || host === '[::1]';

  // --- Configuración --------------------------------------------------------
  // Todo esto es público por diseño (va en cualquier página que use Google o
  // Firebase): no es un secreto. Lo que protege la cuenta es la sesión en su
  // cookie y lo que comprueba el servidor.

  /** El client_id WEB de Google: el mismo GOOGLE_CLIENT_ID del servidor y del panel. */
  var GOOGLE_CLIENT_ID = '445243795956-jso91c84gsepuukis0h5dr91r9a0t4eu.apps.googleusercontent.com';

  /**
   * App Check del sitio: la app web de Firebase y su llave de reCAPTCHA
   * Enterprise (ver «Cuentas en el sitio» en docs/wiki/sitio.md). Si se
   * vacía alguno, el sitio deja de mandar App Check y el servidor tiene que
   * estar en «Apagado» o «Solo avisar» para el sitio (panel → Apps → Llave
   * de la app). Sin Analytics: el sitio no mide visitas con Firebase.
   */
  var FIREBASE_VERSION = '13.4.0';
  var FIREBASE = {
    apiKey: 'AIzaSyAEVriW_uZcdn6MyX7rxPMAhSFK3ijlaNI',
    authDomain: 'vocesdeizquierda-app.firebaseapp.com',
    projectId: 'vocesdeizquierda-app',
    messagingSenderId: '1025901070678',
    // 1:1025901070678:web:…, el mismo APP_CHECK_WEB_APP del servidor.
    appId: '1:1025901070678:web:3bffd0e36e68d8fe4b6ef7'
  };
  // La llave «Sitio» de Fraud Defense (reCAPTCHA) en Google Cloud.
  var RECAPTCHA_ENTERPRISE = '6Lf6RkEuAAAAADfDKTqid4U8FPIKqhNtYVNuUIsQ';

  var MARCA = 'voces.cuenta';
  /** Videos abiertos cuya marca quizá no llegó (la página se fue a YouTube). */
  var PENDIENTES = 'voces.vistos';
  var RUTA_CUENTA = EN ? '/en/my-account/' : '/mi-cuenta/';

  var TEXTOS = {
    es: {
      cargando: 'Cargando…',
      red: 'No pudimos conectarnos. Revisa tu conexión a internet y vuelve a intentar.',
      servidor: 'El servidor tuvo un problema. Vuelve a intentar en un momento.',
      ocupado: 'Hay mucha gente consultando en este momento. Vuelve a intentar en un minuto.',
      mantenimiento: 'Estamos dando mantenimiento al servicio. Vuelve en un rato.',
      navegador: 'No pudimos comprobar este navegador. Recarga la página e inténtalo otra vez.',
      sinSesion: 'Tu sesión terminó. Vuelve a entrar con tu cuenta de Google.',
      reintentar: 'Volver a intentar',
      // Entrar
      entrarTexto: 'Con tu cuenta puedes seguir a creadores y medios desde aquí y ver qué videos ya viste. Es la misma cuenta de la app: a quien sigas aquí, la app te avisa cuando publique.',
      entrarApp: 'Si en la app guardaste tu cuenta con Google, entra con esa misma cuenta.',
      letraChica: 'Al entrar, Google nos dice tu correo y usamos reCAPTCHA de Google para comprobar que eres una persona. Guardamos tu correo, a quién sigues y los videos que abres. ',
      privacidad: 'Lee la política de privacidad',
      rutaPrivacidad: '/privacidad/#cuenta-en-el-sitio',
      sinBotonGoogle: 'No pudimos cargar el botón de Google. Revisa que tu navegador no lo esté bloqueando y recarga la página.',
      entrando: 'Entrando…',
      noVerificado: 'No pudimos verificar tu cuenta de Google. Inténtalo otra vez.',
      // La cuenta
      entrasteComo: 'Entraste como ',
      entrasteSinCorreo: 'Entraste con tu cuenta de Google.',
      nueva: 'Es la primera vez que entras con esta cuenta. Para ver aquí a quien ya sigues en la app, en la app ve a Ajustes → Tu cuenta → «Guardar con Google» y elige esta misma cuenta.',
      salir: 'Salir de este navegador',
      saliendo: 'Saliendo…',
      loNuevo: 'Lo nuevo de quien sigues',
      sinSeguidos: 'Todavía no sigues a nadie',
      sinSeguidosTexto: 'Abre la ficha de un creador o un medio en el Directorio y toca «Seguir».',
      verDirectorio: 'Ver el directorio',
      rutaDirectorio: '/directorio/',
      nadaNuevo: 'Nada nuevo por ahora',
      nadaNuevoTexto: 'Entre lo último que se publicó no hay nada de quien sigues. Vuelve más tarde.',
      aQuien: 'A quién sigues',
      creadores: 'Creadores',
      medios: 'Medios',
      canales: 'Canales de YouTube',
      canalDe: 'Canal de ',
      avisos: 'Los avisos llegan a la app de tu teléfono, si entraste ahí con esta misma cuenta.',
      borrarTitulo: 'Borrar tu cuenta',
      borrarTexto: 'Se borra por completo, también en la app: a quién sigues, tus videos vistos y tus ajustes. No se puede deshacer.',
      borrar: 'Borrar mi cuenta',
      borrarSeguro: '¿Seguro? Esto borra tu cuenta en el sitio y en la app.',
      borrarSi: 'Sí, borrar mi cuenta',
      borrarNo: 'No, conservarla',
      borrada: 'Tu cuenta quedó borrada. Gracias por usar Voces de Izquierda.',
      // Fichas
      seguir: 'Seguir',
      siguiendo: 'Siguiendo',
      seguirA: 'Seguir a {nombre}',
      dejarDeSeguirA: 'Dejar de seguir a {nombre}',
      entraParaSeguir: 'Entra con tu cuenta de Google para seguirlo y recibir sus avisos en la app.',
      seguirExplica: 'Al seguirlo, la app te avisa cuando publique.',
      sigues: 'Lo sigues. Los avisos te llegan en la app.',
      yaNoSigues: 'Ya no lo sigues.',
      // Videos
      yaLoViste: '✓ Ya lo viste',
      // La barra y el Inicio
      loQueSigues: 'Lo que sigues',
      sinVerUno: '{nombre}, 1 video sin ver',
      sinVerVarios: '{nombre}, {n} videos sin ver',
      verTodoCuenta: 'Ver todo en Mi cuenta',
      verLosN: 'Ver los {n} en Mi cuenta',
      barraSinSeguidos: 'Sigue a un creador o un medio desde su ficha y aparecerá aquí.',
      sinSeguidosPanel: 'Todavía no sigues a nadie. Abre la ficha de un creador o un medio y toca «Seguir»: lo nuevo que publiquen saldrá aquí.',
      nadaNuevoPanel: 'Entre lo último que se publicó no hay nada de quien sigues. Vuelve más tarde.'
    },
    en: {
      cargando: 'Loading…',
      red: "We couldn't connect. Check your internet connection and try again.",
      servidor: 'The server had a problem. Please try again in a moment.',
      ocupado: 'A lot of people are checking right now. Please try again in a minute.',
      mantenimiento: "We're doing maintenance on the service. Please come back in a little while.",
      navegador: "We couldn't verify this browser. Reload the page and try again.",
      sinSesion: 'Your session ended. Sign in again with your Google account.',
      reintentar: 'Try again',
      entrarTexto: "With your account you can follow creators and outlets from here and see which videos you've already watched. It's the same account as the app: when someone you follow here posts, the app lets you know.",
      entrarApp: 'If you saved your account with Google in the app, sign in with that same account.',
      letraChica: 'When you sign in, Google gives us your email and we use Google reCAPTCHA to check that you are a person. We keep your email, who you follow and the videos you open. ',
      privacidad: 'Read the privacy policy',
      rutaPrivacidad: '/en/privacy/#account-on-the-site',
      sinBotonGoogle: "We couldn't load the Google button. Check that your browser isn't blocking it and reload the page.",
      entrando: 'Signing in…',
      noVerificado: "We couldn't verify your Google account. Please try again.",
      entrasteComo: 'Signed in as ',
      entrasteSinCorreo: "You're signed in with your Google account.",
      nueva: "This is the first time you sign in with this account. To see here who you already follow in the app, in the app go to Ajustes (Settings) → Tu cuenta (Your account) → «Guardar con Google» and pick this same account.",
      salir: 'Sign out of this browser',
      saliendo: 'Signing out…',
      loNuevo: 'New from who you follow',
      sinSeguidos: "You don't follow anyone yet",
      sinSeguidosTexto: 'Open the page of a creator or an outlet in the Directory and tap «Follow».',
      verDirectorio: 'See the directory',
      rutaDirectorio: '/en/directory/',
      nadaNuevo: 'Nothing new for now',
      nadaNuevoTexto: "There's nothing from who you follow among the latest posts. Come back later.",
      aQuien: 'Who you follow',
      creadores: 'Creators',
      medios: 'Outlets',
      canales: 'YouTube channels',
      canalDe: 'A channel by ',
      avisos: 'Notifications go to the app on your phone, if you signed in there with this same account.',
      borrarTitulo: 'Delete your account',
      borrarTexto: "It's deleted completely, in the app too: who you follow, your watched videos and your settings. It can't be undone.",
      borrar: 'Delete my account',
      borrarSeguro: 'Are you sure? This deletes your account on the site and in the app.',
      borrarSi: 'Yes, delete my account',
      borrarNo: 'No, keep it',
      borrada: 'Your account was deleted. Thank you for using Voces de Izquierda.',
      seguir: 'Follow',
      siguiendo: 'Following',
      seguirA: 'Follow {nombre}',
      dejarDeSeguirA: 'Unfollow {nombre}',
      entraParaSeguir: 'Sign in with your Google account to follow them and get their notifications in the app.',
      seguirExplica: 'When you follow them, the app lets you know when they post.',
      sigues: 'You follow them. Notifications go to the app.',
      yaNoSigues: "You don't follow them anymore.",
      yaLoViste: '✓ Watched',
      loQueSigues: 'Following',
      sinVerUno: '{nombre}, 1 unwatched video',
      sinVerVarios: '{nombre}, {n} unwatched videos',
      verTodoCuenta: 'See all in My account',
      verLosN: 'See all {n} in My account',
      barraSinSeguidos: "Follow a creator or an outlet from their page and they'll show up here.",
      sinSeguidosPanel: "You don't follow anyone yet. Open a creator's or an outlet's page and tap «Follow»: what they post next will show up here.",
      nadaNuevoPanel: "There's nothing from who you follow among the latest posts. Come back later."
    }
  };
  var t = TEXTOS[EN ? 'en' : 'es'];

  function con(texto, valores) {
    return texto.replace(/\{(\w+)\}/g, function (_, k) { return valores[k] != null ? valores[k] : ''; });
  }

  // --- Elementos --------------------------------------------------------------

  /** el('p', 'clase', 'texto'): el texto va siempre con textContent. */
  function el(etiqueta, clase, texto) {
    var x = document.createElement(etiqueta);
    if (clase) x.className = clase;
    if (texto != null) x.textContent = texto;
    return x;
  }

  function vaciar(x) {
    while (x.firstChild) x.removeChild(x.firstChild);
  }

  function boton(clase, texto) {
    var b = el('button', clase, texto);
    b.type = 'button';
    return b;
  }

  function fallo(tipo, mensaje) {
    var e = new Error(mensaje);
    e.tipo = tipo;
    return e;
  }

  // --- Este navegador entró -----------------------------------------------

  function marcada() {
    try { return localStorage.getItem(MARCA) === '1'; } catch (e) { return false; }
  }

  function marcar(si) {
    try {
      if (si) localStorage.setItem(MARCA, '1');
      else localStorage.removeItem(MARCA);
    } catch (e) { /* sin almacenamiento: se pide la cuenta en cada página */ }
  }

  function pendientes() {
    try {
      var lista = JSON.parse(localStorage.getItem(PENDIENTES) || '[]');
      return Array.isArray(lista) ? lista.filter(function (x) { return typeof x === 'string'; }).slice(-100) : [];
    } catch (e) { return []; }
  }

  function guardarPendientes(lista) {
    try {
      if (lista.length) localStorage.setItem(PENDIENTES, JSON.stringify(lista.slice(-100)));
      else localStorage.removeItem(PENDIENTES);
    } catch (e) { /* sin almacenamiento: se pierde, como mucho, una marca */ }
  }

  // --- App Check (reCAPTCHA Enterprise) -------------------------------------
  // Solo se carga con la sesión abierta o en «Mi cuenta» al ir a entrar.

  var appCheck = null;
  var ultimoToken = null;

  function iniciarAppCheck() {
    if (appCheck) return appCheck;
    if (!FIREBASE.apiKey || !FIREBASE.appId || !RECAPTCHA_ENTERPRISE) {
      appCheck = Promise.resolve(null);
      return appCheck;
    }
    // En local, Firebase escribe en la consola un token de depuración que se
    // da de alta en la consola de Firebase (App Check → Administrar tokens).
    if (local) self.FIREBASE_APPCHECK_DEBUG_TOKEN = true;
    var base = 'https://www.gstatic.com/firebasejs/' + FIREBASE_VERSION + '/';
    appCheck = Promise.all([import(base + 'firebase-app.js'), import(base + 'firebase-app-check.js')])
      .then(function (m) {
        var app = m[0].initializeApp(FIREBASE, 'sitio');
        var ac = m[1].initializeAppCheck(app, {
          provider: new m[1].ReCaptchaEnterpriseProvider(RECAPTCHA_ENTERPRISE),
          isTokenAutoRefreshEnabled: true
        });
        m[1].onTokenChanged(ac, function (r) { ultimoToken = r && r.token ? r.token : null; });
        return { ac: ac, getToken: m[1].getToken };
      })
      .catch(function () { return null; });
    return appCheck;
  }

  /** Un token de App Check, o null si no hay (el servidor decide según su modo). */
  function tokenAppCheck(nuevo) {
    return iniciarAppCheck().then(function (x) {
      if (!x) return null;
      return x.getToken(x.ac, !!nuevo).then(function (r) {
        ultimoToken = r && r.token ? r.token : null;
        return ultimoToken;
      }, function () { return null; });
    });
  }

  // --- Pedirle a /api/web ---------------------------------------------------

  function enviar(metodo, ruta, cuerpo, token, alSalir) {
    var cabeceras = { Accept: 'application/json' };
    if (cuerpo) cabeceras['Content-Type'] = 'application/json';
    if (token) cabeceras['X-Firebase-AppCheck'] = token;
    return fetch(V.servidor + '/api/web/' + ruta, {
      method: metodo,
      headers: cabeceras,
      credentials: 'include',
      body: cuerpo ? JSON.stringify(cuerpo) : undefined,
      // Al abrir un video la página se va a YouTube: así la petición termina.
      keepalive: !!alSalir
    });
  }

  /**
   * Pide una ruta de /api/web, con la cookie y el token de App Check. Si el
   * servidor rechaza el token (403, motivo «web»), pide uno nuevo y repite
   * una vez. Si falla, rechaza con un Error cuyo `tipo` es 'sin-sesion',
   * 'red', 'servidor', 'ocupado', 'mantenimiento' o 'navegador', y cuyo
   * `message` se le puede mostrar a la persona.
   */
  function pedir(metodo, ruta, cuerpo, otraVez) {
    return tokenAppCheck(otraVez).then(function (token) {
      return enviar(metodo, ruta, cuerpo, token, false);
    }).then(function (r) {
      if (r.ok) return r.json().catch(function () { return {}; });
      if (r.status === 403 && r.headers.get('X-App-Motivo') === 'web' && !otraVez) {
        return pedir(metodo, ruta, cuerpo, true);
      }
      return r.json().catch(function () { return {}; }).then(function (c) { throw falloDe(r.status, c || {}); });
    }, function (e) {
      if (e && e.tipo) throw e;
      throw fallo('red', t.red);
    });
  }

  function falloDe(estado, cuerpo) {
    if (estado === 401) {
      marcar(false);
      ponerCuenta(null);
      return fallo('sin-sesion', t.sinSesion);
    }
    if (estado === 503 && cuerpo.mantenimiento) {
      return fallo('mantenimiento', !EN && cuerpo.message ? cuerpo.message : t.mantenimiento);
    }
    if (estado === 429) return fallo('ocupado', t.ocupado);
    if (estado === 403) return fallo('navegador', t.navegador);
    // Los mensajes del servidor están en español.
    if (estado < 500 && !EN && cuerpo.message) return fallo('servidor', cuerpo.message);
    return fallo('servidor', t.servidor);
  }

  // --- La cuenta --------------------------------------------------------------

  /** { correo, creadores, medios, canales, vistos } o null sin sesión. */
  var cuenta = null;
  var vistos = {};
  var pidiendo = null;

  function ponerCuenta(c) {
    cuenta = c || null;
    vistos = {};
    ((c && c.vistos) || []).forEach(function (id) { vistos[id] = true; });
    if (c) pendientes().forEach(function (id) { vistos[id] = true; });
    if (!c) { pidiendo = null; guardarPendientes([]); }
    decorar(document);
    pintarBarra();
    pintarTarjeta();
  }

  /** Manda los videos que se abrieron y quizá no se apuntaron, todos de una vez. */
  function mandarPendientes() {
    var lista = pendientes();
    if (!cuenta || !lista.length) return;
    pedir('POST', 'vistos', { videos: lista }).then(function () {
      var quedan = pendientes().filter(function (x) { return lista.indexOf(x) < 0; });
      guardarPendientes(quedan);
    }, function () { /* se intenta en la próxima página */ });
  }

  /** La cuenta de este navegador; sin la marca, ni se pregunta. */
  function cargarCuenta() {
    if (!marcada()) return Promise.resolve(null);
    if (!pidiendo) {
      pidiendo = pedir('GET', 'cuenta').then(function (c) {
        ponerCuenta(c);
        mandarPendientes();
        return c;
      }, function (e) {
        pidiendo = null;
        if (e.tipo === 'sin-sesion') return null;
        throw e;
      });
    }
    return pidiendo;
  }

  function cambiarSeguido(tipo, id, sigue) {
    if (!cuenta) return;
    var lista = tipo === 'medio' ? 'medios' : tipo === 'canal' ? 'canales' : 'creadores';
    cuenta[lista] = (cuenta[lista] || []).filter(function (x) { return x !== id; });
    // Un creador que el servidor guardó como medio también sale de ahí.
    if (!sigue && tipo === 'creador') cuenta.medios = (cuenta.medios || []).filter(function (x) { return x !== id; });
    if (sigue) cuenta[lista].push(id);
    pintarBarra();
  }

  // --- «Ya lo viste» y apuntar al abrir -------------------------------------

  function decorar(raiz) {
    pintarLugaresDeSeguir(raiz);
    if (!cuenta) {
      var puestas = raiz.querySelectorAll ? raiz.querySelectorAll('.visto') : [];
      for (var j = 0; j < puestas.length; j++) puestas[j].remove();
      return;
    }
    var videos = raiz.querySelectorAll ? raiz.querySelectorAll('[data-video]') : [];
    for (var i = 0; i < videos.length; i++) {
      var x = videos[i];
      if (!vistos[x.getAttribute('data-video')] || x.querySelector('.visto')) continue;
      var dentro = x.querySelector('.tarjeta-texto, .fila-texto');
      if (dentro) dentro.insertBefore(el('span', 'visto', t.yaLoViste), dentro.firstChild);
    }
  }

  /**
   * Al abrir un video desde el sitio se apunta como visto, como en la app.
   * Solo los enlaces que abren el video: la miniatura, el botón grande o la
   * fila entera; no el nombre de quien lo publicó.
   */
  function alAbrir(e) {
    if (!cuenta || !e.target || !e.target.closest) return;
    var a = e.target.closest('a[href]');
    if (!a) return;
    var caja = a.hasAttribute('data-video') ? a
      : a.matches('.miniatura, .tarjeta-boton a') ? a.closest('[data-video]') : null;
    var id = caja && caja.getAttribute('data-video');
    if (!id || vistos[id]) return;
    vistos[id] = true;
    // Primero se anota aquí: si la página se va (a YouTube, con Ctrl + clic o
    // un video que no se reproduce en el sitio) antes de que llegue, se manda
    // en la próxima página (mandarPendientes).
    guardarPendientes(pendientes().concat([id]));
    // El token que ya se tiene: la página se va y no da tiempo de pedir otro.
    enviar('PUT', 'vistos/' + encodeURIComponent(id), null, ultimoToken, true).then(function (r) {
      if (r.ok) guardarPendientes(pendientes().filter(function (x) { return x !== id; }));
    }, function () {});
    decorar(caja.parentNode || document);
    // Ahora el video se ve dentro del sitio: la insignia de «Lo que sigues»
    // baja sin esperar a la siguiente página.
    pintarBarra();
  }

  // --- «Seguir» en las fichas -----------------------------------------------

  function pintarLugaresDeSeguir(raiz) {
    var lugares = raiz.querySelectorAll ? raiz.querySelectorAll('[data-seguir]') : [];
    for (var i = 0; i < lugares.length; i++) pintarSeguir(lugares[i]);
  }

  function pintarSeguir(lugar) {
    var tipo = lugar.getAttribute('data-seguir');
    var id = lugar.getAttribute('data-seguir-id');
    var nombre = lugar.getAttribute('data-seguir-nombre') || '';
    // Con la sesión abierta pero la cuenta aún en camino, nada todavía.
    var estado = cuenta ? (F.sigueA(cuenta, tipo, id) ? 'si' : 'no') : marcada() && pidiendo ? 'esperando' : 'fuera';
    if (lugar.getAttribute('data-estado') === estado) return;
    lugar.setAttribute('data-estado', estado);
    vaciar(lugar);
    if (estado === 'esperando') return;

    if (estado === 'fuera') {
      var a = el('a', 'boton secundario', t.seguir);
      a.href = RUTA_CUENTA + '?volver=' + encodeURIComponent(location.pathname + location.search);
      a.setAttribute('aria-label', con(t.seguirA, { nombre: nombre }));
      lugar.appendChild(a);
      lugar.appendChild(el('p', 'seguir-nota', t.entraParaSeguir));
      return;
    }

    var b = boton('boton');
    var nota = el('p', 'seguir-nota');
    nota.setAttribute('role', 'status');
    function mostrar(sigue) {
      b.textContent = sigue ? t.siguiendo : t.seguir;
      b.setAttribute('aria-pressed', sigue ? 'true' : 'false');
      b.setAttribute('aria-label', con(sigue ? t.dejarDeSeguirA : t.seguirA, { nombre: nombre }));
    }
    mostrar(estado === 'si');
    nota.textContent = estado === 'si' ? t.sigues : t.seguirExplica;

    b.addEventListener('click', function () {
      if (b.getAttribute('aria-busy') === 'true') return;
      var quiere = !F.sigueA(cuenta, tipo, id);
      b.setAttribute('aria-busy', 'true');
      nota.removeAttribute('data-tipo');
      pedir(quiere ? 'PUT' : 'DELETE', 'seguidos/' + tipo + '/' + encodeURIComponent(id)).then(function () {
        b.removeAttribute('aria-busy');
        cambiarSeguido(tipo, id, quiere);
        // Se cambia el botón en su lugar, sin volver a pintarlo: así el foco
        // del teclado no se pierde.
        lugar.setAttribute('data-estado', quiere ? 'si' : 'no');
        mostrar(quiere);
        nota.textContent = quiere ? t.sigues : t.yaNoSigues;
      }, function (e) {
        b.removeAttribute('aria-busy');
        if (e.tipo === 'sin-sesion') return; // ponerCuenta(null) ya lo volvió «Entra para seguir»
        nota.setAttribute('data-tipo', 'problema');
        nota.textContent = e.message;
      });
    });
    lugar.appendChild(b);
    lugar.appendChild(nota);
  }

  // --- «Mi cuenta» ------------------------------------------------------------

  function cargando(zona) {
    vaciar(zona);
    zona.setAttribute('aria-busy', 'true');
    zona.appendChild(el('p', 'cargando', t.cargando));
  }

  function listo(zona) {
    vaciar(zona);
    zona.setAttribute('aria-busy', 'false');
  }

  function problema(zona, error, reintentar) {
    listo(zona);
    var ancla = el('span');
    ancla.hidden = true;
    zona.appendChild(ancla);
    V.mostrarProblema(ancla, error, reintentar);
  }

  function parametro(nombre) {
    try { return new URLSearchParams(location.search).get(nombre); } catch (e) { return null; }
  }

  function paginaCuenta(zona) {
    cargando(zona);
    if (!marcada()) { pintarEntrar(zona); return; }
    cargarCuenta().then(function (c) {
      if (c) pintarCuenta(zona, c);
      else pintarEntrar(zona, t.sinSesion);
    }, function (e) {
      problema(zona, e, function () { paginaCuenta(zona); });
    });
  }

  var gsi = null;

  /** La biblioteca de Google Identity Services, una sola vez y solo aquí. */
  function cargarGoogle() {
    if (gsi) return gsi;
    gsi = new Promise(function (bien, mal) {
      if (window.google && google.accounts && google.accounts.id) { bien(google.accounts.id); return; }
      var s = document.createElement('script');
      s.src = 'https://accounts.google.com/gsi/client';
      s.async = true;
      s.onload = function () {
        if (window.google && google.accounts && google.accounts.id) bien(google.accounts.id);
        else mal(new Error('gsi'));
      };
      s.onerror = function () { gsi = null; mal(new Error('gsi')); };
      document.head.appendChild(s);
    });
    return gsi;
  }

  function temaClaro() {
    var elegido = document.documentElement.getAttribute('data-tema');
    if (elegido) return elegido === 'claro';
    return !!(window.matchMedia && matchMedia('(prefers-color-scheme: light)').matches);
  }

  function pintarEntrar(zona, aviso) {
    listo(zona);
    var caja = el('div', 'cuenta-entrar');
    if (aviso) {
      var p = el('p', 'seguir-nota', aviso);
      p.setAttribute('data-tipo', 'problema');
      caja.appendChild(p);
    }
    caja.appendChild(el('p', null, t.entrarTexto));
    caja.appendChild(el('p', null, t.entrarApp));
    var lugar = el('div', 'boton-google');
    caja.appendChild(lugar);
    var nota = el('p', 'seguir-nota');
    nota.setAttribute('role', 'status');
    caja.appendChild(nota);
    var chica = el('p', 'cuenta-letra-chica', t.letraChica);
    var enlace = el('a', null, t.privacidad);
    enlace.href = t.rutaPrivacidad;
    chica.appendChild(enlace);
    chica.appendChild(document.createTextNode('.'));
    caja.appendChild(chica);
    zona.appendChild(caja);

    // Que el token de App Check ya esté al pulsar el botón.
    iniciarAppCheck();

    cargarGoogle().then(function (id) {
      id.initialize({
        client_id: GOOGLE_CLIENT_ID,
        callback: function (r) { alEntrar(zona, nota, r && r.credential); },
        ux_mode: 'popup',
        auto_select: false,
        context: 'signin',
        use_fedcm_for_button: true
      });
      id.renderButton(lugar, {
        type: 'standard',
        theme: temaClaro() ? 'outline' : 'filled_black',
        size: 'large',
        text: 'signin_with',
        shape: 'pill',
        logo_alignment: 'left',
        locale: EN ? 'en' : 'es-419',
        width: Math.max(220, Math.min(360, lugar.clientWidth || 320))
      });
    }, function () {
      nota.setAttribute('data-tipo', 'problema');
      nota.textContent = t.sinBotonGoogle;
    });
  }

  function alEntrar(zona, nota, credencial) {
    if (!credencial) return;
    nota.removeAttribute('data-tipo');
    nota.textContent = t.entrando;
    pedir('POST', 'entrar', { credencial: credencial }).then(function (c) {
      marcar(true);
      pidiendo = Promise.resolve(c);
      ponerCuenta(c);
      var volver = F.volverSeguro(parametro('volver'));
      if (volver) { location.href = volver; return; }
      pintarCuenta(zona, c);
      var h1 = document.querySelector('main h1');
      if (h1) { h1.setAttribute('tabindex', '-1'); h1.focus(); }
    }, function (e) {
      nota.setAttribute('data-tipo', 'problema');
      nota.textContent = e.tipo === 'sin-sesion' ? t.noVerificado : e.message;
    });
  }

  function seccion(titulo) {
    var s = el('section', 'bloque');
    s.appendChild(el('h2', null, titulo));
    return s;
  }

  function vacioCon(titulo, texto, accion) {
    if (C) return C.vacio(titulo, texto, accion);
    var v = el('div', 'vacio');
    v.appendChild(el('p', 'vacio-titulo', titulo));
    v.appendChild(el('p', null, texto));
    if (accion) v.appendChild(accion);
    return v;
  }

  function pintarCuenta(zona, c) {
    listo(zona);

    var quien = el('p', 'cuenta-quien');
    if (c.correo) {
      quien.appendChild(document.createTextNode(t.entrasteComo));
      quien.appendChild(el('strong', null, c.correo));
      quien.appendChild(document.createTextNode('.'));
    } else {
      quien.textContent = t.entrasteSinCorreo;
    }
    zona.appendChild(quien);
    if (c.nueva) zona.appendChild(el('p', 'cuenta-aviso', t.nueva));

    var acciones = el('div', 'cuenta-acciones');
    var salir = boton('boton secundario', t.salir);
    var notaSalir = el('p', 'seguir-nota');
    notaSalir.setAttribute('role', 'status');
    salir.addEventListener('click', function () {
      salir.disabled = true;
      notaSalir.textContent = t.saliendo;
      // Aunque el servidor no conteste, este navegador se olvida de la cuenta.
      enviar('POST', 'salir', null, null, false).catch(function () {}).then(function () {
        marcar(false);
        ponerCuenta(null);
        pintarEntrar(zona);
      });
    });
    acciones.appendChild(salir);
    zona.appendChild(acciones);
    zona.appendChild(notaSalir);

    var nuevo = seccion(t.loNuevo);
    var aQuien = seccion(t.aQuien);
    zona.appendChild(nuevo);
    zona.appendChild(aQuien);
    zona.appendChild(el('p', 'explicacion', t.avisos));
    zona.appendChild(zonaDeBorrar(zona));

    if (!F.cuantosSigue(c)) {
      var ir = el('a', 'boton', t.verDirectorio);
      ir.href = t.rutaDirectorio;
      nuevo.appendChild(vacioCon(t.sinSeguidos, t.sinSeguidosTexto, ir));
      aQuien.remove();
      return;
    }
    llenarLoNuevo(nuevo, c);
    llenarAQuien(aQuien, c);
  }

  function llenarLoNuevo(caja, c) {
    var dentro = el('div');
    caja.appendChild(dentro);
    cargando(dentro);
    compartido(NOVEDADES).then(function (lista) {
      listo(dentro);
      var videos = (lista || []).filter(function (v) { return v.tipo !== 'short' && F.deQuienSigo(c, v); }).slice(0, 20);
      if (!videos.length) { dentro.appendChild(vacioCon(t.nadaNuevo, t.nadaNuevoTexto)); return; }
      if (C) { dentro.appendChild(C.filasDeVideos(videos)); decorar(dentro); }
    }, function (e) {
      problema(dentro, e, function () { caja.removeChild(dentro); llenarLoNuevo(caja, c); });
    });
  }

  function llenarAQuien(caja, c) {
    var dentro = el('div');
    caja.appendChild(dentro);
    cargando(dentro);
    compartido('directorio').then(function (d) {
      listo(dentro);
      if (!C) return;
      var creadores = (d.creadores || []).filter(function (x) { return F.sigueA(c, 'creador', x.id); });
      var medios = (d.medios || []).filter(function (x) { return F.sigueA(c, 'medio', x.id); });
      var canales = F.canalesDelDirectorio(d).filter(function (x) { return F.sigueA(c, 'canal', x.canal.id); });
      function grupo(titulo, lista, fila) {
        if (!lista.length) return;
        dentro.appendChild(el('h3', 'cuenta-grupo', titulo));
        var ul = el('ul', 'filas');
        lista.forEach(function (x) { ul.appendChild(fila(x)); });
        dentro.appendChild(ul);
      }
      grupo(t.creadores, creadores, function (x) {
        return C.filaDirectorio(F.urlDeFicha('creador', x.id, idioma, x.slug), x.fotoUrl, x.nombre, null);
      });
      grupo(t.medios, medios, function (x) {
        return C.filaDirectorio(F.urlDeFicha('medio', x.id, idioma, x.slug), x.logoUrl, x.nombre, null);
      });
      grupo(t.canales, canales, function (x) {
        return C.filaDirectorio(F.urlDeFicha('canal', x.canal.id, idioma), x.fotoUrl, x.nombre,
          x.dueno && x.dueno !== x.nombre ? t.canalDe + x.dueno : null);
      });
    }, function (e) {
      problema(dentro, e, function () { caja.removeChild(dentro); llenarAQuien(caja, c); });
    });
  }

  /** Borrar la cuenta: un botón y, antes de hacerlo, una pregunta. */
  function zonaDeBorrar(zona) {
    var caja = el('section', 'cuenta-peligro');
    caja.setAttribute('aria-labelledby', 'titulo-borrar');
    var h2 = el('h2', null, t.borrarTitulo);
    h2.id = 'titulo-borrar';
    caja.appendChild(h2);
    caja.appendChild(el('p', null, t.borrarTexto));
    var acciones = el('div', 'cuenta-acciones');
    var nota = el('p', 'seguir-nota');
    nota.setAttribute('role', 'status');
    caja.appendChild(acciones);
    caja.appendChild(nota);

    function primero() {
      vaciar(acciones);
      var b = boton('boton secundario', t.borrar);
      b.addEventListener('click', preguntar);
      acciones.appendChild(b);
    }

    function preguntar() {
      vaciar(acciones);
      nota.removeAttribute('data-tipo');
      nota.textContent = t.borrarSeguro;
      var si = boton('boton', t.borrarSi);
      var no = boton('boton secundario', t.borrarNo);
      no.addEventListener('click', function () { nota.textContent = ''; primero(); });
      si.addEventListener('click', function () {
        si.disabled = true;
        no.disabled = true;
        pedir('DELETE', 'cuenta').then(function () {
          marcar(false);
          ponerCuenta(null);
          listo(zona);
          zona.appendChild(vacioCon(t.borrada, ''));
        }, function (e) {
          si.disabled = false;
          no.disabled = false;
          nota.setAttribute('data-tipo', 'problema');
          nota.textContent = e.message;
        });
      });
      acciones.appendChild(no);
      acciones.appendChild(si);
      no.focus();
    }

    primero();
    return caja;
  }

  // --- Lo que sigues: la barra de la izquierda y el Inicio --------------------
  // Salen solo con la sesión abierta y se quitan al salir. Las dos usan lo
  // mismo que el Inicio (lo último publicado y el directorio), pedido una vez
  // por página (Voces.compartido). En el teléfono la barra es la de abajo y
  // la lista no cabe: ahí la oculta sitio.css y queda la tarjeta del Inicio.

  /** Cuántos caben en la barra; los demás, en «Mi cuenta». */
  var EN_LA_BARRA = 15;
  /** Los videos de la tarjeta del Inicio: dos columnas de tres. */
  var EN_LA_TARJETA = 6;
  /** La misma ruta que la tarjeta «Lo último publicado» del Inicio, para compartirla. */
  var NOVEDADES = 'novedades?limite=60';

  function compartido(ruta) {
    return (V.compartido || V.pedir)(ruta);
  }

  function avatarDe(foto, nombre) {
    if (C && C.avatar) return C.avatar(foto, nombre, 'chico');
    var caja = el('span', 'avatar chico', F.iniciales(nombre));
    caja.setAttribute('aria-hidden', 'true');
    return caja;
  }

  /** «Lo que sigues» en la barra de la izquierda, debajo de las secciones. */
  function pintarBarra() {
    var menu = document.querySelector('nav.menu');
    if (!menu) return;
    var caja = menu.querySelector('.menu-seguidos');
    if (!cuenta) {
      if (caja) caja.remove();
      return;
    }
    if (!caja) {
      caja = el('section', 'menu-seguidos');
      caja.setAttribute('aria-labelledby', 'titulo-lo-que-sigues');
      var secciones = menu.querySelector('ul');
      if (secciones) secciones.insertAdjacentElement('afterend', caja);
      else menu.insertBefore(caja, menu.firstChild);
    }
    var c = cuenta;
    if (!F.cuantosSigue(c)) {
      llenarBarra(caja, []);
      return;
    }
    Promise.all([compartido('directorio'), compartido(NOVEDADES)]).then(function (r) {
      if (cuenta !== c || !caja.parentNode) return;
      llenarBarra(caja, F.loQueSigo(c, r[0], r[1], vistos, Date.now()));
    }, function () {
      // Sin datos no hay lista; el resto de la página sigue igual.
      if (!caja.firstChild) caja.remove();
    });
  }

  function llenarBarra(caja, lista) {
    vaciar(caja);
    var titulo = el('h2', null, t.loQueSigues);
    titulo.id = 'titulo-lo-que-sigues';
    caja.appendChild(titulo);

    if (!lista.length) {
      caja.appendChild(el('p', 'menu-seguidos-nota', t.barraSinSeguidos));
      var dir = el('a', 'menu-seguidos-mas', t.verDirectorio);
      dir.href = t.rutaDirectorio;
      caja.appendChild(dir);
      return;
    }

    var ul = el('ul');
    lista.slice(0, EN_LA_BARRA).forEach(function (s) {
      var href = F.urlDeFicha(s.tipo, s.id, idioma, s.slug);
      if (!href) return;
      var a = el('a');
      a.href = href;
      if (href === location.pathname || href === location.pathname + location.search) a.setAttribute('aria-current', 'page');
      a.appendChild(avatarDe(s.foto, s.nombre));
      a.appendChild(el('span', 'menu-seguidos-nombre', s.nombre));
      var numero = F.cuantosSinVer(s.sinVer);
      if (numero) {
        var insignia = el('span', 'insignia-sin-ver', numero);
        insignia.setAttribute('aria-hidden', 'true');
        a.appendChild(insignia);
        a.setAttribute('aria-label', con(s.sinVer === 1 ? t.sinVerUno : t.sinVerVarios, { nombre: s.nombre, n: s.sinVer }));
      }
      var li = el('li');
      li.appendChild(a);
      ul.appendChild(li);
    });
    caja.appendChild(ul);

    var mas = el('a', 'menu-seguidos-mas', lista.length > EN_LA_BARRA ? con(t.verLosN, { n: lista.length }) : t.verTodoCuenta);
    mas.href = RUTA_CUENTA;
    caja.appendChild(mas);
  }

  /** En el Inicio, «Lo nuevo de quien sigues» arriba de todas las tarjetas. */
  function pintarTarjeta() {
    var tablero = document.querySelector('[data-seccion="inicio"] .tablero');
    if (!tablero || !C) return;
    var caja = tablero.querySelector('[data-panel="de-quien-sigues"]');
    if (!cuenta) {
      if (caja) caja.remove();
      return;
    }
    if (!caja) {
      caja = el('section', 'panel para-ti');
      caja.setAttribute('data-panel', 'de-quien-sigues');
      caja.setAttribute('aria-labelledby', 'titulo-panel-sigues');
      var titulo = el('h2', null, t.loNuevo);
      titulo.id = 'titulo-panel-sigues';
      caja.appendChild(titulo);
      var contenido = el('div', 'panel-contenido');
      contenido.setAttribute('data-panel-contenido', '');
      caja.appendChild(contenido);
      var todo = el('a', 'ver-todo', t.verTodoCuenta);
      todo.href = RUTA_CUENTA;
      caja.appendChild(todo);
      tablero.insertBefore(caja, tablero.firstChild);
    }
    var dentro = caja.querySelector('[data-panel-contenido]');
    var verTodo = caja.querySelector('.ver-todo');
    var c = cuenta;

    if (!F.cuantosSigue(c)) {
      vaciar(dentro);
      dentro.setAttribute('aria-busy', 'false');
      dentro.appendChild(el('p', 'panel-vacio', t.sinSeguidosPanel));
      if (verTodo) {
        verTodo.textContent = t.verDirectorio;
        verTodo.href = t.rutaDirectorio;
      }
      return;
    }
    if (verTodo) {
      verTodo.textContent = t.verTodoCuenta;
      verTodo.href = RUTA_CUENTA;
    }
    if (!dentro.firstChild) {
      dentro.setAttribute('aria-busy', 'true');
      dentro.appendChild(el('p', 'cargando', t.cargando));
    }
    compartido(NOVEDADES).then(function (lista) {
      if (cuenta !== c) return;
      var videos = (lista || []).filter(function (v) {
        return v.tipo !== 'short' && F.deQuienSigo(c, v);
      }).slice(0, EN_LA_TARJETA);
      vaciar(dentro);
      dentro.setAttribute('aria-busy', 'false');
      if (!videos.length) {
        dentro.appendChild(el('p', 'panel-vacio', t.nadaNuevoPanel));
        return;
      }
      var ul = el('ul', 'filas-video');
      videos.forEach(function (v) { ul.appendChild(C.filaPanel(v, C.quienYCuando(v))); });
      dentro.appendChild(ul);
    }, function (e) {
      vaciar(dentro);
      dentro.setAttribute('aria-busy', 'false');
      var ancla = el('span');
      ancla.hidden = true;
      dentro.appendChild(ancla);
      V.mostrarProblema(ancla, e, pintarTarjeta);
    });
  }

  // --- Arranque ---------------------------------------------------------------

  function iniciar() {
    document.addEventListener('click', alAbrir, true);
    document.addEventListener('auxclick', alAbrir, true);

    // contenido.js pinta las fichas y los videos cuando llegan: se decora
    // lo nuevo en cuanto aparece.
    var principal = document.querySelector('main') || document.body;
    if (window.MutationObserver) {
      var pendiente = false;
      new MutationObserver(function () {
        if (pendiente) return;
        pendiente = true;
        (window.requestAnimationFrame || setTimeout)(function () {
          pendiente = false;
          decorar(principal);
        });
      }).observe(principal, { childList: true, subtree: true });
    }

    var zona = document.querySelector('[data-cuenta]');
    if (zona) {
      paginaCuenta(zona);
      return;
    }
    if (marcada()) {
      iniciarAppCheck();
      cargarCuenta().then(null, function () { /* sin cuenta, el sitio sigue igual */ });
    }
    decorar(principal);
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar);
  else iniciar();
})();
