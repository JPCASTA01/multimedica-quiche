# BITACORA_ACTUAL

Bitacora activa corta (10-14 dias).
Historico mensual: `docs/bitacora-archivo/`.

## Formato
### YYYY-MM-DD - Titulo corto
- Objetivo:
- Archivos tocados:
- Decisiones:
- Pendientes:

---

### 2026-04-20 - GM/Emergencia: bloqueo por ingreso/egreso reforzado y cache busting global
- Objetivo: restaurar aviso de bloqueo al agregar ítems sin ingreso y al finalizar cuenta sin egreso en paciente ya asignado/registrado.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/layout/page.html`.
- Decisiones: validaciones de ingreso/egreso ahora priorizan el campo canónico oculto (`gmFechaHoraIngreso`/`gmFechaHoraEgreso`) para evitar falsos positivos en controles separados; en alta de honorarios se reemplaza `form.submit()` por `requestSubmit()` (con fallback) para no saltar bloqueos; se incrementa `staticVersion` a `medident-static-v13`.
- Pendientes: validación manual en navegador con hard refresh (Ctrl+F5) en GM y Emergencia para confirmar modales en casos sin ingreso/sin egreso.

### 2026-04-20 - Notas operatorias PDF: confirmacion de adjuntos restaurada y exporte coherente
- Objetivo: restaurar la pregunta al exportar PDF desde Notas Operatorias cuando existen adjuntos, y asegurar que la opcion elegida tenga efecto real.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/notas-cuenta.html`, `src/main/java/com/medident/medident/controllers/CirugiasController.java`.
- Decisiones: el boton `Exportar Notas a PDF` pasa a flujo con modal (sin/incluir adjuntos) solo cuando hay documentos cargados; se envia `includeImages` al endpoint y en backend se incorporan adjuntos OPERATORIA al PDF cuando aplica (imagenes embebidas y documentos no imagen listados por titulo/tipo).
- Pendientes: validacion funcional manual con casos 0/N adjuntos mixtos (imagen+PDF) para confirmar render y paginacion.

### 2026-04-20 - Dev local: normalizacion de `cal_procedimiento.habitacion_id` nullable
- Objetivo: corregir error 500 local al crear cirugia cuando no se asigna habitacion, sin afectar produccion.
- Archivos tocados: `src/main/resources/application-dev.properties`, `src/main/resources/db/local/schema-dev.sql`.
- Decisiones: se activa inicializacion SQL solo en perfil `dev` y se aplica script idempotente que ejecuta `ALTER COLUMN habitacion_id DROP NOT NULL` en `cal_procedimiento`; produccion no cambia.
- Pendientes: reiniciar app local con perfil `dev` y validar alta de procedimiento con switch de habitacion apagado.

### 2026-04-19 - Backup diario integral a OneDrive (DB + Supabase Storage) con restauracion
- Objetivo: implementar respaldo operativo completo y verificable para reducir dependencia directa de Supabase/Render ante contingencias.
- Archivos tocados: `ops/backup/backup.ps1`, `ops/backup/restore.ps1`, `ops/backup/install-scheduled-task.ps1`, `ops/backup/backup.config.json`, `ops/backup/README.md`.
- Decisiones: estrategia hibrida 3-2-1 con staging local y copia en OneDrive; dump PostgreSQL con `pg_dump` (formato custom), export diario de buckets Supabase (`pacientes-archivos`, `cirugias-documentos`, `farmacia-documentos`, `sistema-interno`), empaquetado cifrado AES-256 con 7-Zip, checksum SHA-256, manifiesto por ejecucion y retencion automatica diaria/semanal/mensual; restauracion soporta DB y archivos, con opcion de re-subida de archivos a Supabase.
- Pendientes: rotar de inmediato `DB_PASSWORD` y `SUPABASE_SERVICE_ROLE_KEY` por exposicion previa, instalar prerequisitos en host (`pg_dump/pg_restore`, `7z`), registrar tarea programada diaria y ejecutar simulacro de restore en entorno de ensayo.

### 2026-04-19 - Backup cloud 24/7: publicacion internet directa a OneDrive con rclone
- Objetivo: habilitar respaldo sin dependencia de PC encendida usando subida directa por API de OneDrive desde host always-on.
- Archivos tocados: `ops/backup/backup.ps1`, `ops/backup/backup.config.json`, `ops/backup/setup-rclone-onedrive.ps1`, `ops/backup/README.md`.
- Decisiones: se agrega bloque `cloudCopy` en configuracion y publicacion opcional por `rclone` (`copyto`) de artefactos cifrados (`.7z`, `.sha256`, `manifest`, `log`) al remote OneDrive; setup guiado para OAuth interactivo y validacion de remote.
- Pendientes: ejecutar una sola vez `rclone config` en el servidor (autorizacion de cuenta OneDrive), activar `cloudCopy.enabled=true` y validar primer backup end-to-end en ventana nocturna.

