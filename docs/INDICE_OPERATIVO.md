# INDICE_OPERATIVO

Objetivo: punto de entrada unico para reducir lecturas repetidas y ahorrar tokens en tareas diarias.

## Uso rapido (orden obligatorio)
1. Leer `docs/CONTEXTO_MEDIDENT.md`.
2. Leer `docs/BITACORA_OPERATIVA.md`.
3. Leer solo la fila del modulo objetivo en este indice.
4. Abrir maximo 1-2 archivos nucleo del modulo.
5. Si un archivo supera 500 lineas, abrir bloques dirigidos, no el archivo completo.
6. Abrir `docs/BITACORA_ACTUAL.md` completo solo si hay impacto cruzado, regresion o duda historica.

## Mapa de modulos criticos
| Modulo | Entradas (controller) | Servicios (1-2) | Template hot (1-2) | Riesgos frecuentes | Validacion minima |
|---|---|---|---|---|---|
| Seguridad y acceso | `AuthController`, `SecurityConfig` | `RegistroActividadService` | `templates/login.html`, `templates/general/actividad.html` | bloqueo de sesiones, permisos por ruta, mensajes de login | compile + prueba login/logout + acceso denegado |
| Gastos Medicos | `GastosMedicosHabitacionesController` | `GmHabitacionService` | `templates/gastos-medicos/habitaciones/detalle.html` | cierres de cuenta, honorarios, integridad paciente | compile + flujo crear/editar/cerrar cuenta |
| Emergencia | `EmergenciaHabitacionesController` | `EmergenciaHabitacionService` | `templates/emergencia/habitacion.html`, `templates/emergencia/lista.html` | cobros, creditos ocultos en UI, trazabilidad | compile + flujo cama/cobro/finalizar |
| Farmacia Atencion | `FarmaciaAtencionController` | `AuditTrailService` (cuando aplica) | `templates/farmacia/atencion.html` | anulaciones, caja, auditoria funcional | compile + flujo cobro/anulacion |
| Citas y Agenda | `CitaController` | `AgendaNotificacionService` | `templates/citas/calendario.html`, `templates/index.html` | asignacion de doctor, colores por tipo, notificaciones | compile + vista dia/semana/mes |
| Contabilidad | `ContabilidadController` | `ContabilidadHonorariosService` | `templates/contabilidad/honorarios-medicos.html`, `templates/contabilidad/reporte-mensual.html` | filtros/exportaciones, consistencia de totales | compile + exportar Excel/PDF |
| General / Auditoria | `AuditoriaController`, `RegistroActividadController` | `AuditTrailService`, `RegistroActividadService` | `templates/general/auditoria.html`, `templates/general/actividad.html` | volumen alto, filtros, enmascarado de datos | compile + filtros + modal detalle |
| Layout global | `page.html`, `sidebar.html`, `topbar.html`, `ui.html` | `app.js` | `static/css/app.css`, `static/js/app.js` | romper estetica canonica o responsive | inspeccion visual + versionado estatico si hay cambios fuertes |

## Regla de lectura: que abrir primero y que no abrir completo
- Abrir primero: controller del modulo + servicio principal + template principal.
- No abrir completo de inicio: `EmergenciaHabitacionesController`, `GastosMedicosHabitacionesController`, `templates/emergencia/habitacion.html`, `templates/gastos-medicos/habitaciones/detalle.html`.
- Para archivos grandes, buscar por bloque funcional (metodo, endpoint, seccion UI) y leer solo contexto cercano.

## Contrato estable del indice (para futura automatizacion)
Campos fijos:
- `modulo`
- `paths_criticos`
- `dependencias`
- `riesgo`
- `validacion`

Ejemplo JSON minimo:
```json
{
  "modulo": "Gastos Medicos",
  "paths_criticos": [
    "src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java",
    "src/main/java/com/medident/medident/services/GmHabitacionService.java",
    "src/main/resources/templates/gastos-medicos/habitaciones/detalle.html"
  ],
  "dependencias": ["Doctor", "Paciente", "CobroCuentaHospitalaria"],
  "riesgo": "Alto: cierre de cuenta e integridad de paciente",
  "validacion": "Compile + flujo funcional de cobro y cierre"
}
```
