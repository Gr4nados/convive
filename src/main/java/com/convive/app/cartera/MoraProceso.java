package com.convive.app.cartera;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.convive.app.comun.Parametro;
import com.convive.app.comun.ParametroRepository;

/** HU-12: calcula el interes de mora de las cuotas vencidas (RF-26, RF-27, RF-28). */
@Component
public class MoraProceso {

    private static final Logger REGISTRO = LoggerFactory.getLogger(MoraProceso.class);
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal DIAS_DEL_MES = new BigDecimal("30");
    /** Tasa que se usa si el parametro todavia no existe (D-18). */
    static final BigDecimal TASA_INICIAL = new BigDecimal("2.00");
    /** Tope de dias que se ponen al dia de una sola vez, por seguridad. */
    private static final int MAXIMO_DIAS_ATRASO = 366;

    private final CuotaRepository cuotas;
    private final InteresMoraRepository intereses;
    private final ParametroRepository parametros;
    private final Clock clock;

    public MoraProceso(CuotaRepository cuotas, InteresMoraRepository intereses, ParametroRepository parametros,
            Clock clock) {
        this.cuotas = cuotas;
        this.intereses = intereses;
        this.parametros = parametros;
        this.clock = clock;
    }

    /** Regla de negocio 29: cada dia a las 00:05, hora de Colombia. */
    @Scheduled(cron = "0 5 0 * * *", zone = "America/Bogota")
    @Transactional
    public void diario() {
        int nuevos = causarHastaHoy();
        REGISTRO.info("Mora diaria: {} intereses causados", nuevos);
    }

    /** Regla de negocio 29: si la aplicacion estuvo apagada, al arrancar se completan los dias que faltan (D-20). */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void alArrancar() {
        int nuevos = causarHastaHoy();
        if (nuevos > 0) {
            REGISTRO.info("Mora al arrancar: {} intereses causados", nuevos);
        }
    }

    /** Tasa mensual vigente, en porcentaje. */
    @Transactional(readOnly = true)
    public BigDecimal tasaActual() {
        return parametros.findById(Parametro.TASA_MORA_MENSUAL).map(p -> new BigDecimal(p.getValor()))
                .orElse(TASA_INICIAL);
    }

    /**
     * Causa, para cada cuota vencida con saldo, un interes por cada dia que le falte hasta hoy. Es seguro
     * repetirla: no duplica dias ya causados (RF-27, RNF-17). Devuelve cuantos intereses nuevos creo.
     */
    @Transactional
    public int causarHastaHoy() {
        LocalDate hoy = LocalDate.now(clock);
        BigDecimal tasa = tasaActual();
        int creados = 0;
        for (Cuota cuota : cuotas.pendientes()) {
            // RF-28: una cuota pagada por completo no genera intereses (pendientes() solo trae las que tienen saldo)
            LocalDate dia = cuota.getVence().plusDays(1);
            if (dia.isBefore(hoy.minusDays(MAXIMO_DIAS_ATRASO))) {
                dia = hoy.minusDays(MAXIMO_DIAS_ATRASO);
            }
            for (; !dia.isAfter(hoy); dia = dia.plusDays(1)) {
                if (intereses.existsByCuotaIdAndCausadoEn(cuota.getId(), dia)) {
                    continue;
                }
                BigDecimal valor = interesDelDia(cuota.getSaldo(), tasa);
                if (valor.signum() <= 0) {
                    continue;
                }
                InteresMora interes = new InteresMora();
                interes.setCuota(cuota);
                interes.setValor(valor);
                interes.setSaldo(valor);
                interes.setCausadoEn(dia);
                intereses.save(interes);
                creados++;
            }
        }
        return creados;
    }

    /** Regla de negocio 27: saldo x tasa / 100 / 30, a dos decimales, mitad hacia arriba. */
    BigDecimal interesDelDia(BigDecimal saldoCuota, BigDecimal tasaMensual) {
        return saldoCuota.multiply(tasaMensual).divide(CIEN, 10, RoundingMode.HALF_UP)
                .divide(DIAS_DEL_MES, 2, RoundingMode.HALF_UP);
    }

    /** Intereses con saldo pendiente, para las pantallas. */
    @Transactional(readOnly = true)
    public List<InteresMora> pendientes() {
        return intereses.pendientes();
    }
}
