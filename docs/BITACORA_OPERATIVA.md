# BITACORA_OPERATIVA

- 2026-11-26: Render publicó bea9672 a las 11:12:46. Sonda 204, archivos v31 coincidentes y 22 pruebas aprobadas. Detalle y pendientes en BITACORA_ACTUAL.md.

- 2026-11-26: Habitaciones locales nuevamente desplegadas y formulario del paciente compacto, tipo de paciente junto a fechas y encabezado reducido. Detalle en BITACORA_ACTUAL.md.

- 2026-11-26: Habitaciones GM y Emergencia locales con secciones contraídas, catálogos al abrir y eliminación de una consulta completa sin uso en Emergencia. Validación y límites en BITACORA_ACTUAL.md.

- 2026-11-26: Alertas locales con indicador de existencia y panel bajo demanda, estáticos v29 y validación funcional local. Escaneo automático bloqueado por el verificador de permisos de Windows. Detalle en BITACORA_ACTUAL.md.

- 2026-11-26: Contabilidad local con cuatro tarjetas visibles y Nómina oculta. Plan de prioridad para alertas bajo demanda, habitaciones, actividad y reportes en BITACORA_ACTUAL.md.

- 2026-11-25: Render publicó 100837c a las 15:11:32, sonda 204 y estáticos v28 verificados. Compilación y 12 pruebas aprobadas. Detalle en BITACORA_ACTUAL.md.

- 2026-11-25: Reporte mensual Excel/PDF optimizado y espera de 500 ms en buscadores remotos identificados. Comparación PDF local idéntica. Detalle en BITACORA_ACTUAL.md.

- 2026-11-25: Ajustes locales de selectores en habitaciones, resúmenes diarios de actividad y exportación XLSX de Auditoría. Detalle en BITACORA_ACTUAL.md.

- 2026-11-25: Ajustes locales de lectura de descartes de stock y ocupación en Inicio. Revisadas las exportaciones de actividad, auditoría y contabilidad. Detalle en BITACORA_ACTUAL.md.

- 2026-11-25: Optimización local de conteos diarios de Agenda por petición y revisión agregada de las habitaciones en Supabase. Detalle en BITACORA_ACTUAL.md.

- 2026-11-23: Render activó deb2d53 con sonda ligera, alertas filtradas y reportes optimizados. Pruebas HTTP en producción correctas. Pendientes la revisión automática de seguridad y la comparación de carga. Detalle en BITACORA_ACTUAL.md.

- 2026-11-20: Las ventas cerradas del historial de Farmacia admiten medicamentos omitidos con autorización administrativa y ajuste de inventario, caja y auditoría. Compilación, 33 pruebas y Chrome verificados. Escaneo automatizado pendiente y sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-11-16: Baja lógica de medicamentos retira los cinco inventarios vinculados y conserva cuentas anteriores; permisos por inventario y edición concurrente protegidos, 318 pruebas aprobadas/5 omitidas, compilación y revisión acotada verificadas, sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-11-10: Inicio distribuye la altura entre Consultas y Cirugías, ajusta la tipografía y diferencia los estados de Farmacia por color. Vista sin desplazamiento verificada. Detalle en BITACORA_ACTUAL.md.

- 2026-11-10: Inicio compacto incorpora dos agendas de Cirugías, retira gráfica y panel de stock, y pagina las cuatro listas. Compilación, 25 pruebas y vista sin desplazamiento verificadas. Detalle en BITACORA_ACTUAL.md.

- 2026-11-10: Inicio compacto con pacientes vistos hoy, gráfica ampliada y stock ajustado. Compilación, 25 pruebas y navegación local verificadas. Detalle en BITACORA_ACTUAL.md.

- 2026-11-10: Inicio operativo integra consultas desplazables, indicadores enlazados, actividad semanal y stock. Permisos de citas verificados, compilación y suite aprobadas, sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-10-20: Solicitudes y Enviar incorporan feedback con blur; JDBC de solo lectura confirma faltantes en #S-153 y ausencia de envío individual de punta larga; movimientos verificados con H2, sin ajustes productivos ni despliegue. Pruebas y compilación en BITACORA_ACTUAL.md.

- 2026-10-15: Corregida validación de Enfermería al editar cuentas cerradas y omitido inventario sin cambio de cantidad; 10 pruebas y compilación correctas, sin despliegue ni cambios productivos. Detalle en BITACORA_ACTUAL.md.

- 2026-10-05: Corregido argumento de layout faltante que causaba 500 en notas operatorias/evolución de GM y detalle de Cirugías; 20 pruebas de renderizado y compilación correctas, sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-09-30: Creación de usuarios amplía el límite global de 20 a 25 activos y actualiza el mensaje; compilación correcta, sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-09-28: Los ocho inventarios conservan cualquier página y búsqueda al guardar productos, cantidades y mínimos; 45 pruebas dirigidas y navegación con datos ficticios verificadas, compilación correcta y sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-09-25: INDEX deja de forzar administrador y conserva permisos reales para menú/notificaciones; regresión reproducida, cinco pruebas aprobadas y compilación correcta; revisión acotada documentada, gate exhaustivo pendiente. Detalle en BITACORA_ACTUAL.md.

- 2026-09-25: Corrección local del traslado Emergencia→GM sin devolución de stock, con rollback, conservación de datos/abonos y destinos por correlativo; 23 pruebas aprobadas y reconciliación productiva completada sin mover inventario; pendiente despliegue del usuario y gate de seguridad del código. Detalle en BITACORA_ACTUAL.md.

- 2026-09-25: Corregido error 500 en Consultas/Cirugías del topbar por argumento de estilos faltante en el layout; regresión reproducida en ambas páginas, 17 pruebas y compilación correctas. Detalle en BITACORA_ACTUAL.md.

- 2026-09-25: Historiales hijos ocultan las flechas por fila y conservan Ver/Nueva Devolución; General mantiene Ver devolución. Doce pruebas y compilación correctas. Detalle en BITACORA_ACTUAL.md.

