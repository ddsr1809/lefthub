// Pruebas de formatos.js. No necesitan navegador ni servidor:
//
//   node web/formatos.test.js

'use strict';

const assert = require('assert');
const F = require('./formatos.js');

let pasaron = 0;
function prueba(nombre, fn) {
  try {
    fn();
    pasaron++;
  } catch (e) {
    console.error('✗ ' + nombre);
    throw e;
  }
}

// --- Vistas: las mismas frases que data/Cifras.kt ----------------------------
prueba('vistas en español', () => {
  assert.strictEqual(F.vistas(0, 'es'), 'Sin vistas todavía');
  assert.strictEqual(F.vistas(1, 'es'), '1 vista');
  assert.strictEqual(F.vistas(999, 'es'), '999 vistas');
  assert.strictEqual(F.vistas(1000, 'es'), '1 mil vistas');
  assert.strictEqual(F.vistas(1250, 'es'), '1.2 mil vistas');
  assert.strictEqual(F.vistas(12300, 'es'), '12 mil vistas');
  assert.strictEqual(F.vistas(1000000, 'es'), '1 millón de vistas');
  assert.strictEqual(F.vistas(1099999, 'es'), '1 millón de vistas');
  assert.strictEqual(F.vistas(1100000, 'es'), '1.1 millones de vistas');
  assert.strictEqual(F.vistas(25000000, 'es'), '25 millones de vistas');
});

prueba('vistas en inglés', () => {
  assert.strictEqual(F.vistas(0, 'en'), 'No views yet');
  assert.strictEqual(F.vistas(1, 'en'), '1 view');
  assert.strictEqual(F.vistas(1250, 'en'), '1.2K views');
  assert.strictEqual(F.vistas(3400000, 'en'), '3.4M views');
});

// --- Duración ----------------------------------------------------------------
prueba('duración', () => {
  assert.strictEqual(F.duracion(null, 'es'), null);
  assert.strictEqual(F.duracion(0, 'es'), null);
  assert.strictEqual(F.duracion(45, 'es'), 'Dura 45 s');
  assert.strictEqual(F.duracion(754, 'es'), 'Dura 13 min'); // 12:34
  assert.strictEqual(F.duracion(3600, 'es'), 'Dura 1 h');
  assert.strictEqual(F.duracion(3900, 'es'), 'Dura 1 h 5 min');
  assert.strictEqual(F.duracion(754, 'en'), '13 min long');
  assert.strictEqual(F.duracion(3900, 'en'), '1 hr 5 min long');
});

prueba('detalle de la tarjeta', () => {
  const v = { duracionSegundos: 754, vistas: 1250, enVivo: false };
  assert.strictEqual(F.detalle(v, 'es'), 'Dura 13 min · 1.2 mil vistas');
  assert.strictEqual(F.detalle(v, 'es', false), 'Dura 13 min');
  // Al aire no dice duración.
  assert.strictEqual(F.detalle({ duracionSegundos: 754, vistas: null, enVivo: true }, 'es'), null);
  // Sin vistas conocidas, no inventa "Sin vistas".
  assert.strictEqual(F.detalle({ duracionSegundos: 60, vistas: null }, 'es'), 'Dura 1 min');
  assert.strictEqual(F.puesto(3, v, 'es'), 'Número 3 · 1.2 mil vistas');
  assert.strictEqual(F.puesto(3, { vistas: null }, 'en'), 'No. 3');
});

// --- Fechas ------------------------------------------------------------------
prueba('tiempo relativo', () => {
  const ahora = Date.parse('2026-12-04T18:00:00Z');
  const antes = (min) => new Date(ahora - min * 60000).toISOString();
  assert.strictEqual(F.tiempoRelativo(antes(1), 'es', ahora), 'hace un momento');
  assert.strictEqual(F.tiempoRelativo(antes(5), 'es', ahora), 'hace 5 minutos');
  assert.strictEqual(F.tiempoRelativo(antes(90), 'es', ahora), 'hace una hora');
  assert.strictEqual(F.tiempoRelativo(antes(300), 'es', ahora), 'hace 5 horas');
  assert.strictEqual(F.tiempoRelativo(antes(1500), 'es', ahora), 'ayer');
  assert.strictEqual(F.tiempoRelativo(antes(4320), 'es', ahora), 'hace 3 días');
  assert.strictEqual(F.tiempoRelativo(antes(5), 'en', ahora), '5 minutes ago');
  assert.strictEqual(F.tiempoRelativo(antes(1500), 'en', ahora), 'yesterday');
  assert.ok(/de/.test(F.tiempoRelativo('2026-11-03T12:00:00Z', 'es', ahora)));
  assert.strictEqual(F.tiempoRelativo(null, 'es', ahora), '');
  assert.strictEqual(F.tiempoRelativo('no es fecha', 'es', ahora), '');
});

