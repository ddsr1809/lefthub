package com.voces.backend.publico;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Las respuestas de la API pública, guardadas unos minutos en memoria.
 *
 * El sitio lo lee cualquiera, sin cuenta, y cada visita pide varias listas.
 * Sin esto, cada visita sería una ronda de consultas a la base; con esto, la
 * base calcula cada lista una vez por periodo y todas las visitas comparten
 * la misma respuesta (igual que UltimosVideos con las apps).
 *
 * Las claves salen de parámetros ya normalizados (un límite dentro de su
 * rango, «hoy» o «semana», un id que existe), así que son pocas. Aun así hay
 * un tope: si se llena, se tira lo vencido y, si no basta, todo.
 *
 * Si dos visitas piden a la vez algo vencido, las dos lo calculan: es más
 * sencillo que coordinarlas y cuesta, como mucho, una consulta de más. Un
 * error (un 404, la base caída) no se guarda: sube tal cual.
 *
 * Vive en memoria, como LimiteDePeticiones: hay un solo servidor.
 */
public class CacheDelSitio {

    static final int TOPE = 2_000;

    private record Entrada(Object valor, Instant vence) {}

    private final Clock reloj;
    private final Map<String, Entrada> entradas = new ConcurrentHashMap<>();

    public CacheDelSitio() {
        this(Clock.systemUTC());
    }

    CacheDelSitio(Clock reloj) {
        this.reloj = reloj;
    }

    /**
     * Lo guardado con esa clave si sigue vigente; si no, lo calcula, lo
     * guarda {@code vigencia} y lo devuelve.
     */
    @SuppressWarnings("unchecked")
    public <T> T leer(String clave, Duration vigencia, Supplier<T> calcular) {
        Instant ahora = reloj.instant();
        Entrada e = entradas.get(clave);
        if (e != null && ahora.isBefore(e.vence())) return (T) e.valor();

        T valor = calcular.get();
        if (entradas.size() >= TOPE) {
            entradas.values().removeIf(v -> !ahora.isBefore(v.vence()));
            if (entradas.size() >= TOPE) entradas.clear();
        }
        entradas.put(clave, new Entrada(valor, ahora.plus(vigencia)));
        return valor;
    }

    /** Cuántas respuestas hay guardadas, vigentes o no. */
    int tamano() {
        return entradas.size();
    }
}