- 2026-09-24: Rechazos sin motivo se conservan solo en historial de Farmacia General, sin mover stock; diez pruebas PostgreSQL previas y 50 pruebas adicionales aprobadas, compilación correcta y gate Codex Security pendiente. Detalle en BITACORA_ACTUAL.md.

- 2026-09-23: Solicitudes e Historial distinguen Nuevo Requerimiento con etiqueta azul y Devolución con morado claro; seis pruebas, revisión visual y compilación correctas. Detalle en BITACORA_ACTUAL.md.

- 2026-09-23: Reporte de Insumos y Farmacia agrega día/rango en fila compacta, autor de registros nuevos y filtros múltiples con limpieza; 33 pruebas, revisión visual y compilación correctas, excepción local a Codex Security autorizada. Detalle en BITACORA_ACTUAL.md.

- 2026-09-23: Nueva Devolución independiente en los cuatro inventarios hijos, con aprobación y retorno atómico a Farmacia General; 53 pruebas y revisión visual aprobadas, gate Codex Security pendiente. Detalle en BITACORA_ACTUAL.md.

- 2026-09-21: Corregidas diez plantillas internas de Contabilidad/Certificaciones y habilitados scroll/zoom táctiles con vista de escritorio; 25 pruebas Java, tres Node y compilación correctas. Detalle en BITACORA_ACTUAL.md.

- 2026-09-21: Corregido el argumento de estilos faltante que causaba 500 al abrir Contabilidad y Certificaciones; regresión reproducida, tres pruebas y compilación correctas. Detalle en BITACORA_ACTUAL.md.

- 2026-09-21: Corregidos estilos tardíos y extraídos recursos por módulo; pruebas locales correctas y 69–79 % menos transferencia repetida, con carga fría y gate Codex Security pendientes. Detalle en BITACORA_ACTUAL.md.

- 2026-09-18: Corregido en Supabase el CHECK legacy de login_rate_limit que causaba 500 al editar cuentas cerradas; compilación y 18 pruebas aprobadas, excepción al gate autorizada por el usuario. Detalle en BITACORA_ACTUAL.md.

- 2026-09-18: Historiales hijos adoptan colores por estado y acciones compactas de General; encabezado de Uso de Paciente Interno alineado arriba a la derecha. Compilación y siete pruebas aprobadas; detalle en BITACORA_ACTUAL.md.

- 2026-09-18: Farmacia General incorpora colores sutiles por estado y acciones horizontales Ver/devolución en su historial; Solicitudes resalta Pendiente en amarillo, sin alterar inventarios hijos. Detalle en BITACORA_ACTUAL.md.

- 2026-09-18: Se corrige la concatenación SQL `$2UNION` que impedía abrir el historial de los cuatro inventarios hijos; regresión reproducida en PostgreSQL real y detalle en BITACORA_ACTUAL.md.

- 2026-09-17: Inventarios hijos unifican historial, limitan devoluciones y ocultan rechazos con doble confirmación conservándolos en el padre; validación local documentada, Codex Security pendiente y sin despliegue. Detalle en BITACORA_ACTUAL.md.

- 2026-09-14: Nuevo Requerimiento de los cuatro inventarios hijos adopta el formulario de General con destino fijo, búsqueda desplegable y cantidad enfocada; compilación, 15 pruebas y revisión local aprobadas. Detalle en BITACORA_ACTUAL.md.

- 2026-09-13: Solicitudes e historiales compactan títulos, eliminan etiquetas descriptivas, reutilizan miniPager de Pacientes y unifican encabezados verdes y botón morado; cuatro pruebas de renderizado aprobadas.

- 2026-09-13: Solicitudes unifica estética institucional, basureros por línea y píldora verde; Mis solicitudes conserva los tres estados y el historial solo ejecutados; compilación y 15 pruebas dirigidas aprobadas.

- 2026-09-12: Caché de 24 h para cinco estáticos públicos versionados, no-store privado e instrumentación opcional de cuentas/ranking; 149 pruebas aprobadas, sin despliegue y con gate de seguridad/medición productiva pendientes.

- 2026-09-04: GM, Emergencia y Cirugía Menor agregan medicamentos repetidos directamente como una nueva línea con fecha/hora actuales, sin modal ni clic de confirmación; los insumos conservan su confirmación acumulativa.

- 2026-09-04: GM, Emergencia y Cirugía Menor limitan y compactan en PostgreSQL sus buscadores, cancelan/cachéan solicitudes repetidas, optimizan conteos del topbar y convierten la limpieza de actividad en un `DELETE` masivo transaccional para reducir Egress de Supabase.

- 2026-09-03: GM, Emergencia y Cirugía Menor aclaran que un medicamento repetido crea otra dosis con ID y fecha/hora propios; el modal usa texto clínico y mantiene la acumulación únicamente para insumos.

- 2026-09-03: ADMIN puede editar o eliminar requerimientos desde Farmacia General con modales responsive, autorización por clínica, movimientos atómicos y devolución segura desde los cuatro inventarios destino.

- 2026-09-03: Supabase revierte atómicamente el requerimiento de Enfermería `#253`, devuelve sus 6 artículos (34 unidades) a Farmacia General y elimina el encabezado con sus ítems.

- 2026-09-02: La suite completa queda estable en 107 pruebas sin fallos: se restaura la confirmación de duplicados en farmacia de GM/Emergencia/Cirugía Menor, se protege Pacientes en el topbar y se aísla de SQL productivo la prueba JPA con H2.

- 2026-09-02: Seguridad bloquea temprano sondeos WordPress, centraliza IP en modo shadow, corrige la limpieza transaccional de actividad y revoca en Supabase la ejecución pública de `rls_auto_enable()` sin desactivar su evento RLS.

- 2026-09-01: GM, Emergencia y Cirugía Menor renuevan la clave de idempotencia al volver desde el historial del navegador, evitando que Enfermería/Farmacia, Farmacia al Público e insumos descarten silenciosamente el siguiente item válido.

