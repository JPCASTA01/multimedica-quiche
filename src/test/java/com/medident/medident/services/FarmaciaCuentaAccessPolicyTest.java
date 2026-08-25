package com.medident.medident.services;

import com.medident.medident.model.Usuario;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FarmaciaCuentaAccessPolicyTest {

    @Test
    void soloAdminYSecretariaPuedenUsarFarmaciaGeneralEnCuentas() {
        assertThat(FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(usuario("ADMIN"))).isTrue();
        assertThat(FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(usuario("SECRETARIA"))).isTrue();

        assertThat(FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(usuario("FARMACIA"))).isFalse();
        assertThat(FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(usuario("ENFERMERIA"))).isFalse();
        assertThat(FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(usuario("RECEPCION"))).isFalse();
        assertThat(FarmaciaCuentaAccessPolicy.puedeUsarFarmaciaGeneral(null)).isFalse();
    }

    @Test
    void gmYEmergenciaOcultanFarmaciaGeneralSegunLaPoliticaDeRol() throws Exception {
        String gm = Files.readString(Path.of(
                "src/main/resources/templates/gastos-medicos/habitaciones/detalle.html"));
        String emergencia = Files.readString(Path.of(
                "src/main/resources/templates/emergencia/habitacion.html"));

        assertThat(gm).contains(
                "value=\"INTERNA\" th:if=\"${puedeUsarFarmaciaGeneral}\"",
                "th:value=\"${puedeUsarFarmaciaGeneral} ? 'INTERNA' : 'ENFERMERIA'\"");
        assertThat(emergencia).contains(
                "value=\"INTERNA\" th:if=\"${puedeUsarFarmaciaGeneral}\"");
        assertThat(gm).contains("allowedOrigens: Array.from(");
        assertThat(emergencia).contains("allowedOrigens: Array.from(");
    }

    private Usuario usuario(String rol) {
        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        return usuario;
    }
}
