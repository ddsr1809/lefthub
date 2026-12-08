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
  // Con dirección propia (hito 5): la de creadores y medios; los canales no.
  assert.strictEqual(F.urlDeFicha('creador', 'c1', 'es', 'juan-perez'), '/creador/juan-perez');
  assert.strictEqual(F.urlDeFicha('creador', 'c1', 'en', 'juan-perez'), '/en/creator/juan-perez');
  assert.strictEqual(F.urlDeFicha('medio', 'm1', 'en', 'canal-once'), '/en/outlet/canal-once');
  assert.strictEqual(F.urlDeFicha('medio', null, 'es', 'canal-once'), '/medio/canal-once');
  assert.strictEqual(F.urlDeFicha('canal', 'k1', 'es', 'algo'), '/canal/?id=k1');
  // Una dirección rara no se usa: vuelve la de ?id=.
  assert.strictEqual(F.urlDeFicha('creador', 'c1', 'es', '../admin'), '/creador/?id=c1');
  assert.strictEqual(F.urlDeFicha('creador', 'c1', 'es', 'Juan'), '/creador/?id=c1');
  assert.strictEqual(F.urlDeFicha('creador', 'c1', 'es', ''), '/creador/?id=c1');
  assert.strictEqual(F.accionDe('youtube', 'es'), 'Ver videos largos');
  assert.strictEqual(F.accionDe('rara', 'en'), 'Open their page');
  assert.strictEqual(F.nombreDePlataforma('instagram', 'es'), 'Instagram');
});

