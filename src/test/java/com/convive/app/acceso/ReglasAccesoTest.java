package com.convive.app.acceso;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** RF-05: el menu de cada rol tiene solo las opciones de ese rol. */
class ReglasAccesoTest {

    private static List<String> textos(Rol rol) {
        return ReglasAcceso.menuPara(rol).stream().map(OpcionMenu::texto).toList();
    }

    @Test
    void administradorVeUsuariosUnidadesYZonas() {
        assertThat(textos(Rol.ADMINISTRADOR)).containsExactly("Usuarios", "Unidades", "Tasa de mora", "Gestión de PQRS", "Zonas comunes");
    }

    // Sprint 2: HU-09, HU-10 y HU-11
    @Test
    void propietarioVeSusUnidadesSuEstadoDeCuentaYLasReservas() {
        assertThat(textos(Rol.PROPIETARIO)).containsExactly("Mis unidades", "Estado de cuenta", "Reservas", "Visitantes", "PQRS");
    }

    @Test
    void residenteVeSusUnidadesYLasReservas() {
        assertThat(textos(Rol.RESIDENTE)).containsExactly("Mis unidades", "Reservas", "Visitantes", "PQRS");
    }

    // Sprint 2: HU-07 y HU-08
    @Test
    void contadorConsultaUnidadesYGestionaCuotasYPagos() {
        assertThat(textos(Rol.CONTADOR)).containsExactly("Unidades", "Cuotas", "Pagos", "Mora", "Cartera");
    }

    @Test
    void vigilanteYConsejoVenSusOpciones() {
        assertThat(textos(Rol.VIGILANTE)).containsExactly("Unidades", "Portería", "Paquetes");
        assertThat(textos(Rol.CONSEJO)).containsExactly("Unidades", "Condonaciones", "Cartera", "Gestión de PQRS");
    }

    @Test
    void revisorFiscalVeCarteraAuditoriaYZonas() {
        assertThat(textos(Rol.REVISOR_FISCAL)).containsExactly("Unidades", "Cartera", "Auditoría", "Zonas comunes");
    }

    @Test
    void soloElContadorVeCuotasYPagos() {
        for (Rol rol : Rol.values()) {
            if (rol != Rol.CONTADOR) {
                assertThat(textos(rol)).doesNotContain("Cuotas", "Pagos");
            }
        }
    }

    @Test
    void soloElPropietarioVeElEstadoDeCuenta() {
        for (Rol rol : Rol.values()) {
            if (rol != Rol.PROPIETARIO) {
                assertThat(textos(rol)).doesNotContain("Estado de cuenta");
            }
        }
    }

    @Test
    void soloElAdministradorVeLaGestionDeUsuarios() {
        for (Rol rol : Rol.values()) {
            if (rol != Rol.ADMINISTRADOR) {
                assertThat(textos(rol)).doesNotContain("Usuarios");
            }
        }
    }
}
