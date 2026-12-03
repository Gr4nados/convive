package com.convive.app.acceso;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.convive.app.cartera.CuotaRepository;

@Controller
public class LoginController {

    private final CuotaRepository cuotas;
    private final Clock clock;

    public LoginController(CuotaRepository cuotas, Clock clock) {
        this.cuotas = cuotas;
        this.clock = clock;
    }

    /** RF-01 y RF-02: el formulario muestra un mensaje generico si el ingreso falla. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Raiz: pagina de presentacion sin sesion; con sesion, el inicio. Inicio: tarjetas de acceso segun el rol y, para el Contador, el resumen de la cartera (RNF-13). */
    @GetMapping("/")
    @Transactional(readOnly = true)
    public String inicio(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        if (usuario == null) {
            return "landing";
        }
        if (usuario.getRol() == Rol.CONTADOR) {
            modelo.addAttribute("saldoCartera", cuotas.saldoTotal());
            modelo.addAttribute("cuotasVencidas", cuotas.contarVencidas(LocalDate.now(clock)));
        }
        return "inicio";
    }
}
