package com.voces.backend.cuentaweb;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.voces.backend.auth.ServicioJwt;
import com.voces.backend.config.FiltroJwt;
import com.voces.backend.config.RelayProperties;
import com.voces.backend.modelo.Usuario;
import com.voces.backend.seguridad.CifrasDeLaApp;
import com.voces.backend.seguridad.EstadoDeSesiones;
import com.voces.backend.seguridad.FiltroDeApp;
import com.voces.backend.seguridad.ModosDeLaApp;
import com.voces.backend.seguridad.ModosDeLaApp.Modo;
import com.voces.backend.seguridad.VerificadorAppCheck;
import com.voces.backend.version.VersionDeApp;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * La cuenta del sitio (hito 6): la cookie de la sesión, que una sesión del
 * sitio no abra las rutas de la app ni al revés, el filtro del origen y del
 * App Check con reCAPTCHA, y que el sitio no choque con la versión mínima.
 */
class CuentaWebTest {

    private static final String SITIO = "https://vocesdeizquierda.com";
    private static final String PROYECTO = "1025901070678";
    private static final String APP = "1:1025901070678:android:abc123";
    private static final String WEB = "1:1025901070678:web:def456";

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    // --- Rutas y cookie ---------------------------------------------------------

    @Test
    @DisplayName("Las rutas de la cuenta del sitio son /api/web y nada más")
    void rutas() {
        assertTrue(CuentaWeb.es("/api/web/cuenta"));
        assertTrue(CuentaWeb.es("/api/web/entrar"));
        assertTrue(CuentaWeb.es("/api/web"));
        assertFalse(CuentaWeb.es("/api/webhook"));
        assertFalse(CuentaWeb.es("/api/perfil"));
        assertFalse(CuentaWeb.es("/api/publico/web"));
        assertFalse(CuentaWeb.es(null));
    }

    @Test
    @DisplayName("La cookie de la sesión: HttpOnly, Secure, SameSite=Strict y solo para /api/web")
    void cookie() {
        String c = CuentaWeb.cookie("a.b.c", Duration.ofDays(30), true);
        assertTrue(c.startsWith("voces_web=a.b.c"), c);
        assertTrue(c.contains("Path=/api/web"), c);
        assertTrue(c.contains("Max-Age=2592000"), c);
        assertTrue(c.contains("HttpOnly"), c);
        assertTrue(c.contains("Secure"), c);
        assertTrue(c.contains("SameSite=Strict"), c);
        assertFalse(c.contains("Domain"), "sin Domain: solo la manda al servidor que la puso");

        assertFalse(CuentaWeb.cookie("a.b.c", Duration.ofDays(30), false).contains("Secure"), "en local, http");
        String borrada = CuentaWeb.cookieBorrada(true);
        assertTrue(borrada.startsWith("voces_web=;"), borrada);
        assertTrue(borrada.contains("Max-Age=0"), borrada);
    }

    @Test
    @DisplayName("De la cookie solo se toma algo con forma de token")
    void tokenDeLaCookie() {
        MockHttpServletRequest p = new MockHttpServletRequest();
        assertNull(CuentaWeb.tokenDe(p));
        p.setCookies(new Cookie("otra", "x.y.z"), new Cookie(CuentaWeb.COOKIE, "eyJ.eyJ.sig"));
        assertEquals("eyJ.eyJ.sig", CuentaWeb.tokenDe(p));

        MockHttpServletRequest rara = new MockHttpServletRequest();
        rara.setCookies(new Cookie(CuentaWeb.COOKIE, "no es un token"));
        assertNull(CuentaWeb.tokenDe(rara));
        assertFalse(CuentaWeb.pareceToken("a.b.c" + "x".repeat(3000)));
    }

    @Test
    @DisplayName("Solo el sitio: el origen tiene que estar en la lista, exacto")
    void origen() {
        List<String> sitio = List.of(SITIO, "https://www.vocesdeizquierda.com");
        assertTrue(CuentaWeb.delSitio(SITIO, sitio));
        assertTrue(CuentaWeb.delSitio("https://www.vocesdeizquierda.com", sitio));
        assertFalse(CuentaWeb.delSitio("https://vocesdeizquierda.com.otro.com", sitio));
        assertFalse(CuentaWeb.delSitio("http://vocesdeizquierda.com", sitio));
        assertFalse(CuentaWeb.delSitio("null", sitio));
        assertFalse(CuentaWeb.delSitio(null, sitio));
    }

