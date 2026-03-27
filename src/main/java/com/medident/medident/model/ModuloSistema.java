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
    INV_FARMACIA_INTERNA("Farmacia Interna"),
    INV_ENFERMERIA("Enfermería"),
    INV_FARMACIA_PUBLICA("Farmacia Pública"),
    INV_SALA_OPERACIONES("Sala de Operaciones"),
    INV_HOSPITALIZACION_INSUMOS("Hospitalización e Insumos"),
    INV_LABORATORIOS("Laboratorios"),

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

    public boolean esSubmoduloInventario() {
        return this == INV_FARMACIA_INTERNA
                || this == INV_ENFERMERIA
                || this == INV_FARMACIA_PUBLICA
                || this == INV_SALA_OPERACIONES
                || this == INV_HOSPITALIZACION_INSUMOS
                || this == INV_LABORATORIOS;
    }

    /**
     * Módulos principales visibles en el UI de permisos.
     * OJO:
     * - CITAS se muestra como "Consultas"
     * - AGENDA queda legacy y ya no aparece
     * - USUARIOS queda solo para ADMIN
     * - INVENTARIO_GENERAL se mantiene como módulo padre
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

    /**
     * Opciones permitidas para módulo inicial.
     * Aquí dejamos solo módulos padre.
     */
    public static List<ModuloSistema> moduloInicialSelectables() {
        return selectables();
    }

    /**
     * Submódulos internos del módulo padre Inventario General.
     */
    public static List<ModuloSistema> inventarioSubmodulos() {
        return List.of(
                INV_FARMACIA_INTERNA,
                INV_ENFERMERIA,
                INV_FARMACIA_PUBLICA,
                INV_SALA_OPERACIONES,
                INV_HOSPITALIZACION_INSUMOS,
                INV_LABORATORIOS
        );
    }
}