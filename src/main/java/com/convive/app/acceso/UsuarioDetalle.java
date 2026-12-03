package com.convive.app.acceso;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Datos del usuario que Spring Security guarda en la sesion. */
public class UsuarioDetalle implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nombre;
    private final String correo;
    private final String contrasenaHash;
    private final Rol rol;
    private final boolean activo;
    private final boolean bloqueado;

    public UsuarioDetalle(Usuario usuario, boolean bloqueado) {
        this.id = usuario.getId();
        this.nombre = usuario.getNombre();
        this.correo = usuario.getCorreo();
        this.contrasenaHash = usuario.getContrasenaHash();
        this.rol = usuario.getRol();
        this.activo = usuario.isActivo();
        this.bloqueado = bloqueado;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public Rol getRol() { return rol; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(rol.autoridad()));
    }

    @Override
    public String getPassword() { return contrasenaHash; }

    @Override
    public String getUsername() { return correo; }

    /** RF-04: una cuenta desactivada no puede iniciar sesion. */
    @Override
    public boolean isEnabled() { return activo; }

    /** D-05: bloqueo temporal por intentos fallidos. */
    @Override
    public boolean isAccountNonLocked() { return !bloqueado; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }
}
