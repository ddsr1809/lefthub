package com.voces.backend.publico;

import com.voces.backend.visitas.VisitasDelSitio;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Que la API pública del sitio no abra nada de más.
 *
 * Recorre todos los controladores del servidor por reflexión, sin levantar
 * Spring ni la base, y comprueba que las únicas rutas bajo /api/publico son
 * las de SitioController y PaginasDelSitio, que ahí solo hay GET, que
 * ninguna otra ruta cae en lo público, y que lo que se devuelve son solo los
 * records de PublicoDtos (o, en las páginas, texto), sin campos de datos
 * personales.
 */
class SitioPublicoTest {

    private record Ruta(Class<?> controlador, Method metodo, String ruta, Set<RequestMethod> verbos) {
        @Override
        public String toString() {
            return controlador.getSimpleName() + "." + metodo.getName() + " " + verbos + " " + ruta;
        }
    }

    private static final AntPathMatcher PATRONES = new AntPathMatcher();
    /** Los únicos controladores con rutas públicas. VisitasDelSitio solo suma visitas (hito 7). */
    private static final Set<Class<?>> DEL_SITIO = Set.of(SitioController.class, PaginasDelSitio.class,
            VisitasDelSitio.class);
    private static List<Ruta> rutas;

    @BeforeAll
    static void leerControladores() throws Exception {
        ClassPathScanningCandidateComponentProvider buscador = new ClassPathScanningCandidateComponentProvider(false);
        buscador.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        rutas = new ArrayList<>();
        for (BeanDefinition definicion : buscador.findCandidateComponents("com.voces.backend")) {
            Class<?> clase = Class.forName(definicion.getBeanClassName(), false, SitioPublicoTest.class.getClassLoader());
            RequestMapping deLaClase = AnnotatedElementUtils.findMergedAnnotation(clase, RequestMapping.class);
            String[] prefijos = deLaClase != null && deLaClase.path().length > 0 ? deLaClase.path() : new String[]{""};

            for (Method metodo : clase.getDeclaredMethods()) {
                RequestMapping mapa = AnnotatedElementUtils.findMergedAnnotation(metodo, RequestMapping.class);
                if (mapa == null) continue;
                String[] caminos = mapa.path().length > 0 ? mapa.path() : new String[]{""};
                Set<RequestMethod> verbos = mapa.method().length > 0
                        ? Set.of(mapa.method()) : Set.of(RequestMethod.values());
                for (String prefijo : prefijos) {
                    for (String camino : caminos) {
                        rutas.add(new Ruta(clase, metodo, prefijo + camino, verbos));
                    }
                }
            }
        }
        assertTrue(rutas.size() > 50, "se encontraron muy pocas rutas: " + rutas.size());
    }

    private static boolean publica(String ruta) {
        // Las variables {id} no importan para saber si cae bajo el patrón.
        return PATRONES.match(SitioPublico.PATRON, ruta) || SitioPublico.es(ruta);
    }

    // --- Qué rutas son públicas ------------------------------------------------

    @Test
    @DisplayName("Lo público empieza por /api/publico/ y nada más")
    void prefijo() {
        assertTrue(SitioPublico.es("/api/publico/directorio"));
        assertTrue(SitioPublico.es("/api/publico/creadores/" + UUID.randomUUID()));

        assertFalse(SitioPublico.es("/api/publico"));
        assertFalse(SitioPublico.es("/api/publicos/x"));
        assertFalse(SitioPublico.es("/api/publicaciones"));
        assertFalse(SitioPublico.es("/api/admin/publico/x"));
        assertFalse(SitioPublico.es(null));
    }