### 2026-04-19 - Backup operativo en modo storage-only (Supabase Storage -> OneDrive)
- Objetivo: evitar bloqueos de `pg_dump` via pooler y asegurar respaldo diario util de archivos clinicos/documentales.
- Archivos tocados: `ops/backup/backup.ps1`, `ops/backup/restore.ps1`, `ops/backup/backup.config.json`, `ops/backup/README.md`, `ops/backup/run-backup.cmd`.
- Decisiones: se habilita `storageOnly=true` para omitir dump PostgreSQL en backup diario y respaldar buckets de Supabase (`pacientes-archivos`, `cirugias-documentos`, `farmacia-documentos`, `sistema-interno`) con cifrado + checksum + manifiesto + subida a OneDrive por `rclone`; se corrige retencion cuando existe un solo archivo y se agrega launcher `.cmd` para tarea programada.
- Pendientes: definir ventana mensual de prueba de restauracion completa de DB desde estrategia oficial de Supabase (PITR/Backups) y verificar politicas de retencion de OneDrive.

### 2026-04-19 - Date picker global: preview restaurado, alineacion uniforme y boton Cerrar visible
- Objetivo: corregir regresion visual transversal en date pickers (texto de previsualizacion vacio, desalineacion con inputs pares y boton `Cerrar` sin contraste).
- Archivos tocados: `templates/layout/page.html`, `static/js/app.js`, `static/css/app.css`.
- Decisiones: el label del trigger ahora conserva placeholder por defecto (`Seleccionar fecha`) cuando el input oculto no tiene valor; se agregan clases de estado (`is-empty` / `is-placeholder`) para estilo consistente; el trigger se alinea con inputs canonicos (`label + .md-date-picker` con separacion equivalente y altura tipografica uniforme); en acciones del calendario se fija estilo explicito de `btn-primary`/`btn-secondary` para que `Cerrar` siempre sea visible; se incrementa `staticVersion` a `medident-static-v11` por cambios en CSS/JS global.
- Pendientes: validacion visual rapida en flujos con personalizacion local de date picker (`index`, `agenda-hospital`, `citas`) para confirmar que no hay overrides de color fuera del estandar.

### 2026-04-19 - Notas operatorias: equipo quirurgico dinamico y PDF alineado por encabezado
- Objetivo: ampliar captura operativa de equipo quirurgico y corregir consistencia de impresion PDF por seccion.
- Archivos tocados: `CirugiasController`, `HabitacionNotasOperatoriasController`, `NotaOperatoriaCuentaService`, entidades `CalProcedimiento` y `NotaOperatoriaCuenta`, templates `cirugias/ver.html` y `gastos-medicos/habitaciones/notas-cuenta.html`, migracion `NotaOperatoriaEquipoQuirurgicoMigration`.
- Decisiones: se agregan campos dinamicos para Cirujano/Ayudante/Anestesiólogo/Instrumentista/Circulante con controles `+`/`x` pequenos apilados a la derecha (verde oscuro y rojo); se persisten como texto multilinea en `equipo_*`; PDF incorpora bloque de equipo, corrige etiquetas con acentos (`años`, `Evolución`, `Quirúrgico`, `Título`) y omite secciones de entradas guardadas sin datos.
- Pendientes: validacion funcional en UI para multiples filas por rol y revision visual de PDF con casos reales de hospitalizacion y cirugia directa.

### 2026-04-19 - Notas de evolución: exportación PDF solo con entradas guardadas y opción de imágenes
- Objetivo: al exportar desde Notas de Evolución, imprimir solo entradas guardadas de evolución y permitir incluir imágenes adjuntas solo cuando existan.
- Archivos tocados: `CirugiasController`, `HabitacionNotasOperatoriasController`, `templates/gastos-medicos/habitaciones/notas-evolucion-cuenta.html`.
- Decisiones: en PDF general de notas operatorias se elimina la sección duplicada `Evolución (Nota actual)` y queda solo `Evolución (Entradas guardadas)`; en Notas de Evolución se agregan dos botones: `Exportar Notas a PDF` (todo) y `Exportar Notas de Evolución` (solo evolución, morado), ambos con modal centrado+blur para incluir imágenes únicamente cuando existen.
- Pendientes: validar en QA PDF de evolución con 0/1/N imágenes y confirmar paginación visual cuando hay muchas imágenes.

