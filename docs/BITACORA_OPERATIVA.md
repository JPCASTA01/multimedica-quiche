# BITACORA_OPERATIVA

Objetivo: lectura corta diaria para ahorrar tokens.
Regla: esta bitacora resume los ultimos 7-14 dias. Para detalle completo usar `docs/BITACORA_ACTUAL.md`.

## Resumen reciente (ventana activa)

### 2026-04-17 - Agenda/Mes compacto + mini titulo de edad en Calendario y Cirugias
- Objetivo: reducir ruido visual en vista Mes y unificar el patron de edad como subtitulo pequeno bajo el nombre del paciente.
- Cambio clave: en `templates/citas/calendario.html` la vista Mes usa etiquetas compactas de soporte (`Ay1/Ay2/Anes/Enf`) y se agrega mini titulo `Edad: X aÃ±os` en tarjetas Dia/Semana/Mes; en `templates/cirugias/index.html` la edad queda como subtitulo `cir-age-sub` en una sola linea.
- Riesgo: bajo (ajuste visual sin impacto de persistencia ni rutas).

### 2026-04-17 - Agenda/Cirugias: sin duplicados de profesional y edad legible en listado
- Objetivo: eliminar duplicidad de Dr./Cirujano en calendario y corregir visualizacion de paciente/edad en listado de cirugias.
- Cambio clave: en `templates/citas/calendario.html` se oculta `Doctor` en modal cuando coincide con `Cirujano` y se evita repetir rol principal en tarjetas; en `CirugiasController` se separa `paciente` y `pacienteEdad` (`Edad: X aÃ±os`), y en `templates/cirugias/index.html` se muestra la edad como subtitulo bajo el nombre junto a limpieza de textos con acentos.
- Riesgo: bajo (ajuste de presentacion y mapeo de fila sin impacto de rutas ni persistencia).

### 2026-04-17 - Agenda/Calendario: fix de codificacion + equipo quirurgico en tarjetas
- Objetivo: corregir textos corruptos (tildes/acentos/simbolos) en Agenda y ampliar la visualizacion de personal asignado en cirugias.
- Cambio clave: en `templates/citas/calendario.html` se normalizan cadenas visibles a UTF-8 (incluyendo flechas con entidades HTML) y en tarjetas de procedimiento (dia/semana/mes) se agrega resumen de `Ay1`, `Ay2`, `Anestesia` y `Enfermeria`; en `CitaController.CalendarItem` se exponen estos campos para el template.
- Riesgo: medio-bajo (ajuste de presentacion y mapeo DTO de calendario sin cambios de persistencia ni rutas).

### 2026-04-17 - Agenda/Calendario: tarjetas estandar y resumen con personas involucradas
- Objetivo: ordenar visualmente las tarjetas en Dia/Semana/Mes y asegurar que tarjeta + resumen muestren claramente a los profesionales involucrados en consulta/cirugia.
- Cambio clave: en `templates/citas/calendario.html` se estandarizan alturas/min-heights y tipografia compacta de tarjetas, se agrega logica para mostrar en procedimientos `Cirujano` y `Doctor` cuando ambos aplican, y el modal de detalle incorpora campos `Doctor`, `Cirujano` y bloque `Equipo involucrado` con chips.
- Riesgo: medio-bajo (ajuste visual y de render JS en calendario sin cambio de rutas ni persistencia).

### 2026-04-17 - Notas operatorias PDF: formato premium y export unificado Cirugias/Habitaciones
- Objetivo: corregir la generacion de PDF de notas operatorias desde ambos flujos (Cirugias y Habitaciones) y elevar la presentacion del documento para uso clinico/administrativo.
- Cambio clave: `CirugiasController` ahora construye el PDF tomando datos de `NotaOperatoriaCuenta` cuando exista vinculo activo (drafts + entradas), agrega encabezado con logo institucional, tablas ordenadas y titulos en negrita; se agrega endpoint de respaldo `/cirugias/notas-cuenta/{cuentaId}/pdf` para cuentas sin `cirugiaPrincipalId`; se normaliza nombre de archivo a `NotasOperatorias<NOMBREPACIENTE><DIAGNOSTICO><FECHA>.pdf`.
- Riesgo: medio (ajuste funcional en rutas de exportacion PDF y nuevo origen de datos en notas vinculadas a cuenta).

