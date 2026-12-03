package com.convive.app.acceso;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import com.convive.app.comun.ReglaNegocioException;

import jakarta.validation.Valid;

/** HU-02: pantallas del Administrador para crear, editar y desactivar usuarios (RF-03, RF-04, RNF-01, RNF-05). */
@Controller
@RequestMapping("/usuarios")
@Transactional
public class UsuarioController {

    private final UsuarioRepository usuarios;
    private final RegistroAuditoriaRepository auditoria;
    private final PasswordEncoder codificador;
    private final Clock clock;

    public UsuarioController(UsuarioRepository usuarios, RegistroAuditoriaRepository auditoria,
            PasswordEncoder codificador, Clock clock) {
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.codificador = codificador;
        this.clock = clock;
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("usuarios", usuarios.findAllByOrderByNombreAsc());
        modelo.addAttribute("ahora", Instant.now(clock));
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model modelo) {
        prepararFormulario(modelo, new UsuarioForm(), null);
        return "usuarios/form";
    }

    /** RF-03: crea el usuario con exactamente un rol y la contrasena cifrada. */
    @PostMapping
    public String crear(@Valid @ModelAttribute("usuarioForm") UsuarioForm formulario,
            BindingResult resultado, Principal principal, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                String correo = normalizar(formulario.getCorreo());
                if (usuarios.existsByCorreoIgnoreCase(correo)) {
                    throw new ReglaNegocioException("correo", "Ya existe un usuario con ese correo");
                }
                validarContrasena(formulario.getContrasena(), true);

                Usuario usuario = new Usuario();
                usuario.setNombre(formulario.getNombre().trim());
                usuario.setCorreo(correo);
                usuario.setRol(formulario.getRol());
                usuario.setContrasenaHash(codificador.encode(formulario.getContrasena()));
                usuario.setActivo(true);
                usuario.setCreadoEn(Instant.now(clock));
                usuarios.save(usuario);
                auditar(principal, RegistroAuditoria.USUARIO_CREADO, correo + " (" + usuario.getRol() + ")");

                mensajes.addFlashAttribute("exito", "Usuario creado");
                return "redirect:/usuarios";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("roles", Rol.values());
        modelo.addAttribute("usuarioId", null);
        return "usuarios/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model modelo) {
        Usuario usuario = obtener(id);
        UsuarioForm formulario = new UsuarioForm();
        formulario.setNombre(usuario.getNombre());
        formulario.setCorreo(usuario.getCorreo());
        formulario.setRol(usuario.getRol());
        prepararFormulario(modelo, formulario, id);
        return "usuarios/form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
            @Valid @ModelAttribute("usuarioForm") UsuarioForm formulario, BindingResult resultado,
            Principal principal, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                Usuario usuario = obtener(id);
                String correo = normalizar(formulario.getCorreo());
                boolean correoOcupado = usuarios.findByCorreoIgnoreCase(correo)
                        .filter(otro -> !otro.getId().equals(id)).isPresent();
                if (correoOcupado) {
                    throw new ReglaNegocioException("correo", "Ya existe un usuario con ese correo");
                }
                if (usuario.getCorreo().equalsIgnoreCase(principal.getName())
                        && formulario.getRol() != usuario.getRol()) {
                    throw new ReglaNegocioException("rol", "No puedes cambiar tu propio rol");
                }
                validarContrasena(formulario.getContrasena(), false);

                usuario.setNombre(formulario.getNombre().trim());
                usuario.setCorreo(correo);
                usuario.setRol(formulario.getRol());
                if (tieneTexto(formulario.getContrasena())) {
                    usuario.setContrasenaHash(codificador.encode(formulario.getContrasena()));
                    usuario.setIntentosFallidos(0);
                    usuario.setBloqueadoHasta(null);
                }
                usuarios.save(usuario);
                auditar(principal, RegistroAuditoria.USUARIO_EDITADO, correo + " (" + usuario.getRol() + ")");

                mensajes.addFlashAttribute("exito", "Usuario actualizado");
                return "redirect:/usuarios";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("roles", Rol.values());
        modelo.addAttribute("usuarioId", id);
        return "usuarios/form";
    }

