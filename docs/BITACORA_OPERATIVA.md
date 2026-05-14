# BITACORA_OPERATIVA

- 2026-05-13: Backup General estabiliza produccion aumentando pool JDBC Hikari (max 1 -> 4) para evitar `Failed to obtain JDBC Connection` al ejecutar respaldo web.
Objetivo: lectura diaria de bajo costo de tokens.
- 2026-05-13: Inventarios padre-hijo consolidan Uso Interno como maestro y restringen Enfermeria/Sala a editar/agregar cantidad, con sincronizacion inicial de faltantes y UI simplificada de 4 botones.
- 2026-05-13: GM/Emergencia completan barrido UTF-8 de flujo limpieza/cobro corrigiendo mojibake residual en `GmHabitacionService` y validando templates/servicios objetivo sin nuevos hallazgos.
- 2026-05-13: Se ejecuta barrido UTF-8 en templates HTML, se corrige mojibake en `pacientes/atencion.html` y se agregan scripts `check/fix` + guia operativa para prevenir recurrencia.
- 2026-05-13: Inventarios corrigen eliminacion masiva (duplicados + inventario completo) con confirmaciones internas del sistema y Habitacion/Emergencia corrigen limpieza con fallback forzado sin devolucion de stock.
- 2026-05-13: Habitacion/Emergencia agregan segunda confirmacion de error y modo forzado para limpiar cuenta sin devolver stock cuando no se encuentra item en inventario.
- 2026-05-13: Inventarios (Sala/Enfermeria) agregan revision de duplicados con seleccion multiple y borrado masivo, mas separador visual `|` centrado en listado de Enfermeria.
- 2026-05-13: Inventarios Enfermeria/Sala hacen reemplazo total en modo Sustituir (limpia inventario destino por clinica y luego aplica solo lo del Excel).
- 2026-05-13: Sala de Operaciones corrige eliminacion de registros agregando transaccion activa en endpoints web/API para evitar error de EntityManager al borrar.
- 2026-05-13: Inventario Enfermeria corrige eliminacion de duplicados invirtiendo orden de borrado (hijo->padre) para evitar bloqueo por FK y error 500.
- 2026-05-12: General/Backup migra a ZIP nativo (`BackupGeneralddMMyyyyNoN.zip`) con manifest versionado, estructura por módulos/paciente y restauración web sin dependencia de PowerShell.