### 2026-04-17 - Seguridad usuarios: retiro de SUPERADMIN y retorno a ADMIN
- Objetivo: eliminar el uso de `SUPERADMIN` por conflictos operativos y volver al esquema historico con `ADMIN`.
- Cambio clave: se quita creacion/uso de `SUPERADMIN` en seed/UI/modelo y se agrega normalizacion automatica de usuarios existentes `SUPERADMIN -> ADMIN` junto con ajuste de constraint de roles en BD.
- Riesgo: medio (ajuste de rol en usuarios existentes durante arranque).

### 2026-04-17 - Notas operatorias: nuevo campo Cierre entre Hallazgos y Complicaciones
- Objetivo: agregar la entrada `Cierre` en notas operatorias con el mismo comportamiento de campos existentes y orden visual solicitado.
- Cambio clave: se extiende backend/DB/UI en Cirugias y Habitaciones (`Campo.CIERRE`, `notaCierre`, autosave, entradas guardadas, PDF y bloque visual entre Hallazgos y Complicaciones), incluyendo migracion idempotente para columnas/check constraints en produccion.
- Riesgo: medio (ajuste de constraints y persistencia compartida en flujo Cirugias-Habitaciones).

### 2026-04-16 - Historial clinico: notas operatorias desde cierre de habitaciones sin cirugia
- Objetivo: asegurar que el bloque `Notas operatorias y procedimientos` en historial del paciente incluya tambien cuentas cerradas de habitaciones sin cirugia creada.
- Cambio clave: en `PacienteController` se combina listado de `CalProcedimiento` con `NotaOperatoriaCuenta` finalizada sin `cirugiaPrincipalId`, emparejando por cierre de cobro/habitacion; en `historial.html` el boton `Ver` de notas operatorias usa fondo amarillo oscuro y texto blanco para enfasis quirurgico.
- Riesgo: medio (emparejamiento de notas por cierre/habitacion en cuentas historicas de una misma habitacion).

### 2026-04-16 - Bloqueo estricto de duplicados en alta de paciente
- Objetivo: evitar nuevos expedientes duplicados en flujos de registro rÃ¡pido.
- Cambio clave: en Pacientes, Citas, Gastos MÃ©dicos y Emergencia el alta en modo `Paciente nuevo` ahora bloquea por clÃ­nica si coincide `DPI` o `Nombres+Apellidos+Edad`.
- Riesgo: medio-alto (posible ajuste fino en casos pediÃ¡tricos por edad en meses).

### 2026-04-16 - Pacientes: duplicados solo admin y unificacion operativa
- Objetivo: cerrar el flujo de depuracion de pacientes duplicados con control administrativo y acciones seguras.
- Cambio clave: boton/listado de duplicados visibles solo para admin; nueva gestion en `pacientes/duplicados` para `Conservar A/B` (unificacion con migracion de referencias clinicas) y `Eliminar` solo cuando no existan relaciones clinicas activas.
- Riesgo: alto (integridad de expediente clinico durante migracion de referencias).

### 2026-04-15 - Habitaciones + Cirugias: notas operatorias compartidas por cuenta activa
- Objetivo: abrir notas operatorias desde HabitaciÃ³n y compartir el mismo expediente con CirugÃ­as cuando el procedimiento fue asignado por habitaciÃ³n.
- Cambio clave: nuevo agregado `NotaOperatoriaCuenta*`, enlace en `CalProcedimiento` (`notaOperatoriaCuentaId`), ciclo de cuenta en `GmHabitacion` (`cuentaActivaUuid`), resolvedor `/cirugias/{id}/notas`, botÃ³n `Notas Operatorias` en `habitaciones/detalle`, y cierre/snapshot al finalizar cuenta.
- Riesgo: alto (cruce de datos clÃ­nicos entre mÃ³dulos y comportamiento en cierre de cuenta).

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

