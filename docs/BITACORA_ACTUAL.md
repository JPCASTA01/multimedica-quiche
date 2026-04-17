# BITACORA_ACTUAL

## Formato
### YYYY-MM-DD - Titulo corto
- Objetivo:
- Archivos tocados:
- Decisiones:
- Pendientes:

---

### 2026-04-17 - Ajuste final visual: Mes compacto y subtitulo de edad unificado
- Objetivo: cerrar refinamientos visuales finales en Agenda y Cirugias segun feedback operativo.
- Archivos tocados:
    - src/main/resources/templates/citas/calendario.html
    - src/main/resources/templates/cirugias/index.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - en vista Mes de Agenda, los roles de soporte se compactan a `Ay1`, `Ay2`, `Anes`, `Enf` para reducir saturacion de texto.
    - se agrega mini titulo `Edad: X años` en tarjetas de Calendario (Dia/Semana/Mes), con tipografia mas pequena y una sola linea.
    - en lista de Cirugias se conserva el mismo patron de mini titulo de edad con clase dedicada `cir-age-sub`.
    - se mantiene consistencia visual sin tocar logica de negocio ni endpoints.
- Pendientes:
    - validar en QA una semana con nombres largos para confirmar truncado elegante del subtitulo de edad en todas las vistas.

### 2026-04-17 - Ajuste final Agenda/Cirugias: deduplicacion profesional y formato Edad
- Objetivo: resolver detalles visuales finales detectados en QA (duplicacion Dr./Cirujano y formato de edad en listado de cirugias).
- Archivos tocados:
    - src/main/resources/templates/citas/calendario.html
    - src/main/java/com/medident/medident/controllers/CirugiasController.java
    - src/main/resources/templates/cirugias/index.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - en calendario se evita repetir al profesional principal en tarjeta de procedimiento (no se vuelve a inyectar rol `CIRUJANO` en la linea secundaria).
    - en modal de calendario se agrega control de visibilidad: si `Doctor` y `Cirujano` son la misma persona, se oculta el bloque `Doctor` para ahorrar espacio y evitar duplicado.
    - en listado de cirugias se separa `paciente` y `pacienteEdad`, mostrando la edad como subtitulo (`Edad: X años`) debajo del nombre.
    - se corrigen textos con acentos/simbolos en `cirugias/index.html` para evitar presencia de caracteres corruptos (`Â`, `Ã`).
- Pendientes:
    - validar visualmente casos con pacientes sin edad para confirmar que no se renderiza subtitulo vacio.

### 2026-04-17 - Agenda/Calendario: normalizacion UTF-8 y equipo quirurgico en tarjetas
- Objetivo: eliminar problemas recurrentes de codificacion visual (acentos, tildes y simbolos) y mostrar personal completo asignado en procedimientos desde calendario.
- Archivos tocados:
    - AGENTS.md
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/resources/templates/citas/calendario.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - se agregan reglas explicitas en `AGENTS.md` para guardar archivos en UTF-8, evitar mojibake y preferir entidades HTML seguras para flechas (`&larr;`, `&rarr;`).
    - en `CalendarItem` se incorporan `primerAyudante`, `segundoAyudante`, `anestesiologo` y `enfermeria` para habilitar render en plantilla.
    - en `calendario.html` se corrigen textos con acentos/simbolos y se muestra resumen de equipo quirurgico en tarjetas de procedimiento (Dia/Semana/Mes) y en modal de detalle.
    - se mantiene enfoque no disruptivo: no se alteran endpoints ni estructura de BD.
- Pendientes:
    - validacion visual manual en datos reales con nombres largos para confirmar legibilidad de `Ay1/Ay2/Anestesia/Enfermeria` en tarjetas compactas.

### 2026-04-17 - Agenda/Calendario: tarjetas compactas y resumen con equipo involucrado
- Objetivo: mejorar orden visual de Agenda/Calendario con tarjeta estandar y asegurar visibilidad de personas involucradas en consulta/cirugia desde tarjeta y modal de detalle.
- Archivos tocados:
    - src/main/resources/templates/citas/calendario.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - se ajustan tarjetas de Dia/Semana/Mes con min-height estandar, espaciado compacto y tipografia menor para aumentar densidad informativa sin romper el layout canonico.
    - en tarjetas de procedimiento se prioriza `Cirujano` y, cuando aplica y es distinto, se agrega `Dr.` como segunda linea para mostrar equipo real involucrado.
    - el modal de detalle ahora incluye campos separados `Doctor` y `Cirujano`, ademas de bloque `Equipo involucrado` con chips para lectura rapida.
    - se mantiene cambio no disruptivo: sin alterar controladores, rutas ni modelo de datos.
- Pendientes:
    - validar visualmente en QA vistas Dia/Semana/Mes con casos de texto largo (paciente, diagnostico, doctor/cirujano).
    - confirmar con operacion si desean aumentar de 3 a 4 items visibles por dia en vista Mes.

### 2026-04-17 - Notas operatorias: PDF premium unificado entre Cirugias y Habitaciones
- Objetivo: corregir y estandarizar la exportacion PDF de notas operatorias para que funcione de forma consistente en ambos flujos y con presentacion formal.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/CirugiasController.java
    - src/main/java/com/medident/medident/controllers/HabitacionNotasOperatoriasController.java
    - src/main/java/com/medident/medident/repositories/CalProcedimientoRepository.java
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - el PDF de `/cirugias/{id}/pdf` ahora prioriza datos de `NotaOperatoriaCuenta` cuando la cirugia esta enlazada a una cuenta activa/finalizada de habitacion, para evitar desalineacion entre lo capturado en Habitaciones y lo exportado.
    - se rediseno visual del PDF: logo institucional, encabezado con metadatos, titulos en negrita, secciones por bloque clinico y tablas para contenidos/entradas.
    - se agrega endpoint `/cirugias/notas-cuenta/{cuentaId}/pdf` para soportar exportacion de cuentas sin `cirugiaPrincipalId`.
    - `HabitacionNotasOperatoriasController` redirige al nuevo endpoint cuando no hay cirugia principal, evitando ciclo de retorno sin PDF.
    - se estandariza naming del archivo exportado a `NotasOperatorias<NOMBREPACIENTE><DIAGNOSTICO><FECHA>.pdf` con sanitizacion segura.
- Pendientes:
    - validar en QA 3 escenarios: cirugia clasica sin cuenta, cuenta con cirugia principal, cuenta sin cirugia principal.
    - confirmar con usuario final si el filename requiere separadores adicionales (actual: concatenado continuo segun solicitud).

### 2026-04-16 - Historial clinico: notas operatorias sin cirugia desde habitaciones
- Objetivo: reflejar en historial clinico del paciente las notas operatorias cerradas desde habitaciones cuando no exista una cirugia creada/enlazada.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/PacienteController.java
    - src/main/java/com/medident/medident/repositories/NotaOperatoriaCuentaRepository.java
    - src/main/resources/templates/pacientes/historial.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - en `PacienteController` se mantiene el listado de cirugias (`CalProcedimiento`) y se agrega merge con `NotaOperatoriaCuenta` finalizada sin `cirugiaPrincipalId`, tomando como pivote los cobros hospitalarios del paciente por `habitacionId`.
    - para evitar duplicados, se excluyen notas de cuenta ya enlazadas a un procedimiento y se selecciona la nota mas cercana al `fechaHora` del cobro cuando hay multiples cierres en una misma habitacion.
    - en la UI de historial (`pacientes/historial.html`) la columna `Acciones` de `Notas operatorias y procedimientos` ahora usa enlace dinamico (cirugia o nota-cuenta) y boton visual en amarillo oscuro con texto blanco.
    - se ajusta el estado vacio del bloque a mensaje centrado en notas operatorias.
- Pendientes:
    - validar en QA un caso con multiples cierres de la misma habitacion para confirmar emparejamiento esperado entre cobro y nota.
    - revisar con cirugia el copy de columna `Dr.` cuando el registro proviene de nota-cuenta sin cirujano enlazado (actual: `Pendiente`).

### 2026-04-16 - Pacientes/Citas/GM/Emergencia: bloqueo estricto de duplicados por identidad
- Objetivo: reforzar el alta de `Paciente nuevo` para bloquear duplicados no solo por DPI, sino también por `Nombres + Apellidos + Edad` en todos los flujos críticos.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/PacienteController.java
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - en `Pacientes > Nuevo`, el bloqueo ahora es estricto por identidad (`DPI` o `Nombre+Apellido+Edad`) y ya no depende del bypass de confirmación manual.
    - en `Nueva consulta` y `Nuevo procedimiento`, la detección de duplicado en modo `NUEVO` ahora considera explícitamente `Nombre+Apellido+Edad` además de DPI.
    - en `Gastos Médicos` y `Emergencia`, la detección de duplicado también valida `Nombre+Apellido+Edad`; si la captura viene solo en meses, se usa edad comparable `0` para recién nacidos/lactantes.
    - se mantiene alcance por clínica para evitar cruces entre clínicas distintas.
- Pendientes:
    - validar en QA casos frontera de pediatría (edad en meses) para confirmar sensibilidad adecuada del criterio de duplicado.

### 2026-04-16 - Pacientes: duplicados solo admin + unificacion controlada
- Objetivo: cerrar operativa de duplicados en `Pacientes` con visibilidad restringida a administrador y acciones seguras para unificar o eliminar duplicados.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/PacienteController.java
    - src/main/resources/templates/pacientes/lista.html
    - src/main/resources/templates/pacientes/duplicados.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - el boton `Revisar duplicados` se muestra solo para `esAdmin`.
    - la ruta `/pacientes/duplicados` se restringe a admin (usuarios no admin regresan a listado).
    - se agrega accion `Unificar` (conservar A o conservar B) con modal de confirmacion blur, migrando referencias clinicas al paciente conservado:
      citas, procedimientos, historial medico, historia clinica, imagenes, recetas y cobros hospitalarios.
    - la accion `Eliminar` desde duplicados solo procede si el paciente no tiene relaciones clinicas activas; si tiene, se bloquea y se pide usar `Unificar`.
    - se bloquea unificacion cuando ambos pacientes tienen DPI distintos para evitar mezcla de identidad.
- Pendientes:
    - validar en entorno real 3 casos: unificar con historia en ambos expedientes, unificar con cobros hospitalarios y eliminar duplicado sin referencias.
    - evaluar fase futura de merge asistido con comparacion campo-a-campo antes de confirmar.

### 2026-04-15 - Habitaciones/Cirugias: notas operatorias compartidas por cuenta activa
- Objetivo: habilitar notas operatorias desde `Habitaciones` y compartirlas con `Cirugias` cuando el procedimiento se crea con `Asignar por habitacion`, conservando trazabilidad al finalizar cuenta.
- Archivos tocados:
    - src/main/java/com/medident/medident/model/CalProcedimiento.java
    - src/main/java/com/medident/medident/model/GmHabitacion.java
    - src/main/java/com/medident/medident/model/NotaOperatoriaCuenta.java
    - src/main/java/com/medident/medident/model/NotaOperatoriaCuentaEntry.java
    - src/main/java/com/medident/medident/model/NotaOperatoriaCuentaDocumento.java
    - src/main/java/com/medident/medident/repositories/NotaOperatoriaCuentaRepository.java
    - src/main/java/com/medident/medident/repositories/NotaOperatoriaCuentaEntryRepository.java
    - src/main/java/com/medident/medident/repositories/NotaOperatoriaCuentaDocumentoRepository.java
    - src/main/java/com/medident/medident/services/GmHabitacionService.java
    - src/main/java/com/medident/medident/services/NotaOperatoriaCuentaService.java
    - src/main/java/com/medident/medident/services/ArchivoStorageService.java
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/java/com/medident/medident/controllers/CirugiasController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/HabitacionNotasOperatoriasController.java
    - src/main/resources/templates/cirugias/index.html
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/gastos-medicos/habitaciones/notas-cuenta.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - se crea agregado `NotaOperatoriaCuenta*` para notas, entradas y documentos por `habitacionId + cuentaActivaUuid`.
    - se agrega `notaOperatoriaCuentaId` en `CalProcedimiento` y `cuentaActivaUuid` en `GmHabitacion`.
    - al crear/editar cirugia con switch de habitacion activo, se enlaza al expediente compartido; si luego se apaga switch no se rompe vinculo existente.
    - en `Cirugias` el boton `Notas` ahora usa resolvedor (`/cirugias/{id}/notas`) para redirigir a notas de habitacion cuando la cuenta sigue activa.
    - al cobrar/finalizar cuenta en `Habitaciones`, se marca expediente como finalizado y se copia snapshot al procedimiento principal para historial.
    - se agrega boton `Notas Operatorias` en `detalle.html` entre `Volver` y `Generar PDF` (amarillo oscuro, texto blanco), visible con paciente en cuenta activa.
- Pendientes:
    - validar flujo funcional end-to-end: habitacion sin cirugia, enlace con cirugia asignada, multiples cirugias en misma cuenta y cierre de cuenta.
    - confirmar en UI de historial de pacientes que el snapshot final de notas se refleja como esperado.

### 2026-04-15 - Estandar visual: boton Eliminar canonico y compacto en listados
- Objetivo: reemplazar la variacion de botones `Eliminar` en listados por el patron canonico circular rojo suave (referencia `Usuarios`), con tamano menor para optimizar espacio en columnas de acciones.
- Archivos tocados:
    - src/main/resources/static/css/app.css
    - src/main/resources/static/js/app.js
    - src/main/resources/templates/usuarios/lista.html
    - src/main/resources/templates/layout/page.html
    - docs/BITACORA_OPERATIVA.md
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se define clase global `btn-delete-icon` en `app.css` con tamano compacto (`34x34`), color rojo suave institucional y hover consistente.
    - se implementa normalizacion en `app.js` (`normalizeDeleteActionButtons`) para identificar botones/enlaces con texto `Eliminar` y `Eliminar ...` dentro de contextos de listado (`table`, `.table`, `.row-actions`, `.td-actions`, `.acciones-grid`) y aplicar el estilo canonico.
    - se agrega `MutationObserver` en `app.js` para re-aplicar normalizacion cuando las filas/acciones se renderizan de forma dinamica.
    - se evita transformar acciones de confirmacion tipo `Si, eliminar` para no degradar claridad en modales.
    - se reduce el boton de eliminar en `usuarios/lista.html` de `38px` a `34px` para alinear referencia base con el nuevo canon compacto.
    - se incrementa `staticVersion` a `medident-static-v9` para forzar recarga de assets en navegadores con cache.
- Pendientes:
    - validar visualmente en modulos de alto uso (Pacientes, Citas, Proveedores, Clinicas, Personal) que el boton canonico quede correctamente alineado en desktop y movil.

