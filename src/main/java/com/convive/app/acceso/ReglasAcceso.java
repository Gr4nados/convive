package com.convive.app.acceso;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpMethod;

/**
 * Fuente unica de los permisos por rol (seccion 2 de las especificaciones de los sprints 1 y 2).
 * Con esta misma lista se arma el menu (RF-05) y se protegen las paginas en el servidor (RNF-02).
 * El orden importa: la primera regla que coincide con la direccion es la que se aplica.
 */
public final class ReglasAcceso {

    /**
     * @param metodo      metodo HTTP al que aplica, o null si aplica a todos
     * @param patrones    direcciones protegidas
     * @param roles       roles que pueden entrar
     * @param menuTexto   texto en el menu, o null si no aparece en el menu
     * @param menuUrl     direccion a la que lleva la opcion del menu
     * @param menuIcono   nombre del icono de Bootstrap Icons (sin el prefijo "bi-")
     */
    public record Regla(HttpMethod metodo, String[] patrones, Set<Rol> roles, String menuTexto, String menuUrl,
            String menuIcono) {
    }

    private static final Set<Rol> SOLO_ADMINISTRADOR = EnumSet.of(Rol.ADMINISTRADOR);

    /** Roles que consultan el listado de unidades (solo lectura). */
    private static final Set<Rol> CONSULTA_UNIDADES = EnumSet.of(
            Rol.ADMINISTRADOR, Rol.CONTADOR, Rol.VIGILANTE, Rol.CONSEJO, Rol.REVISOR_FISCAL);

    /** D-01: el Propietario puede hacer todo lo que hace un Residente. */
    private static final Set<Rol> MIS_UNIDADES = EnumSet.of(Rol.PROPIETARIO, Rol.RESIDENTE);

    private static final Set<Rol> CONSULTA_ZONAS = EnumSet.of(Rol.ADMINISTRADOR, Rol.REVISOR_FISCAL);

    private static final Set<Rol> SOLO_CONTADOR = EnumSet.of(Rol.CONTADOR);

    private static final Set<Rol> SOLO_PROPIETARIO = EnumSet.of(Rol.PROPIETARIO);

    private static final Set<Rol> SOLO_CONSEJO = EnumSet.of(Rol.CONSEJO);

    private static final Set<Rol> SOLO_REVISOR = EnumSet.of(Rol.REVISOR_FISCAL);

    private static final Set<Rol> SOLO_VIGILANTE = EnumSet.of(Rol.VIGILANTE);

    private static final Set<Rol> REPORTE_CARTERA = EnumSet.of(Rol.CONTADOR, Rol.CONSEJO, Rol.REVISOR_FISCAL);

    private static final Set<Rol> CONSULTA_PQRS = EnumSet.of(Rol.ADMINISTRADOR, Rol.CONSEJO);

    public static final List<Regla> REGLAS = List.of(
            new Regla(null, new String[] {"/usuarios", "/usuarios/**"}, SOLO_ADMINISTRADOR,
                    "Usuarios", "/usuarios", "people"),
            new Regla(HttpMethod.GET, new String[] {"/unidades"}, CONSULTA_UNIDADES,
                    "Unidades", "/unidades", "buildings"),
            new Regla(null, new String[] {"/unidades", "/unidades/**"}, SOLO_ADMINISTRADOR, null, null, null),
            new Regla(HttpMethod.GET, new String[] {"/mis-unidades"}, MIS_UNIDADES,
                    "Mis unidades", "/mis-unidades", "house-door"),
            // Sprint 2 · HU-09: estado de cuenta y recibos del propietario
            new Regla(null, new String[] {"/mi-cuenta", "/mi-cuenta/**"}, SOLO_PROPIETARIO,
                    "Estado de cuenta", "/mi-cuenta", "wallet2"),
            // Sprint 2 · HU-10 y HU-11: reservas del residente (y del propietario, D-01)
            new Regla(null, new String[] {"/reservas", "/reservas/**"}, MIS_UNIDADES,
                    "Reservas", "/reservas", "calendar-check"),
            // Sprint 2 · HU-07: generacion de cuotas
            new Regla(null, new String[] {"/cuotas", "/cuotas/**"}, SOLO_CONTADOR,
                    "Cuotas", "/cuotas", "receipt"),
            // Sprint 2 · HU-08: pagos y recibos
            new Regla(null, new String[] {"/pagos", "/pagos/**"}, SOLO_CONTADOR,
                    "Pagos", "/pagos", "cash-coin"),
            // Sprint 3 · HU-12: tasa y calculo de mora
            new Regla(null, new String[] {"/configuracion", "/configuracion/**"}, SOLO_ADMINISTRADOR,
                    "Tasa de mora", "/configuracion", "percent"),
            new Regla(null, new String[] {"/mora", "/mora/**"}, SOLO_CONTADOR,
                    "Mora", "/mora", "hourglass-split"),
            // Sprint 3 · HU-13: condonacion de intereses
            new Regla(null, new String[] {"/condonaciones", "/condonaciones/**"}, SOLO_CONSEJO,
                    "Condonaciones", "/condonaciones", "patch-check"),
            // Sprint 3 · HU-18: reporte de cartera y auditoria
            new Regla(null, new String[] {"/cartera", "/cartera/**"}, REPORTE_CARTERA,
                    "Cartera", "/cartera", "bar-chart-line"),
            new Regla(null, new String[] {"/auditoria", "/auditoria/**"}, SOLO_REVISOR,
                    "Auditoría", "/auditoria", "journal-text"),
            // Sprint 3 · HU-14: visitantes con QR
            new Regla(null, new String[] {"/visitantes", "/visitantes/**"}, MIS_UNIDADES,
                    "Visitantes", "/visitantes", "qr-code"),
            // Sprint 3 · HU-15 y HU-16: porteria y paquetes
            new Regla(null, new String[] {"/porteria", "/porteria/**"}, SOLO_VIGILANTE,
                    "Portería", "/porteria", "door-open"),
            new Regla(null, new String[] {"/paquetes", "/paquetes/**"}, SOLO_VIGILANTE,
                    "Paquetes", "/paquetes", "box-seam"),
            // Sprint 3 · HU-17: PQRS
            new Regla(null, new String[] {"/pqrs", "/pqrs/**"}, MIS_UNIDADES,
                    "PQRS", "/pqrs", "chat-left-text"),
            new Regla(HttpMethod.GET, new String[] {"/gestion-pqrs"}, CONSULTA_PQRS,
                    "Gestión de PQRS", "/gestion-pqrs", "inbox"),
            new Regla(null, new String[] {"/gestion-pqrs", "/gestion-pqrs/**"}, SOLO_ADMINISTRADOR,
                    null, null, null),
            new Regla(HttpMethod.GET, new String[] {"/zonas"}, CONSULTA_ZONAS,
                    "Zonas comunes", "/zonas", "geo-alt"),
            new Regla(null, new String[] {"/zonas", "/zonas/**"}, SOLO_ADMINISTRADOR, null, null, null));

    private ReglasAcceso() {
    }

    /** RF-05: el menu de un rol tiene solo las opciones que ese rol puede abrir. */
    public static List<OpcionMenu> menuPara(Rol rol) {
        List<OpcionMenu> menu = new ArrayList<>();
        for (Regla regla : REGLAS) {
            if (regla.menuTexto() != null && regla.roles().contains(rol)) {
                menu.add(new OpcionMenu(regla.menuTexto(), regla.menuUrl(), regla.menuIcono()));
            }
        }
        return menu;
    }
}