### 2026-04-19 - PDF notas: normalización de tildes y símbolos
- Objetivo: eliminar mojibake en textos exportados a PDF (acentos, ñ y viñetas).
- Archivos tocados: `CirugiasController`.
- Decisiones: se normalizan literales del generador PDF usando escapes Unicode (`\u00..`) para evitar dependencia de codificación del archivo fuente.
- Pendientes: validación visual con muestra real de PDF descargado en navegador.

### 2026-04-18 - Contabilidad: nuevo submodulo Reporte de Gastos Internos
- Objetivo: incorporar tracker mensual de gastos internos del hospital, con registro de items y exportaciones institucionales.
- Archivos tocados: `ContabilidadController`, `ContabilidadGastosInternosService`, entidades/repositorios `ContabilidadGastoInterno*`, `templates/contabilidad/reporte-gastos-internos.html`, `templates/contabilidad/index.html`.
- Decisiones: se replica patron visual y operativo de Reporte Mensual (dashboard, tabla filtrable, Excel/PDF), se agrega boton verde medio "Registrar Item", y se habilita catalogo administrable de categorias con semillas iniciales (Servicio, Varios, Medicamentos, Alimentos).
- Pendientes: validacion funcional en UI de alta de categoria/item y verificacion operativa de exportaciones con datos reales.

### 2026-04-18 - Contabilidad: edicion/eliminacion de items en Gastos Internos
- Objetivo: habilitar mantenimiento operativo de items ya registrados sin salir del reporte mensual.
- Archivos tocados: `ContabilidadController`, `ContabilidadGastosInternosService`, `templates/contabilidad/reporte-gastos-internos.html`.
- Decisiones: se agrega columna Acciones con Editar/Eliminar; editar usa modal centrado con blur y datos precargados; eliminar exige confirmacion en modal centrado con blur previo al POST.
- Pendientes: validar en QA navegacion de modales en movil y confirmacion de borrado con registros reales.

### 2026-04-18 - Contabilidad: categoria desacoplada e importacion por plantilla en Gastos Internos
- Objetivo: simplificar captura de items y acelerar carga masiva mensual desde Excel.
- Archivos tocados: `ContabilidadController`, `ContabilidadGastosInternosService`, `templates/contabilidad/reporte-gastos-internos.html`.
- Decisiones: `Registrar Item` cambia a azul marino; "Nueva categoria" sale del modal principal y se invoca desde opcion `+ Agregar Nueva Categoria` en el combo; se agrega boton pequeno `Importar` (debajo de PDF) con modal centrado+blur para descargar plantilla `.xlsx` con droplists fijos e importar archivo.
- Pendientes: QA con plantilla real (300+ filas) para validar mensajes de errores por fila y tiempos operativos.

### 2026-04-18 - GM/Emergencia: retiro de flashes operativos de items
- Objetivo: eliminar notificaciones visuales de exito para altas/bajas/actualizacion de items en detalle de cuenta.
- Archivos tocados: `GastosMedicosHabitacionesController`, `EmergenciaHabitacionesController`.
- Decisiones: se quitan `addFlashAttribute("success", ...)` en operaciones de farmacia, insumos, laboratorios y honorarios; se conserva validacion, redireccion por ancla y auditoria.
- Pendientes: validar en UI que ya no se muestre banda verde tras operaciones de items en ambos modulos.

### 2026-04-18 - GM/Emergencia: bloqueo por ingreso y egreso en detalle de cuenta
- Objetivo: bloquear alta de items sin fecha/hora de ingreso y bloquear finalizacion sin fecha/hora de egreso.
- Archivos tocados: `templates/gastos-medicos/habitaciones/detalle.html`, `templates/emergencia/habitacion.html`.
- Decisiones: se agregan dos modales dedicados (Ingreso requerido y Egreso requerido) con el patron centrado+blur ya institucional; validacion aplicada en submit de formularios de items y en click/submit de finalizacion.
- Pendientes: validar en QA funcional que ingreso/egreso se comporten igual para paciente nuevo y registrado.

### 2026-04-18 - Habitaciones GM: eliminar base desde lista
- Objetivo: corregir boton Eliminar en lista para borrar habitacion base y no solo limpiar cuenta.
- Archivos tocados: `GastosMedicosHabitacionesController`, `templates/gastos-medicos/habitaciones/lista.html`.
- Decisiones: nueva ruta `POST /gastos-medicos/habitaciones/{id}/eliminar-base`; ruta `/{id}/eliminar` queda para limpiar cuenta.
- Pendientes: validar caso con cuenta activa vs sin cuenta activa.

### 2026-04-17 - Habitaciones: separacion operatorias/evolucion y adjuntos
- Objetivo: separar flujos operatorios y evolucion con trazabilidad independiente.
- Archivos tocados: controladores y templates de notas en habitaciones.
- Decisiones: rutas y adjuntos por seccion (OPERATORIA/EVOLUCION), autosave dedicado y UI separada.
- Pendientes: QA clinico con casos de cierre y descarga.