### 2026-04-15 - Optimizacion de tokens: indice ligero y protocolo operativo
- Objetivo: reducir lecturas repetitivas y compilaciones innecesarias, manteniendo cambio seguro en produccion.
- Archivos tocados:
    - AGENTS.md
    - docs/CONTEXTO_MEDIDENT.md
    - docs/INDICE_OPERATIVO.md
    - docs/BITACORA_OPERATIVA.md
    - docs/PROTOCOLO_TOKEN_GATING.md
    - docs/TOKEN_METRICAS_2_SEMANAS.md
    - codex/framework/core/token-policy.md
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se crea `INDICE_OPERATIVO` como fuente unica de entrada rapida por modulo con validacion minima.
    - se crea `BITACORA_OPERATIVA` (ventana corta 7-14 dias) para lectura diaria de bajo costo.
    - se formaliza `PROTOCOLO_TOKEN_GATING` con stop conditions y lectura por intencion.
    - compilacion se estandariza por hitos funcionales (controllers/services sensibles, seguridad/login y cierre de tarea).
    - se define contrato estable del indice (`modulo`, `paths_criticos`, `dependencias`, `riesgo`, `validacion`) para futura automatizacion.
- Pendientes:
    - ejecutar medicion de 2 semanas usando `docs/TOKEN_METRICAS_2_SEMANAS.md`.
    - ajustar filas del indice operativo conforme aparezcan nuevos modulos criticos.

### 2026-04-15 - Produccion DB/JPA: endurecimiento configurable sin cambio disruptivo
- Objetivo: reducir riesgo operativo en produccion permitiendo endurecer estrategia JPA por variable de entorno, manteniendo comportamiento actual por defecto.
- Archivos tocados:
    - src/main/resources/application-prod.properties
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - `spring.jpa.hibernate.ddl-auto` pasa a ser configurable por entorno (`JPA_DDL_AUTO`) con fallback `update` para no alterar el despliegue actual.
    - `spring.jpa.database-platform` queda configurable (`JPA_DATABASE_PLATFORM`) con fallback al dialecto PostgreSQL existente para mantener compatibilidad.
    - no se modifican claves internas `com.medident...` ni `medident.*`; cambio reversible y no disruptivo.
- Pendientes:
    - alinear variables de entorno de produccion para usar `JPA_DDL_AUTO=validate` cuando el esquema este estabilizado.

### 2026-04-13 - Doctores: especialidad manual cuando no exista en catalogo
- Objetivo: permitir que en `Doctores` se pueda capturar una especialidad nueva cuando no aparezca en el listado predefinido del formulario.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/DoctorController.java
    - src/main/resources/templates/doctores/nuevo.html
    - src/main/resources/templates/doctores/editar.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se agrego en `Nuevo doctor` y `Editar doctor` la opcion `No esta en la lista, agregar especialidad manual` con campo de texto para capturar especialidad personalizada.
    - el backend valida que siempre exista una especialidad valida: seleccionada del catalogo o escrita manualmente.
    - cuando la especialidad manual coincide con un rol conocido, se normaliza al catalogo existente; cuando es nueva, se conserva como texto libre y se asigna color de agenda por defecto.
    - se preserva compatibilidad con el esquema actual (`rol_medico` + `especialidad` legacy) sin cambios de base de datos.
- Pendientes:
    - validar en navegador alta y edicion de doctor con especialidad manual nueva y confirmar que se muestre correctamente en el listado de doctores.

### 2026-04-12 - General y Honorarios: filtro diario por defecto y comparacion parcial mas estricta
- Objetivo: evitar bloqueos falsos al capturar honorarios externos por apellido suelto y reducir la carga inicial de `Registro de Actividad` y `Auditoria` mostrando por defecto solo los registros del dia.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/HonorarioDoctorMatcherService.java
    - src/main/java/com/medident/medident/services/RegistroActividadService.java
    - src/main/java/com/medident/medident/controllers/RegistroActividadController.java
    - src/main/java/com/medident/medident/controllers/AuditoriaController.java
    - src/main/resources/templates/general/auditoria.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - la coincidencia parcial de honorarios ahora exige al menos dos palabras en el nombre manual, evitando que un apellido aislado como `Xuya` se bloquee por prefijo contra `Marco Aaron Xuya`.
    - `Registro de Actividad` aplica fecha de hoy por defecto desde backend y consulta solo los eventos de ese dia para bajar el volumen inicial de registros.
    - `Auditoria` abre tambien con fecha de hoy por defecto y se retiro la columna visible `Modulo / Submodulo` de la tabla para ordenar mejor la lectura, manteniendo ese dato en el modal de detalle.
    - la columna `Estado` en Auditoria se compacto para mejorar el balance visual del listado.
- Pendientes:
    - validar en navegador que `Xuya` ya pueda guardarse como externo sin disparar bloqueo y que nombres mas especificos como `Marco Xuya` o el nombre completo sigan detectando coincidencia con doctores registrados.
    - validar en `General > Registro de Actividad` y `General > Auditoria` que al entrar cargue automaticamente la fecha actual y mejore el rendimiento percibido con volumen alto de datos.

### 2026-04-11 - General: nuevo submodulo de Auditoria para Habitaciones, Emergencia y Farmacia
- Objetivo: crear `General > Auditoria` como bitacora funcional separada de `Registro de Actividad`, enfocada en trazabilidad investigable de cambios criticos en `Gastos Medicos > Habitaciones`, `Emergencia` y `Farmacia > Atencion`.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/JpaAuditingConfig.java
    - src/main/java/com/medident/medident/model/AuditoriaEvento.java
    - src/main/java/com/medident/medident/repositories/AuditoriaEventoRepository.java
    - src/main/java/com/medident/medident/dto/AuditoriaCambioItem.java
    - src/main/java/com/medident/medident/dto/AuditoriaEventoRow.java
    - src/main/java/com/medident/medident/services/AuditTrailService.java
    - src/main/java/com/medident/medident/services/AuditoriaHelper.java
    - src/main/java/com/medident/medident/controllers/AuditoriaController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/FarmaciaAtencionController.java
    - src/main/resources/templates/general/auditoria.html
    - src/main/resources/templates/general/index.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se creo una tabla nueva `auditoria_evento` y un servicio central `AuditTrailService` para registrar actor, modulo, submodulo, accion, entidad, resumen y `detalleJson` con diffs por campo.
    - `Registro de Actividad` se mantiene separado y enfocado en accesos/bloqueos; la nueva Auditoria queda orientada a investigacion de cambios operativos.
    - se aplico auditoria funcional explicita en puntos de negocio criticos de Habitaciones, Emergencia y Farmacia, evitando autoguardados menores o eventos GET sin valor investigativo.
    - se agrego enmascaramiento por defecto para transacciones, cuentas bancarias, vouchers y campos sensibles dentro de la presentacion del diff.
    - la nueva vista `General > Auditoria` incorpora filtros operativos, modal de detalle y exportaciones Excel/PDF sobre el resultado filtrado.
- Pendientes:
    - validar en navegador los flujos criticos auditados: crear/editar cuenta en Habitaciones y Emergencia, encamamiento, cierre/cobro, apertura/cierre de caja, cobro y anulacion de venta, y administracion de cuentas bancarias.
    - revisar con usuarios administrativos si el nivel actual de detalle para diagnostico/plan debe mantenerse resumido o endurecerse aun mas en una segunda fase.
    - extender en fase 2 la trazabilidad por historial puntual de registro (cuenta o venta) y correlacion con historicos persistidos.

### 2026-04-11 - Contabilidad: honorarios usa nombre vigente del doctor vinculado
- Objetivo: corregir que `Contabilidad > Honorarios Medicos` siguiera mostrando nombres viejos o deformados del snapshot historico aun despues de editar el doctor en la base de datos.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/ContabilidadHonorariosService.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - cuando el honorario trae `doctorId`, el reporte ahora prioriza `Doctor.nombre` desde la base actual y deja `doctorNombre` historico solo como respaldo.
    - se mantiene la especialidad vigente desde base cuando existe doctor vinculado, para que nombre y cargo queden sincronizados en pantalla y exportaciones.
- Pendientes:
    - validar en navegador `Contabilidad > Honorarios Medicos` y sus exportaciones Excel/PDF con doctores renombrados recientemente.

### 2026-04-11 - Emergencia: credito oculto en frontend
- Objetivo: retirar visualmente el flujo de `Credito` en Emergencia mientras queda disponible solo en backend para uso futuro.
- Archivos tocados:
    - src/main/resources/templates/emergencia/habitacion.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se elimino del bloque `Finalizar` el boton y modal de `Credito` en la vista de habitacion.
    - se actualizo el texto visible del cierre para no mencionar credito en el frontend.
    - en la lista principal se oculto el recuadro inferior de `Cuentas por cobrar` debajo de los totales, manteniendo la logica backend sin exponerla en UI.
- Pendientes:
    - validar en navegador que la vista de habitacion solo muestre `Pago parcial` y `Finalizar cuenta`, y que la lista ya no renderice el bloque inferior de creditos.

### 2026-04-11 - General: Registro de Actividad enfocado en accesos y bloqueos
- Objetivo: convertir `General > Registro de Actividad` en una bitacora especializada para `LOGIN`, `LOGOUT`, accesos denegados y bloqueos de login, con resumen de usuarios activos, filtros tipo Excel y exportaciones institucionales.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/RegistroActividadController.java
    - src/main/java/com/medident/medident/services/RegistroActividadService.java
    - src/main/java/com/medident/medident/services/RegistroActividadCleanupService.java
    - src/main/java/com/medident/medident/dto/RegistroActividadAccesoRow.java
    - src/main/java/com/medident/medident/dto/UsuarioSesionActivaRow.java
    - src/main/resources/templates/general/actividad.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - la vista deja fuera eventos genericos de usuarios/proveedores y ahora solo muestra `LOGIN`, `LOGOUT`, `ACCESO_DENEGADO` y `LOGIN_FALLIDO` clasificado como `BLOQUEO` cuando corresponde a rate limit o limite de sesiones.
    - se agrego un view-model especifico para la tabla y otro para usuarios con sesiones activas, evitando parseo directo en Thymeleaf.
    - `SessionRegistry` se reutiliza desde el servicio para construir el encabezado de usuarios activos y total de sesiones abiertas.
    - el modulo/submodulo visible se resuelve desde la ruta denegada con un resolver centralizado y, para eventos sin ruta, se usa la familia `Seguridad | Login` o `Seguridad | Logout`.
    - la tabla adopta filtros por columna tipo Excel, separadores `|` centrados y exportaciones Excel/PDF alineadas al patron visual reciente con verde oscuro y rojo oscuro.
    - la retencion automatica del cleanup sube de 10 a 15 dias y el subtitulo visible del modulo se actualiza a ese nuevo valor.
- Pendientes:
    - validar en navegador desktop y movil el nuevo encabezado de usuarios activos, la tabla con filtros por columna y la exportacion exacta de lo visible.
    - ejecutar pruebas funcionales reales para confirmar que accesos denegados muestren modulo/submodulo amigable en las rutas mas usadas del sistema.

### 2026-04-10 - Consultas: filtros por columna y exportacion elegante de lista
- Objetivo: agregar filtro tipo Excel por columna en la lista de Consultas y permitir exportar exactamente la data visible a Excel y PDF con encabezado institucional y logo.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/ConsultasController.java
    - src/main/resources/templates/citas/consultas.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se unifico la logica de filtrado para que pantalla, Excel y PDF reutilicen los mismos criterios (`q`, `fecha` y filtros por columna `cf0..cf7`).
    - la tabla de Consultas ahora incluye una segunda fila de encabezado con filtros por columna tipo Excel: fecha, nombre, edad, telefono, motivo, tipo, doctor asignado y doctor suplente.
    - se agregaron botones institucionales `Exportar a Excel` en verde oscuro y `Generar PDF` en rojo oscuro, ambos exportando solo las filas actualmente filtradas.
    - Excel y PDF incluyen logo `logo-multimedica-quiche.png`, titulo institucional, resumen de filtro aplicado y tabla estilizada.
- Pendientes:
    - validar en navegador que los filtros por columna respondan en vivo y que los exportables respeten exactamente la data visible.
    - recompilar completa sin `maven.resources.skip` cuando se libere el lock local sobre `src/main/resources/templates/citas/consultas.html`.

### 2026-04-10 - Reporte mensual: aclaracion explicita del modulo seleccionado
- Objetivo: evitar confusion al leer el Reporte Mensual cuando el switch superior mostraba `Habitaciones` pero el desglose y los datos realmente correspondian al modulo `Gastos Medicos`.
- Archivos tocados:
    - src/main/resources/templates/contabilidad/reporte-mensual.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se renombro la opcion visual del switch de `Habitaciones` a `Gastos Medicos` para alinearla con la logica interna del reporte.
    - el subtitulo superior ahora incluye explicitamente `Modulo: ...` junto al periodo visible.
- Pendientes:
    - validar en navegador que el subtitulo y el switch eliminen la ambiguedad entre `Gastos Medicos` y `Emergencia`.

### 2026-04-10 - Honorarios: bloqueo inteligente de doctores capturados como externos
- Objetivo: evitar que honorarios de doctores registrados se guarden como `Externo / no registrado` y luego queden fuera del submodulo de Honorarios Medicos en Contabilidad.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/HonorarioDoctorMatcherService.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se creo un matcher compartido para comparar nombre manual contra doctores activos con normalizacion de tildes, mayusculas y espacios.
    - ambos modulos exponen un endpoint liviano de coincidencia y reutilizan modal blur local para confirmar si el externo corresponde a un doctor de BD.
    - si hay coincidencia unica, el usuario puede convertir de inmediato a `Doctores`; si no, puede confirmar guardar como externo.
    - si hay multiples coincidencias, el modal obliga a elegir doctor desde buscador o confirmar explicitamente `No corresponde a ninguno`.
    - el backend repite la validacion con `confirmarHonorarioExterno` como red de seguridad ante bypass del frontend.
    - el texto visible del modo manual cambia de `Extra` a `Externo / no registrado` en Habitaciones y Emergencia.
- Pendientes:
    - validar en navegador ambos modulos cubriendo coincidencia unica, multiples coincidencias y guardado externo confirmado.
    - recompilar sin `maven.resources.skip` cuando se libere el lock local sobre `src/main/resources/templates/emergencia/habitacion.html`.

### 2026-04-10 - Agenda: colores por tipo corregidos y badge del doctor por especialidad
- Objetivo: actualizar Calendario/Agenda para que `Consulta` use azul marino, `Cirugías` use verde oscuro y cada evento muestre la etiqueta del doctor con el color configurado por especialidad en base de datos.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/resources/templates/citas/calendario.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se extendio `CalendarItem` para incluir especialidad y estilo visual del doctor, tomando `colorAgenda` directamente desde `Doctor`.
    - en consultas se usa `doctor_agenda_id` y en cirugias `cirujano_doctor_id` para pintar el badge del doctor solo cuando existe referencia real en base de doctores.
    - se invirtio el color visual por tipo en la agenda: `Consulta` queda en azul marino y `Cirugía` en verde oscuro.
    - se renombraron textos visibles de `Procedimiento` a `Cirugía/Cirugías` dentro del calendario (chips, resumen y modal de detalle).