- 2026-05-12: Backup General corrige ejecución en Linux/Render probando `pwsh`/`powershell` con fallback automático para scripts de backup/restauración.
- 2026-05-12: Sala de Operaciones ajusta plantilla a enteros, adopta modal de importación estilo Enfermería, corrige textos con símbolos y unifica botón `Agregar` a azul marino en inventarios.
- 2026-05-12: Inventario Enfermería corrige importación (`tipo_farmacia` check en BD), unifica nombre de plantilla sin tilde (`import_enfermeria.xlsx`) y normaliza alertas de importación sin mojibake.
- 2026-05-12: Inventarios hijos (Enfermería/Sala) robustecen importación aceptando filas sin `parentId` y resolviendo padre por `nombre + presentación` normalizado (sin tildes/espacios extra) en Uso Interno.
- 2026-05-11: General/Backup añade programación semanal desde UI (día/hora) con guardado en config y opción de aplicar tarea automáticamente en el sistema.
- 2026-05-12: Login mejora diagnóstico visible de acceso (turno/horario/día) leyendo causas anidadas de autenticación y normaliza búsqueda de usuario (case-insensitive con trim) para evitar falsos mensajes de credenciales incorrectas.
- 2026-05-12: Seguridad login reduce bloqueo temporal por intentos fallidos a 5 minutos y aclara mensaje visible como bloqueo de seguridad (no falla del sistema).
- 2026-05-12: Historial por habitación corrige UTF-8 (tildes/símbolos), recupera acciones Restaurar/Eliminar y estabiliza `Método de Pago` cargando `pagosDetalle` con fetch eager + fallback de `resumenUuid`.
- 2026-05-12: Usuarios corrige render parcial en `/usuarios` (solo primer registro) cargando `clinica` con `JOIN FETCH` para compatibilidad con `open-in-view=false` en producción.
- 2026-05-12: Usuarios restaura visibilidad de acciones en `/usuarios` (Editar/Horarios/Sesiones/Eliminar) y asegura ancho mínimo de tabla para evitar recorte de la columna `Acciones`.
- 2026-05-12: General/Backup migra a operación local descargable (sin dependencia operativa de OneDrive/rclone), con listado/restauración desde `backupRootLocal` y botón de descarga directa por punto.
- 2026-05-12: Contabilidad agrega submodulo `Reporte de Insumos y Farmacia` (filtros tipo Excel, rango hoy-hoy, subtotal por paciente y exportes Excel/PDF) y unifica a verde oscuro el boton `Entrar` de `Honorarios Medicos`.
- 2026-05-12: Contabilidad/Historial ajustan reporte de insumos (subtotal en primera línea, sin verde, cantidades enteras y columna `Inventario viene`), historial por habitación abre por defecto con todas las habitaciones y detalle Habitación/Emergencia cambia botones `Agendar procedimiento` + `Actualizar paciente` a rectangulares altos lado a lado.
- 2026-05-11: Seguridad ejecuta auditoría integral DB/accesos y alinea AGENTS+Matriz para usar gate obligatorio con skills `codex-security` reales.
- 2026-05-11: Seguridad endurece APIs con permisos explícitos, `denyAll` para `/api/**` no mapeadas y rate limit por IP en endpoints sensibles.
- 2026-05-11: Seguridad agrega pruebas `SecurityConfig*` con `MockMvc` para validar denegación por defecto en APIs, permisos por módulo y respuesta 429 por rate limit.
- 2026-05-11: Seguridad UI centra modal de acceso denegado con blur y mensaje claro para contactar a administración, corrigiendo textos en UTF-8.
- 2026-05-11: Seguridad DB/API fija whitelist de roles en constraint de usuarios, agrega checks defensivos en `login_rate_limit` y amplía cobertura de autorización API en tests.
- 2026-05-11: Seguridad runtime agrega guard de secretos obligatorios en perfil `prod` y migra rate limit API a persistencia en BD (`login_rate_limit` tipo `API`).
- 2026-05-11: Seguridad API habilita límites configurables por endpoint desde properties y limpieza programada de registros `API` antiguos en `login_rate_limit`.
- 2026-05-11: Seguridad Fase 1 agrega auditoría de bloqueos `429` (`API_RATE_LIMIT`) y limpieza automática global de `login_rate_limit` con retención configurable.
- 2026-05-11: Seguridad auditoría agrega throttling por `IP+endpoint` (ventana configurable) para evitar ruido por eventos `API_RATE_LIMIT` repetidos.
- 2026-05-11: Seguridad monitoreo incorpora en `General/Actividad` el resumen `API_RATE_LIMIT` (24h, top endpoints, top IPs) y badge dedicado en tabla.
- 2026-05-11: Seguridad monitoreo agrega umbrales configurables (alto/crítico) y severidad visual para el conteo `API_RATE_LIMIT` de 24h.
- 2026-05-11: Seguridad publica guia operativa `GUIA_AJUSTE_RATE_LIMIT_API` con valores iniciales por horario y método de recalibración semanal.
- 2026-05-11: Seguridad API aplica baseline conservador único de umbrales en `application-prod.properties` sin tocar horarios/turnos de usuarios.
- 2026-05-11: Seguridad API sube moderadamente umbrales por `IP+endpoint` (15 usuarios) y ajusta alertas 24h para reducir falsos `429`.
- 2026-05-11: Hardening prod ajusta JPA a `ddl-auto=validate` y deja `open-in-view` por entorno con default `false` para reducir riesgo en runtime.

- 2026-05-11: Backup General fuerza respaldo integral (DB + documentos), activa `storageOnly=false` y muestra por punto estado de `checksum` y `manifest` en General.

- 2026-05-10: General agrega submodulo `Backup General` con ejecucion de backup, restauracion por punto y verificacion operativa de OneDrive/rclone reutilizando `ops/backup`.

