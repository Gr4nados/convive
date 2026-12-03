package com.convive.app.convivencia;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.acceso.UsuarioDetalle;
import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.cartera.CuotaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

import jakarta.validation.Valid;

/** HU-10 y HU-11: reservar y cancelar zonas comunes, con comprobante en PDF (RF-20 a RF-25). */
@Controller
@RequestMapping("/reservas")
@Transactional
public class ReservaController {

    /** Regla de negocio 24: se puede cancelar hasta 24 horas antes del inicio (D-15). */
    static final Duration ANTICIPACION_MINIMA = Duration.ofHours(24);

    private final ReservaRepository reservas;
    private final ZonaComunRepository zonas;
    private final VinculoRepository vinculos;
    private final CuotaRepository cuotas;
    private final RegistroAuditoriaRepository auditoria;
    private final Formato formato;
    private final Clock clock;

    public ReservaController(ReservaRepository reservas, ZonaComunRepository zonas, VinculoRepository vinculos,
            CuotaRepository cuotas, RegistroAuditoriaRepository auditoria, Formato formato, Clock clock) {
        this.reservas = reservas;
        this.zonas = zonas;
        this.vinculos = vinculos;
        this.cuotas = cuotas;
        this.auditoria = auditoria;
        this.formato = formato;
        this.clock = clock;
    }

    /** Horario libre de una zona en un dia. */
    public record Franja(LocalTime desde, LocalTime hasta) {
    }

    @GetMapping
    public String lista(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        List<Long> unidadIds = misUnidadIds(usuario);
        modelo.addAttribute("reservas", unidadIds.isEmpty() ? List.of()
                : reservas.findByUnidadIdInOrderByFechaDescHoraInicioDesc(unidadIds));
        modelo.addAttribute("ahora", LocalDateTime.now(clock));
        modelo.addAttribute("puedeReservar", !unidadIds.isEmpty());
        return "reservas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        ReservaForm formulario = new ReservaForm();
        formulario.setFecha(LocalDate.now(clock).plusDays(1));
        List<Vinculo> misVinculos = vinculos.activosDeUsuario(usuario.getId(), LocalDate.now(clock));
        if (misVinculos.size() == 1) {
            formulario.setUnidadId(misVinculos.get(0).getUnidad().getId());
        }
        modelo.addAttribute("reservaForm", formulario);
        cargarOpciones(usuario, modelo);
        return "reservas/form";
    }