- 2026-08-31: GM, Emergencia, Cirugia Menor y Farmacia permiten corregir cantidades de cuentas cerradas con autorizacion ADMIN, ajuste atomico de inventario/pagos, control concurrente, auditoria antes/despues y retorno seguro a habitaciones disponibles.

- 2026-08-31: Historial Financiero ordena habitaciones por su numero natural (1, 2, ..., 10) y Cirugia Menor suma los cierres diarios identificandolos por su ID interno estable, evitando totales en cero por diferencias de nombre.

- 2026-08-31: GM, Emergencia y Cirugía Menor contienen dobles envíos en Enfermería/Farmacia, insumos y honorarios; el guard específico de honorarios respeta el modal y permite confirmar `guardar como externo` antes de bloquear el envío final.

- 2026-08-27: Emergencia reemplaza atomicamente la cuenta `#1988` por la corregida `#1995`, conserva paciente, fecha/hora y efectivo, excluye `Ac. Anti Chlamydia Trachomatis` y ajusta el total de `Q1,490.00` a `Q1,330.00`.

- 2026-08-25: Backup General reduce picos de RAM al liberar tablas ya exportadas, leer restauraciones sin copia binaria y transmitir descargas ZIP desde disco; OneDrive/rclone permanece inactivo y fuera de la imagen Render.

- 2026-08-25: Se incorpora Cirugía Menor como módulo independiente de Emergencia, con permiso, correlativos, cobros, traslado a GM, históricos y reportes contables propios.

- 2026-08-25: GM/Emergencia permiten a todo rol con acceso al modulo agregar desde cinco inventarios y reservan visualmente y en servidor Farmacia General para ADMIN/SECRETARIA.

- 2026-08-25: Emergencia conserva al cobrar/credito el consumo de sus seis inventarios, hace atomico el cierre y calcula el resumen diario desde el mismo historico financiero consolidado.

- 2026-08-25: GM/Emergencia muestran Farmacia General solo a ADMIN y SECRETARIA y bloquean su uso directo en servidor para los demas roles, que conservan cuatro inventarios disponibles.

- 2026-08-25: GM, Emergencia y Farmacia serializan y hacen atomicos los descuentos/devoluciones de todos sus inventarios, evitando perdidas de stock por cierres simultaneos, especialmente en Farmacia al Publico.

- 2026-08-24: Farmacia duplica atomicamente la venta publica `#443` como `#444`, conserva fecha/hora y efectivo, excluye `KIPP TABLETAS` y `ENZIDEL PLUS`, y ajusta inventario y caja por `Q605.00`.

- 2026-08-13: Consultas, Cirugias, GM y Emergencias refuerzan la busqueda en vivo de pacientes por nombres con normalizacion de tildes/mayusculas, coincidencia por palabras y hasta 50 sugerencias.

- 2026-08-09: Los ocho inventarios paginan server-side en bloques de 20, conservan busquedas y conteos globales, y evitan renderizar listados completos en una sola vista.

- 2026-08-09: Topbar agrupa alertas de stock en etiquetas compactas por inventario, muestra solo el grupo seleccionado y concentra el descarte masivo en el basurero de la etiqueta activa.

- 2026-08-03: Farmacia duplica atomicamente la venta publica `#376` como `#380`, con misma fecha/hora y pago, excluye `LIXONE SYNDENT` y ajusta inventario y efectivo de caja por `Q545.00`.

- 2026-07-30: GM/Emergencia asignan correlativos permanentes con alias opcional, abren crear/editar al permiso de cada módulo, conservan eliminar para ADMIN y apilan verticalmente las acciones de tarjeta.

- 2026-07-29: Gastos Medicos traslada cuentas activas completas entre habitaciones disponibles con doble confirmacion, continuidad de sesion/agenda, auditoria y liberacion segura del origen sin mover inventario.

- 2026-07-26: Usuarios corrige CSRF multipart, limite de partes y la restriccion PostgreSQL obsoleta, sincronizandola con todos los modulos y submodulos actuales sin desactivar seguridad.

- 2026-07-24: Farmacia General corrige el arranque productivo retirando de `schema-prod.sql` el bloque `DO $$` incompatible con el separador de Spring y conserva sus restricciones en la migración Java idempotente.

- 2026-07-23: Farmacia General agrega requerimientos atómicos de varios medicamentos con numeración global, idempotencia, resumen enlazado en historial y envío concurrentemente seguro a los cuatro inventarios hijos.

- 2026-07-23: Inventarios hijos eliminan el `follow-on locking` de Hibernate, prueban movimientos simultáneos sin pérdida de stock y limitan el arranque a reparar vínculos realmente faltantes.

- 2026-07-22: GM/Emergencia restringen a ADMIN la creación, edición y eliminación de la configuración base de habitaciones, con bloqueo de rutas y controles UI ocultos para usuarios operativos.

- 2026-07-22: GM/Emergencia amplían de 56px a 72px la columna de día, fecha y hora en medicamentos para evitar partir el nombre del día, sin cambiar contenido ni controles.

- 2026-07-22: Uso de Paciente Interno y Carrito Rojo clonan el listado y la escala compacta de Enfermería/Sala; sus accesos adoptan respectivamente el botón blanco y el verde oscuro institucional, sin cambiar stock ni rutas.

- 2026-07-21: Inventario General agrega Uso de Paciente Interno y Carrito Rojo como hijos seguros de Farmacia General, conectados con envíos, cuentas GM/Emergencia, alertas por permiso, importación bloqueante y Reporte de Insumos y Farmacia.

- 2026-07-10: Usuarios corrige el guardado de permisos al deshabilitar el modulo inicial anterior, sincronizando la UI y restableciendo el inicio por defecto sin ampliar accesos.

