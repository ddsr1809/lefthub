package com.voces.backend.config;

import com.voces.backend.auth.ServicioJwt;
import com.voces.backend.cuentaweb.CuentaWeb;
import com.voces.backend.cuentaweb.FiltroDeLaCuentaWeb;
import com.voces.backend.publico.SitioPublico;
import com.voces.backend.seguridad.CifrasDeLaApp;
import com.voces.backend.seguridad.EstadoDeSesiones;
import com.voces.backend.seguridad.FiltroDeApp;
import com.voces.backend.seguridad.FirmaDeApp;
import com.voces.backend.seguridad.ModosDeLaApp;
import com.voces.backend.seguridad.RegistroDeLlaves;
import com.voces.backend.seguridad.VerificadorAppCheck;
import com.voces.backend.seguridad.LimiteDePeticiones;
import com.voces.backend.version.AppsService;
import com.voces.backend.version.FiltroVersionMinima;
import com.voces.backend.version.MantenimientoService;
import com.voces.backend.version.VersionDeApp;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    private final RelayProperties config;

    public SeguridadConfig(RelayProperties config) {
        this.config = config;
    }

    @Bean
    public SecurityFilterChain cadenaDeFiltros(HttpSecurity http, ServicioJwt jwt,
                                               EstadoDeSesiones estados,
                                               FirmaDeApp firma,
                                               VerificadorAppCheck appCheck,
                                               ModosDeLaApp modosDeLaApp,
                                               CifrasDeLaApp cifrasDeLaApp,
                                               RegistroDeLlaves registroDeLlaves,
                                               AppsService apps,
                                               MantenimientoService mantenimiento) throws Exception {
        http
                // Sin sesiones ni formularios: cada peticion trae su token.
                // Sin estado de sesion que proteger, CSRF no aplica.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(c -> c.configurationSource(fuenteCors()))
                .authorizeHttpRequests(reglas -> reglas
                        // El hub de Google llama sin credenciales; la
                        // autenticidad sale de la firma HMAC del cuerpo.
                        .requestMatchers("/websub").permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()

                        // Alta de sesion: por definicion todavia no hay token.
                        .requestMatchers("/api/auth/anonimo",
                                         "/api/auth/google",
                                         "/api/auth/apple").permitAll()

                        // Tareas internas: cabecera compartida, validada en el
                        // propio controlador.
                        .requestMatchers("/internal/**").permitAll()

                        // Las fotos de perfil guardadas aquí: las pide el
                        // teléfono o el navegador al pintar una imagen, sin token.
                        .requestMatchers(HttpMethod.GET, "/api/fotos/**").permitAll()

                        // Qué versión del servidor es esta. Sin token, para
                        // poder preguntarlo desde fuera con un curl.
                        .requestMatchers(HttpMethod.GET, "/api/servidor").permitAll()

                        // La API del sitio: la lee cualquiera, sin cuenta, y
                        // solo se lee. Cualquier otro método se niega aquí,
                        // aunque algún día aparezca un controlador que lo
                        // acepte. Ver publico/SitioPublico.
                        .requestMatchers(HttpMethod.GET, SitioPublico.PATRON).permitAll()
                        .requestMatchers(SitioPublico.PATRON).denyAll()

                        // La cuenta del sitio. Quién llama lo decide
                        // FiltroDeLaCuentaWeb (origen y App Check), y la
                        // sesión la exige cada ruta con un 401, que es lo que
                        // el sitio entiende como «hay que entrar». Ver
                        // cuentaweb/CuentaWeb.
                        .requestMatchers(CuentaWeb.PATRON).permitAll()

                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll()
                )
                // Cabeceras de seguridad de las respuestas de la API. Spring
                // ya pone nosniff, no-cache y X-Frame-Options; HSTS lo pone
                // Apache, que es quien habla HTTPS.
                .headers(h -> h
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .contentSecurityPolicy(c -> c.policyDirectives("default-src 'none'; frame-ancestors 'none'")))
                // Primero el límite de peticiones por IP en las rutas de
                // entrar y en las del sitio: no pasan ni a verificar tokens.
                .addFilterBefore(new LimiteDePeticiones(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(LimiteDePeticiones.paraElSitio(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(LimiteDePeticiones.paraLaCuentaWeb(), UsernamePasswordAuthenticationFilter.class)
                // La cuenta del sitio: que llame el sitio y con su App Check,
                // antes de mirar la sesión.
                .addFilterBefore(new FiltroDeLaCuentaWeb(origenes(config.cors().publico()), appCheck,
                                modosDeLaApp, cifrasDeLaApp),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new FiltroJwt(jwt, estados), UsernamePasswordAuthenticationFilter.class)
                // Las apps que ya no se atienden no pasan de aquí, ni ninguna
                // mientras el servidor está en mantenimiento.
                .addFilterBefore(new FiltroVersionMinima(config.apps(), apps, mantenimiento),
                        UsernamePasswordAuthenticationFilter.class)
                // Y al final, que la petición venga de la app original (firma
                // con su llave y App Check). Va después de FiltroJwt porque
                // al panel lo deja pasar por su sesión de administrador. Los
                // filtros con el mismo punto de referencia corren en el orden
                // en que se agregan.
                .addFilterBefore(new FiltroDeApp(firma, appCheck, modosDeLaApp, cifrasDeLaApp, registroDeLlaves),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Tres reglas de CORS. Las del sitio van primero porque gana la primera
     * que coincide. La de su API pública: solo los orígenes del sitio
     * (CORS_ORIGENES_PUBLICO), solo GET y sin credenciales, porque no hay
     * sesión que mandar. La de su cuenta (/api/web): los mismos orígenes, con
     * la cookie de la sesión y la cabecera de App Check. La del panel es la
     * de siempre, para el resto de /api.
     *
     * CORS no es lo que protege estas rutas (un curl no lo mira): solo evita
     * que otro sitio las use desde el navegador de sus visitantes. Lo que las
     * protege es que solo dan datos públicos y el límite por IP.
     */
    private UrlBasedCorsConfigurationSource fuenteCors() {
        CorsConfiguration delSitio = new CorsConfiguration();
        delSitio.setAllowedOrigins(origenes(config.cors().publico()));
        delSitio.setAllowedMethods(List.of("GET", "OPTIONS"));
        delSitio.setAllowCredentials(false);
        delSitio.setMaxAge(3600L);

        CorsConfiguration deLaCuenta = new CorsConfiguration();
        deLaCuenta.setAllowedOrigins(origenes(config.cors().publico()));
        deLaCuenta.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        deLaCuenta.setAllowedHeaders(List.of("Content-Type", VerificadorAppCheck.CABECERA));
        // Para que el sitio sepa por qué se rechazó (origen o App Check).
        deLaCuenta.setExposedHeaders(List.of(FiltroDeApp.CABECERA_MOTIVO));
        deLaCuenta.setAllowCredentials(true);
        deLaCuenta.setMaxAge(3600L);

        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(origenes(config.cors().origenes()));
        configuracion.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuracion.setAllowedHeaders(List.of("Authorization", "Content-Type",
                VersionDeApp.CABECERA_VERSION, VersionDeApp.CABECERA_PLATAFORMA));
        configuracion.setAllowCredentials(true);
        configuracion.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration(SitioPublico.PATRON, delSitio);
        fuente.registerCorsConfiguration(CuentaWeb.PATRON, deLaCuenta);
        fuente.registerCorsConfiguration("/api/**", configuracion);
        return fuente;
    }

    /** "https://a.com, https://b.com" como lista, sin vacíos. */
    static List<String> origenes(String lista) {
        if (lista == null) return List.of();
        return Arrays.stream(lista.split(","))
                .map(String::trim)
                .filter(o -> !o.isBlank())
                .toList();
    }

    /** Utilidades de sesion para los controladores. */
    public static final class Sesion {

        private Sesion() {}

        public static UUID uidActual() {
            Authentication a = SecurityContextHolder.getContext().getAuthentication();
            if (a == null || !a.isAuthenticated()) return null;
            return a.getPrincipal() instanceof UUID uid ? uid : null;
        }

        public static UUID exigir() {
            UUID uid = uidActual();
            if (uid == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida.");
            }
            return uid;
        }
    }
}