    // --- Sesiones ---------------------------------------------------------------

    private static RelayProperties config() {
        return new RelayProperties("",
                new RelayProperties.Jwt("una-clave-de-pruebas-de-mas-de-32-caracteres", "relay", 30),
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, new RelayProperties.Web("", true));
    }

    private static ServicioJwt jwt() {
        ServicioJwt s = new ServicioJwt(config());
        try {
            var m = ServicioJwt.class.getDeclaredMethod("comprobarClave");
            m.setAccessible(true);
            m.invoke(s);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return s;
    }

    private static Usuario usuario(boolean admin) {
        Usuario u = new Usuario();
        u.setProveedor("google");
        try {
            Field id = Usuario.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(u, UUID.randomUUID());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        u.setEsAdmin(admin);
        return u;
    }

    /** La cuenta existe, no es administradora y nadie cerró sus sesiones. */
    private static EstadoDeSesiones estados(boolean admin) {
        return new EstadoDeSesiones(null) {
            @Override public Optional<Estado> de(UUID id) { return Optional.of(new Estado(admin, null)); }
        };
    }

    private static Authentication pasar(FiltroJwt filtro, MockHttpServletRequest p) throws Exception {
        SecurityContextHolder.clearContext();
        filtro.doFilter(p, new MockHttpServletResponse(), new MockFilterChain());
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.clearContext();
        return a;
    }

    private static MockHttpServletRequest peticion(String metodo, String ruta) {
        MockHttpServletRequest p = new MockHttpServletRequest(metodo, ruta);
        p.setServletPath(ruta);
        return p;
    }

    @Test
    @DisplayName("Una sesión del sitio entra a /api/web solo por la cookie, y nunca a las rutas de la app")
    void sesionDelSitio() throws Exception {
        ServicioJwt jwt = jwt();
        Usuario u = usuario(true);
        String web = jwt.emitirWeb(u);
        FiltroJwt filtro = new FiltroJwt(jwt, estados(true));

        ServicioJwt.Sesion s = jwt.verificar(web).orElseThrow();
        assertTrue(s.web());
        assertFalse(s.esAdmin(), "nunca administradora, aunque la cuenta lo sea");

        MockHttpServletRequest conCookie = peticion("GET", "/api/web/cuenta");
        conCookie.setCookies(new Cookie(CuentaWeb.COOKIE, web));
        Authentication a = pasar(filtro, conCookie);
        assertNotNull(a);
        assertEquals(u.getId(), a.getPrincipal());
        assertTrue(a.getAuthorities().stream().noneMatch(p -> "ROLE_ADMIN".equals(p.getAuthority())));

        MockHttpServletRequest enCabecera = peticion("GET", "/api/web/cuenta");
        enCabecera.addHeader("Authorization", "Bearer " + web);
        assertNull(pasar(filtro, enCabecera), "en /api/web la sesión sale de la cookie, no de la cabecera");

        MockHttpServletRequest enLaApp = peticion("GET", "/api/perfil");
        enLaApp.addHeader("Authorization", "Bearer " + web);
        assertNull(pasar(filtro, enLaApp), "la sesión del sitio no abre las rutas de la app");

        MockHttpServletRequest alPanel = peticion("GET", "/api/admin/resumen");
        alPanel.addHeader("Authorization", "Bearer " + web);
        assertNull(pasar(filtro, alPanel));
    }

    @Test
    @DisplayName("Una sesión de la app no sirve en /api/web, aunque llegue en la cookie")
    void sesionDeLaApp() throws Exception {
        ServicioJwt jwt = jwt();
        Usuario u = usuario(false);
        String app = jwt.emitir(u, false);
        FiltroJwt filtro = new FiltroJwt(jwt, estados(false));

        assertFalse(jwt.verificar(app).orElseThrow().web());

        MockHttpServletRequest enLaApp = peticion("GET", "/api/perfil");
        enLaApp.addHeader("Authorization", "Bearer " + app);
        assertNotNull(pasar(filtro, enLaApp), "en la app sigue igual");

        MockHttpServletRequest enCookie = peticion("GET", "/api/web/cuenta");
        enCookie.setCookies(new Cookie(CuentaWeb.COOKIE, app));
        assertNull(pasar(filtro, enCookie));

        MockHttpServletRequest enCabecera = peticion("GET", "/api/web/cuenta");
        enCabecera.addHeader("Authorization", "Bearer " + app);
        assertNull(pasar(filtro, enCabecera));
    }

    // --- Filtro del origen y App Check ------------------------------------------

    private static ModosDeLaApp modoWeb(Modo web) {
        return new ModosDeLaApp(null) {
            @Override public Modos actuales() { return new Modos(Modo.EXIGIR, Modo.EXIGIR, web); }
        };
    }

    private static VerificadorAppCheck appCheckWebQueDa(VerificadorAppCheck.Resultado r) {
        return new VerificadorAppCheck(PROYECTO, "", WEB, null) {
            @Override public Resultado verificarWeb(String token) { return token == null ? Resultado.FALTA : r; }
        };
    }

    private record Salida(MockHttpServletResponse respuesta, boolean paso) {}

    private static Salida correr(FiltroDeLaCuentaWeb filtro, MockHttpServletRequest p) throws Exception {
        MockHttpServletResponse r = new MockHttpServletResponse();
        MockFilterChain cadena = new MockFilterChain();
        filtro.doFilter(p, r, cadena);
        return new Salida(r, cadena.getRequest() != null);
    }

    private static FiltroDeLaCuentaWeb filtro(Modo modo, VerificadorAppCheck.Resultado r, CifrasDeLaApp cifras) {
        return new FiltroDeLaCuentaWeb(List.of(SITIO), appCheckWebQueDa(r), modoWeb(modo), cifras);
    }

    private static MockHttpServletRequest delSitio(String metodo, String ruta, String appCheck) {
        MockHttpServletRequest p = peticion(metodo, ruta);
        p.addHeader("Origin", SITIO);
        if (appCheck != null) p.addHeader(VerificadorAppCheck.CABECERA, appCheck);
        return p;
    }

    @Test
    @DisplayName("Sin el origen del sitio, 403, aunque traiga App Check")
    void sinOrigen() throws Exception {
        FiltroDeLaCuentaWeb f = filtro(Modo.APAGADO, VerificadorAppCheck.Resultado.OK, new CifrasDeLaApp());

        MockHttpServletRequest sinNada = peticion("PUT", "/api/web/seguidos/creador/" + UUID.randomUUID());
        Salida s = correr(f, sinNada);
        assertFalse(s.paso());
        assertEquals(403, s.respuesta().getStatus());
        assertEquals("origen", s.respuesta().getHeader(FiltroDeApp.CABECERA_MOTIVO));

        MockHttpServletRequest otro = peticion("GET", "/api/web/cuenta");
        otro.addHeader("Origin", "https://otra-pagina.com");
        assertFalse(correr(f, otro).paso());

        assertTrue(correr(f, delSitio("GET", "/api/web/cuenta", null)).paso());
    }

    @Test
    @DisplayName("Exigiendo App Check del sitio: sin token o con uno malo, 403 con motivo «web»; salir siempre pasa")
    void exigir() throws Exception {
        CifrasDeLaApp cifras = new CifrasDeLaApp();
        FiltroDeLaCuentaWeb malo = filtro(Modo.EXIGIR, VerificadorAppCheck.Resultado.MALO, cifras);

        Salida sinToken = correr(malo, delSitio("POST", "/api/web/entrar", null));
        assertFalse(sinToken.paso());
        assertEquals(403, sinToken.respuesta().getStatus());
        assertEquals("web", sinToken.respuesta().getHeader(FiltroDeApp.CABECERA_MOTIVO));

        assertFalse(correr(malo, delSitio("GET", "/api/web/cuenta", "token-malo")).paso());
        assertTrue(correr(malo, delSitio("POST", "/api/web/salir", null)).paso(), "salir no se le niega a nadie");

        FiltroDeLaCuentaWeb bueno = filtro(Modo.EXIGIR, VerificadorAppCheck.Resultado.OK, cifras);
        assertTrue(correr(bueno, delSitio("GET", "/api/web/cuenta", "token-bueno")).paso());
        FiltroDeLaCuentaWeb sinGoogle = filtro(Modo.EXIGIR, VerificadorAppCheck.Resultado.SIN_VERIFICAR, cifras);
        assertTrue(correr(sinGoogle, delSitio("GET", "/api/web/cuenta", "token")).paso(),
                "si Google no contesta no se deja fuera a nadie");

        CifrasDeLaApp.Hora h = cifras.ultimas().get(0);
        assertEquals(1, h.webFalta());
        assertEquals(1, h.webMalo());
        assertEquals(1, h.webOk());
        assertEquals(1, h.webSinVerificar());
        assertEquals(2, h.webRechazadas());
        assertEquals(0, h.total(), "las de la app van aparte");
    }

    @Test
    @DisplayName("Avisando o apagado, pasa; la consulta previa de CORS y lo que no es /api/web ni se mira")
    void avisarYApagado() throws Exception {
        CifrasDeLaApp cifras = new CifrasDeLaApp();
        assertTrue(correr(filtro(Modo.AVISAR, VerificadorAppCheck.Resultado.MALO, cifras),
                delSitio("GET", "/api/web/cuenta", "token-malo")).paso());
        assertEquals(1, cifras.ultimas().get(0).webMalo());
        assertEquals(0, cifras.ultimas().get(0).webRechazadas());

        assertTrue(correr(filtro(Modo.APAGADO, VerificadorAppCheck.Resultado.MALO, cifras),
                delSitio("GET", "/api/web/cuenta", null)).paso());

        FiltroDeLaCuentaWeb f = filtro(Modo.EXIGIR, VerificadorAppCheck.Resultado.MALO, cifras);
        assertTrue(correr(f, peticion("OPTIONS", "/api/web/cuenta")).paso());
        assertTrue(correr(f, peticion("GET", "/api/perfil")).paso());
    }

    // --- App Check: el del sitio y el de la app no se cruzan --------------------

    private static String tokenAppCheck(RSAKey llave, String app) throws Exception {
        JWTClaimsSet c = new JWTClaimsSet.Builder()
                .issuer("https://firebaseappcheck.googleapis.com/" + PROYECTO)
                .audience(List.of("projects/" + PROYECTO)).subject(app)
                .issueTime(new Date()).expirationTime(new Date(System.currentTimeMillis() + 3_600_000)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(llave.getKeyID()).type(JOSEObjectType.JWT).build(), c);
        jwt.sign(new RSASSASigner(llave));
        return jwt.serialize();
    }

    @Test
    @DisplayName("Un token de App Check del sitio no vale en la app, ni uno de la app en el sitio")
    void appCheckSeparado() throws Exception {
        RSAKey google = new RSAKeyGenerator(2048).keyID("k1").generate();
        ImmutableJWKSet<com.nimbusds.jose.proc.SecurityContext> llaves = new ImmutableJWKSet<>(new JWKSet(google.toPublicJWK()));
        // APP_CHECK_APPS vacío: «cualquier app del proyecto»... menos la del sitio.
        VerificadorAppCheck v = new VerificadorAppCheck(PROYECTO, "", WEB, llaves);
        String delSitio = tokenAppCheck(google, WEB);
        String deLaApp = tokenAppCheck(google, APP);

        assertTrue(v.webConfigurado());
        assertEquals(VerificadorAppCheck.Resultado.OK, v.verificarWeb(delSitio));
        assertEquals(VerificadorAppCheck.Resultado.MALO, v.verificarWeb(deLaApp));
        assertEquals(VerificadorAppCheck.Resultado.OK, v.verificar(deLaApp));
        assertEquals(VerificadorAppCheck.Resultado.MALO, v.verificar(delSitio));
        assertEquals(VerificadorAppCheck.Resultado.FALTA, v.verificarWeb(" "));

        VerificadorAppCheck sinWeb = new VerificadorAppCheck(PROYECTO, "", llaves);
        assertFalse(sinWeb.webConfigurado());
        assertEquals(VerificadorAppCheck.Resultado.SIN_VERIFICAR, sinWeb.verificarWeb(delSitio));

        assertThrows(IllegalStateException.class, () -> new VerificadorAppCheck(PROYECTO, APP + "," + WEB, WEB, llaves),
                "la app del sitio no puede ir también en APP_CHECK_APPS");
    }

    // --- Versión mínima y mantenimiento -----------------------------------------

    @Test
    @DisplayName("El sitio no dice versión: la mínima no lo corta, el mantenimiento sí")
    void versionYMantenimiento() {
        assertFalse(VersionDeApp.rechazada("9.9.9", "9.9.9", "GET", "/api/web/cuenta", null, null));
        assertTrue(VersionDeApp.alcanzaElMantenimiento("GET", "/api/web/cuenta", null));
        assertFalse(VersionDeApp.alcanzaElMantenimiento("OPTIONS", "/api/web/cuenta", null));
        assertTrue(VersionDeApp.rechazada("9.9.9", "9.9.9", "GET", "/api/perfil", null, null), "la app, igual que antes");
    }
}
