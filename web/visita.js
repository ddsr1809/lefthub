// Cuenta la visita a esta página (hito 7). Va en todas las páginas del sitio.
//
// Sin cookies y sin guardar nada en el navegador: manda al servidor la
// página, de dónde llegó (document.referrer) y el utm_source del enlace, y el
// servidor suma uno a los totales del día (visitas/ContadorDeVisitas). No
// guarda la IP ni el navegador. Ver docs/wiki/sitio.md#visitas y la política
// de privacidad (#visitas).
//
// Si el navegador pide no ser rastreado («No rastrear» o GPC), no se manda nada.
(function () {
  'use strict';
  try {
    if (navigator.globalPrivacyControl === true) return;
    if (navigator.doNotTrack === '1' || window.doNotTrack === '1' || navigator.msDoNotTrack === '1') return;
    // Una página que el navegador carga por adelantado todavía no es una visita.
    if (document.visibilityState === 'prerender') return;

    // El mismo servidor que lee el sitio (ver sitio.js).
    var host = location.hostname;
    var local = host === 'localhost' || host === '127.0.0.1' || host === '[::1]';
    var servidor = local ? 'http://localhost:8080'
      : host.indexOf('testweb.') === 0 ? 'https://testapp.vocesdeizquierda.com'
      : 'https://leftapp.vocesdeizquierda.com';

    var campana = '';
    var m = /[?&]utm_source=([^&#]*)/.exec(location.search);
    if (m) campana = decodeURIComponent(m[1].replace(/\+/g, ' '));

    var consulta = '?p=' + encodeURIComponent(location.pathname)
      + '&r=' + encodeURIComponent(document.referrer || '')
      + '&u=' + encodeURIComponent(campana);

    fetch(servidor + '/api/publico/visita' + consulta, {
      credentials: 'omit',
      cache: 'no-store',
      keepalive: true,
      referrerPolicy: 'no-referrer'
    }).catch(function () { /* sin red o en mantenimiento: no se cuenta y ya */ });
  } catch (e) {
    // Un navegador viejo sin fetch: no se cuenta.
  }
})();