- 2026-06-28: Farmacia Interna agrega boton `Enviar` hacia Enfermeria/Sala con descuento real del padre, historial persistente de envios y simplificacion visual de la tabla principal.
- 2026-06-28: GM/Emergencia hacen que la nota visible en tarjetas abra modal centrado con blur para editar/eliminar sin entrar a la cuenta, manteniendo la `x` rapida.
- 2026-06-28: GM/Emergencia agregan lapiz inline para editar cantidad en Laboratorios con guardado por Enter/click afuera.
- 2026-06-28: GM/Emergencia corrigen el lapiz de Laboratorios para mostrar el input al editar, evitando que desaparezca la cantidad.
- 2026-06-27: Usuarios corrige UTF-8 y limpieza del formulario de permisos; elimina duplicados de modulos padre, deja matriz de tarjetas 5xN, muestra submodulos solo con padre activo y oculta la asignacion para rol `ADMIN`.
- 2026-06-26: Usuarios/Seguridad migran permisos a jerarquia padre+hijos con submodulos para Inventario, Contabilidad, Certificaciones y General, mas rutas protegidas por authority especifica.
- 2026-06-16: Farmacia corrige operativamente la venta publica `#249` creando por SQL la venta espejo `#250` sin `ARDIX`, con total `Q 1055.00`, ajuste de stock y suma de caja lista para luego anular la original desde UI.
- 2026-06-26: GM/Emergencia agregan lapiz inline para editar cantidad de insumos con guardado por Enter/click afuera, manteniendo `+/-` y eliminar.
- 2026-06-26: GM/Emergencia agregan tooltip `Agregar nota` al pasar el puntero sobre el boton de nota importante en tarjetas de habitaciones.
- 2026-06-12: Contabilidad/Gastos Internos corrige la paginacion del reporte agregando el separador `&` faltante en la query para evitar el 500 al cambiar de pagina.
- 2026-06-11: Inventarios hijos (Enfermeria/Sala) cambian error silencioso al agregar desde Uso Interno por modal centrado con blur y mensaje claro de stock insuficiente.
- 2026-05-22: Pacientes/Nuevo agrega salto por año (`«`/`»`) en date picker de Fecha de nacimiento y sube estáticos a `medident-static-v19`.
- 2026-06-09: GM/Emergencia cambia farmacia para que `Agregar` siempre cree una nueva linea con su propia fecha/hora; los ajustes posteriores quedan en los controles `+/-` por fila.
- 2026-05-22: Inventarios hijos (Enfermería/Sala) filtran APIs por clínica y sincronizan en tiempo real altas/ediciones/bajas del maestro en Uso Interno sin depender del bootstrap.
- 2026-05-13: Backup General estabiliza produccion aumentando pool JDBC Hikari (max 1 -> 4) para evitar `Failed to obtain JDBC Connection` al ejecutar respaldo web.
Objetivo: lectura diaria de bajo costo de tokens.
- 2026-05-20: Pacientes/Historial clinico recupera cobros cerrados con `pacienteId` inconsistente aplicando fallback por DPI/nombre para alinear con historial financiero.
- 2026-05-18: Usuarios eleva el limite de creacion de 15 a 20 y actualiza el mensaje de bloqueo en formulario.
- 2026-05-14: Enfermeria agrega indicador visual de stock bajo y Interna/Publico habilitan lapiz para edicion masiva de columna Minimo con guardado por Enter/Esc/click fuera.
- 2026-05-14: Inventarios hijos agregan columna `Minimo` en Enfermeria y lapiz de edicion masiva de minimos (Enter/Esc/click fuera) con guardado en ambos modulos.
- 2026-05-14: Inventarios hijos (Enfermeria/Sala) renombran botones a `Agregar desde Uso Interno`/`Editar Cantidad` y Editar ahora confirma con modal SI/NO si el ajuste tambien descuenta/devuelve en Uso Interno.
- 2026-05-13: Inventarios padre-hijo consolidan Uso Interno como maestro y restringen Enfermeria/Sala a editar/agregar cantidad, con sincronizacion inicial de faltantes y UI simplificada de 4 botones.
- 2026-05-13: GM/Emergencia completan barrido UTF-8 de flujo limpieza/cobro corrigiendo mojibake residual en `GmHabitacionService` y validando templates/servicios objetivo sin nuevos hallazgos.
- 2026-05-13: Se ejecuta barrido UTF-8 en templates HTML, se corrige mojibake en `pacientes/atencion.html` y se agregan scripts `check/fix` + guia operativa para prevenir recurrencia.
- 2026-05-13: Inventarios corrigen eliminacion masiva (duplicados + inventario completo) con confirmaciones internas del sistema y Habitacion/Emergencia corrigen limpieza con fallback forzado sin devolucion de stock.
- 2026-05-13: Habitacion/Emergencia agregan segunda confirmacion de error y modo forzado para limpiar cuenta sin devolver stock cuando no se encuentra item en inventario.
- 2026-05-13: Inventarios (Sala/Enfermeria) agregan revision de duplicados con seleccion multiple y borrado masivo, mas separador visual `|` centrado en listado de Enfermeria.
- 2026-05-13: Inventarios Enfermeria/Sala hacen reemplazo total en modo Sustituir (limpia inventario destino por clinica y luego aplica solo lo del Excel).
- 2026-05-13: Sala de Operaciones corrige eliminacion de registros agregando transaccion activa en endpoints web/API para evitar error de EntityManager al borrar.
- 2026-05-13: Inventario Enfermeria corrige eliminacion de duplicados invirtiendo orden de borrado (hijo->padre) para evitar bloqueo por FK y error 500.
- 2026-05-12: General/Backup migra a ZIP nativo (`BackupGeneralddMMyyyyNoN.zip`) con manifest versionado, estructura por mÃ³dulos/paciente y restauraciÃ³n web sin dependencia de PowerShell.