- Pendientes:
    - validar en navegador vistas dia/semana/mes confirmando que cada doctor muestre su badge con color correcto y que consultas/cirugias respeten los nuevos colores.

### 2026-04-10 - Inicio: resumen de Consulta/Cirugía más limpio en modal
- Objetivo: ordenar visualmente el resumen abierto desde las tarjetas del inicio, eliminando datos vacíos o repetidos y retirando `Ubicación` del modal.
- Archivos tocados:
    - src/main/resources/templates/index.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se reestructuró el bloque `Resumen` del modal a filas clave/valor para mejorar lectura y evitar párrafos largos con datos mezclados.
    - en `Consulta` se oculta por completo el bloque lateral de `Ubicación/Quirófano`.
    - en `Cirugía/Procedimiento` se reemplazó ese bloque por `Quirófano`, manteniendo `Por asignar` cuando aún no existe dato.
    - se filtraron líneas redundantes del detalle (`Paciente`, `Ubicación`, `Quirófano`, `Programación` y encabezados repetidos) para que el resumen no repita lo que ya se muestra arriba.
    - en las tarjetas de `Consulta` del inicio se retiró el botón secundario de editar (ícono lápiz) para dejar una sola acción visual con lupa.
- Pendientes:
    - validar en navegador desde el inicio que consultas y cirugías abran el modal con espaciado limpio en desktop y en pantalla angosta.

### 2026-04-10 - Honorarios Medicos: subtotales por doctor en exportaciones Excel y PDF
- Objetivo: reflejar en los exportables de Honorarios Medicos los mismos subtotales por doctor ya visibles en la tabla del submodulo.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - Excel ahora agrupa filas por doctor, inserta encabezado de grupo y agrega fila `Subtotal Dr` antes del total general.
    - PDF reutiliza el mismo agrupado por doctor y muestra bloque por doctor con su subtotal al cierre de cada grupo.
    - se reutilizo la logica existente `agruparHonorariosPorDoctor(...)` para mantener coherencia entre vista web y exportaciones.
- Pendientes:
    - validar manualmente una exportacion con multiples doctores y otra filtrada a un solo doctor para confirmar subtotales y total general.

### 2026-04-09 - Login: evitar creacion de sesion en fallos de credenciales
- Objetivo: impedir que intentos de login fallidos creen `HttpSession` nueva innecesaria y generen acumulacion no deseada de sesiones anonimas.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/SecurityConfig.java
    - src/main/java/com/medident/medident/controllers/AuthController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se reemplazo el uso de `request.getSession(true)` en handlers/pre-filtro de login por redireccion a `/login?error&msg=...`, evitando forzar sesion en errores.
    - se agrego helper `redirigirLoginConMensaje(...)` para centralizar redireccion con mensaje URL-encoded.
    - `AuthController#login` ahora lee `msg` por query param y limpia fallback legacy de `LOGIN_ERROR_MSG`.
    - ajuste de estabilidad UI: `AuthController#login` crea sesion al renderizar `/login` para asegurar campos de autenticacion y token CSRF visibles al volver por `?logout`.
- Pendientes:
    - validar en navegador: `logout`, credenciales incorrectas, bloqueo por rate-limit y limite de sesiones, confirmando que siempre se muestren campos y mensaje correcto.

### 2026-04-09 - Reporte mensual: totales de barras en primer plano (Ingresos por dia)
- Objetivo: evitar que el total del dia se recorte cuando una barra queda alta en la grafica de `Ingresos por dia`.
- Archivos tocados:
    - src/main/resources/templates/contabilidad/reporte-mensual.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se dio mas espacio superior al contenedor de barras para que el tooltip del total no quede pegado al borde.
    - se reforzo el apilado visual (`z-index`) del tooltip y de la barra en hover para que el total quede al frente.
    - se mantuvo la logica de calculo de montos/alturas sin cambios; el ajuste fue solo visual.
- Pendientes:
    - validar en navegador con dias de monto alto que el tooltip se lea completo en desktop y en resoluciones angostas.

### 2026-04-09 - Paciente en cuenta: edad sin negativos + nuevo campo meses (Gastos Medicos y Emergencia)
- Objetivo: impedir edades negativas y permitir capturar `Meses` en la cuenta del paciente (solo snapshot de la cuenta, sin persistir en maestro de Pacientes).
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - src/main/java/com/medident/medident/model/GmHabitacion.java
    - src/main/java/com/medident/medident/model/EmHabitacion.java
    - src/main/java/com/medident/medident/services/GmHabitacionService.java
    - src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se agrego `pacienteEdadMeses` al snapshot de cuenta en `GmHabitacion` y `EmHabitacion`.
    - en UI se agrego campo `Meses` y la edad se etiqueto como `Edad (años)` con `min=0`, permitiendo usar solo años, solo meses o ambos.
    - en frontend se agrego saneamiento para evitar negativos en `Edad` y `Meses`.
    - en backend se bloquearon negativos con validacion y mensaje de error en ambos controladores.
    - `pacienteEdadMeses` se guarda/actualiza solo en la cuenta; al confirmar paciente registrado desde modulo Pacientes se deja en `null`.
    - autoguardado de diagnostico/plan conserva el valor de meses ya guardado en la cuenta.
- Pendientes:
    - validar en navegador ambos modulos: guardar con solo años, solo meses, ambos y con negativos (debe rechazar).
    - compilar nuevamente sin `maven.resources.skip` cuando se libere el lock local de `templates/emergencia/habitacion.html`.

### 2026-04-09 - Honorarios por doctor: retiro de droplists y busqueda en vivo unica
- Objetivo: simplificar el flujo de seleccion de doctor dejando solo buscador en vivo y eliminando los dos droplists de especialidad/doctor en Gastos Medicos y Emergencia.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se removieron de UI los selects `Rol (Especialidad)` y `Doctor` en modo BD de Honorarios.
    - se mantiene un unico campo `Buscar doctor` con dropdown en vivo por nombre o especialidad.
    - al escribir se invalida la seleccion previa y solo se permite enviar cuando el usuario selecciona un doctor desde la lista (se valida en submit).
    - se conserva el `doctorId` oculto como fuente oficial para persistir honorario de base de doctores.
- Pendientes:
    - validar en navegador ambos modulos que el flujo sea: escribir -> seleccionar en dropdown -> agregar honorario, sin necesidad de droplists.

### 2026-04-09 - Hardening de arranque: DoctorRoleColorSyncRunner no bloquea inicio por fallo transitorio de BD
- Objetivo: evitar que el sistema completo falle al iniciar cuando la sincronizacion de rol/color de doctores encuentra una caida momentanea de PostgreSQL.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/DoctorRoleColorSyncRunner.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se agrego manejo defensivo de excepciones en `DoctorRoleColorSyncRunner` para registrar warning y continuar el arranque.
    - se incorporaron logs de estado (sincronizacion deshabilitada, completada y fallo controlado).
    - se mantiene la sincronizacion cuando la BD responde, pero deja de ser un bloqueo fatal del startup.
- Pendientes:
    - reiniciar aplicacion y validar que, ante una reconexion/intermitencia de BD, el contexto web pueda terminar de iniciar.

### 2026-04-09 - Ajuste buscador de honorarios: dropdown seleccionable de doctores
- Objetivo: convertir el buscador de doctor en un autocompletado independiente que despliegue resultados clicables sin depender del select principal.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - el campo `Buscar doctor` ahora muestra un panel desplegable (`gm-ac-panel`) con coincidencias en vivo por nombre/especialidad.
    - al seleccionar un resultado del dropdown, se asigna automaticamente el `doctorId` y se sincroniza el select de doctor.
    - el select de doctor se mantiene como respaldo por especialidad y ya no depende del texto escrito en el buscador.
    - se mantiene cierre del panel por click fuera o tecla `Esc`.
- Pendientes:
    - validar en navegador que al escribir 2+ letras se abra el dropdown y que al elegir un doctor se pueda agregar honorario inmediatamente.

### 2026-04-09 - Honorarios medicos: buscador en vivo por doctor en Habitaciones y Emergencia
- Objetivo: agilizar la seleccion de doctores en Honorarios Medicos agregando un buscador en vivo debajo de Especialidad en los formularios de detalle.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se agrego el campo `Buscar doctor` debajo de `Especialidad`, alineado a la izquierda dentro de los campos BD de Honorarios.
    - el buscador en vivo reutiliza el endpoint existente con parametro `q`, manteniendo el filtro por especialidad (`rol`).
    - se aplico debounce de 220ms para reducir solicitudes y mejorar fluidez al escribir.
    - al refrescar la lista de doctores se preserva la seleccion si el doctor sigue en resultados; si no, se limpia el `doctorId` para evitar envios inconsistentes.
- Pendientes:
    - validar en navegador ambos modulos que el buscador responda en vivo por nombre/especialidad y que la seleccion final se guarde correctamente.

### 2026-04-09 - Totales en listas: separacion de Farmacia Global y Farmacia al Publico
- Objetivo: mostrar en la fila de totales de las listas de Habitaciones y Emergencia el monto de Farmacia al Publico por separado, manteniendo 5 rubros en una sola fila.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se separo el acumulado diario de farmacia en dos totales para lista: `rfTotalFarmaciaGlobal` y `rfTotalFarmaciaPublico`.
    - la deteccion de farmacia al publico en movimientos diarios se toma desde `descripcion` cuando contiene `[ORIGEN=EXTERNA]`.
    - en ambas vistas se cambio la grilla de `rf-tiles` a 5 columnas y se agrego la tarjeta `Farmacia al publico`.
    - se mantiene `Total general` como tarjeta destacada en fila inferior.
- Pendientes:
    - validar en navegador (Gastos Medicos y Emergencia) que la fila de 5 totales no haga salto de linea en resolucion desktop habitual.

### 2026-04-09 - Estandarizacion de separador `|` centrado en listados + aplicacion en Usuarios
- Objetivo: unificar visualmente los listados usando el separador vertical `|` centrado entre datos, tomando como referencia la lista de Pacientes y aplicandolo en Usuarios.
- Archivos tocados:
    - src/main/resources/templates/usuarios/lista.html
    - src/main/resources/static/css/app.css
    - src/main/resources/templates/pacientes/lista.html
    - docs/ESTANDAR_VISUAL_MEDIDENT.md
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se implemento `col-sep` como regla global en `app.css` para reutilizar el mismo separador en cualquier listado.
    - se incorporo la columna `|` centrada en encabezados y filas de `usuarios/lista.html`.
    - se retiro la definicion local duplicada de `col-sep` y `td-center` en `pacientes/lista.html` para usar la regla global.
    - se reforzo en el estandar visual que el separador dedicado `|` centrado debe usarse en listados tabulares del sistema.
- Pendientes:
    - replicar progresivamente esta regla en otros listados legacy que aun no usen `col-sep`.

### 2026-04-09 - Fix flujo Paciente Nuevo/Registrado en cuenta de Habitaciones y Emergencia
- Objetivo: corregir el bug donde al confirmar un paciente ya registrado en una cuenta nueva se disparaba validación de duplicado como si fuera paciente nuevo.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se incorporó `accionPaciente` en ambos flujos para separar explícitamente tres acciones: `GUARDAR_NUEVO`, `CONFIRMAR_REGISTRADO`, `ACTUALIZAR_CUENTA`.
    - `Paciente registrado` ahora confirma y asigna a la cuenta sin intentar crear paciente ni ejecutar comparación de duplicados de paciente nuevo.
    - cuando la cuenta ya tiene paciente, los datos personales quedan bloqueados en UI y el botón pasa a `Actualizar paciente`.
    - al pulsar `Actualizar paciente` se muestra modal blur de confirmación; al aceptar se habilita edición personal y se guarda solo en la cuenta (snapshot), sin tocar el registro maestro de Pacientes.
    - se actualizó texto visual a `Paciente registrado en la cuenta.` y el botón cambia dinámicamente según estado (`Guardar paciente`, `Confirmar paciente`, `Actualizar paciente`, `Guardar actualización`).
- Pendientes:
    - validar en navegador ambos módulos (Habitaciones y Emergencia) para los tres escenarios: nuevo, registrado y actualización en cuenta.
    - compilar nuevamente cuando se libere el bloqueo local de archivo en recursos (`AccessDeniedException` sobre `templates/emergencia/habitacion.html`).

### 2026-04-08 - Fix de arranque por SQL en migraciÃ³n de mÃ©todo de pago (MIXTO)
- Objetivo: corregir fallo de inicio de aplicaciÃ³n por error de sintaxis SQL en `MetodoPagoConstraintMigration`.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/MetodoPagoConstraintMigration.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se escaparon comillas simples en `allowedValuesSql` antes de construir el bloque `DO $$ ... EXECUTE ... $$` para PostgreSQL.
    - esto evita que la cadena SQL dinÃ¡mica se rompa al incluir valores como `'EFECTIVO','TARJETA','TRANSFERENCIA','MIXTO'`.
- Pendientes:
    - reiniciar la aplicaciÃ³n y confirmar que ya no aparece `BadSqlGrammarException` al ejecutar la migraciÃ³n al arranque.

### 2026-04-08 - CorrecciÃ³n de codificaciÃ³n UTF-8 en cobro/historial y eliminaciÃ³n de `| Tx:` redundante
- Objetivo: corregir textos con sÃ­mbolos raros en modales de cobro (incluyendo mixto) e historiales, y retirar el sufijo `| Tx:` en detalle por mÃ©todo cuando la transacciÃ³n ya se muestra arriba.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/resumen.html
    - src/main/resources/templates/emergencia/resumen.html
    - src/main/resources/templates/farmacia/atencion.html
    - src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html
    - src/main/resources/templates/historial-financiero/farmacia.html
    - src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se normalizaron etiquetas y textos visibles a espaÃ±ol correcto (tildes y Ã±) en los modales de cobro y vistas de historial.
    - se eliminÃ³ el `| Tx: ...` del detalle por mÃ©todo de pago en historial para evitar duplicidad con `No. TransacciÃ³n` mostrado en la cabecera del mÃ©todo.
    - se mantuvo `No. TransacciÃ³n` como etiqueta estÃ¡ndar en campos de cobro.
- Pendientes:
    - validaciÃ³n visual rÃ¡pida en navegador de los tres flujos de cobro (Habitaciones, Emergencia y Farmacia) para confirmar que no quedan textos con codificaciÃ³n incorrecta.
    - compilar nuevamente cuando se libere el bloqueo local del archivo `src/main/resources/templates/emergencia/resumen.html` (AccessDenied al copiar recursos).