    @Test
    @DisplayName("Las páginas del sitio son públicas, pero no cualquier ruta pública es página")
    void paginas() {
        assertTrue(SitioPublico.esPagina("/api/publico/pagina/creador/ana"));
        assertTrue(SitioPublico.esPagina("/api/publico/pagina/medio/canal-once"));
        assertTrue(SitioPublico.esPagina("/api/publico/sitemap.xml"));
        assertTrue(SitioPublico.es("/api/publico/pagina/creador/ana"), "también son públicas");

        assertFalse(SitioPublico.esPagina("/api/publico/directorio"));
        assertFalse(SitioPublico.esPagina("/api/publico/paginas"));
        assertFalse(SitioPublico.esPagina("/api/publico/sitemap.xml.gz"));
        assertFalse(SitioPublico.esPagina("/api/admin/pagina/x"));
        assertFalse(SitioPublico.esPagina(null));
    }

    @Test
    @DisplayName("Solo SitioController y PaginasDelSitio tienen rutas bajo /api/publico")
    void soloElSitio() {
        List<Ruta> intrusas = rutas.stream()
                .filter(r -> publica(r.ruta()) && !DEL_SITIO.contains(r.controlador()))
                .toList();
        assertEquals(List.of(), intrusas, "rutas que quedarían abiertas sin sesión");
    }

    @Test
    @DisplayName("Todas las rutas del sitio son públicas y solo de lectura")
    void sitioSoloLee() {
        List<Ruta> delSitio = rutas.stream().filter(r -> DEL_SITIO.contains(r.controlador())).toList();
        assertTrue(delSitio.stream().anyMatch(r -> r.controlador() == PaginasDelSitio.class));

        for (Ruta r : delSitio) {
            assertTrue(publica(r.ruta()), "fuera de /api/publico: " + r);
            assertEquals(Set.of(RequestMethod.GET), r.verbos(), "solo GET: " + r);
        }
    }

    @Test
    @DisplayName("Ninguna ruta privada de la app o del panel quedó abierta")
    void privadasCerradas() {
        // Las de siempre, que deben seguir sin ser públicas.
        for (String privada : List.of("/api/perfil", "/api/publicaciones", "/api/publicaciones/en-vivo",
                "/api/publicaciones/mas-vistas", "/api/creadores", "/api/vistos", "/api/chat/mensajes",
                "/api/admin/usuarios", "/api/reportes", "/api/cuenta", "/api/auth/anonimo")) {
            assertFalse(publica(privada), privada);
        }
        // Y todas las que hay hoy en el servidor, fuera del sitio.
        rutas.stream()
                .filter(r -> !DEL_SITIO.contains(r.controlador()))
                .forEach(r -> assertFalse(publica(r.ruta()), "abierta sin sesión: " + r));
    }

    // --- Qué se devuelve ---------------------------------------------------------

    /** Nombres de campo que no pueden salir en el sitio, aunque vengan vacíos. */
    private static final List<String> PROHIBIDOS = List.of(
            "usuario", "correo", "email", "ip", "agente", "asn", "red", "pais", "dispositivo", "device",
            "huella", "token", "llave", "sesion", "chat", "reporte", "compra", "folio", "admin",
            "notificado", "aviso", "favorito", "seguid", "vistos", "editor", "espectadores");

    @Test
    @DisplayName("Los records del sitio solo llevan datos públicos")
    void dtosSinDatosPersonales() {
        Class<?>[] records = Arrays.stream(PublicoDtos.class.getDeclaredClasses())
                .filter(Class::isRecord)
                .toArray(Class<?>[]::new);
        assertTrue(records.length >= 8);

        for (Class<?> record : records) {
            for (RecordComponent campo : record.getRecordComponents()) {
                String nombre = campo.getName().toLowerCase(Locale.ROOT);
                for (String prohibido : PROHIBIDOS) {
                    boolean coincide = prohibido.length() <= 3
                            ? nombre.equals(prohibido) || nombre.startsWith(prohibido + "_")
                            : nombre.contains(prohibido);
                    assertFalse(coincide, record.getSimpleName() + "." + campo.getName());
                }
                assertTrue(tipoPermitido(campo.getGenericType()),
                        "tipo no permitido en " + record.getSimpleName() + "." + campo.getName()
                                + ": " + campo.getGenericType());
            }
        }
    }

