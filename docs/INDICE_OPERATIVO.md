# INDICE_OPERATIVO

Objetivo: punto de entrada unico para reducir lecturas repetidas y ahorrar tokens.

## Orden obligatorio (strict)
1. Leer `docs/INDICE_RUTA_RAPIDA.md`.
2. Leer `docs/BITACORA_OPERATIVA.md`.
3. Tomar modulo objetivo desde este indice.
4. Abrir maximo 2 archivos nucleo.
5. Ejecutar 1 busqueda dirigida.
6. Escalar solo si no alcanza para proponer cambio seguro.

## Regla 2+1 (obligatoria)
- Primera pasada: 2 archivos + 1 busqueda.
- Prohibido abrir archivos >500 lineas completos en primera pasada.
- Si se escala, abrir solo bloques puntuales.

## Mapa de modulos criticos
| Modulo | Entradas (controller) | Servicio principal | Template hot | Riesgo | Validacion minima |
|---|---|---|---|---|---|
| Seguridad y acceso | `AuthController`, `SecurityConfig` | `RegistroActividadService` | `templates/login.html` | alto | compile + login/logout + acceso denegado |
| Gastos Medicos | `GastosMedicosHabitacionesController` | `GmHabitacionService` | `templates/gastos-medicos/habitaciones/detalle.html` | alto | compile + flujo crear/editar/cerrar |
| Emergencia | `EmergenciaHabitacionesController` | `EmergenciaHabitacionService` | `templates/emergencia/habitacion.html` | alto | compile + flujo cama/cobro/finalizar |
| Citas y Agenda | `CitaController` | `AgendaNotificacionService` | `templates/citas/calendario.html` | medio | compile + dia/semana/mes |
| Reportes/Contabilidad | `ContabilidadController` | `ContabilidadHonorariosService` | `templates/contabilidad/reporte-mensual.html` | medio | compile + exportaciones |
| Layout global | `page.html`, `sidebar.html`, `topbar.html` | `app.js` | `static/css/app.css` | medio | inspeccion visual + versionado estatico |

## Indices complementarios
- `docs/INDICE_RUTA_RAPIDA.md`: rutas de lectura por tipo de tarea.
- `docs/INDICE_TECNICO_MODULOS.yaml`: version machine-friendly para agentes.
- `docs/MATRIZ_ACTIVACION_SKILLS_PLUGINS.md`: politica minima de activacion.
- `docs/GUIA_AJUSTE_RATE_LIMIT_API.md`: calibracion operativa semanal de umbrales API.
