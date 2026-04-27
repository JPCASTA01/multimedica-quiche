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

### 2026-04-27 - GM/Emergencia: bloque Paciente recupera matriz de 4 filas bajo tipo de paciente
- Objetivo: corregir la regresión de layout que dejó campos arrancando a la derecha de `Tipo de paciente` y mezcló `Diagnóstico`/`Médico Tratante` con `Teléfono`/`DPI`/`Correo`.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se toma como base el bloque previo sano; se elimina el contenedor extra que envolvía `Tipo de paciente` y `Buscar paciente`; se reconstruye la matriz con 4 filas fijas: `Nombres | Apellidos | Edad | Selección`, `Teléfono | DPI | Correo Electrónico`, `Diagnóstico | Médico Tratante`, `Plan de Tratamiento | botones`.
- Pendientes: validación visual manual en navegador local tras reiniciar el servidor para confirmar que ambos templates rendericen la matriz correcta.

### 2026-04-27 - GM/Emergencia: paciente conserva nombres/apellidos y edad por unidad
- Objetivo: evitar que al actualizar datos del paciente se unan nombres y apellidos en el campo de nombres, y reemplazar el campo de meses por selector de unidad.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/test/java/com/medident/medident/model/GmHabitacionPacienteCamposTest.java`.
- Decisiones: GM agrega snapshot separado `pacienteNombres`/`pacienteApellidos` compatible con `pacienteNombre`; el autoguardado de GM conserva ambos campos; en GM y Emergencia la UI muestra `Edad` como numero positivo y `Unidad` como selector (`Años`, `Meses`, `Días`) mapeando meses al campo existente.
- Pendientes: validacion manual en navegador de ambas vistas confirmando actualizar paciente existente y guardar paciente nuevo con unidad `Años`/`Meses`.

### 2026-04-21 - Guia de migracion para nueva empresa (clon por empresa)
- Objetivo: documentar una ruta unica, ejecutable y reversible para adaptar el sistema a una nueva empresa y habilitar pruebas locales + preparacion de produccion.
- Archivos tocados: `docs/GUIA_MIGRACION_NUEVA_EMPRESA.md`.
- Decisiones: se define guia en 9 bloques (alcance, datos obligatorios, adaptacion tecnica minima, pruebas locales, produccion Render+Supabase, riesgos, checklist Go/No-Go, bitacora y comandos de referencia); se mantiene compatibilidad interna `com.medident...` y `medident.*` sin enfoque multitenant.
- Pendientes: completar datos reales de la nueva empresa (branding, dominio, correo, buckets y secretos) y ejecutar smoke test en entorno clonado.

### 2026-04-21 - GM/Emergencia: encabezado vuelve a flujo normal (sin sticky) y tarjeta centrada en contenedor propio
- Objetivo: retirar el comportamiento sticky del encabezado para evitar traslapes y dejar la tarjeta de encabezado centrada con separación uniforme dentro de su propio contenedor.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega `gm-head-container` (centrado con padding simétrico de 4 lados), se mantiene la tarjeta de encabezado como bloque normal de la página, `setupStickyHeadBehavior()` pasa a modo no-op (solo limpia clases/placeholders), y la navegación activa por scroll se recalibra usando offset del `topbar` sin lógica `fixed`.
- Pendientes: validación visual en ambas vistas (desktop + sidebar abierta) confirmando centrado del encabezado y que los hipervínculos sigan cambiando de estado al bajar por secciones.

### 2026-04-21 - GM/Emergencia: encabezado sin tarjeta visual y altura compacta
- Objetivo: quitar el aspecto de tarjeta del encabezado superior y compactar su altura para aprovechar más espacio vertical.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: el bloque superior deja de renderizarse como `card`; se conserva el contenedor dedicado (`gm-head-container`) y se imprimen título/acciones/tabs directamente en él con estilos planos (`background/border/shadow: none`) y paddings/márgenes reducidos en desktop y móvil.
- Pendientes: validación visual rápida con sidebar abierta/cerrada para confirmar alineación y densidad vertical esperada.

### 2026-04-21 - Pacientes: busqueda en vivo server-side global y simplificacion de acciones
- Objetivo: hacer que la busqueda en vivo consulte toda la base de pacientes (no solo filas visibles en pagina) y simplificar acciones de filtro.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`.
- Decisiones: se elimina el boton `Buscar`; `liveSearch` ahora dispara envio del formulario con debounce (320ms) para reutilizar el filtro server-side existente (`/pacientes?buscar=...`), se retira la fila auxiliar de "coincidencias en esta pagina", y `Exportar Excel` cambia a fondo verde oscuro.
- Pendientes: validacion manual en navegador confirmando que al escribir se refresca listado desde servidor y que `Limpiar`/`Exportar Excel` mantienen el flujo esperado.

