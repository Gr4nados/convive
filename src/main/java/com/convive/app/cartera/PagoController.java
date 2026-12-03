package com.convive.app.cartera;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;

import jakarta.validation.Valid;

/** HU-08: el Contador registra pagos y obtiene el recibo en PDF (RF-15, RF-16, RF-17). */
@Controller
@RequestMapping("/pagos")
@Transactional
public class PagoController {

    private final PagoRepository pagos;
    private final AplicacionPagoRepository aplicaciones;
    private final CuotaRepository cuotas;
    private final InteresMoraRepository intereses;
    private final UnidadRepository unidades;
    private final RegistroAuditoriaRepository auditoria;
    private final Formato formato;
    private final Clock clock;

    public PagoController(PagoRepository pagos, AplicacionPagoRepository aplicaciones, CuotaRepository cuotas,
            InteresMoraRepository intereses, UnidadRepository unidades, RegistroAuditoriaRepository auditoria,
            Formato formato, Clock clock) {
        this.pagos = pagos;
        this.aplicaciones = aplicaciones;
        this.cuotas = cuotas;
        this.intereses = intereses;
        this.unidades = unidades;
        this.auditoria = auditoria;
        this.formato = formato;
        this.clock = clock;
    }

    /** Lo que debe una unidad: el saldo de sus cuotas y de sus intereses, y cuantas cuotas estan vencidas. */
    public record DeudaUnidad(Unidad unidad, BigDecimal saldo, int cuotasVencidas) {
    }

    @GetMapping
    public String lista(Model modelo) {
        LocalDate hoy = LocalDate.now(clock);
        Map<Long, BigDecimal> saldos = new LinkedHashMap<>();
        Map<Long, Unidad> porId = new LinkedHashMap<>();
        Map<Long, Integer> vencidas = new LinkedHashMap<>();
        for (Cuota cuota : cuotas.pendientes()) {
            Long id = cuota.getUnidad().getId();
            porId.put(id, cuota.getUnidad());
            saldos.merge(id, cuota.getSaldo(), BigDecimal::add);
            vencidas.merge(id, cuota.estaVencida(hoy) ? 1 : 0, Integer::sum);
        }
        for (InteresMora interes : intereses.pendientes()) {
            Unidad unidad = interes.getCuota().getUnidad();
            porId.put(unidad.getId(), unidad);
            saldos.merge(unidad.getId(), interes.getSaldo(), BigDecimal::add);
            vencidas.putIfAbsent(unidad.getId(), 0);
        }
        List<DeudaUnidad> deudas = new ArrayList<>();
        for (Map.Entry<Long, Unidad> entrada : porId.entrySet()) {
            deudas.add(new DeudaUnidad(entrada.getValue(), saldos.get(entrada.getKey()),
                    vencidas.getOrDefault(entrada.getKey(), 0)));
        }
        modelo.addAttribute("deudas", deudas);
        modelo.addAttribute("pagos", pagos.findTop20ByOrderByFechaDesc());
        return "pagos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam Long unidadId, Model modelo) {
        PagoForm formulario = new PagoForm();
        formulario.setUnidadId(unidadId);
        modelo.addAttribute("pagoForm", formulario);
        cargarDeuda(modelo, unidadId);
        return "pagos/form";
    }

