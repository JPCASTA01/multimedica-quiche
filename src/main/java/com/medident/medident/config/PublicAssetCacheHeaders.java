package com.medident.medident.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.header.HeaderWriter;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import java.util.Set;

/** Cache only reviewed, packaged public assets; never infer publicity from a suffix. */
@Component("publicAssets")
public class PublicAssetCacheHeaders implements HeaderWriter {
    public static final String VERSION = "medident-static-v21";
    static final Set<String> PUBLIC_PATHS = Set.of(
            "/css/app.css",
            "/css/inventario-solicitudes.css",
            "/css/pages/acceso-denegado.css",
            "/css/pages/agenda-hospital/index.css",
            "/css/pages/certificaciones/certificado-buena-salud.css",
            "/css/pages/certificaciones/certificado-visita-medica.css",
            "/css/pages/certificaciones/consentimientos.css",
            "/css/pages/certificaciones/lista.css",
            "/css/pages/cirugia-menor/form.css",
            "/css/pages/cirugia-menor/habitacion.css",
            "/css/pages/cirugia-menor/lista.css",
            "/css/pages/cirugia-menor/resumen.css",
            "/css/pages/cirugias/index.css",
            "/css/pages/cirugias/ver.css",
            "/css/pages/citas/calendario.css",
            "/css/pages/citas/consultas.css",
            "/css/pages/citas/editar.css",
            "/css/pages/citas/nueva-consulta.css",
            "/css/pages/citas/nueva.css",
            "/css/pages/citas/nuevo-procedimiento.css",
            "/css/pages/citas/por-paciente.css",
            "/css/pages/contabilidad/honorarios-medicos.css",
            "/css/pages/contabilidad/index.css",
            "/css/pages/contabilidad/nomina-historial.css",
            "/css/pages/contabilidad/nomina-v2.css",
            "/css/pages/contabilidad/nomina.css",
            "/css/pages/contabilidad/reporte-gastos-internos.css",
            "/css/pages/contabilidad/reporte-insumos-farmacia.css",
            "/css/pages/contabilidad/reporte-mensual.css",
            "/css/pages/doctores/editar.css",
            "/css/pages/doctores/lista.css",
            "/css/pages/doctores/nuevo.css",
            "/css/pages/emergencia/form.css",
            "/css/pages/emergencia/habitacion.css",
            "/css/pages/emergencia/lista.css",
            "/css/pages/emergencia/resumen.css",
            "/css/pages/farmacia/atencion.css",
            "/css/pages/fragments/correccion-cuenta-modal.css",
            "/css/pages/gastos-medicos/habitaciones/detalle.css",
            "/css/pages/gastos-medicos/habitaciones/form.css",
            "/css/pages/gastos-medicos/habitaciones/historial/lista.css",
            "/css/pages/gastos-medicos/habitaciones/lista.css",
            "/css/pages/gastos-medicos/habitaciones/notas-cuenta.css",
            "/css/pages/gastos-medicos/habitaciones/notas-evolucion-cuenta.css",
            "/css/pages/gastos-medicos/habitaciones/resumen.css",
            "/css/pages/general/actividad.css",
            "/css/pages/general/auditoria.css",
            "/css/pages/general/backup-general.css",
            "/css/pages/general/index.css",
            "/css/pages/historial-financiero/farmacia.css",
            "/css/pages/historial-financiero/index.css",
            "/css/pages/index.css",
            "/css/pages/inventario-fisico-hijo/lista.css",
            "/css/pages/inventario-sala-operaciones/editar.css",
            "/css/pages/inventario-sala-operaciones/interna.css",
            "/css/pages/inventario-sala-operaciones/nuevo.css",
            "/css/pages/laboratorios/editar.css",
            "/css/pages/laboratorios/interna.css",
            "/css/pages/laboratorios/nuevo.css",
            "/css/pages/medicamentos/editar.css",
            "/css/pages/medicamentos/enfermeria.css",
            "/css/pages/medicamentos/insumos-form.css",
            "/css/pages/medicamentos/insumos.css",
            "/css/pages/medicamentos/interna-historial.css",
            "/css/pages/medicamentos/interna.css",
            "/css/pages/medicamentos/lista.css",
            "/css/pages/medicamentos/nuevo.css",
            "/css/pages/medicamentos/publico.css",
            "/css/pages/medicamentos/selector.css",
            "/css/pages/pacientes/atencion.css",
            "/css/pages/pacientes/consulta-detalle.css",
            "/css/pages/pacientes/duplicados.css",
            "/css/pages/pacientes/historial.css",
            "/css/pages/pacientes/info.css",
            "/css/pages/pacientes/lista.css",
            "/css/pages/pacientes/nuevo.css",
            "/css/pages/perfil.css",
            "/css/pages/personal/editar.css",
            "/css/pages/personal/lista.css",
            "/css/pages/personal/nuevo.css",
            "/css/pages/proveedores/editar.css",
            "/css/pages/proveedores/lista.css",
            "/css/pages/proveedores/nuevo.css",
            "/css/pages/recetas/index.css",
            "/css/pages/recetas/nueva.css",
            "/css/pages/usuarios/form.css",
            "/css/pages/usuarios/horarios.css",
            "/css/pages/usuarios/lista.css",
            "/img/Logo-Icono.webp",
            "/img/logo-multimedica-index.webp",
            "/img/logo-multimedica-quiche.webp",
            "/js/app.js",
            "/js/inventario-solicitudes.js",
            "/js/pages/acceso-denegado-1.js",
            "/js/pages/agenda-hospital/index-1.js",
            "/js/pages/certificaciones/consentimientos-1.js",
            "/js/pages/cirugia-menor/habitacion-1.js",
            "/js/pages/cirugia-menor/habitacion-2.js",
            "/js/pages/cirugia-menor/lista-1.js",
            "/js/pages/cirugia-menor/resumen-1.js",
            "/js/pages/cirugias/index-1.js",
            "/js/pages/cirugias/ver-1.js",
            "/js/pages/citas/calendario-1.js",
            "/js/pages/citas/consultas-1.js",
            "/js/pages/citas/editar-2.js",
            "/js/pages/citas/nueva-consulta-2.js",
            "/js/pages/citas/nuevo-procedimiento-2.js",
            "/js/pages/citas/por-paciente-1.js",
            "/js/pages/clinicas/lista-1.js",
            "/js/pages/contabilidad/honorarios-medicos-1.js",
            "/js/pages/contabilidad/nomina-1.js",
            "/js/pages/contabilidad/nomina-historial-1.js",
            "/js/pages/contabilidad/nomina-v2-1.js",
            "/js/pages/contabilidad/reporte-gastos-internos-1.js",
            "/js/pages/contabilidad/reporte-insumos-farmacia-1.js",
            "/js/pages/contabilidad/reporte-mensual-1.js",
            "/js/pages/doctores/editar-1.js",
            "/js/pages/doctores/lista-1.js",
            "/js/pages/doctores/nuevo-1.js",
            "/js/pages/emergencia/habitacion-1.js",
            "/js/pages/emergencia/habitacion-2.js",
            "/js/pages/emergencia/lista-1.js",
            "/js/pages/emergencia/resumen-1.js",
            "/js/pages/farmacia/atencion-1.js",
            "/js/pages/fragments/correccion-cuenta-modal-1.js",
            "/js/pages/gastos-medicos/habitaciones/detalle-1.js",
            "/js/pages/gastos-medicos/habitaciones/detalle-2.js",
            "/js/pages/gastos-medicos/habitaciones/historial/lista-1.js",
            "/js/pages/gastos-medicos/habitaciones/lista-1.js",
            "/js/pages/gastos-medicos/habitaciones/notas-cuenta-1.js",
            "/js/pages/gastos-medicos/habitaciones/notas-evolucion-cuenta-1.js",
            "/js/pages/gastos-medicos/habitaciones/resumen-1.js",
            "/js/pages/general/actividad-1.js",
            "/js/pages/general/auditoria-1.js",
            "/js/pages/historial-financiero/farmacia-1.js",
            "/js/pages/index-1.js",
            "/js/pages/inventario-fisico-hijo/lista-1.js",
            "/js/pages/inventario-sala-operaciones/interna-1.js",
            "/js/pages/laboratorios/interna-1.js",
            "/js/pages/medicamentos/editar-1.js",
            "/js/pages/medicamentos/enfermeria-1.js",
            "/js/pages/medicamentos/insumos-1.js",
            "/js/pages/medicamentos/interna-1.js",
            "/js/pages/medicamentos/interna-historial-2.js",
            "/js/pages/medicamentos/nuevo-1.js",
            "/js/pages/medicamentos/publico-1.js",
            "/js/pages/pacientes/atencion-1.js",
            "/js/pages/pacientes/duplicados-1.js",
            "/js/pages/pacientes/info-1.js",
            "/js/pages/pacientes/lista-1.js",
            "/js/pages/pacientes/nuevo-1.js",
            "/js/pages/personal/lista-1.js",
            "/js/pages/usuarios/form-1.js",
            "/js/pages/usuarios/horarios-1.js",
            "/js/pages/usuarios/lista-1.js",
            "/js/viewport.js");

    public String getVersion() { return VERSION; }

    @Override
    public void writeHeaders(HttpServletRequest request, HttpServletResponse response) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean publicResource = request.getDispatcherType() == DispatcherType.REQUEST
                && ("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))
                && (response.getStatus() == 200 || response.getStatus() == 304)
                && PUBLIC_PATHS.contains(path)
                && request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE)
                        instanceof ResourceHttpRequestHandler;
        String[] versions = publicResource ? request.getParameterValues("v") : null;
        boolean currentVersion = versions != null && versions.length == 1
                && VERSION.equals(versions[0]);
        if (publicResource && currentVersion) {
            response.setHeader("Cache-Control", "public, max-age=86400");
            response.setHeader("Pragma", null);
            response.setHeader("Expires", null);
        } else {
            response.setHeader("Cache-Control", publicResource ? "no-cache" : "no-store");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Expires", "0");
        }
    }
}
