# INDICE_RUTA_RAPIDA

Objetivo: seleccionar lectura minima inicial por tipo de tarea.

## Regla base
- Leer maximo 2 archivos de contexto inicial.
- Ejecutar 1 busqueda dirigida.
- Si con eso no alcanza, escalar por bloques.

## Rutas por tarea

### Seguridad/login/sesiones
1. `src/main/java/com/medident/medident/config/SecurityConfig.java`
2. `src/main/java/com/medident/medident/controllers/AuthController.java`
Busqueda sugerida: `login|logout|session|access denied`

### Gastos Medicos - Habitaciones
1. `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`
2. `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`
Busqueda sugerida: `eliminar|finalizar|cuentaActivaUuid|autosave`

### Emergencia
1. `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`
2. `src/main/resources/templates/emergencia/habitacion.html`
Busqueda sugerida: `cobrar|finalizar|credito|paciente`

### UI/layout global
1. `src/main/resources/templates/layout/page.html`
2. `src/main/resources/static/css/app.css`
Busqueda sugerida: `staticVersion|btn|table|gm-`

### Reportes/exportaciones
1. `src/main/java/com/medident/medident/controllers/ContabilidadController.java`
2. `docs/MODULO_REPORTES_PLAN.md`
Busqueda sugerida: `excel|pdf|kpi|reporte`

## Escalamiento permitido
- Abrir servicio principal del modulo.
- Abrir un segundo template del mismo flujo.
- Abrir `docs/BITACORA_ACTUAL.md` solo si hay regresion o duda historica.