// --- Enlaces -----------------------------------------------------------------
prueba('solo enlaces http(s)', () => {
  assert.strictEqual(F.urlSegura('javascript:alert(1)'), null);
  assert.strictEqual(F.urlSegura(' https://youtu.be/x '), 'https://youtu.be/x');
  assert.strictEqual(F.urlSegura(null), null);
  assert.strictEqual(F.urlDeVideo({ url: 'data:text/html,hola', plataforma: 'youtube', videoId: 'abc' }),
    'https://www.youtube.com/watch?v=abc');
  assert.strictEqual(F.urlDeVideo({ url: null, plataforma: 'rumble', videoId: 'abc' }), null);
});

prueba('suscribirse en YouTube', () => {
  assert.strictEqual(F.urlSuscribirse({ plataforma: 'youtube', channelId: 'UC123' }),
    'https://www.youtube.com/channel/UC123?sub_confirmation=1');
  assert.strictEqual(F.urlSuscribirse({ plataforma: 'youtube', channelId: null, handle: '@ana' }),
    'https://www.youtube.com/@ana?sub_confirmation=1');
  assert.strictEqual(F.urlSuscribirse({ plataforma: 'x', channelId: 'UC123' }), null);
  assert.strictEqual(F.urlDeCanal({ plataforma: 'youtube', url: null, channelId: 'UC9' }),
    'https://www.youtube.com/channel/UC9');
});

prueba('firma y fichas', () => {
  assert.strictEqual(F.firma({ creadorNombre: 'Ana', medioNombre: 'Estudio X' }), 'Ana · Estudio X');
  // En el canal propio de un medio, el servidor ya manda al medio como autor.
  assert.strictEqual(F.firma({ creadorNombre: 'Estudio X', medioNombre: 'Estudio X' }), 'Estudio X');
  assert.strictEqual(F.urlDeFicha('creador', 'a b', 'es'), '/creador/?id=a%20b');
  assert.strictEqual(F.urlDeFicha('medio', 'm1', 'en'), '/en/outlet/?id=m1');
  assert.strictEqual(F.urlDeFicha('canal', null, 'es'), null);
  assert.strictEqual(F.accionDe('youtube', 'es'), 'Ver videos largos');
  assert.strictEqual(F.accionDe('rara', 'en'), 'Open their page');
  assert.strictEqual(F.nombreDePlataforma('instagram', 'es'), 'Instagram');
});

// --- Grupos ------------------------------------------------------------------
prueba('grupos por tipo de cuenta, en el orden de la app', () => {
  const lista = [
    { n: 'a', clase: 'politica' }, { n: 'b', clase: 'general' }, { n: 'c', clase: null },
    { n: 'd', clase: 'television_publica' }, { n: 'e', clase: 'otra' }
  ];
  const grupos = F.enGrupos(lista, (x) => x.clase);
  assert.deepStrictEqual(grupos.map((g) => g.clase), ['general', 'television_publica', 'politica']);
  assert.deepStrictEqual(grupos[0].lista.map((x) => x.n), ['b', 'c', 'e']);
  // Sin nadie en la televisión pública, el grupo no sale.
  assert.deepStrictEqual(F.enGrupos([{ clase: 'politica' }], (x) => x.clase).map((g) => g.clase), ['politica']);
  assert.strictEqual(F.tituloDeClase('general', 'Creadores', 'es'), 'Creadores');
  assert.strictEqual(F.tituloDeClase('politica', 'Creators', 'en'), 'Politics and government');
});

prueba('canales del directorio, una vez cada uno', () => {
  const yt = (id, extra) => Object.assign({ id, plataforma: 'youtube', channelId: 'UC' + id, nombre: null, titulo: null, clase: 'general' }, extra);
  const directorio = {
    creadores: [
      { id: 'juan', nombre: 'Juan Pérez', fotoUrl: 'https://f/juan.jpg',
        canales: [yt('k1', { creadorId: 'juan', titulo: 'Juan TV' }), yt('k2', { creadorId: null, medioId: 'casa', titulo: 'Estudio X' }),
          { id: 'k3', plataforma: 'instagram', channelId: null }] },
      { id: 'ana', nombre: 'Ana', fotoUrl: null, canales: [yt('k2', { medioId: 'casa', titulo: 'Estudio X' })] }
    ],
    medios: [{ id: 'casa', nombre: 'Estudio X', logoUrl: 'https://f/casa.png', canales: [yt('k2', { medioId: 'casa', titulo: 'Estudio X', clase: 'politica' })] }]
  };
  const canales = F.canalesDelDirectorio(directorio);
  assert.deepStrictEqual(canales.map((c) => c.canal.id), ['k2', 'k1']); // por nombre: Estudio X, Juan TV
  assert.strictEqual(canales[0].dueno, 'Estudio X');
  assert.strictEqual(canales[0].fotoUrl, 'https://f/casa.png');
  assert.strictEqual(canales[1].dueno, 'Juan Pérez');
});

prueba('enumerar e iniciales', () => {
  assert.strictEqual(F.enumerar(['Ana', 'Luis', 'Juan'], 'es'), 'Ana, Luis y Juan');
  assert.strictEqual(F.enumerar(['Ana', 'Luis'], 'en'), 'Ana and Luis');
  assert.strictEqual(F.iniciales('Juan  Pérez López'), 'JL');
  assert.strictEqual(F.iniciales(''), '?');
});

console.log('formatos.js: ' + pasaron + ' pruebas pasaron.');