    /** RF-15, RF-16 y RF-17. */
    @PostMapping
    public String registrar(@Valid @ModelAttribute("pagoForm") PagoForm formulario, BindingResult resultado,
            Principal principal, Model modelo, RedirectAttributes mensajes) {
        if (formulario.getUnidadId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!resultado.hasErrors()) {
            try {
                Pago pago = aplicarPago(formulario.getUnidadId(), formulario.getValor(), principal.getName());
                mensajes.addFlashAttribute("exito", "Pago registrado. Recibo No. " + pago.getReciboTexto());
                return "redirect:/pagos/" + pago.getId();
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        cargarDeuda(modelo, formulario.getUnidadId());
        return "pagos/form";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model modelo) {
        Pago pago = pagos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        modelo.addAttribute("pago", pago);
        modelo.addAttribute("aplicaciones", aplicaciones.findByPagoIdOrderByIdAsc(id));
        modelo.addAttribute("saldoRestante", saldoDeUnidad(pago.getUnidad().getId()));
        return "pagos/detalle";
    }

    /** RF-16: recibo en PDF, generado siempre a partir de los datos guardados (regla de negocio 25). */
    @GetMapping("/{id}/recibo")
    public ResponseEntity<byte[]> recibo(@PathVariable Long id) {
        Pago pago = pagos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return pdfDeRecibo(pago, aplicaciones, this::saldoDeUnidad, formato);
    }

    /** Arma la respuesta PDF de un recibo; la comparte el Contador y el Propietario (HU-09). */
    static ResponseEntity<byte[]> pdfDeRecibo(Pago pago, AplicacionPagoRepository aplicaciones,
            java.util.function.Function<Long, BigDecimal> saldoDeUnidad, Formato formato) {
        byte[] contenido = ReciboPdf.generar(pago, aplicaciones.findByPagoIdOrderByIdAsc(pago.getId()),
                saldoDeUnidad.apply(pago.getUnidad().getId()), formato);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"recibo-" + pago.getReciboTexto() + ".pdf\"")
                .body(contenido);
    }

    /**
     * RF-15 y regla de negocio 17: el pago cubre primero los intereses y luego las cuotas, de la mas
     * antigua a la mas reciente. No se aceptan pagos mayores que la deuda (D-12).
     */
    Pago aplicarPago(Long unidadId, BigDecimal valor, String actor) {
        Unidad unidad = unidades.findById(unidadId)
                .orElseThrow(() -> new ReglaNegocioException("unidadId", "La unidad elegida no existe"));
        List<InteresMora> interesesPendientes = intereses.pendientesDeUnidad(unidadId);
        List<Cuota> cuotasPendientes = cuotas.pendientesDeUnidad(unidadId);

        BigDecimal deuda = BigDecimal.ZERO;
        for (InteresMora interes : interesesPendientes) {
            deuda = deuda.add(interes.getSaldo());
        }
        for (Cuota cuota : cuotasPendientes) {
            deuda = deuda.add(cuota.getSaldo());
        }
        if (deuda.signum() == 0) {
            throw new ReglaNegocioException("valor", "Esta unidad no tiene nada pendiente por pagar");
        }
        if (valor.compareTo(deuda) > 0) {
            throw new ReglaNegocioException("valor",
                    "El pago supera lo que debe la unidad (" + formato.pesos(deuda) + ")");
        }

        Pago pago = new Pago();
        pago.setUnidad(unidad);
        pago.setValor(valor);
        pago.setFecha(Instant.now(clock));
        pago.setRegistradoPor(actor);
        pago.setReciboNumero(pagos.siguienteRecibo());
        pagos.save(pago);

        BigDecimal restante = valor;
        for (InteresMora interes : interesesPendientes) {
            if (restante.signum() == 0) {
                break;
            }
            BigDecimal parte = restante.min(interes.getSaldo());
            interes.setSaldo(interes.getSaldo().subtract(parte));
            intereses.save(interes);
            AplicacionPago aplicacion = new AplicacionPago();
            aplicacion.setPago(pago);
            aplicacion.setInteres(interes);
            aplicacion.setValor(parte);
            aplicaciones.save(aplicacion);
            restante = restante.subtract(parte);
        }
        for (Cuota cuota : cuotasPendientes) {
            if (restante.signum() == 0) {
                break;
            }
            BigDecimal parte = restante.min(cuota.getSaldo());
            cuota.setSaldo(cuota.getSaldo().subtract(parte));
            cuotas.save(cuota);
            AplicacionPago aplicacion = new AplicacionPago();
            aplicacion.setPago(pago);
            aplicacion.setCuota(cuota);
            aplicacion.setValor(parte);
            aplicaciones.save(aplicacion);
            restante = restante.subtract(parte);
        }

        auditoria.save(RegistroAuditoria.de(actor, RegistroAuditoria.PAGO_REGISTRADO,
                "Recibo " + pago.getReciboTexto() + ", unidad " + unidad.getTorre() + "-" + unidad.getNumero()
                        + ", valor " + valor.toPlainString(),
                Instant.now(clock)));
        return pago;
    }

    /** Saldo total (cuotas e intereses) de una unidad. */
    BigDecimal saldoDeUnidad(Long unidadId) {
        BigDecimal total = BigDecimal.ZERO;
        for (Cuota cuota : cuotas.pendientesDeUnidad(unidadId)) {
            total = total.add(cuota.getSaldo());
        }
        for (InteresMora interes : intereses.pendientesDeUnidad(unidadId)) {
            total = total.add(interes.getSaldo());
        }
        return total;
    }

    private void cargarDeuda(Model modelo, Long unidadId) {
        Unidad unidad = unidades.findById(unidadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        modelo.addAttribute("unidad", unidad);
        modelo.addAttribute("cuotasPendientes", cuotas.pendientesDeUnidad(unidadId));
        modelo.addAttribute("interesesPendientes", intereses.pendientesDeUnidad(unidadId));
        modelo.addAttribute("deuda", saldoDeUnidad(unidadId));
        modelo.addAttribute("hoy", LocalDate.now(clock));
    }
}