### 2026-04-17 - Agenda/Cirugias: refinamientos visuales y UTF-8
- Objetivo: mejorar legibilidad en calendario/listados y corregir textos corruptos.
- Archivos tocados: `templates/citas/calendario.html`, `templates/cirugias/index.html`, controladores de soporte.
- Decisiones: tarjetas compactas, edad como subtitulo y deduplicacion Doctor/Cirujano.
- Pendientes: validar nombres largos y densidad en vista mes.

### 2026-04-16 - Pacientes/Historial: duplicados y notas operatorias
- Objetivo: bloquear duplicados y completar notas operatorias desde habitaciones sin cirugia.
- Archivos tocados: `PacienteController`, vistas de historial, flujos de alta en modulos clinicos.
- Decisiones: bloqueo por DPI o identidad clinica equivalente; inclusion de notas por cierre de habitacion.
- Pendientes: monitoreo de falsos positivos en pacientes pediatricos.

### 2026-04-15 - Base operativa: botones canonicos, JPA configurable y paginacion
- Objetivo: estabilizar UX y rendimiento operativo en listados criticos.
- Archivos tocados: `app.js`, configuracion JPA y listados principales.
- Decisiones: patron global de boton eliminar, endurecimiento configurable de JPA y paginacion server-side.
- Pendientes: afinacion menor en vistas con estilos locales.

### 2026-04-09 a 2026-04-14 - Seguridad y modulos base
- Objetivo: estabilizar login/sesiones, auditoria y reportes operativos.
- Archivos tocados: seguridad, general/auditoria, honorarios y consultas.
- Decisiones: evitar sesion en login fallido, filtros diarios por defecto y mejoras de exportacion.
- Pendientes: seguimiento de metricas de uso y soporte.

### 2026-04-18 - Estandar institucional de PDF y migracion transversal
- Objetivo: homologar todos los generadores PDF al modelo visual de Notas Operatorias/Notas de Evolucion.
- Archivos tocados: PdfEstiloInstitucional, controladores PDF (Auditoria, Consultas, RegistroActividad, Contabilidad, Certificacion, Receta, Paciente, GastosMedicosHistorial) y NominaBoletaPdfService; documentacion docs/ESTANDAR_PDF_INSTITUCIONAL.md.
- Decisiones: se centralizo paleta, tipografia, celdas y logo en una clase reusable para que nuevos PDFs hereden el canon sin duplicar estilos.
- Pendientes: QA visual por modulo en ambiente operativo con casos reales de datos extensos y adjuntos.

### 2026-04-18 - Pacientes: doctor en finalizacion y nuevo orden de Historial Clinico
- Objetivo: capturar doctor al finalizar atencion y reorganizar Historial Clinico en 4 bloques operativos (Atenciones, Consultas, Cirugias, Habitaciones/Emergencia).
- Archivos tocados: PacienteController, 	emplates/pacientes/atencion.html, 	emplates/pacientes/historial.html.
- Decisiones: selector de doctor previo a finalizar (modal), persistencia del doctor de atencion en resumen de nota, PDF usando ese doctor, y acciones por bloque segun flujo solicitado (PDF + eliminar canonico, Operatoria/Evolucion separadas).
- Pendientes: validacion funcional en navegador del modal de finalizacion y revisiones UX con usuarios clinicos en datos reales.

### 2026-04-18 - Pacientes: buscador en vivo restaurado en listado
- Objetivo: recuperar filtrado en vivo en la tabla de pacientes sin perder busqueda server-side por indices.
- Archivos tocados: 	emplates/pacientes/lista.html.
- Decisiones: filtro instantaneo en frontend sobre filas de la pagina actual (input), manteniendo Buscar/Enter para consulta backend indexada; se agrega fila de estado para "sin coincidencias" en vivo.
- Pendientes: validar UX en listados de varias paginas para definir si se requiere live-search global con roundtrip al servidor.


### 2026-04-19 - Notas Operatorias/Evolucion: correccion de mojibake en exportes PDF
- Objetivo: corregir definitivamente acentos, tildes, ñ y simbolos corruptos que estaban saliendo peor en PDF/Excel de notas.
- Archivos tocados: src/main/java/com/medident/medident/controllers/CirugiasController.java.
- Decisiones: se normalizaron literales criticos con escapes Unicode Java (\u00ed, \u00f3, \u00f1, \u2022) y se guardo el archivo en UTF-8 sin BOM para evitar regresiones por codificacion.
- Pendientes: validacion visual final con casos reales en ambos botones de exportacion (completo y solo evolucion).
