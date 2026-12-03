package com.convive.app.cartera;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.convive.app.unidades.Unidad;

/** HU-18: reporte de cartera por unidad y antiguedad de la deuda (RF-40, regla de negocio 38, D-25). */
@Controller
@Transactional(readOnly = true)
public class ReporteCarteraController {

    private final CuotaRepository cuotas;
    private final InteresMoraRepository intereses;
    private final Clock clock;

    public ReporteCarteraController(CuotaRepository cuotas, InteresMoraRepository intereses, Clock clock) {
        this.cuotas = cuotas;
        this.intereses = intereses;
        this.clock = clock;
    }

    /** Lo adeudado por una unidad, repartido por antiguedad. */
    public static class FilaCartera {
        private final Unidad unidad;
        private BigDecimal hasta30 = BigDecimal.ZERO;
        private BigDecimal de31a60 = BigDecimal.ZERO;
        private BigDecimal masDe60 = BigDecimal.ZERO;

        FilaCartera(Unidad unidad) {
            this.unidad = unidad;
        }

        void sumar(long dias, BigDecimal valor) {
            if (dias <= 30) {
                hasta30 = hasta30.add(valor);
            } else if (dias <= 60) {
                de31a60 = de31a60.add(valor);
            } else {
                masDe60 = masDe60.add(valor);
            }
        }

        public Unidad getUnidad() { return unidad; }
        public BigDecimal getHasta30() { return hasta30; }
        public BigDecimal getDe31a60() { return de31a60; }
        public BigDecimal getMasDe60() { return masDe60; }
        public BigDecimal getTotal() { return hasta30.add(de31a60).add(masDe60); }
    }

    @GetMapping("/cartera")
    public String reporte(Model modelo) {
        LocalDate hoy = LocalDate.now(clock);
        Map<Long, FilaCartera> filas = new LinkedHashMap<>();
        for (Cuota cuota : cuotas.pendientes()) {
            filas.computeIfAbsent(cuota.getUnidad().getId(), id -> new FilaCartera(cuota.getUnidad()))
                    .sumar(antiguedad(cuota, hoy), cuota.getSaldo());
        }
        for (InteresMora interes : intereses.pendientes()) {
            Cuota cuota = interes.getCuota();
            filas.computeIfAbsent(cuota.getUnidad().getId(), id -> new FilaCartera(cuota.getUnidad()))
                    .sumar(antiguedad(cuota, hoy), interes.getSaldo());
        }
        List<FilaCartera> lista = List.copyOf(filas.values());
        FilaCartera total = new FilaCartera(null);
        for (FilaCartera fila : lista) {
            total.hasta30 = total.hasta30.add(fila.hasta30);
            total.de31a60 = total.de31a60.add(fila.de31a60);
            total.masDe60 = total.masDe60.add(fila.masDe60);
        }
        modelo.addAttribute("filas", lista);
        modelo.addAttribute("total", total);
        modelo.addAttribute("hoy", hoy);
        return "cartera/reporte";
    }

    /** Dias desde el vencimiento; una cuota que aun no vence cuenta en el primer tramo. */
    static long antiguedad(Cuota cuota, LocalDate hoy) {
        return Math.max(0, ChronoUnit.DAYS.between(cuota.getVence(), hoy));
    }
}