### 2026-04-20 - Cache busting global: `staticVersion` a `medident-static-v15`
- Objetivo: forzar recarga de estáticos (`app.js`/`app.css`) tras ajustes de comportamiento en vistas de GM/Emergencia.
- Archivos tocados: `src/main/resources/templates/layout/page.html`.
- Decisiones: se incrementa `staticVersion` de `medident-static-v14` a `medident-static-v15`.
- Pendientes: validación rápida en navegador con hard refresh para confirmar entrega de assets versionados.

### 2026-04-20 - GM/Emergencia: autoguardado inmediato de fecha/hora ingreso-egreso
- Objetivo: persistir en servidor `fechaHoraIngreso` y `fechaHoraEgreso` en el momento de seleccionar fecha/hora, sin esperar submit manual.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`.
- Decisiones: se amplía `POST /{id}/paciente/autoguardar` para aceptar `fechaHoraIngreso` y `fechaHoraEgreso`; `setupCanonicoFechaHora()` ahora sincroniza hidden + dispara autoguardado con debounce corto (250ms) al cambiar fecha/hora, enviando CSRF y mostrando estado en `gmAutoSaveStatus`.
- Pendientes: validación manual en ambas vistas confirmando persistencia inmediata al recargar y que no se rompa el autoguardado existente de diagnóstico/plan.

### 2026-04-20 - GM detalle: script fuera de fragmento por cierre `</div>` extra
- Objetivo: restaurar la ejecución completa de JS en `gastos-medicos/habitaciones/detalle` para reactivar botones, modales y cargas de farmacia/insumos/laboratorios.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se elimina un `</div>` sobrante inmediatamente antes del bloque `<script>`; ese cierre adelantaba el fin de `th:fragment="content"` y dejaba el script fuera del DOM renderizado, causando `window.__gmTotalInterv = undefined`, ausencia de `fetch` a `/api/...` y botones sin respuesta.
- Pendientes: validación manual en navegador de GM detalle (hard refresh) confirmando que `window.__gmTotalInterv` ya tenga valor numérico y que los listados salgan de “Cargando...”.

### 2026-04-20 - GM farmacia: carga robusta para evitar bloqueo en "Cargando items..."
- Objetivo: evitar que los listados de farmacia queden pegados cuando falla alguna inicializacion JS o cuando un endpoint demora/falla.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se encapsula la inicializacion de secciones en `safeInit` para que un error no detenga el resto; farmacia se inicializa primero; la busqueda de items ahora usa `try/catch` con timeout (10s) y fallback visual (`No se pudieron cargar los items.`).
- Pendientes: validacion manual en navegador con inventario origen `ENFERMERIA` y farmacia al publico para confirmar carga normal y fallback controlado.

### 2026-04-20 - GM modales requeridos: cierre de respaldo + init tolerante a fallos
- Objetivo: evitar bloqueo del modal (sin cerrar al clicar fuera/Entendido) y asegurar que carguen listados aunque falle alguna inicializacion.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se agrega cierre directo por `onclick` en backdrop/botones de `gmModalIngresoRequerido` y `gmModalEgresoRequerido` como respaldo; se reemplaza arranque por `initGmPage()` con guard y `safeInit` para todos los bloques, inicializando modales primero y ejecutando fallback de carga inicial de insumos/laboratorios/farmacia.
- Pendientes: validar en UI que al abrir modal requerido cierre con `Entendido` y clic fuera, y que los bloques de farmacia/insumos ya no queden pegados en `Cargando...`.

### 2026-04-20 - Date picker: placeholder neutro con guion
- Objetivo: reemplazar el texto por defecto "Seleccionar fecha" por `-` en date pickers.
- Archivos tocados: `src/main/resources/static/js/app.js`, `src/main/resources/templates/layout/page.html`.
- Decisiones: se normaliza placeholder base en JS (`/^seleccionar fecha/i -> '-'`) y se incrementa `staticVersion` a `medident-static-v14`.
- Pendientes: validación visual rápida en formularios con date picker para confirmar consistencia del placeholder.

### 2026-04-20 - GM modal de ingreso: correccion de anidado HTML
- Objetivo: restaurar visibilidad del modal centrado+blur de ingreso requerido en Gastos Médicos.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se corrige cierre faltante de `</div>` en `gmModalPacienteRequerido` para evitar que `gmModalIngresoRequerido` quedara anidado dentro de un modal oculto.
- Pendientes: validación visual en GM repitiendo intento de agregar ítem sin ingreso.

### 2026-04-20 - Modal requerido: apertura server-side sin depender de JS
- Objetivo: garantizar visualización del modal centrado+blur de ingreso/egreso requerido aunque el script del navegador falle.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: `gmModalIngresoRequerido` y `gmModalEgresoRequerido` ahora agregan `is-open` desde Thymeleaf con `th:classappend` cuando vienen flashes `showIngresoRequeridoModal`/`showEgresoRequeridoModal`.
- Pendientes: validar flujo final en navegador en ambos módulos con cuenta sin ingreso y sin egreso.

### 2026-04-20 - GM/Emergencia: guard-rail server para ingreso/egreso con apertura modal por flash
- Objetivo: asegurar que el mensaje centrado+blur aparezca aunque falle cualquier validación JS en cliente.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: los endpoints de agregar ítems/honorarios y finalizar ahora validan en backend `fechaHoraIngreso`/`fechaHoraEgreso`; cuando falta dato se redirige con flash (`showIngresoRequeridoModal` / `showEgresoRequeridoModal`) y la vista abre automáticamente el modal requerido al cargar.
- Pendientes: validar en QA ambos escenarios (agregar sin ingreso / finalizar sin egreso) en GM y Emergencia, incluyendo intento desde honorarios manuales.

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

### 2026-04-20 - GM/Emergencia: honorario externo deja de quedar bloqueado al agregar
- Objetivo: corregir el flujo donde "Agregar honorario" no avanzaba en modo manual/externo.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se evita recursividad de submit al validar coincidencia de doctor (JSON) agregando compuerta `allowHonorarioSubmit` y helper `submitHonorarioForm()` para reenviar solo una vez sin ciclo infinito.
- Pendientes: validacion manual en navegador de 3 casos por modulo (externo sin coincidencia, externo con coincidencia UNIQUE, externo con coincidencia MULTIPLE).

### 2026-04-21 - Layout global: favicon institucional en pestana del navegador
- Objetivo: mostrar el icono institucional en la pestana del navegador para todas las vistas que usan el layout global.
- Archivos tocados: `src/main/resources/templates/layout/page.html`.
- Decisiones: se agrega `<link rel="icon" type="image/webp">` en el `<head>` apuntando a `/img/Logo-Icono.webp` con parametro `v=${staticVersion}` para cache busting coherente con el resto de estaticos.
- Pendientes: validacion visual en navegador (hard refresh) para confirmar refresco de favicon en pestanas ya abiertas.

### 2026-04-21 - Login: favicon institucional en vista de autenticacion
- Objetivo: corregir inconsistencia del icono de pestana que no se aplicaba en la pantalla de Login.
- Archivos tocados: `src/main/resources/templates/login.html`.
- Decisiones: `login.html` ahora define `staticVersion='medident-static-v15'` en `<head>` y agrega `<link rel="icon" type="image/webp">` hacia `/img/Logo-Icono.webp(v=${staticVersion})`.
- Pendientes: validar en navegador que la pestana de `/login` refleje el icono tras recarga forzada.

### 2026-04-21 - Auditoria (General): ajuste de columnas y legibilidad en tabla
- Objetivo: optimizar lectura operativa en la grilla de auditoria priorizando espacio para Resumen y alineacion visual consistente.
- Archivos tocados: `src/main/resources/templates/general/auditoria.html`.
- Decisiones: en "Registro afectado" se normaliza etiqueta para mostrar solo nombre de habitacion (removiendo duplicado "Habitación Habitación" y sufijo de id `(#...)`); se recentran encabezados/datos de "Fecha y hora" y "Detalle"; boton "Ver detalle" queda centrado; se redistribuyen anchos de columnas para hacer mas estrechas Fecha/Estado y ampliar Resumen.
- Pendientes: validacion visual en navegador con distintos largos de texto para confirmar que no haya truncamientos no deseados.

### 2026-04-21 - GM/Emergencia: navegación lateral por secciones y ampliación de listados a 15
- Objetivo: reducir scroll manual en cuentas largas con acceso rápido por secciones y mejorar visibilidad/selección de items frecuentes en farmacia e insumos.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega sidebar derecho fijo con botones por sección (estado activo dinámico por scroll + click), se mantiene compatibilidad con tabs superiores existentes, se amplía a 15 el despliegue inicial en Farmacia Global/Farmacia al Público/Hospitalización e insumos, y se agrega contenedor con scroll vertical visible para la tabla de items agregados en Farmacia Global.
- Pendientes: validación visual en navegador desktop/móvil para confirmar superposición nula del sidebar y fluidez del resaltado activo en scroll prolongado.

### 2026-04-21 - GM/Emergencia: criterio server-side deterministico por frecuencia real para top de farmacia/insumos
- Objetivo: mover al backend el criterio de priorizacion para que los listados iniciales de Farmacia Global/Farmacia al Público/Hospitalización e insumos sean estables y basados en uso real.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/MedicamentoRepository.java`, `src/main/java/com/medident/medident/services/GmFarmaciaInternaService.java`, `src/main/java/com/medident/medident/controllers/GmFarmaciaInternaApiController.java`, `src/main/java/com/medident/medident/controllers/EmFarmaciaExternaApiController.java`, `src/main/java/com/medident/medident/repositories/InsumoRepository.java`, `src/main/java/com/medident/medident/services/InsumoService.java`, `src/main/java/com/medident/medident/controllers/InsumoApiController.java`.
- Decisiones: farmacia interna/publica ahora se ordena por suma historica de cantidad consumida/vendida (subquery sobre `VentaFarmaciaDetalle`) con desempate por nombre; insumos se ordenan por frecuencia acumulada de historico GM (`insumosDetalleJson`) + cuentas activas GM/EM (`cargosExtras` tipo `INSUMO`) y desempate deterministico por titulo/id; los endpoints API de insumos y farmacia elevan limite a 15.
- Pendientes: validacion funcional en navegador con datos reales para confirmar que el top refleja patron operativo esperado por clinica y ajustar ventana temporal si se requiere (actual 18 meses en insumos).

### 2026-04-21 - GM/Emergencia: navegación superior sticky (sin sidebar) y botón limpiar con icono
- Objetivo: recuperar espacio horizontal eliminando sidebar, mantener navegación rápida desde hipervínculos superiores y mejorar acción de limpieza con iconografía compacta.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se retira sidebar lateral; la barra de hipervínculos superior pasa a contenedor `sticky` con estilo activo/inactivo institucional (activo verde oscuro con texto blanco, inactivo blanco con contorno verde grueso), animación hover y estado activo sincronizado por scroll + click con offset por altura sticky para evitar secciones tapadas; botón superior `Limpiar habitación` cambia a versión circular rojo oscuro con icono de escoba y `aria-label`/`title` de accesibilidad.
- Pendientes: validación visual final en navegador con distintas resoluciones para calibrar con precisión la distancia `top` del sticky respecto al header global.

### 2026-04-21 - GM/Emergencia: encabezado sticky completo y corrección de hipervínculos por scroll/click
- Objetivo: fijar el bloque superior completo (título + acciones + navegación), recuperar navegación funcional por anclas y depurar espacio en Emergencia.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se convierte en sticky el encabezado completo solicitado; los hipervínculos superiores vuelven a navegación nativa por ancla (sin bloqueo de click) y el estado activo se sincroniza con `scroll/hash`; se agrega `scroll-margin-top` en secciones para compensar el sticky; en Emergencia se elimina el hipervínculo `Encamamiento` de la barra superior.
- Pendientes: validación visual en navegador con scroll largo para confirmar offsets exactos del sticky según resolución.

### 2026-04-23 - GM/Emergencia/Laboratorios/Pacientes: ajuste de encabezado, top de laboratorios y búsqueda por Enter
- Objetivo: eliminar duplicación de texto en encabezado de habitación, actualizar laboratorios a top 10 por uso y quitar la búsqueda en vivo del listado de pacientes para evitar recargas por cada tecla.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/LaboratorioApiController.java`, `src/main/java/com/medident/medident/services/LaboratorioService.java`.
- Decisiones: el título ahora muestra solo el nombre limpio de habitación (sin prefijo duplicado `Habitacion`); en GM/Emergencia se sube de 5 a 10 el despliegue inicial/render de laboratorios; se implementa `LaboratorioService` con orden determinístico por uso real (histórico + cuentas activas GM/EM) y límite 10 en API; en Pacientes se elimina el debounce/input listener para mantener búsqueda solo con Enter (submit del formulario).
- Pendientes: validación manual en UI de GM/Emergencia para confirmar que el top inicial de laboratorios refleja prioridades operativas esperadas por clínica.

### 2026-04-23 - Dev local: Supabase queda desactivado por perfil aunque existan variables globales
- Objetivo: evitar caída de arranque en entorno `dev` por variables `SUPABASE_*` globales del sistema, manteniendo Supabase exclusivo de producción.
- Archivos tocados: `src/main/java/com/medident/medident/config/SupabaseConfig.java`.
- Decisiones: en `supabaseRestClient(...)` se fuerza `supabase.storage.enabled=false` cuando el perfil activo es `dev`; además, el `RestClient` en modo storage desactivado se construye sin headers de Supabase y con base URL segura por defecto (`http://localhost`) para evitar NPE por `supabase.url` ausente.
- Pendientes: validar en IntelliJ (perfil `dev`) que el arranque ya no falle por `supabase.storage.bucket.*` aunque haya variables `SUPABASE_*` en el entorno de usuario.

### 2026-04-24 - Paciente registrado: scroll invisible en listas de coincidencias (GM, Emergencia, Nueva Consulta, Nuevo Procedimiento)
- Objetivo: habilitar desplazamiento cuando hay muchas coincidencias al buscar paciente registrado, manteniendo la barra de scroll oculta para preservar el diseño.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/citas/nueva-consulta.html`, `src/main/resources/templates/citas/nuevo-procedimiento.html`.
- Decisiones: en los paneles de sugerencias de paciente (`.gm-ac-panel`, `.ac-list`, `.suggest-list`) se reemplaza `overflow` bloqueante por `overflow-y:auto` + `overflow-x:hidden` y se aplica ocultamiento cross-browser de barra (`scrollbar-width:none`, `-ms-overflow-style:none`, `::-webkit-scrollbar{width:0;height:0}`) para mantener scroll funcional sin barra visible.
- Pendientes: validación manual en UI con búsquedas de 6+ coincidencias (ej. "Sebastian") en los cuatro flujos para confirmar comportamiento consistente con mouse wheel/touchpad/táctil.

### 2026-04-24 - Consultas: acción "Paciente" renombrada a "Atencion" con estilo azul marino
- Objetivo: ajustar la acción por fila en el módulo de Consultas para que el acceso al expediente/atención del paciente use la etiqueta "Atencion" con identidad visual solicitada (azul marino + texto blanco).
- Archivos tocados: `src/main/resources/templates/citas/consultas.html`.
- Decisiones: se renombra el texto del enlace de acción de `Paciente` a `Atencion`; se agrega clase dedicada `.action-link-atencion` con fondo/borde `#0b1f3f`, texto blanco y hover `#0a1830`, manteniendo `Editar` y eliminar sin cambios.
- Pendientes: validación visual en lista de consultas para confirmar contraste/legibilidad en escritorio y móvil.

### 2026-04-27 - GM/Emergencia: campo manual de Dr. asignado y ajuste compacto en tarjetas
- Objetivo: agregar `Dr. asignado` en el bloque de paciente de Gastos Médicos y Emergencia, hacerlo visible en tarjetas de habitaciones y subir un poco la altura de `Plan de Tratamiento`.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/model/EmHabitacion.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/lista.html`, `src/main/resources/templates/emergencia/lista.html`.
- Decisiones: `doctorAsignado` se persiste como texto manual en ambas entidades, viaja por submit normal y autoguardado junto con diagnóstico/plan; en detalle se ubica debajo de Diagnóstico y `Plan de Tratamiento` sube a `rows=3` con altura mínima; en las tarjetas se compacta la primera fila para mostrar `Estado | Dr.` sin aumentar tamaño del card, usando truncado para nombres largos.
- Pendientes: validación visual/manual en navegador de ambos módulos para confirmar que la fila `Estado | Dr.` mantiene orden y no desborda con nombres extensos.
### 2026-04-27 - PDF institucional: verde y azul más pálidos para impresión
- Objetivo: suavizar los tonos principales de exportación PDF para mejorar legibilidad y resultado en impresora sin romper la identidad institucional.
- Archivos tocados: `src/main/java/com/medident/medident/services/pdf/PdfEstiloInstitucional.java`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/controllers/CirugiasController.java`.
- Decisiones: se aclaran los colores base `COLOR_BANNER` y `COLOR_HEADER_TABLA` junto con su borde institucional; además, Contabilidad y Cirugías dejan de usar valores RGB duros para reutilizar la paleta centralizada y mantener consistencia entre exportables.
- Pendientes: validación visual con 1-2 PDFs reales impresos o en vista previa para confirmar que el contraste siga siendo cómodo con texto blanco.