prueba('la dirección propia de la ruta', () => {
  assert.strictEqual(F.slugDeRuta('/creador/juan-perez', 'creador'), 'juan-perez');
  assert.strictEqual(F.slugDeRuta('/creador/juan-perez/', 'creador'), 'juan-perez');
  assert.strictEqual(F.slugDeRuta('/en/creator/juan-perez', 'creador'), 'juan-perez');
  assert.strictEqual(F.slugDeRuta('/en/outlet/canal-once', 'medio'), 'canal-once');
  assert.strictEqual(F.slugDeRuta('/creador/', 'creador'), null, 'la de ?id=');
  assert.strictEqual(F.slugDeRuta('/creador/index.html', 'creador'), null);
  assert.strictEqual(F.slugDeRuta('/medio/canal-once', 'creador'), null, 'otro tipo');
  assert.strictEqual(F.slugDeRuta('/creador/a/b', 'creador'), null);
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

// --- Filtros y búsqueda --------------------------------------------------------
prueba('buscar sin acentos, sin mayúsculas, en cualquier orden y desde el principio de cada palabra', () => {
  assert.strictEqual(F.normalizar('  Política   Y Gobierno '), 'politica y gobierno');
  assert.strictEqual(F.normalizar(null), '');
  assert.ok(F.coincide(['Juan Carlos Pérez'], 'perez juan'));
  assert.ok(F.coincide(['Juan Carlos Pérez', null], 'PÉREZ'));
  assert.ok(F.coincide(['Ana'], '   '));
  assert.ok(!F.coincide(['Juan Carlos Pérez'], 'juan lopez'));
  // Cada palabra, desde el principio: «ana» no es «Canal», pero «econ» sí es «Economía».
  assert.ok(!F.coincide(['Canal Once TV'], 'ana'));
  assert.ok(F.coincide(['Ana Martínez'], 'ana'));
  assert.ok(F.coincide(['Periodista de economía'], 'econ'));
  assert.ok(F.coincide(['(Canal Once)'], 'canal'));
  // Las palabras pueden estar en textos distintos: el título y el nombre.
  assert.ok(F.coincide(['La mañanera de hoy', 'Ana'], 'ana mananera'));
});

prueba('tipos de cuenta presentes, en el orden de la app', () => {
  const lista = [{ clase: 'politica' }, { clase: null }, { clase: 'rara' }, { clase: 'politica' }];
  assert.deepStrictEqual(F.clasesPresentes(lista, (x) => x.clase), ['general', 'politica']);
  assert.deepStrictEqual(F.clasesPresentes([], (x) => x.clase), []);
  assert.strictEqual(F.claseConocida('television_publica'), 'television_publica');
  assert.strictEqual(F.claseConocida(undefined), 'general');
});

prueba('a quién lleva una etiqueta', () => {
  const e = { id: 'e1', nombre: 'Economía', creadores: ['ana'], medios: ['casa'], canales: ['k9'] };
  assert.ok(F.etiquetaLlevaCreador(e, { id: 'ana' }));
  assert.ok(!F.etiquetaLlevaCreador(e, { id: 'luis' }));
  assert.ok(F.etiquetaLlevaMedio(e, { id: 'casa' }));
  assert.ok(F.etiquetaLlevaCanal(e, { canal: { id: 'k9' } }));
  assert.ok(F.etiquetaLlevaCanal(e, { id: 'k9' }));
  // Un video: por su canal, por quien lo publicó o por su medio.
  assert.ok(F.etiquetaLlevaVideo(e, { canalId: 'k9' }));
  assert.ok(F.etiquetaLlevaVideo(e, { canalId: 'k1', creadorId: 'ana' }));
  assert.ok(F.etiquetaLlevaVideo(e, { canalId: 'k1', medioId: 'casa' }));
  assert.ok(!F.etiquetaLlevaVideo(e, { canalId: 'k1', creadorId: 'luis', medioId: null }));
  assert.ok(!F.etiquetaLlevaVideo({ canales: null }, { canalId: null }));
  // Solo se ofrecen las etiquetas que llevan a alguien de la lista.
  const otra = { id: 'e2', nombre: 'Cine', creadores: ['luis'], medios: [], canales: [] };
  assert.deepStrictEqual(F.etiquetasCon([e, otra], [{ id: 'ana' }], F.etiquetaLlevaCreador).map((x) => x.id), ['e1']);
});

prueba('filtrar con los tres filtros a la vez', () => {
  const videos = [
    { videoId: '1', titulo: 'La mañanera', creadorNombre: 'Ana', creadorId: 'ana', canalId: 'k1', clase: 'general' },
    { videoId: '2', titulo: 'Noticias', creadorNombre: 'Canal Once', medioId: 'once', canalId: 'k2', clase: 'television_publica' },
    { videoId: '3', titulo: 'Sesión del Senado', creadorNombre: 'Senado', canalId: 'k3', clase: 'politica' },
    { videoId: '4', titulo: 'Entrevista', creadorNombre: 'Luis', creadorId: 'luis', canalId: 'k4', clase: null }
  ];
  const como = { textos: F.BUSCAR_EN.video, clase: (v) => v.clase, lleva: F.etiquetaLlevaVideo };
  const ids = (l) => l.map((v) => v.videoId);
  assert.deepStrictEqual(ids(F.filtrar(videos, {}, como)), ['1', '2', '3', '4']);
  assert.deepStrictEqual(ids(F.filtrar(videos, { tipo: 'general' }, como)), ['1', '4']);
  assert.deepStrictEqual(ids(F.filtrar(videos, { busqueda: 'MAÑANERA' }, como)), ['1']);
  const etiqueta = { creadores: ['luis'], medios: ['once'], canales: [] };
  assert.deepStrictEqual(ids(F.filtrar(videos, { etiqueta }, como)), ['2', '4']);
  assert.deepStrictEqual(ids(F.filtrar(videos, { etiqueta, tipo: 'general', busqueda: 'luis' }, como)), ['4']);
  assert.deepStrictEqual(ids(F.filtrar(videos, { etiqueta, busqueda: 'senado' }, como)), []);
});

prueba('dónde se busca en el directorio', () => {
  assert.ok(F.coincide(F.BUSCAR_EN.creador({ nombre: 'Ana', bio: 'Periodista de economía' }), 'economia'));
  assert.ok(F.coincide(F.BUSCAR_EN.medio({ nombre: 'Estudio X', descripcion: 'Productora independiente' }), 'productora'));
  assert.ok(F.coincide(F.BUSCAR_EN.canal({ nombre: 'Juan TV', dueno: 'Juan Pérez', canal: { handle: '@juantv' } }), 'perez'));
  assert.ok(F.coincide(F.BUSCAR_EN.canal({ nombre: 'Juan TV', dueno: '', canal: { handle: '@juantv' } }), '@juantv'));
});

prueba('a quién sigue la cuenta del sitio', () => {
  const seguidos = { creadores: ['ana'], medios: ['once'], canales: ['k9'] };
  assert.ok(F.sigueA(seguidos, 'creador', 'ana'));
  assert.ok(F.sigueA(seguidos, 'medio', 'once'));
  assert.ok(F.sigueA(seguidos, 'creador', 'once'), 'un medio seguido como creador, como en la app');
  assert.ok(!F.sigueA(seguidos, 'medio', 'ana'));
  assert.ok(F.sigueA(seguidos, 'canal', 'k9'));
  assert.ok(!F.sigueA(seguidos, 'canal', 'ana'));
  assert.ok(!F.sigueA(null, 'creador', 'ana'));
  assert.ok(!F.sigueA(seguidos, 'otra', 'ana'));
  assert.strictEqual(F.cuantosSigue(seguidos), 3);
  assert.strictEqual(F.cuantosSigue({ creadores: [] }), 0);
  assert.strictEqual(F.cuantosSigue(null), 0);
});

prueba('los videos de quien sigue: por su canal, quien lo publicó o su medio', () => {
  const seguidos = { creadores: ['ana'], medios: ['once'], canales: ['k9'] };
  assert.ok(F.deQuienSigo(seguidos, { creadorId: 'ana', canalId: 'k1' }));
  assert.ok(F.deQuienSigo(seguidos, { medioId: 'once', canalId: 'k2' }));
  assert.ok(F.deQuienSigo(seguidos, { creadorId: 'luis', canalId: 'k9' }));
  assert.ok(!F.deQuienSigo(seguidos, { creadorId: 'luis', canalId: 'k1' }));
  assert.ok(!F.deQuienSigo(null, { creadorId: 'ana' }));
});

prueba('después de entrar solo se vuelve a una página de este sitio', () => {
  assert.strictEqual(F.volverSeguro('/creador/ana-lopez'), '/creador/ana-lopez');
  assert.strictEqual(F.volverSeguro('/canal/?id=123#videos'), '/canal/?id=123#videos');
  assert.strictEqual(F.volverSeguro('/'), '/');
  assert.strictEqual(F.volverSeguro('//otro.com/'), null);
  assert.strictEqual(F.volverSeguro('/\\otro.com'), null);
  assert.strictEqual(F.volverSeguro('https://otro.com/'), null);
  assert.strictEqual(F.volverSeguro('javascript:alert(1)'), null);
  assert.strictEqual(F.volverSeguro('/a\nb'), null);
  assert.strictEqual(F.volverSeguro(''), null);
  assert.strictEqual(F.volverSeguro(null), null);
});

// --- «Lo que sigues» en la barra del sitio ------------------------------------
const DIRECTORIO_SEGUIDOS = {
  creadores: [
    { id: 'ana', slug: 'ana-lopez', nombre: 'Ana López', fotoUrl: 'https://x/ana.jpg',
      canales: [{ id: 'ca', plataforma: 'youtube', channelId: 'UCana', url: 'https://youtube.com/@ana', creadorId: 'ana' }] },
    { id: 'beto', slug: 'beto', nombre: 'Beto', fotoUrl: null, canales: [] },
    { id: 'zoe', slug: 'zoe', nombre: 'Zoé', fotoUrl: null, canales: [] },
    { id: 'nadie', slug: 'nadie', nombre: 'No lo sigo', canales: [] }
  ],
  medios: [
    { id: 'once', slug: 'canal-once', nombre: 'Canal Once', logoUrl: 'https://x/once.png',
      canales: [{ id: 'co', plataforma: 'youtube', channelId: 'UConce', url: 'https://youtube.com/@once', medioId: 'once', nombre: 'Once Noticias' }] }
  ]
};
const AHORA_SEGUIDOS = Date.parse('2026-12-07T12:00:00Z');
const hace = (horas) => new Date(AHORA_SEGUIDOS - horas * 3600000).toISOString();

prueba('lo que sigo: quien publicó más reciente primero, y quien no sale en lo último, por nombre', () => {
  const seguidos = { creadores: ['ana', 'beto', 'zoe'], medios: ['once'], canales: ['co'] };
  const videos = [
    { videoId: 'v1', creadorId: 'ana', canalId: 'ca', publicadoEn: hace(30) },
    { videoId: 'v2', medioId: 'once', canalId: 'co', publicadoEn: hace(2) }
  ];
  const lista = F.loQueSigo(seguidos, DIRECTORIO_SEGUIDOS, videos, {}, AHORA_SEGUIDOS);
  assert.deepStrictEqual(lista.map((x) => x.tipo + ':' + x.id), ['medio:once', 'canal:co', 'creador:ana', 'creador:beto', 'creador:zoe']);
  assert.strictEqual(lista[0].foto, 'https://x/once.png');
  assert.strictEqual(lista[0].slug, 'canal-once');
  assert.strictEqual(lista[1].nombre, 'Once Noticias', 'el canal con su nombre propio');
  assert.strictEqual(lista[1].foto, 'https://x/once.png', 'y la foto de su dueño');
  assert.strictEqual(lista[3].ultimo, null);
});

prueba('lo que sigo: cuenta lo de la última semana que no ha abierto, sin cortos', () => {
  const seguidos = { creadores: ['ana'] };
  const videos = [
    { videoId: 'nuevo', creadorId: 'ana', publicadoEn: hace(1) },
    { videoId: 'visto', creadorId: 'ana', publicadoEn: hace(5) },
    { videoId: 'corto', creadorId: 'ana', tipo: 'short', publicadoEn: hace(3) },
    { videoId: 'viejo', creadorId: 'ana', publicadoEn: hace(24 * 8) },
    { videoId: 'otro', creadorId: 'beto', publicadoEn: hace(1) },
    { videoId: 'roto', creadorId: 'ana', publicadoEn: 'no es fecha' }
  ];
  const [ana] = F.loQueSigo(seguidos, DIRECTORIO_SEGUIDOS, videos, { visto: true }, AHORA_SEGUIDOS);
  assert.strictEqual(ana.sinVer, 1);
  assert.strictEqual(ana.ultimo, Date.parse(hace(1)), 'un corto también cuenta como publicación');
});

prueba('lo que sigo: un medio seguido como creador sale una vez, como creador; sin cuenta, nada', () => {
  const lista = F.loQueSigo({ medios: ['ana'] }, DIRECTORIO_SEGUIDOS, [], {}, AHORA_SEGUIDOS);
  assert.deepStrictEqual(lista.map((x) => x.tipo + ':' + x.id), ['creador:ana']);
  assert.deepStrictEqual(F.loQueSigo(null, DIRECTORIO_SEGUIDOS, [], {}, AHORA_SEGUIDOS), []);
  assert.deepStrictEqual(F.loQueSigo({ creadores: ['ana'] }, null, [], {}, AHORA_SEGUIDOS), []);
});

prueba('la insignia de sin ver: vacía sin nada, hasta 99 y después 99+', () => {
  assert.strictEqual(F.cuantosSinVer(0), '');
  assert.strictEqual(F.cuantosSinVer(undefined), '');
  assert.strictEqual(F.cuantosSinVer(3), '3');
  assert.strictEqual(F.cuantosSinVer(99), '99');
  assert.strictEqual(F.cuantosSinVer(140), '99+');
});

// --- Videos dentro del sitio (reproductor.js) ----------------------------------
prueba('el id de YouTube sale de todas sus formas de enlace', () => {
  assert.strictEqual(F.idDeYouTube('https://www.youtube.com/watch?v=dQw4w9WgXcQ'), 'dQw4w9WgXcQ');
  assert.strictEqual(F.idDeYouTube('https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s'), 'dQw4w9WgXcQ');
  assert.strictEqual(F.idDeYouTube('https://m.youtube.com/watch?feature=share&v=dQw4w9WgXcQ'), 'dQw4w9WgXcQ');
  assert.strictEqual(F.idDeYouTube('https://youtu.be/dQw4w9WgXcQ?si=abc'), 'dQw4w9WgXcQ');
  assert.strictEqual(F.idDeYouTube('https://www.youtube.com/shorts/dQw4w9WgXcQ'), 'dQw4w9WgXcQ');
  assert.strictEqual(F.idDeYouTube('https://www.youtube.com/live/dQw4w9WgXcQ'), 'dQw4w9WgXcQ');
  assert.strictEqual(F.idDeYouTube('http://youtube.com/embed/dQw4w9WgXcQ'), 'dQw4w9WgXcQ');
});

prueba('lo que no es un video de YouTube se abre como siempre', () => {
  assert.strictEqual(F.idDeYouTube('https://www.youtube.com/@canal'), null, 'un canal');
  assert.strictEqual(F.idDeYouTube('https://www.youtube.com/watch?v=corto'), null, 'un id que no tiene su forma');
  assert.strictEqual(F.idDeYouTube('https://www.tiktok.com/@alguien/video/123'), null, 'un video movido a otra plataforma');
  assert.strictEqual(F.idDeYouTube('https://notyoutube.com/watch?v=dQw4w9WgXcQ'), null);
  assert.strictEqual(F.idDeYouTube('javascript:alert(1)'), null);
  assert.strictEqual(F.idDeYouTube('/creador/ana-lopez'), null);
  assert.strictEqual(F.idDeYouTube(null), null);
});

console.log('formatos.js: ' + pasaron + ' pruebas pasaron.');