    /** RF-20, RF-21, RF-22. */
    @PostMapping
    public String reservar(@AuthenticationPrincipal UsuarioDetalle usuario,
            @Valid @ModelAttribute("reservaForm") ReservaForm formulario, BindingResult resultado, Model modelo,
            RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                Reserva reserva = crear(usuario, formulario);
                mensajes.addFlashAttribute("exito", "Reserva confirmada. Código " + reserva.getCodigo());
                return "redirect:/reservas/" + reserva.getId();
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
                if (formulario.getZonaId() != null && formulario.getFecha() != null) {
                    zonas.findById(formulario.getZonaId()).ifPresent(zona -> modelo.addAttribute("libres",
                            franjasLibres(zona, formulario.getFecha())));
                }
            }
        }
        cargarOpciones(usuario, modelo);
        return "reservas/form";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        Reserva reserva = propia(id, usuario);
        modelo.addAttribute("reserva", reserva);
        modelo.addAttribute("puedeCancelar", reserva.estaConfirmada() && puedeCancelar(reserva));
        return "reservas/detalle";
    }

    /** RF-24 y RF-25. */
    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalle usuario,
            RedirectAttributes mensajes) {
        Reserva reserva = propia(id, usuario);
        try {
            if (!reserva.estaConfirmada()) {
                throw new ReglaNegocioException("Esta reserva ya estaba cancelada");
            }
            if (!puedeCancelar(reserva)) {
                throw new ReglaNegocioException("Solo se puede cancelar con al menos 24 horas de anticipación; "
                        + "la reserva empieza el " + formato.fecha(reserva.getFecha()) + " a las "
                        + formato.hora(reserva.getHoraInicio()));
            }
            reserva.setEstado(EstadoReserva.CANCELADA);
            reserva.setCanceladaEn(Instant.now(clock));
            reservas.save(reserva);
            auditoria.save(RegistroAuditoria.de(usuario.getUsername(), RegistroAuditoria.RESERVA_CANCELADA,
                    reserva.getCodigo(), Instant.now(clock)));
            mensajes.addFlashAttribute("exito", "Reserva cancelada. El horario quedó libre.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/reservas/" + id;
    }

    /** RF-23: comprobante de la reserva. */
    @GetMapping("/{id}/comprobante")
    public ResponseEntity<byte[]> comprobante(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalle usuario) {
        Reserva reserva = propia(id, usuario);
        return pdf(reserva, false, "reserva-" + reserva.getCodigo());
    }

    /** RF-24: comprobante de cancelacion, solo si la reserva esta cancelada. */
    @GetMapping("/{id}/comprobante-cancelacion")
    public ResponseEntity<byte[]> comprobanteCancelacion(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioDetalle usuario) {
        Reserva reserva = propia(id, usuario);
        if (reserva.estaConfirmada()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return pdf(reserva, true, "cancelacion-" + reserva.getCodigo());
    }

    // ---------------------------------------------------------------- reglas

    Reserva crear(UsuarioDetalle usuario, ReservaForm formulario) {
        Unidad unidad = misVinculosDe(usuario).stream().map(Vinculo::getUnidad)
                .filter(u -> u.getId().equals(formulario.getUnidadId())).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("unidadId", "Solo puedes reservar para tus unidades"));
        ZonaComun zona = zonas.findById(formulario.getZonaId())
                .orElseThrow(() -> new ReglaNegocioException("zonaId", "La zona elegida no existe"));
        LocalDate fecha = formulario.getFecha();
        LocalTime inicio = formulario.getHoraInicio();
        LocalTime fin = formulario.getHoraFin();

        if (!fin.isAfter(inicio)) {
            throw new ReglaNegocioException("horaFin", "La hora de fin debe ser posterior a la de inicio");
        }
        if (!LocalDateTime.of(fecha, inicio).isAfter(LocalDateTime.now(clock))) {
            throw new ReglaNegocioException("fecha", "La reserva debe empezar en el futuro");
        }
        if (inicio.isBefore(zona.getHoraApertura()) || fin.isAfter(zona.getHoraCierre())) {
            throw new ReglaNegocioException("horaInicio", "La zona se puede usar de "
                    + formato.hora(zona.getHoraApertura()) + " a " + formato.hora(zona.getHoraCierre()));
        }
        if (Duration.between(inicio, fin).toMinutes() > zona.getDuracionMaximaMin()) {
            throw new ReglaNegocioException("horaFin",
                    "La duración máxima de esta zona es de " + zona.getDuracionMaximaMin() + " minutos");
        }
        // RF-22 y regla de negocio 22: con cuotas vencidas no se reserva
        long vencidas = cuotas.contarVencidasDeUnidad(unidad.getId(), LocalDate.now(clock));
        if (vencidas > 0) {
            throw new ReglaNegocioException("La unidad tiene " + vencidas
                    + (vencidas == 1 ? " cuota vencida" : " cuotas vencidas")
                    + ". Ponte al día con el Contador para poder reservar");
        }
        // RF-21: la zona se reserva completa (D-13)
        if (!reservas.cruzadas(zona.getId(), fecha, inicio, fin, EstadoReserva.CONFIRMADA).isEmpty()) {
            throw new ReglaNegocioException("horaInicio", "La zona ya está reservada en ese horario");
        }

        Reserva reserva = new Reserva();
        reserva.setCodigo(String.format("RV-%06d", reservas.siguienteCodigo()));
        reserva.setZona(zona);
        reserva.setUnidad(unidad);
        reserva.setReservadaPor(usuario.getUsername());
        reserva.setFecha(fecha);
        reserva.setHoraInicio(inicio);
        reserva.setHoraFin(fin);
        reserva.setTarifa(zona.getTarifa());
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        reserva.setCreadaEn(Instant.now(clock));
        reservas.save(reserva);
        auditoria.save(RegistroAuditoria.de(usuario.getUsername(), RegistroAuditoria.RESERVA_CREADA,
                reserva.getCodigo() + " " + zona.getNombre() + " " + fecha + " " + inicio + "-" + fin,
                Instant.now(clock)));
        return reserva;
    }

    /** Regla de negocio 24: faltan 24 horas o mas para el inicio. */
    boolean puedeCancelar(Reserva reserva) {
        return !LocalDateTime.now(clock).isAfter(reserva.inicio().minus(ANTICIPACION_MINIMA));
    }

    /** RF-21: tramos de la zona sin reserva confirmada en un dia. */
    List<Franja> franjasLibres(ZonaComun zona, LocalDate fecha) {
        List<Franja> libres = new ArrayList<>();
        LocalTime cursor = zona.getHoraApertura();
        for (Reserva r : reservas.findByZonaIdAndFechaAndEstadoOrderByHoraInicioAsc(zona.getId(), fecha,
                EstadoReserva.CONFIRMADA)) {
            if (r.getHoraInicio().isAfter(cursor)) {
                libres.add(new Franja(cursor, r.getHoraInicio()));
            }
            if (r.getHoraFin().isAfter(cursor)) {
                cursor = r.getHoraFin();
            }
        }
        if (cursor.isBefore(zona.getHoraCierre())) {
            libres.add(new Franja(cursor, zona.getHoraCierre()));
        }
        return libres;
    }

    // --------------------------------------------------------------- apoyo

    private List<Vinculo> misVinculosDe(UsuarioDetalle usuario) {
        return vinculos.activosDeUsuario(usuario.getId(), LocalDate.now(clock));
    }

    private List<Long> misUnidadIds(UsuarioDetalle usuario) {
        return misVinculosDe(usuario).stream().map(v -> v.getUnidad().getId()).distinct().toList();
    }

    /** Una reserva solo la ven y la manejan quienes tienen vinculo con su unidad. */
    private Reserva propia(Long id, UsuarioDetalle usuario) {
        Reserva reserva = reservas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!misUnidadIds(usuario).contains(reserva.getUnidad().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return reserva;
    }

    private void cargarOpciones(UsuarioDetalle usuario, Model modelo) {
        modelo.addAttribute("zonas", zonas.findAllByOrderByNombreAsc());
        modelo.addAttribute("unidades", misVinculosDe(usuario).stream().map(Vinculo::getUnidad).distinct().toList());
    }

    private ResponseEntity<byte[]> pdf(Reserva reserva, boolean cancelacion, String nombre) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + nombre + ".pdf\"")
                .body(ComprobantePdf.generar(reserva, cancelacion, formato));
    }
}
