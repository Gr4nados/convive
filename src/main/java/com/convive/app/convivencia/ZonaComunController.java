package com.convive.app.convivencia;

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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.comun.ReglaNegocioException;

import jakarta.validation.Valid;

/** HU-06. El listado lo ven Administrador y Revisor fiscal; el resto es del Administrador. */
@Controller
@RequestMapping("/zonas")
@Transactional
public class ZonaComunController {

    private final ZonaComunRepository zonas;

    public ZonaComunController(ZonaComunRepository zonas) {
        this.zonas = zonas;
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("zonas", zonas.findAllByOrderByNombreAsc());
        return "zonas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model modelo) {
        modelo.addAttribute("zonaForm", new ZonaComunForm());
        modelo.addAttribute("zonaId", null);
        return "zonas/form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("zonaForm") ZonaComunForm formulario, BindingResult resultado,
            Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                guardar(new ZonaComun(), formulario, null);
                mensajes.addFlashAttribute("exito", "Zona común registrada");
                return "redirect:/zonas";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("zonaId", null);
        return "zonas/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model modelo) {
        ZonaComun zona = obtener(id);
        ZonaComunForm formulario = new ZonaComunForm();
        formulario.setNombre(zona.getNombre());
        formulario.setHoraApertura(zona.getHoraApertura());
        formulario.setHoraCierre(zona.getHoraCierre());
        formulario.setAforo(zona.getAforo());
        formulario.setDuracionMaximaMin(zona.getDuracionMaximaMin());
        formulario.setTarifa(zona.getTarifa());
        modelo.addAttribute("zonaForm", formulario);
        modelo.addAttribute("zonaId", id);
        return "zonas/form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("zonaForm") ZonaComunForm formulario,
            BindingResult resultado, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                guardar(obtener(id), formulario, id);
                mensajes.addFlashAttribute("exito", "Zona común actualizada");
                return "redirect:/zonas";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("zonaId", id);
        return "zonas/form";
    }

    private ZonaComun obtener(Long id) {
        return zonas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** RF-11 y RF-12: guarda el horario, el aforo, la duracion maxima y, si la hay, la tarifa. */
    private ZonaComun guardar(ZonaComun zona, ZonaComunForm formulario, Long excluirId) {
        String nombre = formulario.getNombre().trim();
        boolean ocupado = zonas.findByNombreIgnoreCase(nombre)
                .filter(otra -> !otra.getId().equals(excluirId)).isPresent();
        if (ocupado) {
            throw new ReglaNegocioException("nombre", "Ya existe una zona común con ese nombre");
        }
        if (!formulario.getHoraApertura().isBefore(formulario.getHoraCierre())) {
            throw new ReglaNegocioException("horaCierre", "La hora de cierre debe ser posterior a la de apertura");
        }
        zona.setNombre(nombre);
        zona.setHoraApertura(formulario.getHoraApertura());
        zona.setHoraCierre(formulario.getHoraCierre());
        zona.setAforo(formulario.getAforo());
        zona.setDuracionMaximaMin(formulario.getDuracionMaximaMin());
        zona.setTarifa(formulario.getTarifa());
        return zonas.save(zona);
    }
}