### 2026-04-08 - Cobro mixto en Farmacia/Habitaciones/Emergencia con reflejo en historiales
- Objetivo: habilitar cobro mixto (efectivo/tarjeta/transferencia combinables) y asegurar que solo se confirme cuando la suma de pagos cubra el total de la cuenta/venta.
- Archivos tocados:
    - src/main/java/com/medident/medident/model/MetodoPagoFarmacia.java
    - src/main/java/com/medident/medident/model/MetodoPagoHospitalario.java
    - src/main/java/com/medident/medident/model/VentaFarmacia.java
    - src/main/java/com/medident/medident/model/CobroCuentaHospitalaria.java
    - src/main/java/com/medident/medident/model/VentaFarmaciaPagoDetalle.java
    - src/main/java/com/medident/medident/model/CobroCuentaHospitalariaPagoDetalle.java
    - src/main/java/com/medident/medident/controllers/FarmaciaAtencionController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java
    - src/main/java/com/medident/medident/controllers/HistorialFinancieroController.java
    - src/main/resources/templates/farmacia/atencion.html
    - src/main/resources/templates/gastos-medicos/habitaciones/resumen.html
    - src/main/resources/templates/emergencia/resumen.html
    - src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html
    - src/main/resources/templates/historial-financiero/farmacia.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se agregÃ³ `MIXTO` en mÃ©todos de pago hospitalario y farmacia.
    - se introdujeron entidades de detalle de pago por cobro/venta para registrar cada componente del mixto (mÃ©todo, monto, tx, cuenta bancaria y voucher cuando aplica).
    - en backend, el cierre valida que la suma de desglose coincida con el total y bloquea el cobro cuando falta cubrir la cuenta.
    - historial financiero y por habitaciÃ³n ahora calculan totales por detalles de pago cuando existen, preservando compatibilidad con registros antiguos.
    - en UI de resumen (Habitaciones/Emergencia) y venta en Farmacia se aÃ±adiÃ³ opciÃ³n `Mixto` con validaciÃ³n de suma y transacciones requeridas por mÃ©todo.
- Pendientes:
    - validaciÃ³n funcional manual en navegador: escenarios mixtos completos y errores esperados (suma incompleta, tx faltante, cuenta faltante).
    - ejecutar `mvn -DskipTests compile` completo cuando se libere el bloqueo local de archivo de recursos (`templates/gastos-medicos/habitaciones/historial/lista.html`).

### 2026-04-08 - Ajuste de constraint BD para permitir MIXTO en metodo_pago
- Objetivo: resolver falla de guardado al cobrar en mixto por restricciÃ³n CHECK en PostgreSQL (`metodo_pago`).
- Archivos tocados:
    - src/main/java/com/medident/medident/config/MetodoPagoConstraintMigration.java
    - src/main/java/com/medident/medident/controllers/FarmaciaAtencionController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se agregÃ³ migraciÃ³n automÃ¡tica al arranque para normalizar constraints CHECK en `cobro_cuenta_hospitalaria.metodo_pago` y `venta_farmacia.metodo_pago`, incluyendo `MIXTO`.
    - se restaurÃ³ persistencia de `MIXTO` en el mÃ©todo principal del cobro cuando hay mÃ¡s de un mÃ©todo aplicado.
    - el detalle por mÃ©todo (`pagosDetalle`) se mantiene para trazabilidad y cÃ¡lculo financiero.
- Pendientes:
    - reiniciar la aplicaciÃ³n para que ejecute la migraciÃ³n de constraints en base de datos.
    - validar en UI un cobro mixto completo en Gastos MÃ©dicos/Emergencia/Farmacia.

### 2026-04-08 - Honorarios Medicos: agrupacion por doctor con subtotales y orden de columnas
- Objetivo: facilitar lectura operativa del listado de honorarios agrupando por doctor y mostrando subtotal por grupo, ademas de mover `Dr` a columna #2 y `Especialidad` a columna #3.
- Archivos tocados:
    - src/main/resources/templates/contabilidad/honorarios-medicos.html
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - la vista web ahora renderiza bloques por doctor (`encabezado de grupo` + `filas` + `subtotal`), manteniendo total general al pie.
    - se reordeno la tabla y filtros a: `Fecha`, `Dr`, `Especialidad`, `Modulo`, `Habitacion`, `Paciente`, `Monto`.
    - se alineo el mismo orden de columnas en exportacion Excel y PDF, y en el filtrado backend por columnas (`tf0..tf6`).
    - el filtrado en cliente ahora oculta tambien encabezados/subtotales de grupos sin filas visibles.
- Pendientes:
    - validar en navegador con datos reales que la agrupacion y subtotales por doctor se perciban claros en desktop y movil.
    - confirmar con contabilidad si desean que Excel/PDF tambien incluyan fila de subtotal por doctor (actualmente solo la vista web los muestra).

### 2026-04-08 - Pulido final de tarjetas en listas de Habitaciones/Emergencia (marco doble, contraste y legibilidad)
- Objetivo: ajustar detalle visual de tarjetas para mejorar legibilidad y orden, corrigiendo ademÃ¡s el estado visual al volver desde detalle.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se aplicÃ³ marco doble azul marino por tarjeta usando borde exterior de `0.4mm` y borde interior de `0.2mm`.
    - se suavizÃ³ la tonalidad del contraste azul en `hover/selecciÃ³n` para evitar un cambio demasiado agresivo.
    - se reforzÃ³ el script de listas para limpiar `is-selected` en `pageshow`, evitando que la tarjeta quede marcada al regresar con el navegador.
    - en gastos mÃ©dicos, el texto de `Procedimiento` ahora permite hasta 2 lÃ­neas para mostrar mejor descripciones largas.
    - se dejÃ³ consistente emergencia con fecha auto-aplicable, botÃ³n `Exportar a Excel` y sÃ­mbolo de cama en encamamiento.
- Pendientes:
    - validar en navegador real (con botÃ³n AtrÃ¡s) que el contraste ya no se perciba â€œpegadoâ€.
    - confirmar si la tonalidad azul actual requiere un punto mÃ¡s claro u oscuro segÃºn preferencia visual final.

### 2026-04-08 - Ajuste final solicitado: marco doble mÃ¡s grueso + retorno de contraste azul marino
- Objetivo: reforzar presencia visual del marco en tarjetas y volver al azul marino institucional para estado hover/selecciÃ³n.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se aumentÃ³ el doble marco por tarjeta a borde exterior `0.7mm` e interior `0.35mm`.
    - se restaurÃ³ el fondo de contraste en `hover/selecciÃ³n` al azul marino `#0B1F3A`.
- Pendientes:
    - validaciÃ³n visual final en navegador para confirmar grosor y contraste en desktop/mÃ³vil.

### 2026-04-08 - Encabezado institucional en tarjetas (Habitaciones y Emergencia)
- Objetivo: mejorar orden visual colocando tÃ­tulo y acciones dentro de un encabezado azul marino redondeado, y dar un poco mÃ¡s de altura a las tarjetas de gastos mÃ©dicos.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - en ambas vistas, `gm-room-head` ahora usa fondo `#0B1F3A`, borde redondeado y padding interno para separar visualmente el encabezado de la informaciÃ³n.
    - los tÃ­tulos de habitaciÃ³n se fijaron en color blanco dentro del encabezado.
    - en gastos mÃ©dicos se aumentÃ³ ligeramente la altura mÃ­nima de tarjeta (`min-height`) para mejorar respiraciÃ³n del contenido.
- Pendientes:
    - validar en navegador que el nuevo encabezado mantenga buen contraste en hover/selecciÃ³n y en mobile.

### 2026-04-08 - CorrecciÃ³n visual del encabezado: solo nombre + acciones (estado en fondo blanco)
- Objetivo: ajustar el encabezado azul para que cubra Ãºnicamente nombre de habitaciÃ³n y botones, dejando `Estado` y resto de datos en el cuerpo blanco de la tarjeta.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se moviÃ³ el bloque `gm-room-meta` fuera de `gm-room-head` en ambas vistas.
    - el encabezado azul conserva Ãºnicamente tÃ­tulo + acciones, con margen blanco natural por el padding de la tarjeta.
    - se alineÃ³ verticalmente el encabezado (`align-items:center`) y se mantuvo tÃ­tulo en blanco.
- Pendientes:
    - validaciÃ³n visual rÃ¡pida con datos largos para confirmar truncado y espaciado final.

### 2026-04-08 - Refinamiento final de contraste en tarjetas (lÃ­nea de tÃ­tulo + sombra azul + barra total)
- Objetivo: limpiar el encabezado visual de tarjetas eliminando relleno, mover el contraste a contorno/sombra azul clara y destacar Ãºnicamente la barra de total en azul marino.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se retirÃ³ el fondo azul del encabezado (`gm-room-head`), dejando solo el tÃ­tulo subrayado con lÃ­nea fina.
    - el estado de `hover/selecciÃ³n` ahora usa sombra azul clara alrededor de la tarjeta, sin cambiar el fondo principal a oscuro.
    - la barra `Total` pasÃ³ a fondo azul marino con tipografÃ­a blanca para concentrar el contraste en esa franja.
    - se removieron overrides que forzaban blancos en meta/Ã­conos al seleccionar la tarjeta.
- Pendientes:
    - validaciÃ³n visual de intensidad de la sombra azul en distintos monitores (si se desea mÃ¡s suave o mÃ¡s fuerte).

### 2026-04-08 - Habitaciones/Emergencia: tarjetas por selecciÃ³n + switch de eliminaciÃ³n en lista + ajuste de totales en historial
- Objetivo: simplificar la vista de listas (abrir por selecciÃ³n de tarjeta), mover acciones a Ã­conos compactos, ocultar limpieza directa en detalle y corregir residuos en totales de historial al eliminar cuentas finalizadas.
- Archivos tocados:
    - src/main/java/com/medident/medident/model/GmHabitacion.java
    - src/main/java/com/medident/medident/model/EmHabitacion.java
    - src/main/java/com/medident/medident/services/GmHabitacionService.java
    - src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java
    - src/main/resources/templates/gastos-medicos/habitaciones/form.html
    - src/main/resources/templates/emergencia/form.html
    - src/main/resources/templates/gastos-medicos/habitaciones/lista.html
    - src/main/resources/templates/emergencia/lista.html
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
- Decisiones:
    - se agregÃ³ switch persistente `mostrarBotonEliminarEnLista` en creaciÃ³n/ediciÃ³n de habitaciÃ³n (GM/Emergencia) para activar o ocultar la `X` de eliminar en las listas.
    - se removieron botones grandes `Abrir/Editar/Eliminar` en listas; ahora abrir es por clic en tarjeta con contraste (hover/selecciÃ³n: fondo azul marino, texto blanco).
    - `Editar` pasa a Ã­cono circular pequeÃ±o superior derecho y en Emergencia se aÃ±adiÃ³ cÃ­rculo verde de encamamiento a la izquierda del lÃ¡piz.
    - la `X` de eliminaciÃ³n en lista solo aparece cuando el switch estÃ¡ activo; para no-admin muestra modal blur con mensaje de restricciÃ³n.
    - se retirÃ³ el botÃ³n de `Limpiar habitaciÃ³n` en vistas de detalle (GM/Emergencia) para reducir riesgo operativo desde esa pantalla.
    - al eliminar cuenta finalizada en historial, se relajÃ³ el filtro de movimientos vinculados (ya no depende de `"(cierre)"` en descripciÃ³n) para evitar residuos en totales generales.
- Pendientes:
    - validar visualmente en navegador (desktop/mÃ³vil) la experiencia de selecciÃ³n de tarjeta y clic de apertura.
    - validar en datos reales que la eliminaciÃ³n de cuenta finalizada retire completamente los montos de totales del historial general.
    - confirmar si desean reemplazar la letra `B` del cÃ­rculo de encamamiento por un Ã­cono SVG institucional del sistema.
    - ajuste aplicado posterior: `vista=general` en Historial ahora consolida desde `gm_resumen_historico` (no desde `gm_movimiento_cuenta`) para evitar que movimientos residuales reinyecten montos despuÃ©s de eliminar una cuenta finalizada.

### 2026-04-08 - Hardening de eliminaciones: solo ADMIN + blur + borrado integral en historial por habitacion
- Objetivo: corregir boton de limpiar habitacion (Gastos Medicos/Emergencia), restringir eliminaciones sensibles a ADMIN con alerta blur y agregar eliminacion integral de cuentas finalizadas en Historial por habitacion.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
    - src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html
    - src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java
    - src/main/java/com/medident/medident/repositories/GmResumenHistoricoRepository.java
    - src/main/java/com/medident/medident/repositories/CobroCuentaHospitalariaRepository.java
    - src/main/resources/templates/pacientes/lista.html
    - src/main/java/com/medident/medident/controllers/PacienteController.java
    - src/main/resources/templates/citas/consultas.html
    - src/main/resources/templates/cirugias/index.html
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/resources/templates/layout/topbar.html
    - src/main/java/com/medident/medident/controllers/MedicamentoController.java
    - src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java
    - src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java
- Decisiones:
    - en detalle de habitacion (GM y Emergencia) se corrigio el submit del modal de limpiar usando `requestSubmit(...)` para evitar fallas al disparar click sobre boton oculto.
    - se agrego endpoint `POST /gastos-medicos/historial/cuentas/{resumenUuid}/eliminar` con restriccion ADMIN y borrado en cascada de `gm_resumen_historico`, `cobro_cuenta_hospitalaria` y movimientos de cierre relacionados en `gm_movimiento_cuenta`.
    - en Historial por habitacion (tabla de cuentas finalizadas / pagos) se agrego boton de eliminar circular rojo junto a PDF bajo `Acciones`, con confirmacion blur y modal de restriccion para no-admin.
    - se restringio eliminacion de paciente, consulta y procedimiento/cirugia a ADMIN en backend y frontend (modal blur de accion restringida para no-admin).
    - en topbar de alertas de inventario, los botones de descartar (individual y masivo) ahora son operables solo por ADMIN; para no-admin se muestra modal blur de accion restringida.
    - se agrego manejo masivo para farmacia en `POST /medicamentos/alertas/{inventarioOrigen}/descartar-todas` con control ADMIN.
- Pendientes:
    - validar en navegador (ADMIN y no-admin) los flujos: limpiar habitacion, eliminar en historial por habitacion, eliminar paciente/consulta/cirugia y descartar alertas de topbar.
    - correr compilacion completa cuando se libere el bloqueo de archivo local (`AccessDenied` sobre `templates/cirugias/index.html` al copiar recursos).

