# BITACORA_OPERATIVA

Objetivo: lectura corta diaria para ahorrar tokens.
Regla: esta bitacora resume los ultimos 7-14 dias. Para detalle completo usar `docs/BITACORA_ACTUAL.md`.

## Resumen reciente (ventana activa)

### 2026-04-16 - Historial clinico: notas operatorias desde cierre de habitaciones sin cirugia
- Objetivo: asegurar que el bloque `Notas operatorias y procedimientos` en historial del paciente incluya tambien cuentas cerradas de habitaciones sin cirugia creada.
- Cambio clave: en `PacienteController` se combina listado de `CalProcedimiento` con `NotaOperatoriaCuenta` finalizada sin `cirugiaPrincipalId`, emparejando por cierre de cobro/habitacion; en `historial.html` el boton `Ver` de notas operatorias usa fondo amarillo oscuro y texto blanco para enfasis quirurgico.
- Riesgo: medio (emparejamiento de notas por cierre/habitacion en cuentas historicas de una misma habitacion).

### 2026-04-16 - Bloqueo estricto de duplicados en alta de paciente
- Objetivo: evitar nuevos expedientes duplicados en flujos de registro rápido.
- Cambio clave: en Pacientes, Citas, Gastos Médicos y Emergencia el alta en modo `Paciente nuevo` ahora bloquea por clínica si coincide `DPI` o `Nombres+Apellidos+Edad`.
- Riesgo: medio-alto (posible ajuste fino en casos pediátricos por edad en meses).

### 2026-04-16 - Pacientes: duplicados solo admin y unificacion operativa
- Objetivo: cerrar el flujo de depuracion de pacientes duplicados con control administrativo y acciones seguras.
- Cambio clave: boton/listado de duplicados visibles solo para admin; nueva gestion en `pacientes/duplicados` para `Conservar A/B` (unificacion con migracion de referencias clinicas) y `Eliminar` solo cuando no existan relaciones clinicas activas.
- Riesgo: alto (integridad de expediente clinico durante migracion de referencias).

### 2026-04-15 - Habitaciones + Cirugias: notas operatorias compartidas por cuenta activa
- Objetivo: abrir notas operatorias desde Habitación y compartir el mismo expediente con Cirugías cuando el procedimiento fue asignado por habitación.
- Cambio clave: nuevo agregado `NotaOperatoriaCuenta*`, enlace en `CalProcedimiento` (`notaOperatoriaCuentaId`), ciclo de cuenta en `GmHabitacion` (`cuentaActivaUuid`), resolvedor `/cirugias/{id}/notas`, botón `Notas Operatorias` en `habitaciones/detalle`, y cierre/snapshot al finalizar cuenta.
- Riesgo: alto (cruce de datos clínicos entre módulos y comportamiento en cierre de cuenta).

### 2026-04-15 - UI canonica: boton Eliminar compacto en listados
- Objetivo: unificar acciones de eliminacion con el patron visual canonico tipo `Usuarios` y reducir el espacio ocupado en tablas/listados.
- Cambio clave: normalizacion global en `app.js` para detectar botones con texto `Eliminar` y variantes `Eliminar ...` dentro de tablas/listados (incluye tablas sin clase `.table`) y aplicar clase canonica `btn-delete-icon`; se agrega observador DOM para contenido dinamico.
- Riesgo: medio (algunas vistas con estilos locales podrian requerir afinacion visual puntual).

### 2026-04-15 - Endurecimiento configurable de JPA en produccion
- Objetivo: reducir riesgo operativo con configuracion por entorno sin romper despliegue actual.
- Cambio clave: `spring.jpa.hibernate.ddl-auto` y `spring.jpa.database-platform` configurables por variables.
- Riesgo: bajo (fallbacks conservadores).

### 2026-04-15 - Paginacion server-side en listados criticos
- Objetivo: acelerar carga inicial en listados de alto volumen y mejorar navegacion operativa.
- Cambio clave: paginas de 25 filas + paginador pequeno global en Pacientes, Consultas, Cirugias, Actividad, Auditoria y Reporte Mensual.
- Riesgo: medio (interaccion entre filtros de columna y nueva navegacion por paginas).

### 2026-04-13 - Doctores: especialidad manual cuando no exista en catalogo
- Objetivo: permitir especialidad nueva desde formulario de alta/edicion.
- Cambio clave: opcion manual en UI + validacion backend.
- Riesgo: medio (normalizacion de especialidad).

### 2026-04-12 - Honorarios y General: filtro diario por defecto
- Objetivo: evitar bloqueos falsos por apellido suelto y bajar carga inicial en listados de actividad/auditoria.
- Cambio clave: matcher mas estricto para parciales + fecha de hoy por defecto en `Registro de Actividad` y `Auditoria`.
- Riesgo: medio (cobertura de casos de nombres).

### 2026-04-11 - General > Auditoria (nuevo submodulo)
- Objetivo: trazabilidad investigable para Habitaciones, Emergencia y Farmacia.
- Cambio clave: entidad `auditoria_evento`, `AuditTrailService`, vista con filtros y exportaciones.
- Riesgo: alto (volumen de datos y sensibilidad operativa).

### 2026-04-11 - Registro de Actividad enfocado en accesos/bloqueos
- Objetivo: especializar bitacora en login/logout, accesos denegados y bloqueos.
- Cambio clave: nuevo view-model y filtros orientados a seguridad.
- Riesgo: medio (interpretacion de eventos).

### 2026-04-10 - Consultas: filtros por columna + exportaciones visibles
- Objetivo: exportar exactamente la data filtrada en pantalla.
- Cambio clave: criterios unificados para UI/Excel/PDF.
- Riesgo: medio (coherencia entre vista y exportables).

### 2026-04-10 - Honorarios: bloqueo inteligente de doctor externo
- Objetivo: evitar capturar como externo a doctor existente en base.
- Cambio clave: matcher compartido + confirmacion en frontend + validacion backend.
- Riesgo: alto (integridad de contabilidad).

### 2026-04-09 - Login: evitar sesion nueva en credenciales fallidas
- Objetivo: no inflar sesiones anonimas en fallos de login.
- Cambio clave: redireccion con mensaje por query param y ajuste en controlador login.
- Riesgo: alto (seguridad/autenticacion).

## Regla de uso diario
1. Leer esta bitacora primero.
2. Si el cambio toca solo un modulo, no abrir `BITACORA_ACTUAL.md` completo.
3. Abrir historial completo solo ante regresion, impacto cruzado o auditoria de decisiones antiguas.