### 2026-04-17 - Habitaciones: Notas de Evolución por día + adjuntos con título y preview
- Objetivo: convertir el apartado de notas en Habitaciones hacia flujo de evolución diaria (por día) con autoguardado y adjuntos más útiles para trabajo clínico.
- Cambio clave: en `gastos-medicos/habitaciones/detalle` se retira botón Volver y se cambia CTA a `Notas de Evolución` en morado; en `notas-cuenta` se reemplaza evolución única por bloques dinámicos por día (agregar/eliminar día, título + contenido, autoguardado por bloque), y adjuntos ahora aceptan `título` con mini previsualización (imagen/PDF) y apertura en pestaña nueva.
- Backend: se agrega update de entradas (`/entry/{id}/update`), vista inline de documento (`/docs/{id}/view`), columna `titulo` en `nota_operatoria_cuenta_documento` con migración idempotente, y persistencia de título en `ArchivoStorageService`.
- Historial clínico: al construir bloque de notas operatorias en paciente se considera también `notaEvolucion` cuando no haya diagnóstico pre/post.
- Riesgo: medio-bajo (cambio funcional en UI de notas y adjuntos, manteniendo estructura de cuenta y cierre existente).

### 2026-04-17 - Corrección funcional: separación real de Notas Operatorias y Notas de Evolución
- Ajuste solicitado: se separan en dos flujos distintos (antes estaban mezcladas en una sola vista).
- Implementación:
  - botón `Notas Operatorias` (ámbar) mantiene su expediente operatorio.
  - botón `Notas de Evolución` (morado) abre vista independiente con captura por día (agregar/eliminar día, título, autoguardado).
  - nuevas rutas en controlador para evolución (`/notas-evolucion`, `/notas-evolucion-cuenta/{id}`) y autosave dedicado (`/notas-evolucion-cuenta/{id}/autosave`).
  - upload/delete de adjuntos en evolución redirigen de vuelta a su misma vista.
- Riesgo: bajo-medio (separación de navegación y plantillas sin alterar cierre/cobro de cuenta).

### 2026-04-17 - Separación de adjuntos entre Operatorias y Evolución
- Objetivo: evitar que ambos apartados compartan archivos y asegurar trazabilidad independiente por sección.
- Cambio clave: se agrega `seccion` en `nota_operatoria_cuenta_documento` (OPERATORIA/EVOLUCION), con migración idempotente (backfill a OPERATORIA), filtrado por sección en listados y endpoints dedicados de view/download/delete para evolución.
- Riesgo: bajo (cambio encapsulado en notas de habitación; sin impacto en cobro/cierre).

### 2026-04-17 - Habitaciones/Emergencia: fix de tildes/sÃ­mbolos + tabs centrados con separador
- Objetivo: corregir mojibake visible (tildes, signos e Ã­conos) y centrar los hipervÃ­nculos superiores con separador `|` en Detalle de Gastos MÃ©dicos y HabitaciÃ³n de Emergencia.
- Cambio clave: en `templates/gastos-medicos/habitaciones/detalle.html` y `templates/emergencia/habitacion.html` se normalizan cadenas corruptas, se reemplazan sÃ­mbolos daÃ±ados por entidades HTML seguras (`&larr;`, `&rarr;`, `&#8629;`, `&#9998;`, `&#9888;`) y se actualiza `.gm-tabs` para centrado + separadores visuales `|` (`.gm-tab-sep`).
- Riesgo: bajo (ajuste visual/textual sin cambios de persistencia ni rutas).
