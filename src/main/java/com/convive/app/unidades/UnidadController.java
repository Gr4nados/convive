package com.convive.app.unidades;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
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

import com.convive.app.acceso.Rol;
import com.convive.app.acceso.Usuario;
import com.convive.app.acceso.UsuarioRepository;
import com.convive.app.comun.ReglaNegocioException;

import jakarta.validation.Valid;

/**
 * HU-04 y HU-05. El listado lo ven varios roles (solo lectura); todo lo demas es del Administrador.
 * Los permisos estan en ReglasAcceso.
 */
@Controller
@RequestMapping("/unidades")
@Transactional
public class UnidadController {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final UnidadRepository unidades;
    private final VinculoRepository vinculos;
    private final UsuarioRepository usuarios;
    private final Clock clock;

    public UnidadController(UnidadRepository unidades, VinculoRepository vinculos,
            UsuarioRepository usuarios, Clock clock) {
        this.unidades = unidades;
        this.vinculos = vinculos;
        this.usuarios = usuarios;
        this.clock = clock;
    }

    /** Una fila del listado: la unidad y los nombres de sus propietarios activos. */
    public record FilaUnidad(Unidad unidad, List<String> propietarios) {
        public boolean sinPropietario() {
            return propietarios.isEmpty();
        }
    }

    @GetMapping
    public String lista(Model modelo) {
        LocalDate hoy = LocalDate.now(clock);
        Map<Long, List<String>> propietarios = new HashMap<>();
        for (Vinculo vinculo : vinculos.activosPorTipo(TipoVinculo.PROPIETARIO, hoy)) {
            propietarios.computeIfAbsent(vinculo.getUnidad().getId(), id -> new ArrayList<>())
                    .add(vinculo.getUsuario().getNombre());
        }
        List<FilaUnidad> filas = unidades.findAllByOrderByTorreAscNumeroAsc().stream()
                .map(unidad -> new FilaUnidad(unidad, propietarios.getOrDefault(unidad.getId(), List.of())))
                .toList();
        modelo.addAttribute("filas", filas);
        return "unidades/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model modelo) {
        modelo.addAttribute("unidadForm", new UnidadForm());
        modelo.addAttribute("unidadId", null);
        return "unidades/form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("unidadForm") UnidadForm formulario, BindingResult resultado,
            Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                Unidad unidad = registrar(formulario);
                mensajes.addFlashAttribute("exito", "Unidad registrada");
                return "redirect:/unidades/" + unidad.getId();
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("unidadId", null);
        return "unidades/form";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model modelo) {
        VinculoForm formulario = new VinculoForm();
        formulario.setDesde(LocalDate.now(clock));
        formulario.setTipo(TipoVinculo.PROPIETARIO);
        cargarDetalle(modelo, id, formulario);
        return "unidades/detalle";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model modelo) {
        Unidad unidad = obtener(id);
        UnidadForm formulario = new UnidadForm();
        formulario.setTorre(unidad.getTorre());
        formulario.setNumero(unidad.getNumero());
        formulario.setCoeficiente(unidad.getCoeficiente());
        modelo.addAttribute("unidadForm", formulario);
        modelo.addAttribute("unidadId", id);
        return "unidades/form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("unidadForm") UnidadForm formulario,
            BindingResult resultado, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                actualizarUnidad(id, formulario);
                mensajes.addFlashAttribute("exito", "Unidad actualizada");
                return "redirect:/unidades/" + id;
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("unidadId", id);
        return "unidades/form";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam boolean activa,
            RedirectAttributes mensajes) {
        Unidad unidad = obtener(id);
        unidad.setActiva(activa); // D-08: las unidades no se borran, se desactivan
        unidades.save(unidad);
        mensajes.addFlashAttribute("exito", activa ? "Unidad activada" : "Unidad desactivada");
        return "redirect:/unidades/" + id;
    }

    @PostMapping("/{id}/vinculos")
    public String asociar(@PathVariable Long id, @Valid @ModelAttribute("vinculoForm") VinculoForm formulario,
            BindingResult resultado, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                asociar(id, formulario);
                mensajes.addFlashAttribute("exito", "Persona asociada a la unidad");
                return "redirect:/unidades/" + id;
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        cargarDetalle(modelo, id, formulario);
        return "unidades/detalle";
    }