- 2026-05-12: Backup General corrige ejecuciÃ³n en Linux/Render probando `pwsh`/`powershell` con fallback automÃ¡tico para scripts de backup/restauraciÃ³n.
- 2026-05-12: Sala de Operaciones ajusta plantilla a enteros, adopta modal de importaciÃ³n estilo EnfermerÃ­a, corrige textos con sÃ­mbolos y unifica botÃ³n `Agregar` a azul marino en inventarios.
- 2026-05-12: Inventario EnfermerÃ­a corrige importaciÃ³n (`tipo_farmacia` check en BD), unifica nombre de plantilla sin tilde (`import_enfermeria.xlsx`) y normaliza alertas de importaciÃ³n sin mojibake.
- 2026-05-12: Inventarios hijos (EnfermerÃ­a/Sala) robustecen importaciÃ³n aceptando filas sin `parentId` y resolviendo padre por `nombre + presentaciÃ³n` normalizado (sin tildes/espacios extra) en Uso Interno.
- 2026-05-11: General/Backup aÃ±ade programaciÃ³n semanal desde UI (dÃ­a/hora) con guardado en config y opciÃ³n de aplicar tarea automÃ¡ticamente en el sistema.
- 2026-05-12: Login mejora diagnÃ³stico visible de acceso (turno/horario/dÃ­a) leyendo causas anidadas de autenticaciÃ³n y normaliza bÃºsqueda de usuario (case-insensitive con trim) para evitar falsos mensajes de credenciales incorrectas.
- 2026-05-12: Seguridad login reduce bloqueo temporal por intentos fallidos a 5 minutos y aclara mensaje visible como bloqueo de seguridad (no falla del sistema).
- 2026-05-12: Historial por habitaciÃ³n corrige UTF-8 (tildes/sÃ­mbolos), recupera acciones Restaurar/Eliminar y estabiliza `MÃ©todo de Pago` cargando `pagosDetalle` con fetch eager + fallback de `resumenUuid`.
- 2026-05-12: Usuarios corrige render parcial en `/usuarios` (solo primer registro) cargando `clinica` con `JOIN FETCH` para compatibilidad con `open-in-view=false` en producciÃ³n.
- 2026-05-12: Usuarios restaura visibilidad de acciones en `/usuarios` (Editar/Horarios/Sesiones/Eliminar) y asegura ancho mÃ­nimo de tabla para evitar recorte de la columna `Acciones`.
- 2026-05-12: General/Backup migra a operaciÃ³n local descargable (sin dependencia operativa de OneDrive/rclone), con listado/restauraciÃ³n desde `backupRootLocal` y botÃ³n de descarga directa por punto.
- 2026-05-12: Contabilidad agrega submodulo `Reporte de Insumos y Farmacia` (filtros tipo Excel, rango hoy-hoy, subtotal por paciente y exportes Excel/PDF) y unifica a verde oscuro el boton `Entrar` de `Honorarios Medicos`.
- 2026-05-12: Contabilidad/Historial ajustan reporte de insumos (subtotal en primera lÃ­nea, sin verde, cantidades enteras y columna `Inventario viene`), historial por habitaciÃ³n abre por defecto con todas las habitaciones y detalle HabitaciÃ³n/Emergencia cambia botones `Agendar procedimiento` + `Actualizar paciente` a rectangulares altos lado a lado.
- 2026-05-11: Seguridad ejecuta auditorÃ­a integral DB/accesos y alinea AGENTS+Matriz para usar gate obligatorio con skills `codex-security` reales.
- 2026-05-11: Seguridad endurece APIs con permisos explÃ­citos, `denyAll` para `/api/**` no mapeadas y rate limit por IP en endpoints sensibles.
- 2026-05-11: Seguridad agrega pruebas `SecurityConfig*` con `MockMvc` para validar denegaciÃ³n por defecto en APIs, permisos por mÃ³dulo y respuesta 429 por rate limit.
- 2026-05-11: Seguridad UI centra modal de acceso denegado con blur y mensaje claro para contactar a administraciÃ³n, corrigiendo textos en UTF-8.
- 2026-05-11: Seguridad DB/API fija whitelist de roles en constraint de usuarios, agrega checks defensivos en `login_rate_limit` y amplÃ­a cobertura de autorizaciÃ³n API en tests.
- 2026-05-11: Seguridad runtime agrega guard de secretos obligatorios en perfil `prod` y migra rate limit API a persistencia en BD (`login_rate_limit` tipo `API`).
- 2026-05-11: Seguridad API habilita lÃ­mites configurables por endpoint desde properties y limpieza programada de registros `API` antiguos en `login_rate_limit`.
- 2026-05-11: Seguridad Fase 1 agrega auditorÃ­a de bloqueos `429` (`API_RATE_LIMIT`) y limpieza automÃ¡tica global de `login_rate_limit` con retenciÃ³n configurable.
- 2026-05-11: Seguridad auditorÃ­a agrega throttling por `IP+endpoint` (ventana configurable) para evitar ruido por eventos `API_RATE_LIMIT` repetidos.
- 2026-05-11: Seguridad monitoreo incorpora en `General/Actividad` el resumen `API_RATE_LIMIT` (24h, top endpoints, top IPs) y badge dedicado en tabla.
- 2026-05-11: Seguridad monitoreo agrega umbrales configurables (alto/crÃ­tico) y severidad visual para el conteo `API_RATE_LIMIT` de 24h.
- 2026-05-11: Seguridad publica guia operativa `GUIA_AJUSTE_RATE_LIMIT_API` con valores iniciales por horario y mÃ©todo de recalibraciÃ³n semanal.
- 2026-05-11: Seguridad API aplica baseline conservador Ãºnico de umbrales en `application-prod.properties` sin tocar horarios/turnos de usuarios.
- 2026-05-11: Seguridad API sube moderadamente umbrales por `IP+endpoint` (15 usuarios) y ajusta alertas 24h para reducir falsos `429`.
- 2026-05-11: Hardening prod ajusta JPA a `ddl-auto=validate` y deja `open-in-view` por entorno con default `false` para reducir riesgo en runtime.

- 2026-05-11: Backup General fuerza respaldo integral (DB + documentos), activa `storageOnly=false` y muestra por punto estado de `checksum` y `manifest` en General.

- 2026-05-10: General agrega submodulo `Backup General` con ejecucion de backup, restauracion por punto y verificacion operativa de OneDrive/rclone reutilizando `ops/backup`.

