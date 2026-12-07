package com.voces.backend.visitas;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Las visitas al sitio vocesdeizquierda.com, sin cookies (hito 7).
 *
 * Cada página del sitio avisa al abrirse (VisitasDelSitio). Lo que se anota y
 * lo que no lo deciden ReglasDeVisitas y CuentaDeVisitas; aquí solo se guarda
 * en la base cada minuto y se lee para el panel.
 *
 * La tabla visitas_del_sitio (V31) tiene una fila por día, tipo y clave con
 * su total. Se conservan {@link #DIAS_GUARDADOS} días: para comparar con el
 * mismo mes del año anterior. Son totales que no dicen quién visitó, así que
 * no hace falta borrarlos antes.
 */
@Component
public class ContadorDeVisitas {

    private static final Logger log = LoggerFactory.getLogger(ContadorDeVisitas.class);

    /** Unos 13 meses. */
    static final int DIAS_GUARDADOS = 400;

    /** Lo más que el panel pide de una vez. */
    static final int DIAS_MAXIMOS = DIAS_GUARDADOS;

    private final JdbcTemplate jdbc;
    private final CuentaDeVisitas cuenta = new CuentaDeVisitas();

    public ContadorDeVisitas(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void anotar(String ruta, String referencia, String campana, String ip, String agente) {
        cuenta.anotar(ruta, referencia, campana, ip, agente);
    }

    /** Suma en la base lo de este minuto. Si la base falla, se intenta otra vez en el siguiente. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES, initialDelay = 1)
    public synchronized void guardar() {
        Map<CuentaDeVisitas.Clave, Integer> pendientes = cuenta.sacar();
        if (pendientes.isEmpty()) return;

        List<Object[]> filas = new ArrayList<>(pendientes.size());
        pendientes.forEach((k, n) -> filas.add(new Object[]{Date.valueOf(k.dia()), k.tipo(), k.clave(), n}));
        try {
            jdbc.batchUpdate("""
                    insert into visitas_del_sitio (dia, tipo, clave, cuenta) values (?, ?, ?, ?)
                    on conflict (dia, tipo, clave)
                    do update set cuenta = visitas_del_sitio.cuenta + excluded.cuenta
                    """, filas);
        } catch (RuntimeException e) {
            cuenta.devolver(pendientes);
            log.warn("No se pudieron guardar las visitas del sitio; se reintenta en un minuto: {}", e.getMessage());
        }
    }

    /** Al apagar el servidor, que no se pierda el último minuto. */
    @PreDestroy
    public void alApagar() {
        guardar();
    }

    /** Una vez al día: lo de hace más de {@link #DIAS_GUARDADOS} días. */
    @Scheduled(cron = "0 45 4 * * *", zone = "America/Hermosillo")
    public void limpiar() {
        LocalDate limite = cuenta.hoy().minusDays(DIAS_GUARDADOS);
        int borradas = jdbc.update("delete from visitas_del_sitio where dia < ?", Date.valueOf(limite));
        if (borradas > 0) log.info("Visitas del sitio: {} filas de antes del {} borradas", borradas, limite);
    }

    /** Los últimos {@code dias} días, hoy incluido. Guarda antes lo pendiente para que hoy salga al día. */
    public ResumenDeVisitas resumen(int dias) {
        int n = Math.max(1, Math.min(dias, DIAS_MAXIMOS));
        guardar();
        LocalDate hasta = cuenta.hoy();
        LocalDate desde = hasta.minusDays(n - 1L);
        List<ResumenDeVisitas.DeLaBase> filas = jdbc.query(
                "select dia, tipo, clave, cuenta from visitas_del_sitio where dia >= ? and dia <= ?",
                (rs, i) -> new ResumenDeVisitas.DeLaBase(rs.getDate("dia").toLocalDate(),
                        rs.getString("tipo"), rs.getString("clave"), rs.getLong("cuenta")),
                Date.valueOf(desde), Date.valueOf(hasta));
        return ResumenDeVisitas.de(filas, desde, hasta);
    }
}