- 2026-05-05: Historial financiero por habitación agrega botón restaurar con icono de reciclaje, modal blur y reapertura de cuenta solo si la habitación sigue disponible.
- 2026-05-05: Historial financiero por habitación compacta los botones de acción para mantener PDF, restaurar y eliminar en una sola fila.
- 2026-05-05: Pacientes mueve la búsqueda normalizada a SQL nativo para evitar OOM de Hibernate al crear `PacienteRepository` en producción.
- 2026-05-05: Enfermería vuelve a listar desde `inventario_enfermeria_items`, recupera visualmente el stock ya existente, elimina el traslado desde interna y deja plantilla/importación operando solo como inventario propio.
- 2026-05-05: Pacientes normaliza la búsqueda por Enter para encontrar nombre completo ignorando acentos, mayúsculas/minúsculas y espacios, y prioriza coincidencias exactas por ID/DPI.
- 2026-05-05: Contabilidad ajusta `Detalle honorarios` del Excel mensual con ID correlativo por paciente y filas agrupadas donde fecha/paciente/procedimiento/habitación se muestran solo una vez por caso.
- 2026-05-04: Inventarios separan enfermería como inventario propio, renombran tarjetas del index, añaden separadores `|` en listas y cambian inventarios físicos a acción `Agregar Items` con modal blur.
- 2026-05-04: Date picker global adopta tipografía compacta e icono de Farmacia; en Farmacia se amplía el filtro de fecha y GM detalle/Emergencia conservan `-` en ingreso/egreso sin fecha completa.
- 2026-05-04: Contabilidad rediseña el Excel de Reporte Mensual con dashboard ejecutivo, subtotales por origen, honorarios por pagar, neto clínica, logo institucional y formato visual profesional en 5 hojas.
- 2026-04-30: Login corrige mojibake en mensajes, etiquetas y modal (`contraseña`, `día`, `sesión`, CSRF) y agrega prueba de encoding para congelar esos textos.
- 2026-04-30: Login muestra mensajes especificos por causa y se verifica que cerrar una pestana no cierra la sesion; en produccion el timeout actual es 8h.
- 2026-04-30: Login reemplaza automaticamente la sesion mas antigua del usuario cuando supera el limite, en lugar de bloquear el nuevo ingreso.

- 2026-04-30: `\/pacientes` combina vista rápida superior con listado clásico inferior, y `atencion` activa autoguardado en datos/historia/plan dejando solo `Finalizar Atencion` con modal blur + acceso rapido `Crear Receta` en tab Plan.
- 2026-04-30: Pacientes dashboard mejora estados activos (azul marino), ordena Ficha rápida, agrega botón `Info`, suma vista general con mini gráfica y elimina autoselección por defecto de paciente.
- 2026-04-29: `\/pacientes` migra a dashboard operativo (3 paneles) con resumen clínico, timeline y acciones rápidas, incluyendo endpoints JSON `dashboard-resumen` y `dashboard-timeline`.
- 2026-04-29: Calendario cambia su vista predeterminada de apertura a `Semana` desde `/citas` y cuando `view` llega nulo o inválido.

