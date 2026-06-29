package com.medident.medident.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ModuloSistemaHierarchyTest {

    @Test
    void reconocePadresEHijosJerarquicos() {
        assertThat(ModuloSistema.INVENTARIO_GENERAL.esModuloPadre()).isTrue();
        assertThat(ModuloSistema.CONTABILIDAD.esModuloPadre()).isTrue();
        assertThat(ModuloSistema.CERTIFICACIONES.esModuloPadre()).isTrue();
        assertThat(ModuloSistema.GENERAL.esModuloPadre()).isTrue();

        assertThat(ModuloSistema.CONT_NOMINA.esSubmodulo()).isTrue();
        assertThat(ModuloSistema.CERT_BUENA_SALUD.esSubmodulo()).isTrue();
        assertThat(ModuloSistema.RECETAS.esSubmodulo()).isTrue();
        assertThat(ModuloSistema.GENERAL_BACKUP.esSubmodulo()).isTrue();
    }

    @Test
    void exponePadreYSubmodulosPorGrupo() {
        assertThat(ModuloSistema.CONT_NOMINA.getPadre()).isEqualTo(ModuloSistema.CONTABILIDAD);
        assertThat(ModuloSistema.RECETAS.getPadre()).isEqualTo(ModuloSistema.CERTIFICACIONES);
        assertThat(ModuloSistema.CLINICAS.getPadre()).isEqualTo(ModuloSistema.GENERAL);

        assertThat(ModuloSistema.submodulosDe(ModuloSistema.CONTABILIDAD))
                .containsExactly(
                        ModuloSistema.CONT_HONORARIOS_MEDICOS,
                        ModuloSistema.CONT_NOMINA,
                        ModuloSistema.CONT_REPORTE_MENSUAL,
                        ModuloSistema.CONT_REPORTE_GASTOS_INTERNOS,
                        ModuloSistema.CONT_REPORTE_INSUMOS_FARMACIA
                );

        assertThat(ModuloSistema.submodulosDe(ModuloSistema.GENERAL))
                .contains(
                        ModuloSistema.CLINICAS,
                        ModuloSistema.PROVEEDORES,
                        ModuloSistema.GENERAL_DOCTORES,
                        ModuloSistema.GENERAL_PERSONAL,
                        ModuloSistema.GENERAL_REGISTRO_ACTIVIDAD,
                        ModuloSistema.GENERAL_AUDITORIA,
                        ModuloSistema.GENERAL_BACKUP
                );
    }

    @Test
    void separaModulosPrincipalesDeSubmodulosParaUiYModuloInicial() {
        assertThat(ModuloSistema.modulosPrincipales())
                .contains(
                        ModuloSistema.PACIENTES,
                        ModuloSistema.CONTABILIDAD,
                        ModuloSistema.CERTIFICACIONES,
                        ModuloSistema.GENERAL
                )
                .doesNotContain(
                        ModuloSistema.CONT_NOMINA,
                        ModuloSistema.RECETAS,
                        ModuloSistema.CLINICAS
                );

        assertThat(ModuloSistema.modulosInicialesPermitidos())
                .contains(ModuloSistema.CONTABILIDAD, ModuloSistema.GENERAL)
                .doesNotContain(ModuloSistema.CONT_NOMINA, ModuloSistema.RECETAS, ModuloSistema.CLINICAS);

        assertThat(ModuloSistema.INVENTARIO_GENERAL.requiereAlMenosUnSubmodulo()).isTrue();
        assertThat(ModuloSistema.CONTABILIDAD.requiereAlMenosUnSubmodulo()).isFalse();
    }
}
