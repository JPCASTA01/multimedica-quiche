package com.medident.medident.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public enum ModuloSistema {

    PACIENTES("Pacientes"),

    // Se mantiene CITAS por compatibilidad con BD, seguridad y rutas (/citas/**),
    // pero visualmente ahora se mostrará como "Consultas".
    CITAS("Consultas"),

    CIRUGIAS("Cirugías"),
    FARMACIA("Farmacia"),

    INVENTARIO_GENERAL("Inventario General", true),
    INV_FARMACIA_INTERNA("Farmacia General", INVENTARIO_GENERAL),
    INV_ENFERMERIA("Enfermería", INVENTARIO_GENERAL),
    INV_FARMACIA_PUBLICA("Farmacia Pública", INVENTARIO_GENERAL),
    INV_SALA_OPERACIONES("Sala de Operaciones", INVENTARIO_GENERAL),
    INV_USO_PACIENTE_INTERNO("Uso de Paciente Interno", INVENTARIO_GENERAL),
    INV_CARRITO_ROJO("Carrito Rojo", INVENTARIO_GENERAL),
    INV_HOSPITALIZACION_INSUMOS("Hospitalización e Insumos", INVENTARIO_GENERAL),
    INV_LABORATORIOS("Laboratorios", INVENTARIO_GENERAL),

    HISTORIAL_FINANCIERO("Historial financiero"),
    CIRUGIA_MENOR("Cirugía Menor"),
    EMERGENCIA_247("Emergencia 24/7"),
    GASTOS_MEDICOS("Gastos médicos"),
    GENERAL("General"),
    GENERAL_DOCTORES("Doctores", GENERAL),
    GENERAL_PERSONAL("Personal", GENERAL),
    GENERAL_REGISTRO_ACTIVIDAD("Registro de Actividad", GENERAL),
    GENERAL_AUDITORIA("Auditoría", GENERAL),
    GENERAL_BACKUP("Backup General", GENERAL),

    CONTABILIDAD("Contabilidad"),
    CONT_HONORARIOS_MEDICOS("Honorarios Médicos", CONTABILIDAD),
    CONT_NOMINA("Nómina", CONTABILIDAD),
    CONT_REPORTE_MENSUAL("Reporte Mensual", CONTABILIDAD),
    CONT_REPORTE_GASTOS_INTERNOS("Reporte de Gastos Internos", CONTABILIDAD),
    CONT_REPORTE_INSUMOS_FARMACIA("Reporte de Insumos y Farmacia", CONTABILIDAD),

    CERTIFICACIONES("Certificaciones"),
    CERT_BUENA_SALUD("Certificado de Buena Salud", CERTIFICACIONES),
    CERT_VISITA_MEDICA("Constancia de Visita Médica", CERTIFICACIONES),
    CERT_CONSENTIMIENTOS("Consentimientos Informados", CERTIFICACIONES),

    // Legacy: ya no se mostrará en permisos
    AGENDA("Agenda"),

    // Solo ADMIN
    USUARIOS("Usuarios"),

    PROVEEDORES("Proveedores", GENERAL),
    CLINICAS("Clínicas", GENERAL),
    RECETAS("Recetas", CERTIFICACIONES);

    private static final Map<ModuloSistema, List<ModuloSistema>> SUBMODULOS_POR_PADRE = buildSubmodulosPorPadre();

    private final String label;
    private final ModuloSistema padre;
    private final boolean requiereAlMenosUnSubmodulo;

    ModuloSistema(String label) {
        this(label, null, false);
    }

    ModuloSistema(String label, boolean requiereAlMenosUnSubmodulo) {
        this(label, null, requiereAlMenosUnSubmodulo);
    }

    ModuloSistema(String label, ModuloSistema padre) {
        this(label, padre, false);
    }

    ModuloSistema(String label, ModuloSistema padre, boolean requiereAlMenosUnSubmodulo) {
        this.label = label;
        this.padre = padre;
        this.requiereAlMenosUnSubmodulo = requiereAlMenosUnSubmodulo;
    }

    public String getLabel() {
        return label;
    }

    public ModuloSistema getPadre() {
        return padre;
    }

    public boolean esSubmodulo() {
        return padre != null;
    }

    public boolean esModuloPadre() {
        return !esSubmodulo() && !submodulosDe(this).isEmpty();
    }

    public boolean requiereAlMenosUnSubmodulo() {
        return requiereAlMenosUnSubmodulo;
    }

    public boolean esSubmoduloInventario() {
        return padre == INVENTARIO_GENERAL;
    }

    public static List<ModuloSistema> submodulosDe(ModuloSistema padre) {
        if (padre == null) {
            return List.of();
        }
        return SUBMODULOS_POR_PADRE.getOrDefault(padre, List.of());
    }

    public static List<ModuloSistema> modulosPrincipales() {
        return List.of(
                PACIENTES,
                CITAS,
                CIRUGIAS,
                FARMACIA,
                INVENTARIO_GENERAL,
                HISTORIAL_FINANCIERO,
                CIRUGIA_MENOR,
                EMERGENCIA_247,
                GASTOS_MEDICOS,
                CONTABILIDAD,
                CERTIFICACIONES,
                GENERAL
        );
    }

    public static List<ModuloSistema> modulosInicialesPermitidos() {
        return modulosPrincipales();
    }

    public static List<ModuloSistema> selectables() {
        return modulosPrincipales();
    }

    public static List<ModuloSistema> moduloInicialSelectables() {
        return modulosInicialesPermitidos();
    }

    public static List<ModuloSistema> inventarioSubmodulos() {
        return submodulosDe(INVENTARIO_GENERAL);
    }

    private static Map<ModuloSistema, List<ModuloSistema>> buildSubmodulosPorPadre() {
        Map<ModuloSistema, List<ModuloSistema>> grupos = new LinkedHashMap<>();
        for (ModuloSistema modulo : values()) {
            if (modulo.padre != null) {
                grupos.computeIfAbsent(modulo.padre, key -> new ArrayList<>()).add(modulo);
            }
        }
        Map<ModuloSistema, List<ModuloSistema>> resultado = new LinkedHashMap<>();
        for (Map.Entry<ModuloSistema, List<ModuloSistema>> entry : grupos.entrySet()) {
            resultado.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return resultado;
    }
}