    @PostMapping("/{id}/vinculos/{vinculoId}/finalizar")
    public String finalizar(@PathVariable Long id, @PathVariable Long vinculoId, RedirectAttributes mensajes) {
        Vinculo vinculo = vinculos.findById(vinculoId)
                .filter(v -> v.getUnidad().getId().equals(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        LocalDate hoy = LocalDate.now(clock);
        // Termina el vinculo hoy, o en su fecha de inicio si esta es posterior.
        vinculo.setHasta(vinculo.getDesde().isAfter(hoy) ? vinculo.getDesde() : hoy);
        vinculos.save(vinculo);
        mensajes.addFlashAttribute("exito", "Vínculo finalizado");
        return "redirect:/unidades/" + id;
    }

    private void cargarDetalle(Model modelo, Long id, VinculoForm formulario) {
        LocalDate hoy = LocalDate.now(clock);
        modelo.addAttribute("unidad", obtener(id));
        modelo.addAttribute("vinculos", vinculos.findByUnidadIdOrderByDesdeDesc(id));
        // RF-10: la unidad solo puede recibir cuotas si tiene un propietario activo.
        modelo.addAttribute("tienePropietario", vinculos.contarActivos(id, TipoVinculo.PROPIETARIO, hoy) > 0);
        modelo.addAttribute("candidatos", usuarios.findByActivoTrueAndRolInOrderByNombreAsc(
                EnumSet.of(Rol.PROPIETARIO, Rol.RESIDENTE)));
        modelo.addAttribute("tipos", TipoVinculo.values());
        modelo.addAttribute("hoy", hoy);
        modelo.addAttribute("vinculoForm", formulario);
    }

    private Unidad obtener(Long id) {
        return unidades.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** RF-07 y RF-08: guarda la unidad si su coeficiente cabe dentro del 100 %. */
    private Unidad registrar(UnidadForm formulario) {
        String torre = formulario.getTorre().trim();
        String numero = formulario.getNumero().trim();
        validarUnicidad(torre, numero, null);
        validarCoeficiente(formulario.getCoeficiente(), null);

        Unidad unidad = new Unidad();
        unidad.setTorre(torre);
        unidad.setNumero(numero);
        unidad.setCoeficiente(formulario.getCoeficiente());
        return unidades.save(unidad);
    }

    private Unidad actualizarUnidad(Long id, UnidadForm formulario) {
        Unidad unidad = obtener(id);
        String torre = formulario.getTorre().trim();
        String numero = formulario.getNumero().trim();
        validarUnicidad(torre, numero, id);
        validarCoeficiente(formulario.getCoeficiente(), id);

        unidad.setTorre(torre);
        unidad.setNumero(numero);
        unidad.setCoeficiente(formulario.getCoeficiente());
        return unidades.save(unidad);
    }

    /** RF-09: asocia un propietario o un residente a la unidad, con su fecha de inicio. */
    private Vinculo asociar(Long unidadId, VinculoForm formulario) {
        Unidad unidad = obtener(unidadId);
        Usuario usuario = usuarios.findById(formulario.getUsuarioId())
                .orElseThrow(() -> new ReglaNegocioException("usuarioId", "La persona elegida no existe"));
        if (!usuario.isActivo()) {
            throw new ReglaNegocioException("usuarioId", "La cuenta de esa persona está desactivada");
        }
        TipoVinculo tipo = formulario.getTipo();
        if (tipo == TipoVinculo.PROPIETARIO && usuario.getRol() != Rol.PROPIETARIO) {
            throw new ReglaNegocioException("usuarioId",
                    "Para ser propietario de una unidad, la persona debe tener el rol Propietario");
        }
        if (tipo == TipoVinculo.RESIDENTE
                && usuario.getRol() != Rol.PROPIETARIO && usuario.getRol() != Rol.RESIDENTE) {
            throw new ReglaNegocioException("usuarioId",
                    "Para ser residente de una unidad, la persona debe tener el rol Propietario o Residente");
        }
        LocalDate hoy = LocalDate.now(clock);
        if (vinculos.contarActivosDeUsuario(unidadId, usuario.getId(), tipo, hoy) > 0) {
            throw new ReglaNegocioException("usuarioId", "Esa persona ya tiene ese vínculo activo con la unidad");
        }

        Vinculo vinculo = new Vinculo();
        vinculo.setUnidad(unidad);
        vinculo.setUsuario(usuario);
        vinculo.setTipo(tipo);
        vinculo.setDesde(formulario.getDesde());
        return vinculos.save(vinculo);
    }

    private void validarUnicidad(String torre, String numero, Long excluirId) {
        boolean ocupada = unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase(torre, numero)
                .filter(otra -> !otra.getId().equals(excluirId)).isPresent();
        if (ocupada) {
            throw new ReglaNegocioException("numero", "Ya existe una unidad con esa torre y ese número");
        }
    }

    /** RF-08: la suma de los coeficientes de todas las unidades no puede superar el 100 %. */
    private void validarCoeficiente(BigDecimal nuevo, Long excluirId) {
        BigDecimal otros = excluirId == null ? unidades.sumaCoeficientes() : unidades.sumaCoeficientesExcepto(excluirId);
        if (otros == null) {
            otros = BigDecimal.ZERO;
        }
        if (otros.add(nuevo).compareTo(CIEN) > 0) {
            BigDecimal disponible = CIEN.subtract(otros);
            throw new ReglaNegocioException("coeficiente",
                    "La suma de los coeficientes no puede superar el 100 %. Disponible: "
                            + disponible.stripTrailingZeros().toPlainString() + " %");
        }
    }
}