### 2026-04-08 - Reporte Mensual: cierre final de UX (auto-filtros) + export institucional
- Objetivo: aplicar los ajustes finales de experiencia solicitados para dejar el submodulo listo para operacion diaria y entregables gerenciales.
- Archivos tocados:
    - src/main/resources/templates/contabilidad/index.html
    - src/main/resources/templates/contabilidad/reporte-mensual.html
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
- Decisiones:
    - en `contabilidad/index` se retiro el centrado de `Reporte Mensual` para dejarlo debajo de `Honorarios Medicos` (segunda fila, columna izquierda).
    - en `reporte-mensual` se elimino la busqueda de paciente, filtro de metodo de pago y los botones de aplicar/descargar del bloque superior.
    - `Excel` y `PDF` se movieron a la esquina superior derecha de la tarjeta principal, con estilos institucionales (`Excel` verde oscuro, `PDF` rojo oscuro).
    - se reemplazo picker modal de mes por dos `droplist` (`Mes` y `Ano`) con valor por defecto en curso.
    - la vista ahora se actualiza automaticamente al cambiar `Mes`, `Ano` o `Modulo` (submit automatico del formulario).
    - se ajusto alineacion vertical de cards inferiores para que los recuadros de `Distribucion` queden alineados horizontalmente con los de `Ingresos por Dia`; se redujo tamano de etiqueta para evitar desborde de texto.
    - export Excel refinado con nombre institucional: `Reporte Mensual - Multimedica Quiche - <Mes> <Ano>.xlsx` (tambien aplicado a PDF).
    - se conservaron hojas detalladas (`Resumen`, `Detalle`, `Honorarios`) y se reforzo estilo con cabeceras oscuras y layout limpio para lectura operativa.
- Pendientes:
    - validar visualmente en navegador real que la posicion del tercer card en `Contabilidad` coincida exactamente con la expectativa en todos los breakpoints.
    - validar con operacion que el rango de anos en droplist (actual -5 a +1) cubra todos los escenarios historicos deseados.

### 2026-04-08 - Contabilidad Reporte Mensual: ajustes visuales de UX + picker mensual + Excel honorarios detallado
- Objetivo: refinar el submodulo `Reporte Mensual` con UI mas clara y exportacion Excel de mayor detalle segun referencia operativa.
- Archivos tocados:
    - src/main/resources/templates/contabilidad/index.html
    - src/main/resources/templates/contabilidad/reporte-mensual.html
    - src/main/java/com/medident/medident/services/ContabilidadReporteMensualService.java
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
- Decisiones:
    - en `contabilidad/index` se movio `Reporte Mensual` a una segunda fila (tarjeta full-width centrada) para evitar colision visual.
    - en `reporte-mensual` se reemplazo selector de modulo por dos botones tipo switch (`Habitaciones` / `Emergencia`) con estilo verde oscuro.
    - se incorporo picker mensual modal centrado con blur de fondo.
    - se ajustaron acciones superiores y dropdown `Descargar` con estilos institucionales: `Excel` verde oscuro y `PDF` rojo oscuro (texto blanco).
    - se corrigio grafica de ingresos por dia usando altura en pixeles para evitar barras planas.
    - se removio columna `Modulo` de tabla web, reordenando columnas con `Paciente` como segunda y `Procedimiento` como tercera; el modulo activo ahora se refleja en un titulo superior azul oscuro.
    - el Excel se ampliÃ³ a 3 hojas (`Resumen`, `Detalle`, `Honorarios`) con formato de bordes/cabeceras oscuras y listado detallado de honorarios por doctor/cargo/origen/monto por paciente.
- Pendientes:
    - validar en UI real que el picker de mes y los botones de modulo cubran completamente el flujo operativo en desktop y movil.
    - confirmar con contabilidad si desean mantener tambien detalle de honorarios agrupado por paciente en una cuarta hoja opcional.

### 2026-04-08 - Contabilidad: nuevo submodulo Reporte Mensual (dashboard + listado + exportaciones)
- Objetivo: crear en Contabilidad un submodulo para consolidar ingresos mensuales por paciente (mes completo o mes en curso), con dashboard visual, listado detallado y exportacion a Excel/PDF.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/ContabilidadReporteMensualService.java
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/java/com/medident/medident/repositories/CobroCuentaHospitalariaRepository.java
    - src/main/resources/templates/contabilidad/reporte-mensual.html
    - src/main/resources/templates/contabilidad/index.html
- Decisiones:
    - se agrego servicio especializado `ContabilidadReporteMensualService` para mantener logica desacoplada del controller.
    - el reporte mensual toma base de `GmResumenHistorico` y cruza cobros por `resumenUuid` para mostrar metodo de pago y referencia de boleta/transaccion.
    - se agrego dashboard con KPI (total ingresado, pacientes unicos, registros, ticket promedio), grafica de ingresos por dia y distribucion por rubro.
    - se incluyo clasificacion operativa de atencion (consulta/cirugia/emergencia) para visualizacion rapida en dashboard.
    - el listado incluye filtros generales y filtros por columna tipo Excel (`tf0..tf11`), y las exportaciones Excel/PDF respetan dichos filtros visibles.
    - en `contabilidad/index` se agrego tarjeta de acceso a `Reporte Mensual`.
- Pendientes:
    - validar en UI con datos reales que la clasificacion de `consulta/cirugia` por texto de procedimiento sea suficiente; si hace falta, mover a campo estructurado.
    - confirmar con operacion si `No. Boleta` debe mapearse a `numero_transaccion` o a un correlativo adicional.

### 2026-04-07 - Cierre visual/contable final: Resumen + PDF + Historial con Farmacia Global y Farmacia al Publico
- Objetivo: completar el cierre de cambios contables para mostrar en resumen, PDF e historial financiero la separacion de farmacia (`Global` y `al Publico`), manteniendo `TOTAL CUENTA` destacado en verde oscuro y tablas centradas con separadores visuales.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java
    - src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java
    - src/main/resources/templates/gastos-medicos/habitaciones/resumen.html
    - src/main/resources/templates/gastos-medicos/habitaciones/resumen-pdf.html
    - src/main/resources/templates/emergencia/resumen.html
    - src/main/resources/templates/emergencia/resumen-pdf.html
    - src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html
    - src/main/resources/templates/gastos-medicos/habitaciones/historial/historial-pdf.html
- Decisiones:
    - se extendieron DTOs de resumen (GM y Emergencia) para exponer `totalFarmaciaGlobal` y `totalFarmaciaPublico`, conservando `totalFarmacia` como suma total para compatibilidad.
    - los items de farmacia de resumen ahora guardan/leen `origen`, permitiendo etiquetar correctamente (`Farmacia Global` vs `Farmacia al Publico`) en resumen web y PDF.
    - en historial financiero se agregaron acumulados y columnas por fila para `Farmacia Global` y `Farmacia al Publico` en vista general y por habitacion; los totales globales pasaron a una fila de 5 tarjetas antes del `Total General`.
    - para mejorar trazabilidad futura en vista general desde movimientos, la descripcion de movimientos de farmacia ahora incluye marca de origen (`[ORIGEN=...]`) al cerrar cuenta.
    - se reforzo presentacion visual de tablas en historial (centrado, separadores `|` y tipografia ligeramente mas compacta) y se mantuvo `TOTAL CUENTA / Total General` destacado en verde oscuro.
- Pendientes:
    - validar en UI con datos reales (incluyendo historicos antiguos sin `origen`) que la distribucion entre `Farmacia Global` y `Farmacia al Publico` se interprete como esperado.
    - liberar bloqueo de archivo en entorno local para permitir `mvn compile` completo con copia de recursos (fallo puntual por `AccessDenied` en `templates/emergencia/resumen-pdf.html`).

### 2026-04-07 - Habitaciones (Gastos Medicos y Emergencia): limpiar solo ADMIN + separacion Farmacia Global / Farmacia al Publico
- Objetivo: restringir `Limpiar habitacion` a perfil `ADMIN` y separar operativa/contable de farmacia en dos grupos visibles (`Farmacia Global` y `Farmacia al Publico`) con total independiente para cada uno.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
- Decisiones:
    - backend: `POST /{id}/eliminar` en ambos controladores ahora valida usuario actual y bloquea accion cuando no es `ADMIN`, retornando mensaje `No es posible realizar esta acciÃ³n sin Administrador.`.
    - frontend: el boton `Limpiar habitacion` conserva posicion/estilo, pero usa flag de permiso (`gmPuedeLimpiarHabitacion`) y muestra modal con blur de accion restringida para no-admin.
    - farmacia: se renombro `Farmacia Interna` a `Farmacia de Uso Interno` y `Farmacia Externa` a `Farmacia al Publico` en dropdowns, etiquetas de items y metadatos de busqueda.
    - se agrego nueva tarjeta de ingreso exclusiva para `Farmacia al Publico` (origen fijo `EXTERNA`) para operacion separada dentro de la misma seccion.
    - ajuste posterior de UX: `Farmacia al Publico` se movio a una tarjeta/seccion independiente entre `Farmacia Global` y `Hospitalizacion e insumos` (ya no anidada dentro de la tarjeta de Farmacia Global).
    - totales: se exponen y consumen dos acumulados separados (`totalFarmaciaGlobal`, `totalFarmaciaPublico`) y el `TOTAL Cuenta` ahora se muestra como tile verde oscuro en la cuadricula 2x3.
- Pendientes:
    - validar en UI con usuario ADMIN y no-admin que el modal de restriccion aparezca al intentar limpiar habitacion sin permisos.
    - validar que los dos formularios de farmacia agreguen correctamente items y que los totales (Global/Publico/TOTAL Cuenta) reflejen los cambios esperados.
    - liberar bloqueo de archivo en entorno local (AccessDenied sobre `templates/emergencia/habitacion.html`) para completar compilacion Maven.

### 2026-04-07 - Bloqueo de cuenta sin paciente en Habitaciones (Gastos Medicos y Emergencia)
- Objetivo: impedir que se agreguen consumos/cargos a la cuenta cuando la habitacion aun no tiene paciente guardado o asignado.
- Archivos tocados:
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
- Decisiones:
    - se agrego modal bloqueante centrado con blur (`Paciente requerido`) en ambos modulos, reutilizando la base visual canonica de modales.
    - se agrego guard en frontend para bloquear submit de formularios de `Farmacia`, `Hospitalizacion e insumos`, `Laboratorios` y `Honorarios` cuando no hay paciente asignado.
    - se mantuvieron sin bloqueo los formularios de eliminacion/actualizacion existentes para no alterar el comportamiento operativo ya establecido.
    - en Gastos Medicos se reforzo el estado de paciente con `data-has-paciente` para validar tanto por DPI como por nombre guardado.
- Pendientes:
    - validar en UI con usuario operativo que el modal aparezca en los cuatro flujos de agregado cuando la habitacion no tiene paciente y que desaparezca al guardar paciente.

### 2026-04-07 - Contabilidad: Honorarios Medicos (fecha mas compacta, navegacion diaria y exportacion segun filtros visibles)
- Objetivo: mejorar usabilidad del filtro de fecha en modo dia, aplicar fecha automaticamente al seleccionar y hacer que exportaciones Excel/PDF respeten los filtros de tabla tipo Excel visibles en pantalla.
- Archivos tocados:
    - src/main/resources/templates/contabilidad/honorarios-medicos.html
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
- Decisiones:
    - se hizo mas angosto el bloque de fecha y se agregaron flechas compactas `â€¹` y `â€º` para avanzar/retroceder por dia en modo `Dia`.
    - los date pickers ahora usan `data-submit-form="nearest"` para aplicar automaticamente al elegir fecha (sin requerir click adicional en `Aplicar filtros`).
    - `Exportar Excel` se estandarizo en verde oscuro con texto blanco y `Imprimir PDF` en rojo oscuro con texto blanco.
    - se conectaron los filtros de cabecera `tf0..tf6` al backend para vista y exportaciones, de modo que Excel/PDF salgan solo con las filas filtradas actualmente.
    - se sincronizan links de exportacion en cliente al cambiar filtros de tabla para mantener consistencia sin recargar pagina.
- Pendientes:
    - validar en produccion que la exportacion coincida con filtros combinados (fecha/rango + especialidad/doctor + filtros por columna).

### 2026-04-07 - Recetas: doctor manual en Nueva Receta + simplificacion de pantalla + firma PDF sin recuadro
- Objetivo: ajustar el flujo operativo de Recetas para usar campo manual de doctor en `Nueva Receta`, quitar la tarjeta `Base de doctores` y simplificar la seccion de firma en PDF para favorecer salida en una sola pagina.
- Archivos tocados:
    - src/main/resources/templates/recetas/index.html
    - src/main/resources/templates/recetas/nueva.html
    - src/main/java/com/medident/medident/controllers/RecetaController.java
- Decisiones:
    - en `/recetas` se dejo solo la tarjeta `Nueva receta` y se elimino el recuadro `Base de doctores`.
    - en `/recetas/nueva` se reemplazo el selector de doctor por campo manual `Dr.` (`doctorNombre`) y se habilito generacion de PDF sin dependencia de doctores activos en BD.
    - en backend (`/recetas/libre`) se prioriza `doctorNombre` manual y se mantiene compatibilidad con `doctorId` como fallback.
    - en PDF se retiro el cuadro con texto `Espacio libre para firma y sello`, dejando solo espacio en blanco sobre la linea del nombre del doctor.
    - se compactaron margenes/espaciados del PDF para mejorar probabilidad de salida en una sola pagina.
- Pendientes:
    - validar con recetas reales de texto largo que sigan saliendo en una pagina; si un caso excede por contenido extenso, evaluar recorte adicional de espaciados o limite visual por seccion.

### 2026-04-07 - Recetas: robustez PDF para evitar 500 + ajuste visual institucional de firma/sello
- Objetivo: corregir error 500 al generar receta libre y dejar el PDF final con presentacion elegante institucional (marco fino, logo principal y zona de firma/sello lista para entrega al paciente).
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/RecetaController.java
- Decisiones:
    - se reforzo `agregarLogo(...)` para intentar primero `logo-multimedica-quiche.webp` y, si la lectura falla por compatibilidad del motor PDF, aplicar fallback automatico a `logo-multimedica-quiche.png` sin romper la generacion del documento.
    - se ajusto el marco de pagina a grosor real `0.25mm` (conversion a puntos PDF) para un acabado mas fino y elegante.
    - se reemplazo el cierre anterior por un bloque dedicado de `Firma y sello del medico`, dejando espacio libre visible debajo del contenido medico para firma y sello.
- Pendientes:
    - validar en produccion con una receta real que el PDF abre en la pestaÃ±a nueva sin 500 y que el bloque de firma/sello cumple el flujo operativo del doctor.

### 2026-04-06 - Contabilidad: filtro RolMedico operativo en Honorarios MÃ©dicos
- Objetivo: hacer que el filtro `Rol (Especialidad)` en `Contabilidad > Honorarios MÃ©dicos` muestre y filtre por los roles reales de doctores (`RolMedico`) aunque los histÃ³ricos no traigan `cargo`.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/ContabilidadHonorariosService.java
    - src/main/resources/templates/contabilidad/honorarios-medicos.html