- 2026-05-05: Historial financiero por habitaciÃ³n agrega botÃ³n restaurar con icono de reciclaje, modal blur y reapertura de cuenta solo si la habitaciÃ³n sigue disponible.
- 2026-05-05: Historial financiero por habitaciÃ³n compacta los botones de acciÃ³n para mantener PDF, restaurar y eliminar en una sola fila.
- 2026-05-05: Pacientes mueve la bÃºsqueda normalizada a SQL nativo para evitar OOM de Hibernate al crear `PacienteRepository` en producciÃ³n.
- 2026-05-05: EnfermerÃ­a vuelve a listar desde `inventario_enfermeria_items`, recupera visualmente el stock ya existente, elimina el traslado desde interna y deja plantilla/importaciÃ³n operando solo como inventario propio.
- 2026-05-05: Pacientes normaliza la bÃºsqueda por Enter para encontrar nombre completo ignorando acentos, mayÃºsculas/minÃºsculas y espacios, y prioriza coincidencias exactas por ID/DPI.
- 2026-05-05: Contabilidad ajusta `Detalle honorarios` del Excel mensual con ID correlativo por paciente y filas agrupadas donde fecha/paciente/procedimiento/habitaciÃ³n se muestran solo una vez por caso.
- 2026-05-04: Inventarios separan enfermerÃ­a como inventario propio, renombran tarjetas del index, aÃ±aden separadores `|` en listas y cambian inventarios fÃ­sicos a acciÃ³n `Agregar Items` con modal blur.
- 2026-05-04: Date picker global adopta tipografÃ­a compacta e icono de Farmacia; en Farmacia se amplÃ­a el filtro de fecha y GM detalle/Emergencia conservan `-` en ingreso/egreso sin fecha completa.
- 2026-05-04: Contabilidad rediseÃ±a el Excel de Reporte Mensual con dashboard ejecutivo, subtotales por origen, honorarios por pagar, neto clÃ­nica, logo institucional y formato visual profesional en 5 hojas.
- 2026-04-30: Login corrige mojibake en mensajes, etiquetas y modal (`contraseÃ±a`, `dÃ­a`, `sesiÃ³n`, CSRF) y agrega prueba de encoding para congelar esos textos.
- 2026-04-30: Login muestra mensajes especificos por causa y se verifica que cerrar una pestana no cierra la sesion; en produccion el timeout actual es 8h.
- 2026-04-30: Login reemplaza automaticamente la sesion mas antigua del usuario cuando supera el limite, en lugar de bloquear el nuevo ingreso.

- 2026-04-30: `\/pacientes` combina vista rÃ¡pida superior con listado clÃ¡sico inferior, y `atencion` activa autoguardado en datos/historia/plan dejando solo `Finalizar Atencion` con modal blur + acceso rapido `Crear Receta` en tab Plan.
- 2026-04-30: Pacientes dashboard mejora estados activos (azul marino), ordena Ficha rÃ¡pida, agrega botÃ³n `Info`, suma vista general con mini grÃ¡fica y elimina autoselecciÃ³n por defecto de paciente.
- 2026-04-29: `\/pacientes` migra a dashboard operativo (3 paneles) con resumen clÃ­nico, timeline y acciones rÃ¡pidas, incluyendo endpoints JSON `dashboard-resumen` y `dashboard-timeline`.
- 2026-04-29: Calendario cambia su vista predeterminada de apertura a `Semana` desde `/citas` y cuando `view` llega nulo o invÃ¡lido.

