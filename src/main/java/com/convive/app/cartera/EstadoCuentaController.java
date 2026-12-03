package com.convive.app.cartera;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import com.convive.app.acceso.UsuarioDetalle;
import com.convive.app.comun.Formato;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

/** HU-09: el Propietario ve el estado de cuenta de sus unidades y descarga sus recibos (RF-18, RF-19). */
@Controller
@RequestMapping("/mi-cuenta")
@Transactional(readOnly = true)
public class EstadoCuentaController {

    private final VinculoRepository vinculos;
    private final CuotaRepository cuotas;
    private final InteresMoraRepository intereses;
    private final PagoRepository pagos;
    private final AplicacionPagoRepository aplicaciones;
    private final Formato formato;
    private final Clock clock;

    public EstadoCuentaController(VinculoRepository vinculos, CuotaRepository cuotas,
            InteresMoraRepository intereses, PagoRepository pagos, AplicacionPagoRepository aplicaciones,
            Formato formato, Clock clock) {
        this.vinculos = vinculos;
        this.cuotas = cuotas;
        this.intereses = intereses;
        this.pagos = pagos;
        this.aplicaciones = aplicaciones;
        this.formato = formato;
        this.clock = clock;
    }

    /** Estado de cuenta de una unidad: cuotas, intereses, pagos y saldo total. */
    public record CuentaUnidad(Unidad unidad, List<Cuota> cuotas, List<InteresMora> intereses, List<Pago> pagos,
            BigDecimal saldo) {
    }

    @GetMapping
    public String estado(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        LocalDate hoy = LocalDate.now(clock);
        List<CuentaUnidad> cuentas = new ArrayList<>();
        for (Vinculo vinculo : vinculos.activosDeUsuario(usuario.getId(), hoy)) {
            if (vinculo.getTipo() != TipoVinculo.PROPIETARIO) {
                continue;
            }
            Long unidadId = vinculo.getUnidad().getId();
            List<Cuota> listaCuotas = cuotas.findByUnidadIdOrderByPeriodoDesc(unidadId);
            List<InteresMora> listaIntereses = intereses.deUnidad(unidadId);
            BigDecimal saldo = BigDecimal.ZERO;
            for (Cuota cuota : listaCuotas) {
                saldo = saldo.add(cuota.getSaldo());
            }
            for (InteresMora interes : listaIntereses) {
                saldo = saldo.add(interes.getSaldo());
            }
            cuentas.add(new CuentaUnidad(vinculo.getUnidad(), listaCuotas, listaIntereses,
                    pagos.findByUnidadIdOrderByFechaDesc(unidadId), saldo));
        }
        modelo.addAttribute("cuentas", cuentas);
        modelo.addAttribute("hoy", hoy);
        return "cuenta/estado";
    }

    /** RF-19: solo se descarga el recibo de una unidad propia. */
    @GetMapping("/recibos/{pagoId}")
    public ResponseEntity<byte[]> recibo(@PathVariable Long pagoId, @AuthenticationPrincipal UsuarioDetalle usuario) {
        Pago pago = pagos.findById(pagoId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        LocalDate hoy = LocalDate.now(clock);
        boolean esPropia = vinculos.activosDeUsuario(usuario.getId(), hoy).stream()
                .anyMatch(v -> v.getTipo() == TipoVinculo.PROPIETARIO
                        && v.getUnidad().getId().equals(pago.getUnidad().getId()));
        if (!esPropia) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return PagoController.pdfDeRecibo(pago, aplicaciones, unidadId -> saldoDe(unidadId), formato);
    }

    private BigDecimal saldoDe(Long unidadId) {
        BigDecimal total = BigDecimal.ZERO;
        for (Cuota cuota : cuotas.pendientesDeUnidad(unidadId)) {
            total = total.add(cuota.getSaldo());
        }
        for (InteresMora interes : intereses.pendientesDeUnidad(unidadId)) {
            total = total.add(interes.getSaldo());
        }
        return total;
    }
}