- Decisiones:
    - `rolesDisponibles` ahora se arma desde el catÃ¡logo de doctores en BD (`Doctor.getEspecialidad()`), no solo desde `cargo` del histÃ³rico.
    - para cada fila del reporte, si existe `doctorId`, el rol se resuelve prioritariamente desde el doctor en BD; si no, se usa `cargo` histÃ³rico como fallback.
    - se mantiene compatibilidad con datos legacy y con el flujo actual de exportaciÃ³n Excel/PDF.
    - en UI, el combo `Doctor` ahora depende del `Rol`: al seleccionar un rol, solo muestra doctores de ese rol, manteniendo la opciÃ³n `Todos` en ambos filtros.
    - se ajustÃ³ layout de filtros para dejar `Doctor` en la misma fila a la derecha de `Rol`, con campo `Fecha` mÃ¡s compacto.
    - se agregaron filtros rÃ¡pidos por columna en la cabecera de la tabla (estilo Excel) y separadores visuales `|` centrados entre columnas.
    - los filtros de tabla ahora persisten al recargar usando URL (`tf0..tf6`) y `localStorage` como fallback.
- Pendientes:
    - validar en producciÃ³n que el combo `Rol (Especialidad)` ya liste todos los roles y que al combinar con filtro de doctor devuelva resultados esperados.

### 2026-04-06 - SecurityConfig: hardening de redirecciÃ³n y extracciÃ³n de IP
- Objetivo: reducir riesgo de redirecciÃ³n externa y spoof de IP en auditorÃ­a/rate-limit sin cambiar flujos funcionales de login.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/SecurityConfig.java
- Decisiones:
    - en manejo de `CsrfException`, la redirecciÃ³n por `Referer` ahora solo permite destinos internos validados (mismo host/contexto).
    - se eliminÃ³ la redirecciÃ³n directa a `Referer` sin validaciÃ³n para prevenir open redirect.
    - `extraerIp(...)` ahora confÃ­a `X-Forwarded-For`/`X-Real-IP` Ãºnicamente cuando la peticiÃ³n viene de proxy confiable (loopback/private/link-local), con validaciÃ³n de formato IP.
    - si no hay proxy confiable o cabeceras invÃ¡lidas, se usa `request.getRemoteAddr()`.
- Pendientes:
    - monitorear logs de actividad/login en producciÃ³n para confirmar que la IP reportada se mantiene consistente detrÃ¡s del proxy de Render/Cloudflare.

### 2026-04-06 - ProducciÃ³n Render: robustez de datasource JPA para evitar caÃ­da por Dialect/JDBC metadata
- Objetivo: prevenir fallos de arranque en Render cuando cambian nombres de variables de entorno de base de datos (`Unable to determine Dialect without JDBC metadata`).
- Archivos tocados:
    - src/main/resources/application-prod.properties
    - render.yaml
- Decisiones:
    - `spring.datasource.*` en prod ahora acepta fallback por mÃºltiples nombres: `DB_*`, `SPRING_DATASOURCE_*`, `DATABASE_*`, `JDBC_DATABASE_URL`.
    - se agregÃ³ `spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect` como respaldo explÃ­cito para Hibernate.
    - en `render.yaml` se declararon variables alternativas de datasource para evitar desalineaciÃ³n entre dashboard y app.
- Pendientes:
    - confirmar en Render que al menos un set completo de variables (`URL`, `USERNAME`, `PASSWORD`) estÃ© configurado con valores vÃ¡lidos.

### 2026-04-06 - Render blueprint: alineaciÃ³n de nombre de servicio Ãºnico
- Objetivo: evitar recreaciÃ³n/despliegue accidental del servicio legado `medident` y dejar un Ãºnico servicio objetivo para producciÃ³n.
- Archivos tocados:
    - render.yaml
- Decisiones:
    - se desactivÃ³ el blueprint en repo dejando `render.yaml` sin servicios (`services: []`) para evitar creaciÃ³n automÃ¡tica de servicios en Render.
- Pendientes:
    - en Render, desactivar/eliminar el Blueprint activo y conservar solo el servicio manual `Multimedica Quiche`.

### 2026-04-06 - Limpieza de warnings de arranque JPA en deploy (sin cambio de comportamiento)
- Objetivo: reducir alertas de startup en produccion sin riesgo funcional.
- Archivos tocados:
    - src/main/resources/application-prod.properties
    - src/main/resources/application-dev.properties
- Decisiones:
    - se elimino `spring.jpa.properties.hibernate.dialect` en prod (Hibernate 6 selecciona dialecto automaticamente para PostgreSQL).
    - se declaro explicitamente `spring.jpa.open-in-view=true` en dev/prod para mantener exactamente el comportamiento actual y evitar warning de configuracion implicita.
- Pendientes:
    - en una fase posterior, evaluar migrar a `spring.jpa.open-in-view=false` de forma controlada revisando vistas con carga lazy.

### 2026-04-06 - Agenda: correccion de doble prefijo Dr./Dra. en selects de medicos
- Objetivo: evitar que en Nueva Consulta / Editar Consulta / Nuevo Procedimiento se muestre `Dr. Dr.` o `Dr. Dra.` en el selector de medicos.
- Archivos tocados:
    - src/main/java/com/medident/medident/model/Doctor.java
    - src/main/resources/templates/citas/nueva-consulta.html
    - src/main/resources/templates/citas/editar.html
    - src/main/resources/templates/citas/nuevo-procedimiento.html
- Decisiones:
    - se agrego `getNombreConTitulo()` en `Doctor` para mostrar el nombre con titulo solo cuando haga falta.
    - si el nombre ya inicia con `Dr.`, `Dra.`, `Doctor` o `Doctora`, se respeta tal cual y no se vuelve a anteponer.
    - los selects de agenda ahora usan `d.nombreConTitulo` en lugar de concatenar `Dr. ` manualmente.
- Pendientes:
    - validar visualmente en UI que todos los nombres se vean correctos en filtros y dropdowns de agenda.

### 2026-04-06 - Doctores: color de agenda automatico por RolMedico + sincronizacion en BD + plantilla Excel actualizada
- Objetivo: dejar conectado el catalogo de doctores para que el color de agenda se asigne automaticamente por RolMedico (colores oscuros), actualizar datos existentes en BD y ajustar plantilla/importacion Excel para este flujo.
- Archivos tocados:
    - src/main/java/com/medident/medident/model/Doctor.java
    - src/main/java/com/medident/medident/controllers/DoctorController.java
    - src/main/java/com/medident/medident/services/DoctorImportService.java
    - src/main/java/com/medident/medident/config/DoctorRoleColorSyncRunner.java
    - src/main/resources/templates/doctores/nuevo.html
    - src/main/resources/templates/doctores/editar.html
- Decisiones:
    - se definio regla central `colorAgendaPorRol(...)` en `Doctor` y se aplica automaticamente al asignar `RolMedico`.
    - mapeo oscuro por rol:
      `CIRUJANO->VINO`, `MEDICINA_INTERNA->AZUL_OSCURO`, `GINECOLOGO->MORADO_OSCURO`, `PEDIATRA->TEAL_OSCURO`, `TRAUMATOLOGIA->NARANJA_QUEMADO`, `TECNICO_ANESTESIA->GRIS_GRAFITO`, `ANESTESIOLOGO->VERDE_OSCURO`, `TERAPISTA->TEAL_OSCURO`, `OTORRINOLARINGOLOGO->MORADO_OSCURO`.
    - al crear/editar doctor, el backend fuerza color segun rol para mantener consistencia del sistema.
    - se agrego sincronizacion al iniciar (`DoctorRoleColorSyncRunner`) para actualizar doctores existentes con rol detectado y color correspondiente.
    - plantilla/importacion Excel ahora permite `Color Agenda` opcional (vacÃ­o o `AUTO`) y, en esos casos, aplica color automatico por rol.
    - en formularios de doctores se mostro el campo de color como automatico por especialidad para evitar confusion operativa.
- Pendientes:
    - validar en entorno real que al arrancar aplicacion se reflejen colores por rol en la lista de doctores.
    - si se requiere en futura fase, definir override manual por doctor sin perder color base por rol.

### 2026-04-06 - Filtros de medico por especialidad en Consulta/Procedimiento y ajuste de Honorarios Doctor
- Objetivo: agregar filtro de Especialidad + selector de Medico en Nueva Consulta y Nuevo Procedimiento; reforzar en Honorarios que el selector obligatorio aplica solo al modo Doctor (BD), manteniendo Extra sin cambios.
- Archivos tocados:
    - src/main/resources/templates/citas/nueva-consulta.html
    - src/main/resources/templates/citas/nuevo-procedimiento.html
    - src/main/resources/templates/emergencia/habitacion.html
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
- Decisiones:
    - en Nueva Consulta se agrego filtro `Especialidad (filtro)` que filtra el select `Dr. Asignado` del catalogo activo sin tocar backend.
    - en Nuevo Procedimiento se agrego filtro `Especialidad (filtro)` para el select `Cirujano` usando los doctores cargados en vista.
    - en Honorarios (Emergencia/Gastos Medicos) se mantuvo `Extra` igual y en modo Doctor se cambio el placeholder de doctor a `-- Selecciona doctor --` para claridad con campo requerido.
    - se reutiliza la especialidad mostrada en UI (compatibilidad con migracion a `RolMedico`) sin romper filtros existentes.
- Pendientes:
    - validar en UI que al filtrar especialidad solo aparezcan medicos de esa especialidad y que al cambiar filtro se limpie seleccion invalida.
    - confirmar con operacion si se desea preseleccionar automaticamente la especialidad del medico ya seleccionado al editar.

### 2026-04-06 - Doctores: migracion funcional de Especialidad a RolMedico (manteniendo etiqueta Especialidad)
- Objetivo: normalizar la especialidad medica a un catalogo cerrado (`RolMedico`) para mejorar filtros y consistencia operativa, manteniendo en UI el termino "Especialidad".
- Archivos tocados:
    - src/main/java/com/medident/medident/model/Doctor.java
    - src/main/java/com/medident/medident/controllers/DoctorController.java
    - src/main/java/com/medident/medident/services/DoctorImportService.java
    - src/main/resources/templates/doctores/nuevo.html
    - src/main/resources/templates/doctores/editar.html
- Decisiones:
    - se agrego `Doctor.RolMedico` con los valores: `CIRUJANO`, `MEDICINA_INTERNA`, `GINECOLOGO`, `PEDIATRA`, `TRAUMATOLOGIA`, `TECNICO_ANESTESIA`, `ANESTESIOLOGO`, `TERAPISTA`, `OTORRINOLARINGOLOGO`.
    - se agrego columna nueva `rol_medico` (enum string) y se dejo compatibilidad con datos legacy de `especialidad`.
    - `getEspecialidad()` ahora devuelve la etiqueta del rol medico para no romper filtros y vistas existentes que consumen "Especialidad".
    - formularios de doctores ahora usan selector de `rolMedico` con etiqueta visual "Especialidad".
    - importacion Excel mantiene columna "Especialidad", pero valida contra el catalogo de `RolMedico`.
    - se agregaron alias de compatibilidad para parseo (`GINECOLOGIA` -> `GINECOLOGO`, `TRAUMATOLOGO` -> `TRAUMATOLOGIA`, `OTORRINOLARINGOLOGIA` -> `OTORRINOLARINGOLOGO`).
    - en UI de doctores se aclaro que PIN/firma/sello quedan en fase futura y que actualmente no se solicita PIN para recetas.
- Pendientes:
    - validar con tu archivo `plantilla_doctores.xlsx` la importacion masiva real y corregir filas con especialidad fuera de catalogo si aparecieran.
    - definir en una fase posterior si `colorAgenda` debe heredarse por rol medico con opcion de override por doctor.

### 2026-04-05 - Layout movil: scroll global libre y viewport natural sin afectar desktop
- Objetivo: mejorar usabilidad movil habilitando scroll libre de toda la pagina, evitando escala forzada de escritorio y asegurando continuidad visual del rail lateral.
- Archivos tocados:
    - src/main/resources/templates/layout/page.html
    - src/main/resources/templates/layout/topbar.html
    - src/main/resources/static/js/app.js
- Decisiones:
    - se actualizo version estatica a `medident-static-v4`.
    - en `<=980px` se usa viewport natural (`width=device-width`) y se desactiva el modo `desktop-touch-pan`.
    - en `<=980px` se eliminaron min-width forzados de 1280 para habilitar scroll nativo de pagina.
    - se agrego fondo lateral fijo azul marino en movil para que el sidebar se vea continuo en toda la altura visible.
    - en `<=980px` la fila de modulos de topbar se ancla al inicio (`justify-content:flex-start`) para mantener la secuencia visual igual a desktop.
    - en movil se fuerza `scrollLeft=0` en `.tb-center` al refrescar layout para evitar que el navegador deje visible una seccion intermedia y parezca desordenada.
- Pendientes:
    - validar en telefono real que el scroll sea natural en `/general`, `/gastos-medicos/habitaciones` y `/farmacia/atencion`.
    - cerrar cualquier proceso que bloquee `app.js` y volver a correr compilacion para verificacion tecnica completa.

### 2026-04-05 - Permiso de lectura de cuentas de transferencia para cobros hospitalarios
- Objetivo: permitir que usuarios de Gastos Medicos/Emergencia puedan listar cuentas bancarias de transferencia al cobrar, sin habilitar creacion/edicion/eliminacion de cuentas.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/SecurityConfig.java
- Decisiones:
    - se habilito solo `GET /farmacia/transferencia/cuentas` para `ROLE_ADMIN`, `MOD_FARMACIA`, `MOD_GASTOS_MEDICOS` y `MOD_EMERGENCIA_247`.
    - se mantiene `"/farmacia/**"` restringido a `ROLE_ADMIN` y `MOD_FARMACIA`, por lo que `POST/PUT/DELETE` de cuentas siguen bloqueados para perfiles de cobro hospitalario.
- Pendientes:
    - validar con usuario operativo (perfil enfermeria/gastos medicos) que ya cargue el dropdown de cuentas al cobrar por transferencia.

### 2026-04-05 - Ajuste de plantillas de correo y switch Jornada Medica en Agenda
- Objetivo: eliminar menciones de MEDIDENT en correos de agenda/nomina, personalizar saludo con nombre del doctor y agregar switch `Jornada Medica` para omitir notificaciones al crear consulta/procedimiento.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/AgendaNotificacionService.java
    - src/main/java/com/medident/medident/model/Cita.java
    - src/main/java/com/medident/medident/model/CalProcedimiento.java
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/resources/templates/citas/nueva-consulta.html
    - src/main/resources/templates/citas/editar.html
    - src/main/resources/templates/citas/nuevo-procedimiento.html
    - src/test/java/com/medident/medident/manual/EnviarCorreosDemo.java
