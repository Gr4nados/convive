package com.convive.app.acceso;

import jakarta.validation.constraints.NotBlank;

/** Formulario con la contrasena temporal que el Administrador le asigna a un usuario (HU-19). */
public class ContrasenaForm {

    @NotBlank(message = "La contraseña es obligatoria")
    private String contrasena;

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
}
