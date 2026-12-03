package com.convive.app.unidades;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.convive.app.acceso.UsuarioDetalle;

/** Propietarios y residentes consultan las unidades con las que tienen un vinculo activo. */
@Controller
@Transactional(readOnly = true)
public class MisUnidadesController {

    private final VinculoRepository vinculos;
    private final Clock clock;

    public MisUnidadesController(VinculoRepository vinculos, Clock clock) {
        this.vinculos = vinculos;
        this.clock = clock;
    }

    @GetMapping("/mis-unidades")
    public String misUnidades(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        LocalDate hoy = LocalDate.now(clock);
        modelo.addAttribute("vinculos", vinculos.activosDeUsuario(usuario.getId(), hoy));
        modelo.addAttribute("hoy", hoy);
        return "unidades/mis-unidades";
    }
}
