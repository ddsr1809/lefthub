package com.voces.backend.visitas;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Las visitas del sitio, para la sección «Sitio» del panel. Solo totales. */
@RestController
public class VisitasAdminController {

    private final ContadorDeVisitas contador;

    public VisitasAdminController(ContadorDeVisitas contador) {
        this.contador = contador;
    }

    /** Los últimos {@code dias} días (30 si no se dice; de 1 a 400). */
    @GetMapping("/api/admin/visitas")
    public ResumenDeVisitas resumen(@RequestParam(defaultValue = "30") int dias) {
        return contador.resumen(dias);
    }
}