    @Test
    @DisplayName("SitioController solo devuelve records de PublicoDtos")
    void controladorDevuelvePublico() {
        for (Ruta r : rutas.stream().filter(r -> r.controlador() == SitioController.class).toList()) {
            Type tipo = r.metodo().getGenericReturnType();
            assertInstanceOf(ParameterizedType.class, tipo, r.toString());
            ParameterizedType respuesta = (ParameterizedType) tipo;
            assertEquals(ResponseEntity.class, respuesta.getRawType(), r.toString());

            Type cuerpo = respuesta.getActualTypeArguments()[0];
            Type dentro = cuerpo instanceof ParameterizedType lista && lista.getRawType() == List.class
                    ? lista.getActualTypeArguments()[0] : cuerpo;
            assertTrue(dentro instanceof Class<?> c && c.isRecord() && c.getEnclosingClass() == PublicoDtos.class,
                    "devuelve algo que no es de PublicoDtos: " + r);
        }
    }

    @Test
    @DisplayName("PaginasDelSitio solo devuelve texto (HTML o XML) y no expone otros datos")
    void paginasDevuelvenTexto() {
        List<Ruta> paginas = rutas.stream().filter(r -> r.controlador() == PaginasDelSitio.class).toList();
        assertEquals(3, paginas.size(), "las fichas de creador y medio, y el mapa del sitio");
        for (Ruta r : paginas) {
            Type tipo = r.metodo().getGenericReturnType();
            assertInstanceOf(ParameterizedType.class, tipo, r.toString());
            ParameterizedType respuesta = (ParameterizedType) tipo;
            assertEquals(ResponseEntity.class, respuesta.getRawType(), r.toString());
            assertEquals(String.class, respuesta.getActualTypeArguments()[0], r.toString());
            assertTrue(SitioPublico.esPagina(r.ruta().replace("{slug}", "x")), "no es una página: " + r);
        }
        // Lo que lee para armarlas es el directorio público, nada más.
        for (var campo : PaginasDelSitio.class.getDeclaredFields()) {
            Class<?> t = campo.getType();
            assertTrue(t == SitioService.class || t == PlantillasDelSitio.class || t == CacheDelSitio.class
                            || t == String.class || java.lang.reflect.Modifier.isStatic(campo.getModifiers()),
                    "PaginasDelSitio lee algo más: " + campo);
        }
    }

    @Test
    @DisplayName("VisitasDelSitio tiene una sola ruta, no devuelve nada y no lee más que el contador")
    void visitasNoDevuelvenNada() {
        List<Ruta> visitas = rutas.stream().filter(r -> r.controlador() == VisitasDelSitio.class).toList();
        assertEquals(1, visitas.size(), "solo /api/publico/visita");
        Ruta r = visitas.get(0);
        assertEquals("/api/publico/visita", r.ruta());
        ParameterizedType respuesta = (ParameterizedType) r.metodo().getGenericReturnType();
        assertEquals(ResponseEntity.class, respuesta.getRawType());
        assertEquals(Void.class, respuesta.getActualTypeArguments()[0], "una visita no devuelve datos");
        for (var campo : VisitasDelSitio.class.getDeclaredFields()) {
            assertEquals(com.voces.backend.visitas.ContadorDeVisitas.class, campo.getType(), campo.toString());
        }
    }

    private static boolean tipoPermitido(Type tipo) {
        if (tipo instanceof ParameterizedType p) {
            return p.getRawType() == List.class && tipoPermitido(p.getActualTypeArguments()[0]);
        }
        if (!(tipo instanceof Class<?> c)) return false;
        if (c.isRecord()) return c.getEnclosingClass() == PublicoDtos.class;
        return c == String.class || c == UUID.class || c == Instant.class
                || c == Long.class || c == Integer.class || c == Boolean.class
                || c == long.class || c == int.class || c == boolean.class;
    }
}