- Decisiones:
    - correos de agenda ahora usan saludo con nombre del doctor (`Doctor(a) <Nombre>`) y marca `Multimedica Quiche`.
    - detalle de correo usa `Ubicacion: Multimedica Quiche` (sin direccion ni enlaces).
    - se agrego bandera persistente `jornadaMedica` en `Cita` y `CalProcedimiento`.
    - en altas de consulta/procedimiento, si `jornadaMedica=true`, se omite envio automatico de correo al doctor.
    - se agrego switch visual en Nueva Consulta, Editar Consulta y Nuevo/Editar Procedimiento para mantener estado al editar.
- Pendientes:
    - validar en UI operativa que el switch quede claro para recepcion/agenda.

### 2026-04-05 - Integracion Resend + ICS en Agenda y correo de Nomina desde Personal
- Objetivo: activar envio productivo de correos con Resend, adjuntar archivos `.ics` al crear consultas/cirugias y resolver boletas de nomina usando correo vigente desde base de Personal.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/CorreoService.java
    - src/main/java/com/medident/medident/services/IcsService.java
    - src/main/java/com/medident/medident/services/AgendaNotificacionService.java
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/java/com/medident/medident/services/NominaBoletaEmailService.java
    - src/main/resources/application-dev.properties
    - src/main/resources/application-prod.properties
    - .env.example
    - render.yaml
- Decisiones:
    - `CorreoService` opera por proveedor configurable (`smtp` o `resend`) via `medident.mail.provider`.
    - agenda notifica solo al doctor asignado (`doctor_agenda_id` / `cirujano_doctor_id`) y omite envio si no hay correo.
    - al crear consulta/cirugia se adjunta un `.ics` con inicio+duracion y ubicacion fija `Multimedica Quiche`.
    - envio de boletas resuelve correo desde `Personal` por `personalId` al momento del envio (no desde snapshot historico).
    - llaves/API secrets quedan solo por variables de entorno, sin hardcode.
- Pendientes:
    - cargar variables `RESEND_API_KEY` y `RESEND_FROM_EMAIL` reales en entorno.
    - prueba funcional de envio real (agenda + nomina) en entorno desplegado.

### 2026-04-05 - Agenda: doctor desde base de doctores y persistencia de doctorId
- Objetivo: asegurar que Nueva Consulta y Nuevo Procedimiento seleccionen doctor desde catalogo de Doctores y persistan identificador para futuras notificaciones por correo.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/CitaController.java
    - src/main/java/com/medident/medident/model/Cita.java
    - src/main/java/com/medident/medident/model/CalProcedimiento.java
    - src/main/resources/templates/citas/nueva-consulta.html
    - src/main/resources/templates/citas/editar.html
    - src/main/resources/templates/citas/nuevo-procedimiento.html
- Decisiones:
    - se agregaron referencias persistentes `doctor_agenda_id` en `Cita` y `cirujano_doctor_id` en `CalProcedimiento`.
    - `Dr. Asignado` en consultas y `Cirujano` en procedimientos ahora se seleccionan desde `Doctor` activos.
    - se mantiene snapshot de nombre (`doctorAsignado` / `cirujano`) para compatibilidad visual e historica.
    - si existe registro historico sin `doctorId`, se intenta resolver por nombre para preseleccionar en edicion.
- Pendientes:
    - integrar Resend y archivos `.ics` usando los nuevos `doctorId`.
    - ajustar envio de boletas para resolver correo desde base `Personal` al momento del envio.

### 2026-04-05 - Vinculo de cierre hospitalario con ID de paciente e historial clinico
- Objetivo: corregir que los cierres de cuenta de Gastos Medicos y Emergencia se vinculen al `pacienteId` correcto y aparezcan en Historial Clinico.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/PacienteController.java
    - src/main/java/com/medident/medident/repositories/CobroCuentaHospitalariaRepository.java
- Decisiones:
    - la resolucion de `pacienteId` en cierre ahora usa datos normalizados y acotados por clinica (DPI, correo, telefono y nombre).
    - se agrego compatibilidad en Historial Clinico para incluir cobros antiguos sin `pacienteId` cuando coinciden por DPI o nombre del paciente.
    - se mantuvo deduplicacion por `id` de cobro para evitar registros repetidos.
- Pendientes:
    - validar en entorno funcional el caso reportado hoy (habitacion 6 de Gastos Medicos) y confirmar que ya aparece en Historial Clinico del paciente.

### 2026-04-05 - Nomina solo mensual (se elimina quincenal)
- Objetivo: simplificar flujo de Nomina para trabajar solo con periodos mensuales
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/resources/templates/contabilidad/nomina-v2.html
    - src/main/resources/templates/contabilidad/nomina-historial.html
- Decisiones:
    - se retiro la opcion `Quincenal` de Nomina e Historial
    - quedan `Mensual` y `Rango meses` para consulta acumulada multi-mes
    - el boton `Historial de pagos` se mantiene en esquina superior derecha de la tarjeta principal
- Pendientes:
    - validar en UI con usuarios operativos que el flujo mensual cubre todos los casos

### 2026-04-05 - Envio real de boletas por correo y ajuste de cabecera en Nomina
- Objetivo: mover el acceso de historial a la cabecera y habilitar envio SMTP real de boletas con servicio reutilizable
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/java/com/medident/medident/services/CorreoService.java
    - src/main/java/com/medident/medident/services/NominaBoletaPdfService.java
    - src/main/java/com/medident/medident/services/NominaBoletaEmailService.java
    - src/main/resources/templates/contabilidad/nomina-v2.html
    - src/main/resources/application-dev.properties
    - src/main/resources/application-prod.properties
    - pom.xml
- Decisiones:
    - `Historial de pagos` se ubico en la esquina superior derecha de la card principal de Nomina
    - se creo `CorreoService` generico para futuros modulos (adjuntos y cuerpo de texto)
    - nomina ahora envia PDF de boleta por correo y solo marca enviada cuando el envio SMTP fue exitoso
    - configuracion SMTP se activa via propiedades `medident.mail.*` y `spring.mail.*` con variables de entorno
- Pendientes:
    - configurar credenciales SMTP reales en entorno y validar entrega con cuenta de prueba

### 2026-04-05 - Ajuste de Nomina: periodos quincenal/mensual y historial separado
- Objetivo: simplificar uso del submodulo Nomina con periodos mas naturales (quincenal/mensual), rango por meses y mover historial a vista independiente
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/resources/templates/contabilidad/nomina-v2.html
    - src/main/resources/templates/contabilidad/nomina-historial.html
- Decisiones:
    - se reemplazo filtro de dia/rango por `quincenal`, `mensual` y `rango_meses`
    - quincenal se calcula automaticamente segun fecha base (1-15 o 16-fin de mes)
    - rango avanzado ahora se maneja por meses (`month`) para rapidez operativa
    - historial de pagos se movio a una ruta propia con boton verde oscuro de acceso desde nomina
- Pendientes:
    - integrar envio real SMTP para boletas (actualmente solo se marca estado enviado)

### 2026-04-05 - Submodulo Personal y Nomina funcional (fase 2)
- Objetivo: habilitar base de datos de Personal en General y activar flujo operativo de Nomina en Contabilidad con confirmacion, historial y boleta PDF
- Archivos tocados:
    - src/main/java/com/medident/medident/model/Personal.java
    - src/main/java/com/medident/medident/repositories/PersonalRepository.java
    - src/main/java/com/medident/medident/repositories/NominaPagoHistorialRepository.java
    - src/main/java/com/medident/medident/services/PersonalImportService.java
    - src/main/java/com/medident/medident/services/ContabilidadNominaService.java
    - src/main/java/com/medident/medident/controllers/PersonalController.java
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/java/com/medident/medident/config/SecurityConfig.java
    - src/main/resources/templates/general/index.html
    - src/main/resources/templates/personal/lista.html
    - src/main/resources/templates/personal/nuevo.html
    - src/main/resources/templates/personal/editar.html
    - src/main/resources/templates/contabilidad/nomina.html
- Decisiones:
    - `Personal` queda como submodulo de `General` con plantilla Excel + importacion por correo como llave de actualizacion
    - `/personal/**` usa permisos de `MOD_GENERAL` (y `ROLE_ADMIN`)
    - Nomina calcula sueldo base desde mensual + (turnos * monto por turno), con bonos/horas extra/descuentos configurables por persona
    - la accion de envio de boletas marca estado `boletaEnviada=true` en historial para control administrativo
    - cada registro de historial puede imprimir su boleta individual en PDF institucional con logo
- Pendientes:
    - integrar envio real por correo SMTP (actualmente se marca envio en historial)
    - agregar exportacion Excel consolidada de nomina por periodo si se requiere

### 2026-04-05 - Nuevo modulo Contabilidad y reporte de Honorarios Medicos (fase 1)
- Objetivo: habilitar modulo Contabilidad con acceso exclusivo ADMIN y submodulo funcional de Honorarios Medicos con filtros y exportaciones
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/java/com/medident/medident/services/ContabilidadHonorariosService.java
    - src/main/resources/templates/contabilidad/index.html
    - src/main/resources/templates/contabilidad/honorarios-medicos.html
    - src/main/resources/templates/contabilidad/nomina.html
    - src/main/resources/templates/layout/sidebar.html
    - src/main/java/com/medident/medident/config/SecurityConfig.java
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/resources/templates/acceso-denegado.html
- Decisiones:
    - `/contabilidad/**` queda restringido a `ROLE_ADMIN` sin agregar permisos modulares nuevos
    - se agrego acceso en sidebar entre Historial Financiero y Certificaciones
    - el reporte de Honorarios Medicos consume `gm_resumen_historico` y solo incluye items vinculados a base de doctores (`BASE_DOCTORES` o con `doctorId`)
    - se incorporaron campos `doctorId` y `origen` en el detalle JSON historico de honorarios para trazabilidad
    - exportaciones Excel/PDF usan logo institucional `logo-multimedica-quiche.png` por compatibilidad de librerias
- Pendientes:
    - construir submodulo Nomina completo (personal, calculo, historial y boletas)
    - extender reporte de honorarios con agrupaciones avanzadas por doctor y resumen mensual

### 2026-04-05 - Honorarios duales (manual y vinculados a base de doctores)
- Objetivo: habilitar en Gastos Medicos y Emergencia el flujo dual de honorarios con filtros por rol/especialidad y doctor, dejando trazabilidad para Contabilidad
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - src/main/java/com/medident/medident/services/GmHabitacionService.java
    - src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java
    - src/main/java/com/medident/medident/model/GmHonorarioMedicoItem.java
    - src/main/java/com/medident/medident/model/EmHonorarioMedicoItem.java
    - src/main/resources/templates/gastos-medicos/habitaciones/detalle.html
    - src/main/resources/templates/emergencia/habitacion.html
- Decisiones:
    - manual y BD conviven en la misma tarjeta de honorarios con selector de modo
    - se agrego filtro por rol (especialidad) y doctor con opcion "Todos" por defecto en dropdowns
    - honorarios vinculados guardan `doctorId` y `origen=BASE_DOCTORES`
    - honorarios manuales guardan `origen=MANUAL` para excluirlos del futuro submodulo de Honorarios Medicos en Contabilidad
- Pendientes:
    - construir el nuevo submodulo Contabilidad/Honorarios Medicos consumiendo solo items `BASE_DOCTORES`
    - agregar exportacion Excel/PDF del submodulo con logo institucional

### 2026-04-05 - Base API de doctores para honorarios en Gastos Medicos y Emergencia
- Objetivo: preparar backend para dropdown de Rol (especialidad) y Doctor en honorarios, reutilizando la base de doctores activos
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java
    - src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se usa `Doctor.especialidad` como fuente de "Rol"
    - se agregaron endpoints JSON `/api/doctores/roles` y `/api/doctores` en ambos controladores
    - filtros soportados por rol y bÃºsqueda (`q`) sobre nombre/especialidad
- Pendientes:
    - conectar estos endpoints en `detalle.html` y `habitacion.html` con soporte dual manual/BD
    - persistir `doctorId` en items de honorario para trazabilidad en reportes de Contabilidad

### 2026-04-05 - Ajuste de viewport movil y sidebar en layout global
- Objetivo: corregir zoom inicial en movil sin alterar desktop y asegurar que la barra azul marino del sidebar llegue al fondo en movil sin scroll independiente del sidebar
- Archivos tocados:
    - src/main/resources/templates/layout/page.html
    - src/main/resources/static/js/app.js
    - src/main/resources/static/css/app.css
- Decisiones:
    - se mantiene base visual desktop (`width=1280`) y se aplica escala controlada solo en dispositivos tactiles con ancho menor a 1280
    - se aplico ajuste temprano de viewport en `head` para evitar arranque visual agrandado
    - se restringio el cambio al modo `app-desktop-only.desktop-touch-pan` para no impactar desktop
    - se forzo sidebar movil a cubrir de `top:0` a `bottom:0` con `min-height:100dvh`
    - se evito scroll independiente del sidebar en movil (`overflow-y:hidden`)
    - se incremento version estatica a `medident-static-v3`
- Pendientes:
    - validar en dispositivos reales Android/iOS la apertura inicial en modo movil normal y en modo "sitio para computadora"
    - confirmar en pantallas con notch/barras dinamicas que no quede espacio blanco inferior en sidebar

### 2026-04-04 - Ajuste de regla de concurrencia de sesiones
- Objetivo: corregir la regla operativa documentada para concurrencia de sesiones por rol
- Archivos tocados:
    - codex/skills/medident-spring-security-auditor/SKILL.md
- Decisiones:
    - ADMIN queda documentado con hasta 5 sesiones concurrentes
    - otros usuarios quedan documentados con hasta 3 sesiones concurrentes
    - AGENTS.md no requeria cambio porque no contenia esos valores numericos
- Pendientes:
    - validar en la configuracion real de Spring Security que la implementacion coincida con esta regla

### 2026-04-04 - Base de migracion a Codex
- Objetivo: dejar reglas permanentes del proyecto para uso en Codex
- Archivos tocados:
    - AGENTS.md
    - docs/CONTEXTO_MEDIDENT.md
    - docs/BITACORA_ACTUAL.md
    - docs/ESTANDAR_VISUAL_MEDIDENT.md
    - docs/MODULO_REPORTES_PLAN.md
- Decisiones:
    - usar AGENTS.md como instruccion durable del repo
    - separar contexto largo en docs
- Pendientes:
    - completar comandos reales de build/test del proyecto
    - actualizar bitacora con siguientes cambios reales

### 2026-04-04 - Arranque funcional del submodulo Recetas
- Objetivo: habilitar entrada real del submodulo Recetas y dejar operativo el flujo de receta libre sin dependencia de paciente registrado
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/RecetaController.java
    - src/main/resources/templates/recetas/index.html
    - src/main/resources/templates/recetas/nueva.html
