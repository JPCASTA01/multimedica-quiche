package com.medident.medident.model;

import java.util.List;

public enum ModuloSistema {

    // === MÓDULOS ACTUALES (Sidebar / Topbar / Botón Agenda) ===
    PACIENTES("Pacientes"),

    // OJO: en tu sidebar se llama "Calendario" pero la ruta es /citas
    // Mantengo el enum como CITAS para compatibilidad con BD y seguridad.
    CITAS("Calendario"),

    CIRUGIAS("Cirugías"),

    // Mantengo FARMACIA para compatibilidad con BD.
    // En tu sidebar "Farmacia" va a /farmacia/atencion
    FARMACIA("Farmacia"),

    INVENTARIO_GENERAL("Inventario General"),
    HISTORIAL_FINANCIERO("Historial financiero"),
    EMERGENCIA_247("Emergencia 24/7"),
    GASTOS_MEDICOS("Gastos médicos"),
    GENERAL("General"),
    CERTIFICACIONES("Certificaciones"),
    AGENDA("Agenda"),
    USUARIOS("Usuarios"),

    // === LEGACY (si en algún momento regresan) ===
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
     * Lista de módulos que se deben mostrar en el UI de permisos
     * (los que realmente existen hoy en sidebar/topbar + agenda).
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
                GENERAL,
                AGENDA,
                USUARIOS
        );
    }
}