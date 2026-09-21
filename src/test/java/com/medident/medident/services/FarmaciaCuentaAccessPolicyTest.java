package com.medident.medident.services;

import com.medident.medident.model.Usuario;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    void enfermeriaPuedeUsarTodosLosOrigenesExceptoFarmaciaGeneral() {
        Usuario enfermeria = usuario("ENFERMERIA");

        assertThat(FarmaciaCuentaAccessPolicy.validarYNormalizarOrigenCuenta(enfermeria, null))
                .isEqualTo("ENFERMERIA");
        assertThat(FarmaciaCuentaAccessPolicy.validarYNormalizarOrigenCuenta(enfermeria, "ENFERMERIA"))
                .isEqualTo("ENFERMERIA");
        assertThat(FarmaciaCuentaAccessPolicy.validarYNormalizarOrigenCuenta(enfermeria, "EXTERNA"))
                .isEqualTo("EXTERNA");
        assertThat(FarmaciaCuentaAccessPolicy.validarYNormalizarOrigenCuenta(enfermeria, "SALA_OPERACIONES"))
                .isEqualTo("SALA_OPERACIONES");
        assertThat(FarmaciaCuentaAccessPolicy.validarYNormalizarOrigenCuenta(enfermeria, "USO_PACIENTE_INTERNO"))
                .isEqualTo("USO_PACIENTE_INTERNO");
        assertThat(FarmaciaCuentaAccessPolicy.validarYNormalizarOrigenCuenta(enfermeria, "CARRITO_ROJO"))
                .isEqualTo("CARRITO_ROJO");

        assertThatThrownBy(() -> FarmaciaCuentaAccessPolicy
                .validarYNormalizarOrigenCuenta(enfermeria, "INTERNA"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ADMIN o SECRETARIA");
    }

    @Test
    void adminYSecretariaPuedenUsarFarmaciaGeneral() {
        assertThat(FarmaciaCuentaAccessPolicy
                .validarYNormalizarOrigenCuenta(usuario("ADMIN"), "INTERNA"))
                .isEqualTo("INTERNA");
        assertThat(FarmaciaCuentaAccessPolicy
                .validarYNormalizarOrigenCuenta(usuario("SECRETARIA"), "FARMACIA_INTERNA"))
                .isEqualTo("INTERNA");
    }

    @Test
    void gmYEmergenciaOcultanFarmaciaGeneralSegunLaPoliticaDeRol() throws Exception {
        String gm = com.medident.medident.TemplateSource.read(Path.of(
                "src/main/resources/templates/gastos-medicos/habitaciones/detalle.html"));
        String emergencia = com.medident.medident.TemplateSource.read(Path.of(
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
