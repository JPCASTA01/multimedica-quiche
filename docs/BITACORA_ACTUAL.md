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