- 2026-04-21: Se crea `docs/GUIA_MIGRACION_NUEVA_EMPRESA.md` con playbook de clon por empresa para adaptacion, pruebas locales y salida a produccion en Render + Supabase.
- 2026-04-21: Layout global configura favicon institucional (`/img/Logo-Icono.webp`) en `page.html` con versionado de estaticos para reflejar icono en pestana.
- 2026-04-21: Login agrega favicon institucional en `login.html` para unificar icono de pestana en la pantalla de autenticacion.
- 2026-04-21: Auditoria (General) ajusta tabla: Registro afectado muestra nombre de habitacion, se recentran Fecha/Detalle y se redistribuyen anchos para ampliar Resumen.
- 2026-04-21: Pacientes cambia a busqueda en vivo contra servidor (toda la BD), elimina boton Buscar y deja Exportar Excel en verde oscuro.
- 2026-04-21: GM/Emergencia desactivan sticky del encabezado y centran su tarjeta en contenedor propio, manteniendo navegación de tabs por scroll/ancla sin traslapes.
- 2026-04-21: GM/Emergencia quitan apariencia de tarjeta en encabezado superior y compactan altura (menos padding/margen) dejando contenido directo en el contenedor creado.
- 2026-04-20: En perfil `dev` se aplica script local idempotente para quitar `NOT NULL` en `cal_procedimiento.habitacion_id` y evitar 500 al crear cirugia sin habitacion.
- 2026-04-20: Notas Operatorias restaura confirmacion al exportar PDF con adjuntos y ahora `includeImages` incluye imagenes OPERATORIA + listado de documentos no imagen.
- 2026-04-20: GM/Emergencia refuerzan bloqueo UI por ingreso/egreso con campos canónicos y honorarios deja de saltar validaciones; `page.html` sube a `medident-static-v13`.
- 2026-04-20: GM/Emergencia corrigen submit recursivo en honorario externo (validacion JSON coincidencia doctor) que hacia que el boton Agregar honorario no avanzara.
- 2026-04-20: GM/Emergencia agregan guard-rail server para bloquear agregar/finalizar sin ingreso/egreso y abrir modal centrado por flash al recargar.
- 2026-04-20: Modales de ingreso/egreso requerido también abren por render server-side (`th:classappend is-open`) para no depender de JS cliente.
- 2026-04-20: GM corrige cierre HTML faltante que anidaba `gmModalIngresoRequerido` dentro de `gmModalPacienteRequerido` e impedía su visualización.
- 2026-04-20: Date picker global cambia placeholder por defecto de "Seleccionar fecha" a `-` y sube estáticos a `medident-static-v14`.
- 2026-04-20: GM farmacia robustece inicialización JS y búsqueda con timeout/fallback para evitar que los listados queden pegados en "Cargando items...".
- 2026-04-27: GM/Emergencia reconstruyen el bloque Paciente para que la matriz vuelva a iniciar debajo de `Tipo de paciente` y se separen otra vez las filas de contacto, diagnóstico y plan.
- 2026-04-20: GM detalle corrige `</div>` extra antes del `<script>` que sacaba el JS del fragmento y dejaba sin funcionar botones ni cargas de farmacia/hospitalización.
- 2026-04-20: GM y Emergencia guardan ingreso/egreso en tiempo real al seleccionar fecha/hora usando `paciente/autoguardar` con parámetros canónicos.
- 2026-04-20: Layout global sube `staticVersion` a `medident-static-v15` para forzar cache busting de estáticos.
- 2026-04-20: GM agrega cierre de respaldo en modales de ingreso/egreso y arranque tolerante a fallos para no bloquear carga de items por errores de inicialización.
- 2026-04-19: Se implementa modulo operativo `ops/backup` con backup diario cifrado a OneDrive (PostgreSQL + Supabase Storage), restore verificable y script de tarea programada.
- 2026-04-19: Backup agrega modo cloud 24/7 por internet a OneDrive via `rclone` para no depender de PC encendida.
- 2026-04-19: Backup queda operativo en modo `storage-only` (Supabase Storage -> OneDrive cifrado), con prueba real OK, restore seguro de archivos OK y tarea diaria `MultimedicaQuiche-Backup-Diario`.
- 2026-04-19: Notas Operatorias ajusta equipo quirúrgico dinámico con `+`/`x` apilados (verde/rojo), corrige textos con acentos (incluye `años`) y oculta en PDF las secciones de entradas guardadas sin datos.
- 2026-04-19: Date picker global restaura previsualización por defecto, alinea trigger con inputs pares y corrige visibilidad persistente del botón `Cerrar`.
- 2026-04-19: Notas de Evolución cambia botón a “Exportar Notas a PDF”, exporta solo entradas guardadas de evolución y agrega modal centrado con blur para incluir imágenes (si existen) con su título.
- 2026-04-19: Ajuste final PDF notas: se quita `Evolución (Nota actual)` del exporte general y en Notas de Evolución quedan dos botones (todo y solo evolución morado) con confirmación de imágenes opcional.
- 2026-04-19: PDF de notas corrige mojibake de acentos/símbolos en exportación (tildes, ñ y viñetas).
- 2026-04-18: Pacientes ahora exige seleccion de Dr. al finalizar atencion y reordena Historial Clinico en 4 bloques operativos.
- 2026-04-18: Buscador en vivo restaurado en listado de pacientes, manteniendo busqueda indexada server-side.
- 2026-04-18: GM y Emergencia bloquean agregar items sin ingreso y finalizar sin egreso con modal centrado y blur.
- 2026-04-18: GM y Emergencia retiran flashes de exito para agregar/eliminar/actualizar items en detalle de cuenta.
- 2026-04-18: Contabilidad incorpora Reporte de Gastos Internos mensual con registro de items, categorias administrables y exportacion Excel/PDF.
- 2026-04-18: Gastos Internos agrega edicion y eliminacion de items desde tabla con confirmacion centrada y blur.
- 2026-04-18: Gastos Internos mueve nueva categoria a modal dedicado desde combo y agrega importacion por plantilla Excel con droplists.
Detalle historico: `docs/BITACORA_ACTUAL.md` (activa corta) y `docs/bitacora-archivo/` (mensual).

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