    /** RF-04: una cuenta desactivada no inicia sesion y conserva su historial. */
    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam boolean activo,
            Principal principal, RedirectAttributes mensajes) {
        Usuario usuario = obtener(id);
        if (!activo && usuario.getCorreo().equalsIgnoreCase(principal.getName())) {
            mensajes.addFlashAttribute("error", "No puedes desactivar tu propia cuenta");
            return "redirect:/usuarios";
        }
        usuario.setActivo(activo);
        usuarios.save(usuario);
        auditar(principal, activo ? RegistroAuditoria.USUARIO_ACTIVADO : RegistroAuditoria.USUARIO_DESACTIVADO,
                usuario.getCorreo());
        mensajes.addFlashAttribute("exito", activo ? "Cuenta activada" : "Cuenta desactivada");
        return "redirect:/usuarios";
    }

    /** RF-41 y regla de negocio 39: el Administrador levanta el bloqueo sin cambiar la contrasena. */
    @PostMapping("/{id}/desbloquear")
    public String desbloquear(@PathVariable Long id, Principal principal, RedirectAttributes mensajes) {
        Usuario usuario = obtener(id);
        if (!usuario.estaBloqueado(Instant.now(clock)) && usuario.getIntentosFallidos() == 0) {
            mensajes.addFlashAttribute("error", "Esa cuenta no está bloqueada");
            return "redirect:/usuarios";
        }
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarios.save(usuario);
        auditar(principal, RegistroAuditoria.USUARIO_DESBLOQUEADO, usuario.getCorreo());
        mensajes.addFlashAttribute("exito", "Cuenta desbloqueada: " + usuario.getNombre() + " ya puede ingresar");
        return "redirect:/usuarios";
    }

    @GetMapping("/{id}/contrasena")
    public String formularioContrasena(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("usuario", obtener(id));
        modelo.addAttribute("contrasenaForm", new ContrasenaForm());
        return "usuarios/contrasena";
    }

    /** RF-42 y regla de negocio 40: nueva contrasena temporal, con la misma politica de D-04. */
    @PostMapping("/{id}/contrasena")
    public String restablecerContrasena(@PathVariable Long id,
            @Valid @ModelAttribute("contrasenaForm") ContrasenaForm formulario, BindingResult resultado,
            Principal principal, Model modelo, RedirectAttributes mensajes) {
        Usuario usuario = obtener(id);
        if (!resultado.hasErrors()) {
            try {
                validarContrasena(formulario.getContrasena(), true);
                usuario.setContrasenaHash(codificador.encode(formulario.getContrasena()));
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(null);
                usuarios.save(usuario);
                // Regla de negocio 40: la contrasena nunca se guarda ni se registra en claro
                auditar(principal, RegistroAuditoria.CONTRASENA_RESTABLECIDA, usuario.getCorreo());
                mensajes.addFlashAttribute("exito", "Contraseña restablecida para " + usuario.getNombre()
                        + ". Entrégasela por un medio seguro.");
                return "redirect:/usuarios";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("usuario", usuario);
        return "usuarios/contrasena";
    }

    /** D-04: minimo 8 caracteres, con letras y numeros. */
    void validarContrasena(String contrasena, boolean obligatoria) {
        if (!tieneTexto(contrasena)) {
            if (obligatoria) {
                throw new ReglaNegocioException("contrasena", "La contraseña es obligatoria");
            }
            return;
        }
        if (!PoliticaAcceso.CONTRASENA_VALIDA.matcher(contrasena).matches()) {
            throw new ReglaNegocioException("contrasena", PoliticaAcceso.MENSAJE_CONTRASENA);
        }
    }

    private Usuario obtener(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void auditar(Principal actor, String accion, String detalle) {
        auditoria.save(RegistroAuditoria.de(actor.getName(), accion, detalle, Instant.now(clock)));
    }

    private void prepararFormulario(Model modelo, UsuarioForm formulario, Long usuarioId) {
        modelo.addAttribute("usuarioForm", formulario);
        modelo.addAttribute("roles", Rol.values());
        modelo.addAttribute("usuarioId", usuarioId);
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean tieneTexto(String texto) {
        return texto != null && !texto.isBlank();
    }
}