- Decisiones:
    - `/recetas` queda como pantalla de entrada oficial del submodulo
    - nueva receta usa paciente en texto libre y doctor activo desde base de doctores
    - se mantiene compatibilidad con ruta antigua desde paciente (`/pacientes/{id}/recetas/nueva`) redirigiendo al flujo libre con nombre sugerido
    - el PDF incluye logo institucional, marco fino y nombre de archivo oficial `Receta - Nombre del Paciente - DD-MM-YYYY.pdf`
- Pendientes:
    - implementar validacion de PIN para firma/generacion de receta
    - agregar envio por WhatsApp y correo con trazabilidad
    - evaluar persistencia opcional de recetas libres para historial futuro

### 2026-04-09 - Correccion definitiva de flujo Paciente Registrado en Gastos Medicos
- Objetivo: evitar que al confirmar un paciente registrado se intente registrar uno nuevo y dispare alerta de duplicado por DPI.
- Archivos tocados:
    - src/main/java/com/medident/medident/services/GmHabitacionService.java
    - docs/BITACORA_ACTUAL.md
- Decisiones:
    - se elimino la auto-creacion/validacion de paciente desde `GmHabitacionService.guardarPaciente`.
    - el servicio de habitacion ahora solo persiste el snapshot del paciente en la cuenta.
    - el alta de nuevos pacientes en modulo Pacientes queda exclusivamente en el controlador (`GUARDAR_NUEVO`), evitando cruces con `CONFIRMAR_REGISTRADO`.
- Pendientes:
    - validar en UI los 3 escenarios: `Paciente nuevo`, `Paciente registrado` y `Actualizar paciente`.
    - confirmar en ambiente real que no vuelve a aparecer el modal "Paciente ya registrado" al confirmar un paciente registrado.

### 2026-04-15 - Paginacion server-side en listados criticos
- Objetivo: reducir carga inicial y mejorar velocidad percibida en listas de alto volumen con paginas de 25 filas.
- Archivos tocados:
    - src/main/java/com/medident/medident/controllers/PacienteController.java
    - src/main/java/com/medident/medident/controllers/ConsultasController.java
    - src/main/java/com/medident/medident/controllers/CirugiasController.java
    - src/main/java/com/medident/medident/controllers/RegistroActividadController.java
    - src/main/java/com/medident/medident/controllers/AuditoriaController.java
    - src/main/java/com/medident/medident/controllers/ContabilidadController.java
    - src/main/java/com/medident/medident/services/RegistroActividadService.java
    - src/main/java/com/medident/medident/services/AuditTrailService.java
    - src/main/java/com/medident/medident/repositories/PacienteRepository.java
    - src/main/java/com/medident/medident/repositories/CitaRepository.java
    - src/main/java/com/medident/medident/repositories/CalProcedimientoRepository.java
    - src/main/java/com/medident/medident/repositories/GmResumenHistoricoRepository.java
    - src/main/resources/templates/layout/ui.html
    - src/main/resources/static/css/app.css
    - src/main/resources/templates/layout/page.html
    - src/main/resources/templates/pacientes/lista.html
    - src/main/resources/templates/citas/consultas.html
    - src/main/resources/templates/cirugias/index.html
    - src/main/resources/templates/general/actividad.html
    - src/main/resources/templates/general/auditoria.html
    - src/main/resources/templates/contabilidad/reporte-mensual.html
- Decisiones:
    - estandar de pagina fijo en `size=25` con `page` visible 1-based en URL.
    - paginador visual global pequeno en `layout/ui.html` con estado activo verde oscuro.
    - se mantiene exportacion Excel/PDF sobre dataset filtrado completo de cada modulo.
    - se incremento `staticVersion` a `medident-static-v8` por cambios globales de `app.css`.
- Pendientes:
    - validar en QA funcional la navegacion de pagina + filtros por modulo, especialmente en Consultas y Actividad.
    - evaluar refinamiento de filtros de columnas actualmente asistidos por frontend para llevarlos todos a backend en una fase posterior.

### 2026-04-17 - Notas operatorias: nuevo bloque Cierre en flujo Cirugias/Habitaciones
- Objetivo: agregar el campo `Cierre` en Notas Operatorias entre `Hallazgos` y `Complicaciones`, con el mismo comportamiento de entradas guardadas/autosave.
- Archivos tocados:
    - src/main/java/com/medident/medident/model/CirugiaNotaEntry.java
    - src/main/java/com/medident/medident/model/NotaOperatoriaCuentaEntry.java
    - src/main/java/com/medident/medident/model/CalProcedimiento.java
    - src/main/java/com/medident/medident/model/NotaOperatoriaCuenta.java
    - src/main/java/com/medident/medident/controllers/CirugiasController.java
    - src/main/java/com/medident/medident/controllers/HabitacionNotasOperatoriasController.java
    - src/main/java/com/medident/medident/services/NotaOperatoriaCuentaService.java
    - src/main/java/com/medident/medident/config/NotaOperatoriaCierreMigration.java
    - src/main/resources/templates/cirugias/ver.html
    - src/main/resources/templates/gastos-medicos/habitaciones/notas-cuenta.html
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - se crea `Campo.CIERRE` en ambos tipos de entrada (`CirugiaNotaEntry` y `NotaOperatoriaCuentaEntry`) para mantener simetria funcional.
    - se agrega `notaCierre` en `CalProcedimiento` y `NotaOperatoriaCuenta` para persistir borrador/autosave.
    - se extiende autosave y sincronizacion de cierre de cuenta para copiar tambien `notaCierre` a la cirugia principal.
    - en PDF de Cirugia se agrega `Borrador actual (Cierre)` y `Cierre (Entradas)`.
    - se agrega migracion idempotente `NotaOperatoriaCierreMigration` para:
        - crear columnas `nota_cierre` si no existen
        - actualizar checks de `campo` para aceptar `CIERRE` en tablas de entradas.
- Pendientes:
    - validar visualmente en QA el orden exacto del bloque (`Hallazgos -> Cierre -> Complicaciones`) en ambas vistas.
    - validar creacion/eliminacion/carga de entradas guardadas de `Cierre` en Cirugias y en Notas de Habitacion.

### 2026-04-17 - Reversion de SUPERADMIN y normalizacion a ADMIN
- Objetivo: quitar el rol `SUPERADMIN` por problemas operativos y retornar al esquema previo de roles con `ADMIN` como rol administrativo.
- Archivos tocados:
    - src/main/java/com/medident/medident/config/DataLoader.java
    - src/main/java/com/medident/medident/config/SecurityModelAdvice.java
    - src/main/java/com/medident/medident/config/UsuarioRolConstraintMigration.java
    - src/main/java/com/medident/medident/controllers/UsuarioController.java
    - src/main/java/com/medident/medident/model/RolUsuario.java
    - src/main/java/com/medident/medident/model/Usuario.java
    - src/main/resources/templates/usuarios/form.html
    - src/main/resources/application-dev.properties
    - src/main/resources/application-prod.properties
    - docs/BITACORA_ACTUAL.md
    - docs/BITACORA_OPERATIVA.md
- Decisiones:
    - se elimino la creacion/aseguramiento de `SUPERADMIN` desde `DataLoader`.
    - se agrega normalizacion automatica de usuarios existentes con rol `SUPERADMIN` hacia `ADMIN`.
    - se ajusto migracion de constraint de roles para dejar de permitir `SUPERADMIN`.
    - se retiro `SUPERADMIN` del enum de roles y de la UI/formulario de usuarios.
    - se elimino la propiedad `app.superadmin.username` de perfiles `dev` y `prod`.
- Pendientes:
    - validar en ambiente productivo que usuarios historicos con `SUPERADMIN` queden con `ADMIN` despues del primer arranque.
    - confirmar login/menus con usuario `admin` en flujo completo.




## 2026-04-17 - Habitaciones / Gastos M�dicos - Notas de Evoluci�n por d�a + adjuntos con t�tulo
- Objetivo:
  - Reemplazar el flujo de evoluci�n en cuenta activa de habitaci�n por captura diaria (d�a a d�a) con autoguardado.
  - Mejorar adjuntos para incluir t�tulo, mini preview y apertura de documento en pesta�a nueva.

- Archivos tocados:
  - `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`
  - `src/main/resources/templates/gastos-medicos/habitaciones/notas-cuenta.html`
  - `src/main/java/com/medident/medident/controllers/HabitacionNotasOperatoriasController.java`
  - `src/main/java/com/medident/medident/services/ArchivoStorageService.java`
  - `src/main/java/com/medident/medident/model/NotaOperatoriaCuentaDocumento.java`
  - `src/main/java/com/medident/medident/config/NotaOperatoriaCierreMigration.java`
  - `src/main/java/com/medident/medident/controllers/PacienteController.java`

- Decisiones t�cnicas:
  - Se conserva la arquitectura de `NotaOperatoriaCuenta` y `NotaOperatoriaCuentaEntry` para evitar refactor disruptivo.
  - Evoluci�n por d�a se modela como entradas `EVOLUCION` independientes (t�tulo + contenido), con endpoint nuevo de actualizaci�n para autoguardado (`POST /notas-cuenta/entry/{id}/update`).
  - Se agrega endpoint de visualizaci�n inline (`GET /notas-cuenta/docs/{id}/view`) para preview/lectura r�pida sin descarga forzada.
  - Adjuntos incorporan `titulo` persistido en BD (`nota_operatoria_cuenta_documento.titulo`) con migraci�n idempotente y fallback a nombre original.
  - Se mantiene limpieza operativa al finalizar cuenta v�a flujo existente (`finalizarCuenta` + `limpiarCuentaCompleta`), sin alterar rutas cr�ticas de cobro/cierre.

- Integridad de historial:
  - En historial cl�nico de paciente, para notas de cuenta de habitaci�n se toma tambi�n `notaEvolucion` cuando no exista diagn�stico pre/post, mejorando trazabilidad cl�nica de este nuevo flujo.

- Pendientes sugeridos:
  - Validar en entorno funcional con 1 cuenta real: crear 2-3 d�as de evoluci�n, adjuntar imagen/PDF con t�tulo, cerrar cuenta, y verificar visualizaci�n en historial del paciente.

## 2026-04-17 - Correcci�n de alcance (segundo pase): Notas de Evoluci�n separadas de Notas Operatorias
- Contexto:
  - Se detect� que el primer ajuste dej� evoluci�n dentro del flujo operatorio.
  - Requerimiento confirmado: deben ser dos apartados independientes.

- Correcci�n aplicada:
  - `detalle.html`: ahora muestra ambos botones: `Notas Operatorias` (�mbar) y `Notas de Evoluci�n` (morado).
  - `HabitacionNotasOperatoriasController`:
    - se agrega navegaci�n de evoluci�n:
      - `GET /gastos-medicos/habitaciones/{habitacionId}/notas-evolucion`
      - `GET /gastos-medicos/habitaciones/notas-evolucion-cuenta/{cuentaId}`
    - se agrega autosave espec�fico para evoluci�n:
      - `POST /gastos-medicos/habitaciones/notas-evolucion-cuenta/{cuentaId}/autosave`
    - se agregan endpoints de adjuntos para evoluci�n con redirecci�n correcta:
      - `POST /gastos-medicos/habitaciones/notas-evolucion-cuenta/{cuentaId}/docs/upload`
      - `POST /gastos-medicos/habitaciones/notas-evolucion-cuenta/docs/{docId}/delete`
  - `notas-cuenta.html` queda como flujo operatorio (con aviso y acceso separado a evoluci�n).
  - `notas-evolucion-cuenta.html` queda como flujo dedicado por d�a (t�tulo + contenido + autoguardado + adjuntos con t�tulo/preview).

- Validaci�n t�cnica:
  - Compilaci�n final satisfactoria: `./mvnw.cmd -q -DskipTests compile`.

## 2026-04-17 - Ajuste final solicitado: adjuntos separados por apartado (Operatorias vs Evoluci�n)
- Objetivo:
  - Garantizar separaci�n estricta de archivos entre Notas Operatorias y Notas de Evoluci�n.

- Implementaci�n t�cnica:
  - `NotaOperatoriaCuentaDocumento` incorpora enum/campo `seccion` (`OPERATORIA`, `EVOLUCION`).
  - Migraci�n idempotente (`NotaOperatoriaCierreMigration`) agrega columna `seccion`, rellena nulos con `OPERATORIA` y establece NOT NULL.
  - `ArchivoStorageService.guardarDocumentoNotaOperatoriaCuenta(...)` ahora recibe `seccion` y la persiste en documento.
  - `HabitacionNotasOperatoriasController`:
    - filtra `docs` por secci�n seg�n vista cargada.
    - upload de operatorias guarda como `OPERATORIA`.
    - upload de evoluci�n guarda como `EVOLUCION`.
    - rutas de evoluci�n para archivos separadas:
      - `GET /notas-evolucion-cuenta/docs/{id}/view`
      - `GET /notas-evolucion-cuenta/docs/{id}/download`
      - `POST /notas-evolucion-cuenta/docs/{id}/delete`
    - validaci�n de pertenencia por secci�n en endpoints de operatorias/evoluci�n.
  - `notas-evolucion-cuenta.html` actualiza links de archivo a rutas propias de evoluci�n.

- Resultado funcional:
  - Un archivo subido en Operatorias no aparece en Evoluci�n.
  - Un archivo subido en Evoluci�n no aparece en Operatorias.

- Validaci�n:
  - Compilaci�n correcta: `./mvnw.cmd -q -DskipTests compile`.

## 2026-04-17 - Corrección UI/UTF-8: Detalle Gastos Médicos y Habitación de Emergencia
- Objetivo:
  - Eliminar problemas de codificación (tildes/símbolos/íconos) reportados en vistas de habitaciones.
  - Centrar los hipervínculos superiores y separarlos con `|` para consistencia visual.

- Implementación técnica:
  - `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`
    - normalización de texto mojibake a UTF-8.
    - reemplazo de íconos dañados por entidades seguras (`&larr;`, `&rarr;`, `&#8629;`, `&#9998;`, `&#9888;`).
    - `gm-tabs` centrado y separadores explícitos con clase `gm-tab-sep`.
  - `src/main/resources/templates/emergencia/habitacion.html`
    - ajuste equivalente en `gm-tabs` (centrado + `gm-tab-sep`).
    - corrección de íconos de edición/guardado de honorarios por entidades seguras.

- Resultado funcional:
  - Textos con acentos y signos se renderizan correctamente.
  - Íconos ya no aparecen como caracteres corruptos.
  - Barra superior de tabs queda centrada con `|` entre enlaces en ambos módulos.

- Validación:
  - Compilación correcta: `./mvnw.cmd -q -DskipTests compile`.
