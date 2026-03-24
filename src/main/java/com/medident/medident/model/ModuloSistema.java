package com.medident.medident.model;

import java.util.List;

public enum ModuloSistema {

    PACIENTES("Pacientes"),

    // Se mantiene CITAS por compatibilidad con BD, seguridad y rutas (/citas/**),
    // pero visualmente ahora se mostrará como "Consultas".
    CITAS("Consultas"),

    CIRUGIAS("Cirugías"),
    FARMACIA("Farmacia"),
    INVENTARIO_GENERAL("Inventario General"),
    HISTORIAL_FINANCIERO("Historial financiero"),
    EMERGENCIA_247("Emergencia 24/7"),
    GASTOS_MEDICOS("Gastos médicos"),
    GENERAL("General"),
    CERTIFICACIONES("Certificaciones"),

    // Legacy: ya no se mostrará en permisos
    AGENDA("Agenda"),

    // Solo ADMIN
    USUARIOS("Usuarios"),

    PROVEEDORES("Proveedores"),
    CLINICAS("Clínicas"),
    RECETAS("Recetas");

    private final String label;

    ModuloSistema(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Lista de módulos visibles en el UI de permisos.
     * OJO:
     * - CITAS ahora se muestra como "Consultas"
     * - AGENDA queda solo como legacy y ya no aparece
     * - USUARIOS queda solo para ADMIN y ya no aparece en permisos
     */
    public static List<ModuloSistema> selectables() {
        return List.of(
                PACIENTES,
                CITAS,
                CIRUGIAS,
                FARMACIA,
                INVENTARIO_GENERAL,
                HISTORIAL_FINANCIERO,
                EMERGENCIA_247,
                GASTOS_MEDICOS,
                CERTIFICACIONES,
                GENERAL
        );
    }
}