- 2026-04-19: Ajuste final de codificacion en PDF/Excel de notas (tildes, ñ, viñeta y textos clinicos) usando literales Unicode seguros en CirugiasController.
- 2026-04-21: GM/Emergencia agregan sidebar derecho con navegación activa por scroll/click, elevan a 15 los listados iniciales de farmacia/insumos y añaden scroll visible en tabla de Farmacia Global.
- 2026-04-21: Top inicial de Farmacia Global/Público e Insumos pasa a criterio server-side por frecuencia real (determinístico) y endpoints suben límite a 15.
- 2026-04-21: GM/Emergencia retiran sidebar, migran navegación a tabs superiores sticky con activo por scroll/click y convierten botón superior de limpiar a icono circular de escoba rojo oscuro.
- 2026-04-21: GM/Emergencia fijan encabezado completo (título/acciones/tabs), reparan hipervínculos por ancla con activo por scroll/hash y Emergencia elimina link superior de Encamamiento.
- 2026-04-21: Encabezado sticky de GM/Emergencia pasa a tarjeta propia; mini meta reduce tipografía e incorpora Paciente + Edad junto a Estado.
- 2026-04-21: Ajuste fino sticky GM/Emergencia: encabezado se pega al borde superior del contenedor (margen compensado), calcula offset dinámico según altura real de topbar y recalibra scroll-margin/activo por sección.
- 2026-04-21: Sticky de encabezado GM/Emergencia corrige anclaje: inicia al borde superior del container (sin margen negativo) y usa offset por 	opbar.bottom para evitar quedar oculto.
- 2026-04-23: GM/Emergencia limpian prefijo duplicado en título de habitación, laboratorios pasan a top 10 por uso en API/UI y Pacientes deja búsqueda en vivo para operar solo con Enter.
- 2026-04-23: Perfil `dev` fuerza Supabase Storage desactivado en `SupabaseConfig` para no depender de variables globales `SUPABASE_*` y evitar fallas de arranque local.
- 2026-04-24: GM/Emergencia/Nueva Consulta/Nuevo Procedimiento habilitan scroll invisible en sugerencias de Paciente registrado para permitir navegar coincidencias largas sin mostrar barra.
- 2026-04-24: Consultas cambia acción por fila de "Paciente" a "Atencion" con botón azul marino y texto blanco, manteniendo el resto de acciones.
- 2026-04-27: GM/Emergencia separan nombres/apellidos al actualizar paciente y reemplazan Meses por selector de unidad de edad (`Años`, `Meses`, `Días`).
- 2026-04-27: GM/Emergencia agregan campo manual `Dr. asignado`, elevan la altura de `Plan de Tratamiento` y muestran `Estado | Dr.` en tarjetas de habitaciones sin agrandarlas.
- 2026-04-27: PDF institucional aclara verde/azul base y centraliza esos tonos en Contabilidad/Cirugías para mejorar impresión.
- 2026-05-04: GM/Emergencia unifican listas de farmacia/insumos/laboratorios/honorarios con día+hora real por item, fallback legacy neutro y botones de agregado en verde claro.



- 2026-05-11: Contabilidad mejora Excel de Gastos Internos con portada institucional (logo) y subtotales por categoria en Resumen/Detalle, ademas de toggle presionable en columna Categoria para subtotal dinamico en tabla.

- 2026-05-12: Historial por habitación corrige render agrupado por habitación+pacientes (encabezado/filas en mismo bloque), recupera bandera esAdmin para acciones de eliminar y normaliza labels de método de pago; además filtro por habitación contempla IDs de fallback para cobros/resúmenes.

- 2026-05-12: Backup General simplifica UI (sin estado de conexión), mantiene descarga local por punto y agrega restauración desde archivos/carpeta local con doble confirmación (RESTAURAR + SI RESTAURAR).
- 2026-05-12: Calendario evita 500 en /citas/calendario cargando doctorAgenda/doctor/paciente vía @EntityGraph en consulta de citas.
- 2026-05-12: Calendario agrega @Transactional(readOnly=true) en /citas/calendario para evitar LazyInitializationException de Doctor en producción.
- 2026-05-12: Hotfix de 500 post-seguridad en Farmacia y Historial de Paciente (transacciones readOnly + EntityGraph de pagosDetalle).
- 2026-05-12: Arreglo integral post-seguridad: manejo global de excepciones (evita 500), permisos web de pacientes alineados y open-in-view habilitado en prod para estabilizar vistas.
- 2026-05-12: Handler global corrige rutas no mapeadas a 404 para no romper validaciones de autorización API.

- 2026-05-12: Inventario Enfermería habilita botón Nuevo registro y corrige /medicamentos/enfermeria/nuevo para redirigir al alta estándar de medicamento ENFERMERIA.

- 2026-05-12: Inventarios hijos (Enfermería/Sala) migran a modelo padre-hijo con descuento desde Uso Interno, plantilla padre para importación (Agregar/Sustituir) y descarga de Excel de errores por filas no importadas.
- 2026-05-14: Inventario Sala filtra listado por clinica (padre-hijo) para corregir total inflado y alinear conteo con Uso Interno/Enfermeria.