- 2026-04-21: Se crea `docs/GUIA_MIGRACION_NUEVA_EMPRESA.md` con playbook de clon por empresa para adaptacion, pruebas locales y salida a produccion en Render + Supabase.
- 2026-04-21: Layout global configura favicon institucional (`/img/Logo-Icono.webp`) en `page.html` con versionado de estaticos para reflejar icono en pestana.
- 2026-04-21: Login agrega favicon institucional en `login.html` para unificar icono de pestana en la pantalla de autenticacion.
- 2026-04-21: Auditoria (General) ajusta tabla: Registro afectado muestra nombre de habitacion, se recentran Fecha/Detalle y se redistribuyen anchos para ampliar Resumen.
- 2026-04-21: Pacientes cambia a busqueda en vivo contra servidor (toda la BD), elimina boton Buscar y deja Exportar Excel en verde oscuro.
- 2026-04-21: GM/Emergencia desactivan sticky del encabezado y centran su tarjeta en contenedor propio, manteniendo navegaciÃ³n de tabs por scroll/ancla sin traslapes.
- 2026-04-21: GM/Emergencia quitan apariencia de tarjeta en encabezado superior y compactan altura (menos padding/margen) dejando contenido directo en el contenedor creado.
- 2026-04-20: En perfil `dev` se aplica script local idempotente para quitar `NOT NULL` en `cal_procedimiento.habitacion_id` y evitar 500 al crear cirugia sin habitacion.
- 2026-04-20: Notas Operatorias restaura confirmacion al exportar PDF con adjuntos y ahora `includeImages` incluye imagenes OPERATORIA + listado de documentos no imagen.
- 2026-04-20: GM/Emergencia refuerzan bloqueo UI por ingreso/egreso con campos canÃ³nicos y honorarios deja de saltar validaciones; `page.html` sube a `medident-static-v13`.
- 2026-04-20: GM/Emergencia corrigen submit recursivo en honorario externo (validacion JSON coincidencia doctor) que hacia que el boton Agregar honorario no avanzara.
- 2026-04-20: GM/Emergencia agregan guard-rail server para bloquear agregar/finalizar sin ingreso/egreso y abrir modal centrado por flash al recargar.
- 2026-04-20: Modales de ingreso/egreso requerido tambiÃ©n abren por render server-side (`th:classappend is-open`) para no depender de JS cliente.
- 2026-04-20: GM corrige cierre HTML faltante que anidaba `gmModalIngresoRequerido` dentro de `gmModalPacienteRequerido` e impedÃ­a su visualizaciÃ³n.
- 2026-04-20: Date picker global cambia placeholder por defecto de "Seleccionar fecha" a `-` y sube estÃ¡ticos a `medident-static-v14`.
- 2026-04-20: GM farmacia robustece inicializaciÃ³n JS y bÃºsqueda con timeout/fallback para evitar que los listados queden pegados en "Cargando items...".
- 2026-04-27: GM/Emergencia reconstruyen el bloque Paciente para que la matriz vuelva a iniciar debajo de `Tipo de paciente` y se separen otra vez las filas de contacto, diagnÃ³stico y plan.
- 2026-04-20: GM detalle corrige `</div>` extra antes del `<script>` que sacaba el JS del fragmento y dejaba sin funcionar botones ni cargas de farmacia/hospitalizaciÃ³n.
- 2026-04-20: GM y Emergencia guardan ingreso/egreso en tiempo real al seleccionar fecha/hora usando `paciente/autoguardar` con parÃ¡metros canÃ³nicos.
- 2026-04-20: Layout global sube `staticVersion` a `medident-static-v15` para forzar cache busting de estÃ¡ticos.
- 2026-04-20: GM agrega cierre de respaldo en modales de ingreso/egreso y arranque tolerante a fallos para no bloquear carga de items por errores de inicializaciÃ³n.
- 2026-04-19: Se implementa modulo operativo `ops/backup` con backup diario cifrado a OneDrive (PostgreSQL + Supabase Storage), restore verificable y script de tarea programada.
- 2026-04-19: Backup agrega modo cloud 24/7 por internet a OneDrive via `rclone` para no depender de PC encendida.
- 2026-04-19: Backup queda operativo en modo `storage-only` (Supabase Storage -> OneDrive cifrado), con prueba real OK, restore seguro de archivos OK y tarea diaria `MultimedicaQuiche-Backup-Diario`.
- 2026-04-19: Notas Operatorias ajusta equipo quirÃºrgico dinÃ¡mico con `+`/`x` apilados (verde/rojo), corrige textos con acentos (incluye `aÃ±os`) y oculta en PDF las secciones de entradas guardadas sin datos.
- 2026-04-19: Date picker global restaura previsualizaciÃ³n por defecto, alinea trigger con inputs pares y corrige visibilidad persistente del botÃ³n `Cerrar`.
- 2026-04-19: Notas de EvoluciÃ³n cambia botÃ³n a â€œExportar Notas a PDFâ€, exporta solo entradas guardadas de evoluciÃ³n y agrega modal centrado con blur para incluir imÃ¡genes (si existen) con su tÃ­tulo.
- 2026-04-19: Ajuste final PDF notas: se quita `EvoluciÃ³n (Nota actual)` del exporte general y en Notas de EvoluciÃ³n quedan dos botones (todo y solo evoluciÃ³n morado) con confirmaciÃ³n de imÃ¡genes opcional.
- 2026-04-19: PDF de notas corrige mojibake de acentos/sÃ­mbolos en exportaciÃ³n (tildes, Ã± y viÃ±etas).
- 2026-04-18: Pacientes ahora exige seleccion de Dr. al finalizar atencion y reordena Historial Clinico en 4 bloques operativos.
- 2026-04-18: Buscador en vivo restaurado en listado de pacientes, manteniendo busqueda indexada server-side.
- 2026-04-18: GM y Emergencia bloquean agregar items sin ingreso y finalizar sin egreso con modal centrado y blur.
- 2026-04-18: GM y Emergencia retiran flashes de exito para agregar/eliminar/actualizar items en detalle de cuenta.
- 2026-04-18: Contabilidad incorpora Reporte de Gastos Internos mensual con registro de items, categorias administrables y exportacion Excel/PDF.
- 2026-04-18: Gastos Internos agrega edicion y eliminacion de items desde tabla con confirmacion centrada y blur.
- 2026-04-18: Gastos Internos mueve nueva categoria a modal dedicado desde combo y agrega importacion por plantilla Excel con droplists.
Detalle historico: `docs/BITACORA_ACTUAL.md` (activa corta) y `docs/bitacora-archivo/` (mensual).

- 2026-06-04: Farmacia agrega idempotencia por `idempotencyKey` en cobros y cambia autorizaciones sensibles para validar contraseña del ADMIN autenticado.

- 2026-04-18: Estandar PDF institucional aplicado transversalmente con base reusable para nuevos reportes.
- 2026-04-18: Habitaciones GM elimina registro base desde lista con ruta dedicada.
- 2026-04-17: Separacion real de Notas Operatorias y Notas de Evolucion en Habitaciones.
- 2026-04-17: Adjuntos de notas separados por seccion (OPERATORIA/EVOLUCION).
- 2026-04-17: Agenda/Cirugias con tarjetas compactas, deduplicacion de profesional y ajuste UTF-8.
- 2026-04-16: Historial clinico integra notas operatorias de cierres sin cirugia.
- 2026-04-16: Bloqueo estricto de duplicados en altas de paciente.
- 2026-04-15: Patron canonico de boton eliminar en listados.
- 2026-04-15: Endurecimiento configurable de JPA para produccion.
- 2026-04-15: Paginacion server-side en listados criticos.

## Regla de escritura (obligatoria)
- Registrar cada cambio importante en 1 entrada de `BITACORA_ACTUAL.md`.
- Registrar en `BITACORA_OPERATIVA.md` solo 1 linea resumen del mismo cambio.
- No duplicar bloques largos entre ambas bitacoras.

## Regla de lectura diaria
1. Leer este archivo primero.
2. Abrir `BITACORA_ACTUAL.md` solo si se requiere detalle de la ventana activa.
3. Abrir `docs/bitacora-archivo/*.md` solo para auditoria o regresion historica.


- 2026-04-19: Ajuste final de codificacion en PDF/Excel de notas (tildes, Ã±, viÃ±eta y textos clinicos) usando literales Unicode seguros en CirugiasController.
- 2026-04-21: GM/Emergencia agregan sidebar derecho con navegaciÃ³n activa por scroll/click, elevan a 15 los listados iniciales de farmacia/insumos y aÃ±aden scroll visible en tabla de Farmacia Global.
- 2026-04-21: Top inicial de Farmacia Global/PÃºblico e Insumos pasa a criterio server-side por frecuencia real (determinÃ­stico) y endpoints suben lÃ­mite a 15.
- 2026-04-21: GM/Emergencia retiran sidebar, migran navegaciÃ³n a tabs superiores sticky con activo por scroll/click y convierten botÃ³n superior de limpiar a icono circular de escoba rojo oscuro.
- 2026-04-21: GM/Emergencia fijan encabezado completo (tÃ­tulo/acciones/tabs), reparan hipervÃ­nculos por ancla con activo por scroll/hash y Emergencia elimina link superior de Encamamiento.
- 2026-04-21: Encabezado sticky de GM/Emergencia pasa a tarjeta propia; mini meta reduce tipografÃ­a e incorpora Paciente + Edad junto a Estado.
- 2026-04-21: Ajuste fino sticky GM/Emergencia: encabezado se pega al borde superior del contenedor (margen compensado), calcula offset dinÃ¡mico segÃºn altura real de topbar y recalibra scroll-margin/activo por secciÃ³n.
- 2026-04-21: Sticky de encabezado GM/Emergencia corrige anclaje: inicia al borde superior del container (sin margen negativo) y usa offset por 	opbar.bottom para evitar quedar oculto.
- 2026-04-23: GM/Emergencia limpian prefijo duplicado en tÃ­tulo de habitaciÃ³n, laboratorios pasan a top 10 por uso en API/UI y Pacientes deja bÃºsqueda en vivo para operar solo con Enter.
- 2026-04-23: Perfil `dev` fuerza Supabase Storage desactivado en `SupabaseConfig` para no depender de variables globales `SUPABASE_*` y evitar fallas de arranque local.
- 2026-04-24: GM/Emergencia/Nueva Consulta/Nuevo Procedimiento habilitan scroll invisible en sugerencias de Paciente registrado para permitir navegar coincidencias largas sin mostrar barra.
- 2026-04-24: Consultas cambia acciÃ³n por fila de "Paciente" a "Atencion" con botÃ³n azul marino y texto blanco, manteniendo el resto de acciones.
- 2026-04-27: GM/Emergencia separan nombres/apellidos al actualizar paciente y reemplazan Meses por selector de unidad de edad (`AÃ±os`, `Meses`, `DÃ­as`).
- 2026-04-27: GM/Emergencia agregan campo manual `Dr. asignado`, elevan la altura de `Plan de Tratamiento` y muestran `Estado | Dr.` en tarjetas de habitaciones sin agrandarlas.
- 2026-04-27: PDF institucional aclara verde/azul base y centraliza esos tonos en Contabilidad/CirugÃ­as para mejorar impresiÃ³n.
- 2026-05-04: GM/Emergencia unifican listas de farmacia/insumos/laboratorios/honorarios con dÃ­a+hora real por item, fallback legacy neutro y botones de agregado en verde claro.



- 2026-05-11: Contabilidad mejora Excel de Gastos Internos con portada institucional (logo) y subtotales por categoria en Resumen/Detalle, ademas de toggle presionable en columna Categoria para subtotal dinamico en tabla.

- 2026-05-12: Historial por habitaciÃ³n corrige render agrupado por habitaciÃ³n+pacientes (encabezado/filas en mismo bloque), recupera bandera esAdmin para acciones de eliminar y normaliza labels de mÃ©todo de pago; ademÃ¡s filtro por habitaciÃ³n contempla IDs de fallback para cobros/resÃºmenes.

- 2026-05-12: Backup General simplifica UI (sin estado de conexiÃ³n), mantiene descarga local por punto y agrega restauraciÃ³n desde archivos/carpeta local con doble confirmaciÃ³n (RESTAURAR + SI RESTAURAR).
- 2026-05-12: Calendario evita 500 en /citas/calendario cargando doctorAgenda/doctor/paciente vÃ­a @EntityGraph en consulta de citas.
- 2026-05-12: Calendario agrega @Transactional(readOnly=true) en /citas/calendario para evitar LazyInitializationException de Doctor en producciÃ³n.
- 2026-05-12: Hotfix de 500 post-seguridad en Farmacia y Historial de Paciente (transacciones readOnly + EntityGraph de pagosDetalle).
- 2026-05-12: Arreglo integral post-seguridad: manejo global de excepciones (evita 500), permisos web de pacientes alineados y open-in-view habilitado en prod para estabilizar vistas.
- 2026-05-12: Handler global corrige rutas no mapeadas a 404 para no romper validaciones de autorizaciÃ³n API.

- 2026-05-12: Inventario EnfermerÃ­a habilita botÃ³n Nuevo registro y corrige /medicamentos/enfermeria/nuevo para redirigir al alta estÃ¡ndar de medicamento ENFERMERIA.

- 2026-05-12: Inventarios hijos (EnfermerÃ­a/Sala) migran a modelo padre-hijo con descuento desde Uso Interno, plantilla padre para importaciÃ³n (Agregar/Sustituir) y descarga de Excel de errores por filas no importadas.
- 2026-05-14: Inventario Sala filtra listado por clinica (padre-hijo) para corregir total inflado y alinear conteo con Uso Interno/Enfermeria.

- 2026-06-09: GM/Emergencia quitan modal de duplicado en farmacia, agregan ajuste `+/-` con debounce por fila y eliminacion parcial/cancelable para farmacia e insumos.

- 2026-08-09: Sidebar y tarjetas de ingreso ocultan modulos/submodulos no asignados, conservando Inicio para todos, visibilidad total ADMIN y autorizacion de servidor sin cambios.

- 2026-08-09: Migracion idempotente actualiza el CHECK de alertas descartadas para admitir Carrito Rojo y Uso de Paciente Interno, corrigiendo el fallo PostgreSQL observado en produccion.




- 2026-11-28: Alta de enfermería en Doctores, descripción en cuentas y etiquetas de profesionales en Honorarios Médicos.
