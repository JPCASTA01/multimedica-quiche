# BITACORA_ACTUAL

### 2026-11-26 - Despliegue del formulario compacto y alertas

Render activó bea96728808eef8e9f438401fd952f1c9aca5b34 en dep-dc46g5e0tbcc73cn5770 a las 11:12:46 de Guatemala. Las 22 pruebas seleccionadas finalizaron sin fallos. GET /health/ready devolvió 204 en 373 ms. Login sirve v31 y los dos CSS de habitaciones y app.js servidos coinciden con el código local normalizando saltos de línea. La consulta de logs de nivel error desde el arranque hasta las 11:13:42 no devolvió entradas. Pendientes recorrido autenticado y revisión automática de seguridad, cuyo bloqueo de permisos de Windows está descrito en la entrada de alertas.

### 2026-11-26 - Habitación en una sola página y paciente compacto

Se retiró la interfaz de secciones contraídas de Gastos Médicos y Emergencia, junto con sus recursos y preferencias de apertura. El paciente y las secciones vuelven a mostrarse desplegados. Los catálogos usan visibilidad en pantalla para posponer las sugerencias.

Tipo de paciente se ubica a la izquierda de ingreso y egreso en escritorio. Sus botones tienen menor altura y fondo verde translúcido al seleccionarse. Se redujeron el título, márgenes del encabezado, navegación y separación vertical de filas. En pantallas estrechas, las fechas y botones se redistribuyen. Estáticos v31.

Compilación y sintaxis JavaScript verificadas. Revisión visual local con una muestra del formulario real, sin datos clínicos. Publicación y recorrido autenticado de las pantallas pendientes.

### 2026-11-26 - Habitaciones GM y Emergencia por secciones

Secciones contraídas con botones accesibles, apertura breve animada y respeto a movimiento reducido. Los formularios permanecen en el DOM para conservar valores y validaciones al contraer. Navegación por ancla y errores de validación abren la sección correspondiente. Las secciones abiertas se recuerdan en localStorage por ruta y cuenta. GM usa cuentaActivaUuid con fecha de ingreso como alternativa; Emergencia usa fechaHoraIngreso. Si se modifica esta fecha en Emergencia se reinicia la preferencia visual. Una habitación disponible descarta la preferencia guardada.

Los dos selectores de farmacia esperan a la apertura de su sección para consultar las sugerencias. Insumos y laboratorios siguen la misma regla. Emergencia dejó de consultar y agregar al modelo el inventarioFarmaciaExterna completo, que la plantilla no utiliza. Los cargos existentes, mapas y totales continúan preparándose al abrir la cuenta; esta intervención difiere los catálogos, no la preparación completa de la cuenta.

Validación: compilación, sintaxis JavaScript y pruebas locales de apertura, plantillas, encamamiento, cierre de inventario y restauración. Prueba de navegador con fixture sin datos clínicos confirmó cero cargas iniciales, una carga al abrir, persistencia tras recarga y reinicio al cambiar la cuenta. Quedan pendientes recorrido autenticado de ambas pantallas y medición de memoria productiva. Sin despliegue en esta intervención. Estáticos v30.

### 2026-11-26 - Alertas de stock bajo demanda

El indicador usa consultas JPQL limitadas a un identificador y se detiene en la primera alerta visible. Las condiciones de clínica, inventario, umbral y descartes corresponden a las fuentes existentes. Los inventarios hijos conservan su comprobación de permisos. La barra inicial ya no materializa las listas ni el contador exacto. El icono rojo indica existencia.

Al abrir el panel se solicita un fragmento autenticado, con Cache-Control no-store, mediante /stock-alertas/panel. Se reutilizan las listas, grupos y acciones previas, con escape Thymeleaf y formularios CSRF. Cada reapertura refresca el panel; se ofrece reintento tras errores. Las listas completas se cargan únicamente al abrirlo. Estáticos v29.

Validación local: compilación, sintaxis de app.js, pruebas de aislamiento y descartes en repositorios, prueba de cortocircuito sin materializar listas y render del fragmento para administrador y usuario con verificación de escape y CSRF. Codex Security validó el alcance pero no pudo iniciar el escaneo por WindowsScanLocalPathError: el verificador considera reemplazable C:\Users. La revisión automática y el recorrido autenticado en navegador quedan pendientes antes de publicar.

### 2026-11-26 - Prioridad operativa y entrada de Contabilidad

Contabilidad muestra Reporte Mensual, Honorarios Médicos, Gastos Internos e Insumos y Farmacia, en ese orden, en la cuadrícula existente de dos columnas. Se retiró la tarjeta de Nómina y su mención de la introducción. El estado vacío considera los cuatro accesos visibles.

Plan priorizado: (1) alertas con indicador de existencia por clínica y permisos, respetando descartes, y lista paginada al abrir el panel, refrescando tras acciones; (2) habitaciones GM y Emergencia con consultas bajo demanda y autoguardado confiable; (3) actividad y auditoría con página y agregados del período; (4) reportes bajo solicitud y concurrencia controlada tras pruebas; (5) diagnóstico del heap y atributos de sesión, usando agregados sin datos clínicos, antes de fijar límites o vencimientos. Cada fase debe verificar permisos, resultados y comportamiento entre dos usuarios. El peso de ocho sesiones no puede deducirse de la memoria total de Render.

### 2026-11-25 - Publicación de optimizaciones

Producción activó 100837c0aa825f5e3fdc3960f04f57003ab1e1ca en dep-dc3kt1oae00c73cj89t0. Render marcó Live a las 15:11:32 de Guatemala. Cierre local con compilación y 12 pruebas aprobadas. GET público /health/ready devolvió 204 en 468 ms. Login sirve medident-static-v28. El JS servido de Gastos Médicos contiene la espera de 500 ms y la carga al mostrar el selector. Al recargar la pantalla autenticada se solicitó un nuevo inicio de sesión. Quedan pendientes el recorrido autenticado tras el despliegue y la medición productiva de memoria.

### 2026-11-25 - Reporte mensual y búsquedas en vivo

Excel mensual usa SXSSF con ventana de 100 filas, excepto Dashboard que mantiene acceso aleatorio para completar sus bloques. PDF mensual escribe la tabla en bloques y entrega su buffer mediante InputStreamResource. Logs agregados por formato, filas, duración y resultado. Prueba mensual existente aprobada. Muestra de 260 filas exportada antes y después: PDF de nueve páginas con PNG idénticos a 72 dpi. La prueba temporal fue retirada.

Buscadores identificados en habitaciones GM, Emergencia y Cirugía Menor, pacientes y doctores dentro de esas habitaciones, medicamentos, solicitudes, corrección de cuenta y atención de farmacia esperan 500 ms tras escribir. JavaScript validado sintácticamente. Pendiente recorrido autenticado del conjunto de pantallas y medición productiva.

### 2026-11-25 - Habitaciones, actividad diaria y Excel de auditoría

Gastos Médicos solicita sugerencias de insumos y laboratorios al mostrar el selector o al enfocarlo. Ambos módulos de habitaciones deduplican la búsqueda pendiente, descartan respuestas obsoletas y permiten repetir una consulta fallida. Estáticos v28.

Registro de Actividad obtiene las opciones del día por grupos de acción y descripción. Los rankings diarios de rutas e IP cuentan los eventos API_RATE_LIMIT, antes ausentes de la lista de accesos usada para calcularlos. Auditoría genera XLSX con una ventana de 100 filas y temporales comprimidos. Los registros seleccionados por los filtros y el archivo final continúan en memoria.

### 2026-11-25 - Lecturas de stock y ocupación de Inicio

La barra superior recupera solo las claves de las alertas descartadas mediante JPQL, con los filtros existentes de origen y referencias. Inicio recorre una vez el catálogo de habitaciones para contar ocupadas y disponibles. El total sigue incluyendo todos los estados.

Registro de Actividad y Auditoría ya paginan la vista. Sus exportaciones XLSX construyen el libro en memoria y ajustan los anchos al final. Los listados mensual y de gastos internos de Contabilidad paginan sobre listas ya materializadas. La paginación en base requiere preservar los totales del período, el orden y el conjunto completo exportado.

### 2026-11-25 - Conteos diarios de Agenda y tamaño de habitaciones

Los indicadores de consultas y cirugías reutilizan sus conteos dentro de la petición HTTP. El total diario suma ambos valores. La siguiente petición vuelve a consultar la clínica. La prueba AgendaTopbarCountTest verifica los conteos individuales, la suma, las llamadas a repositorios y la actualización entre peticiones.

La consulta agregada de solo lectura en Supabase encontró 13 habitaciones de Gastos Médicos con 89 702 bytes de JSON en total y un máximo individual de 37 996 bytes. El tamaño serializado permite priorizar otras investigaciones. La ocupación real del heap y el impacto en producción quedan por medir.

### 2026-11-23 - Agotamiento de heap en Render y candidato de mantenimiento

**Resultado en producción.** Con autorización del responsable se fusionó el PR 1 en main (deb2d53). Render activó el código a las 12:54:30 y el cambio de sonda a las 12:56:44 de Guatemala (dep-dc28o5ijnfac73f41v9g). En la instancia final, tres GET a /health/ready devolvieron 204 sin cookie en 470, 259 y 175 ms. /login devolvió 200 con formulario y CSRF. /inicio sin sesión devolvió 302 a /login. Las pruebas autenticadas y de reportes se realizaron en el entorno local. La revisión automática de seguridad y la comparación de dos ventanas productivas equivalentes continúan pendientes.

**Incidente.** A las 11:49:42 de Guatemala Java registró `OutOfMemoryError: Java heap space`. El error se repitió en varios hilos, incluido el Poller de Tomcat. La instancia alcanzó 0.50 de 0.50 CPU a las 11:51. Spring completó el nuevo arranque a las 11:53:09 y Render registró recuperación a las 11:53. La métrica HTTP todavía contabilizó 502 en el minuto de las 11:54. Las trazas identifican asignaciones fallidas; el conjunto de objetos retenidos y la solicitud que inició el agotamiento siguen sin identificar.

| Ventana de Render de 08:00 a 11:59, Guatemala (240 muestras por día) | Solicitudes | 5xx | Máxima CPU media por minuto (límite 0.50) | Memoria máxima, MiB |
|---|---:|---:|---:|---:|
| Jueves 19/11 | 4132 | 0 | 0.0330 | 480 |
| Viernes 20/11 | 4124 | 0 | 0.0331 | 486 |
| Lunes 23/11 | 3339 | 28 | 0.5000 | 473 |

**Cambios locales.** Spring Boot pasa de 3.5.13 a 3.5.16 e iText de 5.5.13.3 a 5.5.13.6. La consulta JPQL de alertas de Enfermería conserva el filtro de clínica, baja lógica y mínimo inclusivo. El catálogo sintético contiene 400 productos y 8 cumplen el umbral. El PNG institucional conserva todos los píxeles, la densidad y los metadatos de color al eliminar el canal alfa totalmente opaco. Esto evita la descompresión por píxel que Java Flight Recorder detectó al exportar PDF. La lectura del logo cierra el flujo.

**Sonda.** Render sigue usando `/login`. Cada visita sin cookie crea una sesión y renderiza HTML. La sesión productiva dura ocho horas de inactividad. La nueva ruta `GET /health/ready` pasa por Spring Security y devuelve 204 sin cuerpo ni sesión cuando Spring acepta tráfico y 503 cuando lo rechaza. Al detener PostgreSQL local después del arranque, respondió 204. Un fallo externo de base de datos requiere una señal independiente; esta sonda evalúa el proceso HTTP.

**Prueba funcional.** Compilación y suite Maven correctas: 335 casos aprobados, cero errores, fallos u omisiones al habilitar los clústeres PostgreSQL aislados en los puertos 55438 y 55439. Con PostgreSQL 18 en loopback se verificaron inicio de sesión, alertas visibles, relectura del guardado y exportación. Las cinco hojas Excel conservaron los valores y el logotipo. El PDF de una página se renderizó a 120 dpi: la diferencia se limitó al área del logotipo, de hasta un nivel sobre 255 por canal.

**Carga.** Job Objects de Windows limitaron la JVM a 0.5 CPU y 512 MiB de memoria comprometida. Se configuró un heap experimental de 128 MiB; el heap efectivo de producción sigue sin medir. Una sonda concurrente con cada operación de Inicio con alertas, autoguardado, PDF o Excel. Tras el calentamiento se midieron 64 solicitudes por versión, todas correctas. CPU de 15.94 s a 8.55 s. La sonda pasó de 32 sesiones a cero y su p95 bajó de 316 a 11 ms. P95 de Inicio de 2997 a 1200 ms, PDF de 2357 a 531 ms, Excel de 1738 a 1296 ms y guardado de 493 a 501 ms. Las pausas acumuladas de GC de las grabaciones, incluido el calentamiento, pasaron de 8.47 a 3.96 s. Un candidato intermedio sin recodificar el logo consumió 17.11 s de CPU.

**Repetición ampliada.** Con cuatro rondas de calentamiento y 128 solicitudes medidas, el candidato completó las 128 y la sonda obtuvo p95 de 17 ms sin crear sesiones. La referencia terminó por fallo de asignación de memoria nativa bajo el límite de Windows. Ese fallo local es distinto del agotamiento del heap registrado en producción. El escáner de cambios de Codex Security rechazó HEAD pese a que Git resuelve el commit. Su verificador de Windows también rechazó una carpeta privada nueva porque los permisos de la raíz permiten reemplazarla. Se mantiene el despliegue pendiente del escaneo obligatorio.

**Despliegue y reversión.** Completar Codex Security antes de publicar. Desplegar conservando la ruta de salud existente. Validar login, permisos, reportes y el 204 de la nueva ruta; entonces cambiar la sonda en Render. Comparar dos ventanas de horario y volumen similares usando CPU, memoria, 5xx y reinicios. Si hay regresión, restaurar primero la ruta `/login` y después la revisión `443698e`. Bloques anteriores y nuevos de los archivos Java grandes en `target/cpu-incident-1123/bloques.patch`.

### 2026-11-20 - Medicamentos omitidos en ventas cerradas de Farmacia
- Historial de Farmacia incorpora «Agregar medicamento» en «Editar cuenta cerrada». Busca por nombre o presentación entre productos activos del inventario público de la clínica con existencias. El editor recalcula el total y conserva los importes ingresados cuando el pago es mixto.
- El servidor mantiene la autorización administrativa, bloquea la venta y cada medicamento que agrega, comprueba el precio consultado y el stock, y guarda las líneas, los pagos, la caja original y la auditoría en la misma transacción. Las líneas anteriores conservan su precio histórico.
- Compilación, 33 pruebas dirigidas y comprobación en Chrome con datos ficticios a 1280 × 800 y 390 × 844 aprobadas. Revisión local de permisos, clínica, precio, stock y renderizado de resultados. El escaneo de Codex Security quedó pendiente: el modo diff rechazó el worktree a pesar de que la inspección confirmó HEAD y el modo estándar rechazó el directorio de salida bajo `C:\Users`. Código local, sin despliegue. Bloques anterior y nuevo del servicio en `target/correccion-farmacia-servicio.patch`.

### 2026-11-16 - Baja de medicamentos sin pérdida de cuentas anteriores
- Eliminar desde Farmacia General ahora ejecuta una baja lógica transaccional por clínica. Conserva IDs, existencias y referencias históricas; retira el padre y su copia de Enfermería, desactiva Sala y oculta Uso de Paciente Interno/Carrito Rojo mediante el estado del padre. Farmacia al Público conserva su catálogo independiente: no se eliminan coincidencias por nombre.
- Los listados, búsquedas, paginación e importación excluyen las bajas. Los inactivos sin baja continúan visibles en administración. Los nuevos consumos rechazan IDs retirados en GM, Emergencia, Cirugía Menor y servicios de farmacia; las devoluciones de consumos anteriores conservan acceso a sus registros.
- `Medicamento` incorpora `eliminado` y bloqueo optimista `version`; el SQL idempotente de producción agrega ambas columnas antes de JPA validate. Evita que una edición concurrente obsoleta revierta la baja. No se aplicaron cambios en base de datos productiva ni despliegues.
- Revisión con `codex-security:security-scan`, validación del candidato y corrección: eliminar autoriza el tipo persistido; actualizar requiere permisos sobre origen y destino. Cinco pruebas verifican denegación de tipo falseado, inventario ajeno y destino no autorizado, además de operación legítima del permiso específico y ADMIN. La fixture de navegación ahora declara ADMIN también en el usuario persistido, coherente con su principal.
- Validación: `./mvnw.cmd -q -DskipTests compile` por hitos y cierre. Suite completa con `./mvnw.cmd -q "-DargLine=-javaagent:C:/Users/JoseC/.m2/repository/org/mockito/mockito-core/5.17.0/mockito-core-5.17.0.jar" test`: 323 casos, 318 aprobados, 5 omitidos, cero fallos/errores. Seis pruebas H2 nuevas verifican cinco inventarios, aislamiento por clínica, FK y snapshots reales de VentaFarmaciaDetalle, devoluciones e intento de merge obsoleto. Logs en `target/retiro-suite.log`; bloques anteriores/nuevos y ubicaciones exactas en `target/medicamento-retiro.patch`.
- Codex Security `8e4c8d44-7b04-45a6-9670-b5cd302a133a` finalizado con cobertura parcial y sin hallazgos pendientes en las dos rutas revisadas. Informe: `C:/Users/JoseC/.codex/state/plugins/codex-security/scans/Multimedica-Quiche/ee87bbbddff3fb5b0abe071d2295dae50e9237c1_20261116T190427Z_5zghfy96/report.md`. El plugin advierte que el árbol cambió durante el análisis y asocia el resultado al snapshot inicial; la revisión independiente posterior y las pruebas se ejecutaron sobre el código corregido. Sin verificación en PostgreSQL desplegado ni navegador. Uso informado por el plugin: 8.173.064 tokens totales, incluidos 7.955.968 de entrada en caché y 31.911 de salida; medición agregada de tres chats.

### 2026-11-10 - Altura y tipografía de las agendas de Inicio
- Consultas y Cirugías reparten en partes iguales la altura disponible de escritorio. Los mensajes de agenda vacía quedan centrados y la paginación se mantiene al pie de cada tarjeta.
- Se aplicó Segoe UI en Inicio y se redujo el tamaño del estado de Farmacia. «Abierta» usa verde bosque, «Cerrada» usa rojo escarlata oscuro y «Sin apertura» usa gris azulado. El CSS de Inicio usa `rev=20261113`.
- El navegador verificó la altura de las cuatro agendas y la ausencia de desplazamiento a 1440 × 900, 1440 × 760 y 1366 × 700 con agendas llenas o con pocos registros. Captura con datos ficticios en `target/dashboard-agendas-2880x1800.png`.

### 2026-11-10 - Inicio con agenda de Cirugías
- Se redujo el espacio entre la barra superior y los indicadores. Las tarjetas «Cirugías de hoy» y «Cirugías por fecha» sustituyen al panel de stock y a la gráfica semanal de Inicio. Las agendas de consultas y cirugías comparten diseño, detalle y paginación independiente de tres filas. Cada calendario conserva la fecha elegida en el otro.
- Inicio requiere permiso `CIRUGIAS` antes de consultar los procedimientos de la clínica del usuario. El enlace al registro usa la ruta protegida de Cirugías. Se retiraron las consultas y recursos de la gráfica semanal. Los indicadores conservan su conteo por día.
- Compilación por hito y cierre con `./mvnw.cmd -q -DskipTests compile`. 25 pruebas dirigidas aprobadas. Navegador verificó las cuatro tarjetas sin desplazamiento a 1440 × 760 y 1366 × 700, los dos calendarios, la paginación y el detalle. Captura local en `target/dashboard-cirugias-2880x1520.png` y bloques exactos de CSS en `target/dashboard-cirugias-index-css.patch`.
- Codex Security `09720317-a13e-495e-ab60-22a68630db50` finalizó la revisión enfocada en Inicio con cobertura parcial del directorio de controladores y sin hallazgos reportables. Cambios locales preparados para pruebas.

### 2026-11-10 - Inicio: pacientes vistos hoy y espacio de gráfica
- Se quitó la franja de fecha y «Datos Actualizados». La gráfica termina a la mitad de «Consultas por fecha» y comparte fila con una tarjeta de stock más estrecha. Se redujeron las alturas de las listas y del gráfico para que el contenido quepa en escritorio.
- «Pacientes vistos hoy» suma los primeros cierres, incluidos créditos, en Cirugía Menor, Habitaciones y Emergencias de la clínica del usuario. El total usa los módulos autorizados. Se unifica por ID y por DPI cuando hay datos suficientes. Cada cuenta sin identificador se cuenta una vez. El enlace sigue abriendo Pacientes.
- Compilación por hitos y cierre con `./mvnw.cmd -q -DskipTests compile`. 25 pruebas dirigidas de permisos, renderizado y H2 aprobadas. En navegador, Inicio quedó dentro de un área visible de 1440 × 760 y se verificaron enlaces, desplazamiento, calendario y stock. Captura de prueba en `target/dashboard-pacientes-2880x1800.png` y bloques de CSS anterior y nuevo en `target/dashboard-pacientes-index-css.patch`.
- Codex Security `1e2d718c-6e0f-4aae-bd82-a21c39cb0c24` finalizó la revisión del cambio con cobertura parcial del directorio de servicios y sin hallazgos de seguridad en el indicador. Cambios locales preparados para pruebas.

### 2026-11-10 - Inicio operativo de Multimédica Quiché
- Se integró el mockup aprobado en `/` y `/inicio`, con la cabecera y barra lateral institucionales. Se muestran la fecha y «Datos Actualizados», las cuatro tarjetas enlazadas a sus módulos, ambas listas de consultas con fecha y hora compactas, la actividad de siete días y tres alertas de stock. «Ver todas» abre los filtros existentes de la cabecera. Los recursos exclusivos de Inicio usan `rev=20261110`.
- Los indicadores consultan con los permisos del menú. Pacientes, citas, cierres de Emergencia y Farmacia usan la clínica autenticada. La actividad usa fecha de Guatemala y asigna cada cuenta de Emergencia a su primer cierre registrado, incluido crédito. Habitaciones usa el catálogo compartido del módulo. La vista previa de stock reutiliza el modelo de la cabecera.
- Se corrigió el acceso previo a motivos y nombres de citas desde Inicio para operadores sin `MOD_CITAS`. La verificación MVC y Thymeleaf ejercitó ambas rutas con `fechaConsultas` explícita y datos ficticios, verificando que el servidor omite la consulta y la salida sin autorización. El informe Codex Security `3e0f20b9-0022-420a-8e66-525519ed72e7` se finalizó con revisión enfocada en Inicio y cobertura parcial de `src/main`. Quedó documentada la política de alertas compartidas que ya usa la cabecera.
- Compilación por hito y cierre con `./mvnw.cmd -q -DskipTests compile`. Suite Maven completa con el agente Mockito local: 307 pruebas aprobadas, 5 omitidas, 0 fallos y 0 errores. H2 verificó dos clínicas, límites de fecha, cierres duplicados, estados de farmacia y la fuente de alertas. La prueba de navegador con HTML renderizado por Thymeleaf verificó rutas, selector, detalle de citas, desplazamiento por rueda, teclado y gesto táctil, gráfica y filtros de stock.
- Evidencia local en `target/dashboard-inicio-2880x1800.png`. Los bloques anterior y nuevo de `src/main/resources/static/css/pages/index.css`, con ubicaciones exactas, están en `target/dashboard-inicio-index-css.patch`. Implementación local sin despliegue.

### 2026-10-20 - Solicitudes: validación de existencias y aviso centrado
- Revisión del flujo Farmacia General ↔ Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo. Las solicitudes pendientes no reservan ni descuentan stock; la aprobación ejecuta el movimiento transaccional y una segunda aprobación se bloquea. En pruebas locales no se reprodujo un descuento faltante.
- Se impide crear nuevos requerimientos por encima del stock disponible de Farmacia General; las devoluciones asociadas a requerimientos también validan el stock físico del origen al crearse. La aprobación conserva su revalidación para cubrir consumos posteriores y concurrencia.
- UI: aviso centrado mediante dialog con backdrop desenfocado al seleccionar un medicamento sin stock, exceder disponibilidad o recibir un error de stock del servidor; conserva el formulario. El detalle explica el estado y el momento del movimiento. Recursos del módulo versionados con rev=20261020, sin cambiar estáticos globales.
- Validación: 69 pruebas aprobadas, sin fallos ni omisiones (45 de InventarioSolicitudIntegrationTest, 5 de InventarioRequerimientoConcurrencyTest, 9 de InventarioPadreHijoServiceEnvioHistorialTest y 10 de InventarioSolicitudTemplateTest). Comando: `./mvnw.cmd -q "-DargLine=-javaagent:C:/Users/JoseC/.m2/repository/org/mockito/mockito-core/5.17.0/mockito-core-5.17.0.jar" "-Dtest=InventarioSolicitudIntegrationTest,InventarioRequerimientoConcurrencyTest,InventarioPadreHijoServiceEnvioHistorialTest,InventarioSolicitudTemplateTest" test`. Agente explícito de Mockito para evitar bloqueo del autoattach en Windows.
- Compilación por hito: `./mvnw.cmd -q -DskipTests compile`, salida 0. Sintaxis JS y diff sin errores. Renderizado de plantillas verificado por pruebas; revisión visual interactiva pendiente: ambos navegadores devolvieron ERR_CONNECTION_TIMED_OUT al acceder al fixture local.
- Seguimiento productivo de solo lectura: el plugin Supabase volvió a fallar, pero se consultó por JDBC con `Connection.setReadOnly(true)`, autocommit desactivado y rollback final. #S-135 está APROBADA y asociada a #528; no hay evidencia histórica suficiente para atribuirle un descuento omitido.
- Punta larga / lápiz de Bobby (medicamento 957): General=1 y Sala=1; único requerimiento registrado #544, 1 unidad, 20/10/2026 10:04:49. No se encontró solicitud que contenga ese ID o el nombre punta larga. La supuesta segunda aprobación requiere identificar su número; no se reconstruyeron existencias ni se ejecutaron envíos.
- #S-153 permanece PENDIENTE, sin requerimiento asociado: Metilergonovina solicita 7 con stock 0 y cubrezapatos solicita 1 con stock 0. Estos faltantes impiden aprobar el conjunto por el control transaccional existente. Se amplía el aviso de error de aprobación para explicar que no se movió ningún artículo y que es necesario ajustar o quitar las líneas sin stock.
- Regresión adicional: cuatro casos (uno por destino) verifican que agotar la segunda línea cancela todo el envío, no crea requerimiento, no mueve la primera línea y permite aprobar al quitar el artículo agotado, que queda con cantidad aprobada 0. Suite InventarioSolicitudIntegrationTest: 49 pruebas aprobadas, 0 fallos/errores/omisiones, con el agente Mockito del comando anterior y `-Dtest=InventarioSolicitudIntegrationTest`.
- Sin despliegue ni cambios en datos productivos, autenticación, autorización, sesiones, SQL nativo de la aplicación, migraciones o secretos. Las consultas de diagnóstico temporales en target son SELECT; no se atribuye un fallo de persistencia sin evidencia.
- Aclaración del usuario: el intento fue por Enviar en la fila del artículo y no mostró mensaje. Se revisó la ruta POST `/{id}/enviar-inventario`, que usa InventarioPadreHijoService y escribe historial_envio_inventario. Consulta productiva adicional: no hay registros individuales de punta larga ni envíos individuales de hoy; la tabla contiene dos registros anteriores, el último del 28/08. Esto no permite identificar la causa del intento concreto; #544 pertenece al otro flujo y no acredita un envío individual.
- Verificación Enviar con H2: cuatro pruebas parametrizadas realizan dos envíos de una unidad desde stock 2 en cada destino, comprueban General 2→1→0, destino 0→1→2 y ambos historiales; el tercer envío se rechaza sin movimiento adicional. Nueve pruebas existentes del servicio también aprobadas.
- Corrección de feedback de Enviar: validación visible dentro del modal ante campos incompletos y resultado del servidor centrado con blur tras redirigir, conservando página/filtro y mensajes existentes. No se modificó el algoritmo de stock porque no se reprodujo una pérdida de descuento. Parche del controller (>500 líneas), con bloques y ubicación exacta: `docs/cambios/envio-individual-2026-10-20.patch`.
- UI verificada en Brave con fixture de datos ficticios: modal de error con blur, aviso de campos requeridos y POST válido hacia `/medicamentos/10/enviar-inventario` con cantidad/destino/persona/contexto. Evidencia local temporal: `target/envio-inventario-aviso.png` y `target/envio-ui-post.txt`. En la pestaña productiva solo se abrió/cerró el modal y se inspeccionaron campos, sin confirmarlo ni enviar datos.
- Validación de feedback: 29 pruebas MVC de navegación/resultado, 12 de renderizado y 20 de recursos aprobadas; sintaxis JS y diff sin errores. Compilación de controller por hito aprobada. Recursos de Enviar versionados con rev=20261020. Requiere despliegue para activar los avisos.
- Cierre de regresión: suite completa InventarioSolicitudIntegrationTest aprobada con 53 pruebas, incluidos los cuatro envíos individuales; junto con las nueve del servicio y 61 de controller/renderizado/recursos suman 123 pruebas aprobadas en esta revisión. No se reprodujo el intento productivo sin mensajes y no se alteraron sus existencias.

### 2026-10-15 - Corrección de cuentas cerradas con medicamentos de Enfermería
- Diagnóstico confirmado mediante consulta de solo lectura: el resumen de Emergencia conserva un ID válido de medicamento ENFERMERIA, pero la corrección lo comparaba contra INTERNA y devolvía el mensaje genérico de inventario ambiguo. Además intentaba resolver stock aunque la cantidad permaneciera igual, bloqueando eliminar solo un honorario.
- Cambio mínimo en `CorreccionCuentaCerradaService.java`: retorno temprano si anterior == nueva; selección de TipoFarmacia.ENFERMERIA para origen ENFERMERIA. Se conservan los bloqueos, filtro de clínica, validación de tipo, límites de stock, autorización ADMIN, transacción y auditoría existentes. Sin cambios de autenticación/autorización, sesiones, SQL, migraciones ni secretos.
- Bloques anteriores/nuevos y ubicación exacta del archivo de más de 500 líneas: `docs/cambios/correccion-cuenta-enfermeria-2026-10-15.patch`.
- Verificación con skill `vercel:verification`, acotada a la frontera del servicio identificada en el diagnóstico: 10 pruebas aprobadas en `CorreccionCuentaCerradaServiceTest`, incluidas cinco nuevas para eliminar honorario sin consultar inventario, devolver medicamento a Enfermería, descontar stock hijo, rechazar stock insuficiente y rechazar tipo incorrecto. Comando: `./mvnw.cmd -q "-Dtest=CorreccionCuentaCerradaServiceTest" test`, salida 0. Primera ejecución interrumpida por bloqueo de attach del agente Mockito dentro del sandbox; repetición con permisos ampliados correcta.
- Compilación por hito y cierre: `./mvnw.cmd -q -DskipTests compile`; revisión `git diff --check`. Pruebas con repositorios simulados, sin validación HTTP/JPA integral. Sin despliegue ni modificación de la cuenta, cobros o inventarios productivos; el cambio requiere despliegue para habilitar la edición.

### 2026-10-05 - Error 500 en notas operatorias y evolución de GM y detalle de Cirugías
- Causa reproducida mediante Thymeleaf real en ambas páginas de GM: `Cannot resolve fragment`; el layout `pageWithAssets` exige cinco parámetros y las plantillas enviaban cuatro. Se añade `~{::pageStyles}` en `gastos-medicos/habitaciones/notas-cuenta.html`, `notas-evolucion-cuenta.html` y `cirugias/ver.html`, líneas 7-8. Se mantienen estilos y scripts propios versionados.
- Revisión dirigida del flujo: los enlaces de detalle GM llevan a los endpoints de apertura, que redirigen a las páginas de cuenta correspondientes. Revisión ampliada de plantillas por la recurrencia del defecto encontró exactamente estas tres llamadas que terminaban después de `~{::content}`; no es una auditoría funcional de todas las URLs.
- Regresión: dos pruebas de GM fallaron antes del cambio con la firma de cuatro argumentos. Después, TemplateAssetRenderingTest pasa 20 pruebas; los tres casos nuevos renderizan páginas completas con datos ficticios para usuario/ADMIN, verifican CSS en head y URLs de PDF/recursos o adjuntos. Comando: `./mvnw.cmd -q "-Dtest=TemplateAssetRenderingTest" test`.
- Compilación de cierre: `./mvnw.cmd -q -DskipTests compile`, salida 0; `git diff --check` correcto. Aplicada skill `vercel:verification` al diagnóstico de la primera frontera rota. Sin cambios de permisos, controller/service, SQL, sesiones, datos clínicos ni estáticos globales. Sin despliegue ni prueba HTTP contra producción; creación/persistencia, autoguardado, PDF y carga de adjuntos no se validaron integralmente contra base de datos.

### 2026-09-30 - Límite de creación ampliado a 25 usuarios activos
- `UsuarioController.java`, línea 38: bloque anterior `private static final long MAX_USUARIOS = 20L;`; bloque nuevo `private static final long MAX_USUARIOS = 25L;`. En la línea 94, el mensaje anterior `Se alcanzó el límite máximo de 20 usuarios.` pasa a `Se alcanzó el límite máximo de 25 usuarios.`; el resto del mensaje se conserva.
- Se mantiene el conteo global `countByActivoTrue()` al crear cuentas. Cambio acotado a la cuota y su mensaje; sin cambios de autenticación, autorización, sesiones, SQL, migraciones ni secretos.
- Verificación: `./mvnw.cmd -q -DskipTests compile` completado correctamente. Sin despliegue.

### 2026-09-28 - Inventarios conservan cualquier página y búsqueda al guardar
- Causa: los formularios de edición/cantidad/mínimos volvían a la ruta base del inventario, omitiendo la página y el filtro que originaron la operación.
- Cambio: contexto opcional `InventoryNavigation` (`returnPage`, `returnQuery`) por petición; enlaces de edición y campos ocultos mediante un fragmento Thymeleaf compartido. Los controladores construyen el retorno a su ruta local con `page`, tamaño fijo 20 y `buscar` o `q` codificado. Aplica a Farmacia General, Público, Enfermería, Sala, Uso de Paciente Interno, Carrito Rojo, Insumos y Laboratorios; incluye agregar stock y envío individual desde General, confirmaciones y errores existentes. Volver/Cancelar en formularios separados conserva el contexto. Clientes sin parámetros mantienen el retorno anterior.
- Los ocho listados consultan la última página disponible si la solicitada quedó fuera del rango, manteniendo filtro, orden y clínica. No se usa sesión/localStorage para navegación ni se modifican reglas de stock, permisos, SQL, migraciones o namespaces. No cambia JS/CSS global; no requiere subir versión de estáticos. Se repararon tres mensajes con mojibake en los controladores de stock tocados.
- Validación: 45 pruebas dirigidas aprobadas (27 `InventoryNavigationMvcTest`, 12 `InventoryNavigationRenderingTest`, 1 `InventarioPaginacionTemplateTest`, 4 `InventarioHijoAlertasTest`, 1 `MedicamentoControllerEnfermeriaSupportTest`). Los casos MVC recorren los ocho inventarios con páginas 1, 2, 3 y 9, sin búsqueda y con tildes/ampersand/signo más/porcentaje; cantidades, mínimos, decisiones de ajuste al padre, error de stock, error de formulario, solicitudes independientes, compatibilidad sin parámetros y página desaparecida/listado vacío. Renderizado real de las plantillas de listado y edición. Comando: `./mvnw.cmd -q "-Dtest=InventoryNavigationMvcTest,InventoryNavigationRenderingTest,InventarioPaginacionTemplateTest,InventarioHijoAlertasTest,MedicamentoControllerEnfermeriaSupportTest" "-DrenderInventoryFixtures=true" test`.
- Navegador: plantillas y JavaScript reales renderizados con datos ficticios, servidos por un receptor local de formularios, sin base de datos. Se verificaron POST de cantidad desde página 3 con NO y página 7 con SI, independencia de ambas pestañas, Cancelar y mínimo por Enter desde página 1; todos conservaron `Ácido & vitamina +`. Evidencia temporal en `target/inventory-navigation-browser-posts.jsonl`. Esta comprobación valida transporte/UI; las redirecciones Java se prueban mediante MockMvc y no sustituye una prueba de persistencia contra un servidor productivo.
- Compilación por hito y cierre: `./mvnw.cmd -q -DskipTests compile`. Sin despliegue ni modificación de datos productivos.

### 2026-09-25 - INDEX conserva permisos reales en navegación y notificaciones
- Causa confirmada: `HomeController.inicio()` sobrescribía los atributos de `SecurityModelAdvice` con `esAdmin=true` y `modulosPermitidos` vacío; sidebar y topbar interpretaban a cualquier usuario como administrador únicamente en `/` y `/inicio`.
- Corrección mínima: se eliminan ambas asignaciones y el import `HashSet` sin uso. El INDEX conserva los atributos centrales, igual que las otras páginas; se mantienen namespaces y reglas de autorización existentes.
- Regresión: `HomePermisosTest` reprodujo dos fallos antes del cambio (`esAdmin` esperado false, recibido true). Después pasan ambos endpoints con usuario sin módulos, usuario con PACIENTES y ADMIN; junto con `NavegacionPermisosTemplateTest`, cinco pruebas aprobadas con `./mvnw.cmd -q "-Dtest=HomePermisosTest,NavegacionPermisosTemplateTest" test`.
- Verificación adicional: renderizado real de sidebar/topbar con el modelo de ambas rutas para los tres perfiles; accesos a Emergencia, Pacientes y solicitudes de inventario respetan el perfil. Las mismas cinco pruebas vuelven a pasar.
- Compilación: `./mvnw.cmd -q -DskipTests compile`, salida 0. Evidencia de seguridad acotada en `docs/cambios/index-permisos-security/revision-local.md`; no equivale a escaneo exhaustivo Codex Security. El agente del gate se interrumpió por límite de uso; plugin no instalado en la sesión. Sin despliegue ni validación en navegador productivo.

### 2026-09-25 - Traslado de Emergencia a GM: liberación de origen y orden de habitaciones
- Causa: el controller guardaba GM y después limpiaba Emergencia con devolución de stock, fuera de una transacción común. Un fallo de devolución dejaba las dos cuentas ocupadas; aun con éxito devolvía existencias de consumos que continuaban en GM.
- Corrección local: `EmergenciaEncamamientoService` agrupa recepción y limpieza sin devolución en una transacción; valida origen ocupado/destino disponible, serializa los traslados de Emergencia hasta el commit y restaura ambos mapas en memoria ante error de guardado o commit. No cambia autenticación, autorizaciones, namespaces, SQL productivo ni esquema.
- Se conservan nombres/apellidos, médico tratante, nota importante y fecha, ingreso/egreso, plan, diagnóstico y todas las líneas de farmacia, insumos, laboratorios y honorarios. Los abonos de la sesión actual se convierten al DTO de GM y se trasladan después del commit; se invalidan resúmenes anteriores. Limitación existente: los abonos viven en HttpSession y no se recuperan desde sesiones ajenas.
- `listarDisponibles()` ordena por `numeroHabitacion` numérico, con ID como desempate y números nulos al final. El selector existente consume esa lista sin cambios visuales ni estáticos globales.
- Verificación: 23 pruebas dirigidas aprobadas (8 de servicio nuevo, 2 de controller y 13 de regresión). Pruebas con transacciones JDBC/H2 reales y repositorios simulados verifican rollback de filas y mapas, fallos de guardado/commit, doble envío concurrente, conservación de seis inventarios y abonos. No equivalen a validación integral de JPA/PostgreSQL ni a garantía multiinstancia: el sistema mantiene cuentas en mapas por proceso.
- Producción reconciliada por solicitud explícita del usuario antes de su despliegue: EM `1003`/No.1 queda DISPONIBLE, paciente nulo, listas vacías y total cero; GM `112`/No.2 conserva Q1,590.00, 14 líneas de farmacia, 9 extras y 2 honorarios, idénticos a su copia previa. Se completaron médico asignado y separación de nombres/apellidos desde EM. Operación SQL atómica con bloqueo de ambas filas, comprobación de OID, identidad y equivalencia de cargos/datos antes de escribir; primer intento abortado sin cambios al detectar separación distinta de nombres. Ninguna tabla de inventario fue modificada. OID originales conservados para recuperación: EM 177906 y GM 177908; nuevos: EM 177932 y GM 177931. Verificación SQL posterior correcta. El usuario desplegará: hasta reiniciar el proceso, sus mapas todavía contienen las cuentas previas; evitar ediciones de ambas habitaciones antes del despliegue. La limpieza normal de la UI se inspeccionó y canceló sin enviarla.
- Gate: `codex-security:security-scan` no está disponible; solicitud de instalación sin confirmación. Revisión local de transacciones/stock/sesión realizada, pero no sustituye el gate obligatorio sin excepción explícita del usuario. Sin despliegue por el agente; el usuario solicitó expresamente la limpieza productiva y realizará el despliegue. El gate del cambio de código permanece pendiente.
- Seguimiento: el nuevo servicio llama directamente a `limpiarSinDevolverStock`, manteniendo la devolución de la limpieza manual existente. Reejecutadas 12 pruebas (8 del servicio, 2 del controller, 2 de cierres), sin fallos.
- Compilación por hito correcta: `./mvnw.cmd -q -DskipTests compile`; cierre de compilación y `git diff --check` registrados al terminar. Bloques anteriores/nuevos con ubicación: `docs/cambios/emergencia-encamamiento-2026-09-25.patch`. Se conservan los cambios previos de Consultas/Cirugías y bitácoras.

### 2026-09-25 - Error 500 al abrir Consultas y Cirugías desde topbar
- Causa reproducida en las dos plantillas: `pageWithAssets` requiere cinco argumentos y las entradas `citas/consultas` y `cirugias/index` solo enviaban cuatro. Thymeleaf lanzaba `Cannot resolve fragment` antes de renderizar. Ambas llamadas ahora incluyen `~{::pageStyles}`, con sus recursos propios en head; los enlaces del topbar apuntaban correctamente a `/citas/consultas` y `/cirugias`.
- Regresión: dos casos fallaron antes del arreglo por la firma del fragmento; después pasaron las 17 pruebas de TemplateAssetRenderingTest. Los nuevos casos renderizan ambas páginas con listas vacías, administrador/usuario, verifican los enlaces del topbar y el CSS versionado en head. Comando: `./mvnw.cmd -q "-Dtest=TemplateAssetRenderingTest" test`; compilación de cierre `./mvnw.cmd -q -DskipTests compile` y `git diff --check`. Verificación local de plantillas, sin sesión productiva ni despliegue; sin cambios de permisos, controladores, datos o estáticos.

### 2026-09-25 - Historiales hijos muestran solo Ver por fila
- La plantilla compartida limita la flecha Ver devolución a Farmacia General y desactiva visualmente Retornar medicamentos mediante una condición falsa explícita, conservando el botón y su lógica para reactivación futura. Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo mantienen Ver y el botón superior Nueva Devolución. Sin cambios en servicios, stock, registros, permisos ni estáticos.
- Verificación: 12 pruebas aprobadas en InventarioSolicitudTemplateTest e InventarioRequerimientoHistorialTemplateTest; renderizado de los cuatro hijos sin flechas, conservación de Nueva Devolución y de Ver devolución en General. Comandos: `./mvnw.cmd -q "-Dtest=InventarioSolicitudTemplateTest,InventarioRequerimientoHistorialTemplateTest" test`, `./mvnw.cmd -q -DskipTests compile` y `git diff --check`. Sin despliegue.

### 2026-09-24 - Solicitudes rechazadas solo en historial de Farmacia General
- Ampliación: Rechazar funciona sin motivo; se retira el campo del modal y el endpoint admite omitirlo. El servicio normaliza null/vacío/espacios, conserva motivos opcionales de clientes anteriores (máximo 500) y registra RECHAZADA, usuario y fecha de resolución dentro de la transacción existente. El listado de solicitudes hijos también excluye rechazos. Versión pública medident-static-v27 para renovar el JavaScript.
- Validación adicional: 50 pruebas aprobadas (37 InventarioSolicitudIntegrationTest, 7 InventarioSolicitudSecurityMvcTest, 6 InventarioSolicitudTemplateTest). Nuevos casos recorren requerimiento, devolución vinculada e independiente en los cuatro hijos; comprueban persistencia del estado/autor/fecha, ausencia en bandeja pendiente e historial hijo, conservación en General, stock padre/hijo intacto, liberación del saldo retornable y bloqueo de aprobar/rechazar otra vez. MockMvc confirma POST sin motivo y protección CSRF; se actualizan dos expectativas antiguas que exigían motivo o mostraban rechazos en hijos. Comando: `./mvnw.cmd -q "-Dtest=InventarioSolicitudIntegrationTest,InventarioSolicitudSecurityMvcTest,InventarioSolicitudTemplateTest" test`. Compilación por hito y cierre, `node --check src/main/resources/static/js/inventario-solicitudes.js` y `git diff --check` correctos. Pruebas sobre H2 aislado y plantillas renderizadas; no se ejecutó una sesión interactiva integral de navegador contra servidor real ni se modificaron datos productivos.
- El historial de Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo excluye automáticamente RECHAZADA en la consulta compartida de filas y conteo. Aplica a rechazos anteriores y nuevos, tanto requerimientos como devoluciones vinculadas o independientes. General conserva los registros; no se eliminan datos ni se modifican stock, permisos o estados.
- Verificación: diez casos de InventarioHistorialPostgresTest aprobados sobre PostgreSQL local aislado con tablas temporales y datos ficticios. Se comprueban los cuatro hijos, conservación en General, conteos/paginación, aislamiento de clínica/destino y envíos antiguos. Comandos: `./mvnw.cmd -q "-Dtest=InventarioHistorialPostgresTest" "-Dinventario.test.postgres=true" test` y `./mvnw.cmd -q -DskipTests compile`; `git diff --check` correcto.
- Pendiente: el gate obligatorio Codex Security para SQL nativo no pudo ejecutarse porque el plugin no está disponible. Revisión local: predicado constante únicamente en rama de hijos, parámetros de clínica/destino conservados, sin escrituras. Sin despliegue; pendiente escáner o excepción explícita del usuario.

### 2026-09-23 - Etiquetas de tipo en Solicitudes e Historial
- Solicitudes presenta Nuevo Requerimiento en azul claro (#dbeafe, texto #1e40af) y Devolución en morado claro (#f3e8ff, texto #7e22ce), reutilizando tamaño, relleno y bordes de las etiquetas de Estado. El historial compartido de Farmacia General y los cuatro hijos muestra las mismas etiquetas bajo la identificación, conservando referencias y acciones. Los envíos antiguos sin tipo no reciben una clasificación inventada.
- Estilos compartidos en inventario-solicitudes.css y versión pública medident-static-v26. Verificación: seis pruebas existentes de InventarioSolicitudTemplateTest aprobadas, inspección visual en navegador con HTML Thymeleaf y datos ficticios, y compilación ./mvnw.cmd -q -DskipTests compile. Sin cambios de permisos, SQL ni movimientos de stock; sin despliegue.

### 2026-09-23 - Reporte de Insumos y Farmacia: fechas, usuario y filtros de selección
- Ajuste visual final solicitado: Un día/Rango, fechas y Buscar comparten una fila alineada abajo, con salto flexible cuando falta ancho; se elimina el espacio vertical entre controles. Cambio limitado a CSS y versión de caché medident-static-v25. Ambos modos comprobados visualmente en navegador con la fixture local; compilación de cierre y diff --check correctos.
- Selector Un día/Rango de fechas con Buscar; el servidor fuerza desde=hasta en modo día y conserva la normalización de rangos invertidos. Se mantiene el criterio existente de fecha de finalización de la cuenta.
- Tabla, Excel y PDF reemplazan Módulo por Usuario entre Habitación e Inventario viene. El módulo sigue utilizándose internamente para agrupar cuentas. La consolidación de medicamentos no mezcla autores distintos y los subtotales se calculan después de filtrar.
- Se agrega usuarioRegistro al JSON de medicamentos/cargos y resúmenes de GM, Emergencia y Cirugía Menor; se captura exclusivamente el username autenticado en servidor al crear la línea y se conserva al trasladar, copiar o reconstruir cuentas. Insumos acumulados conservan el creador de la línea, no el último editor de cantidad. Los registros anteriores sin autor muestran Sin registro: no se atribuyen al usuario que cierra la cuenta ni se reconstruyen por conjeturas. No hay cambios SQL, migraciones, stock, login ni permisos.
- Cada columna abre una lista con búsqueda y selección múltiple, Aplicar/Enter, Cancelar/Escape. El basurero rojo de la izquierda elimina todos los filtros de columnas y conserva las fechas. Las opciones provienen del periodo completo; pantalla y exportaciones comparten coincidencia exacta para selecciones JSON, intersección entre columnas y selección vacía sin resultados. Se elimina la restauración de filtros antiguos desde localStorage. Estáticos centrales: medident-static-v24.
- Validación: 33 pruebas dirigidas aprobadas: ContabilidadReporteInsumosFarmaciaTest (1), ReporteInsumosFarmaciaControllerTest (3), TemplateAssetRenderingTest (15), HabitacionDosisRepetidaServiceTest (3), GmHabitacionTrasladoServiceTest (2), GmHabitacionServiceRestaurarCuentaTest (3), EmergenciaHabitacionServiceCierreInventarioTest (2), CirugiaMenorHabitacionServiceCierreInventarioTest (4). Reejecución final de restauración y exportaciones (6) correcta. Compilación por hito y cierre: `./mvnw.cmd -q -DskipTests compile`; sintaxis JS con `node --check`; `git diff --check` correcto.
- UI verificada en navegador integrado sobre HTML real renderizado por Thymeleaf con datos ficticios: modo día oculta Hasta, Enter envía el usuario seleccionado con ambas fechas iguales, Aplicar envía dos artículos y basurero vacía los siete filtros. Inspección visual de tabla y modal correcta. El servidor de fixture es estático: la filtración y las exportaciones se validaron en las pruebas Java; no constituye una sesión integral contra producción.
- Seguridad: Codex Security no está disponible y su instalación no se confirmó. El usuario autorizó expresamente revisión local y pruebas como excepción para esta tarea. Revisión local: autor obtenido en servidor, ausencia de cambios en rutas de acceso/SQL, valores HTML escapados con Thymeleaf/textContent, filtros malformados sin ampliación silenciosa de resultados y exportaciones con el mismo filtrado. No se ejecutó el escáner externo ni se desplegó.
- Entrega de bloques anteriores/nuevos con rutas y líneas para archivos grandes: `docs/cambios/reporte-insumos-farmacia-2026-09-23.patch`. Se conservaron los cambios previos de inventarios y bitácoras.

### 2026-09-23 - Nueva Devolución independiente en inventarios hijos
- Implementación local: Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo incorporan Nueva Devolución a la derecha de Nuevo Requerimiento, en inventario e historial, con fondo #A66B00 y letras blancas. Reutiliza el formulario, persona encargada y búsqueda, mostrando origen fijo, destino Farmacia General y existencias del hijo. Limita cantidades en cliente y servidor.
- Solicitudes admite tipo opcional DEVOLUCION sin requerimiento asociado. Sin tipo conserva el contrato anterior. Se mantienen los permisos por inventario/clínica, CSRF, estados y bandeja de Farmacia General. Enviar valida pero no reserva ni mueve stock; aprobar revalida y mueve todas las líneas en una transacción con bloqueos ordenados. Permite ajustar cantidades/quitar líneas, rechazar sin movimientos y conserva idempotencia. Historial registra la devolución con Ver, sin reversión ni referencia nula; las devoluciones vinculadas anteriores conservan sus reglas.
- Migración de arranque idempotente identifica por expresión exacta y retira únicamente el CHECK antiguo que exigía requerimiento_id. Ambos scripts de creación admiten devoluciones independientes, conservando las demás restricciones y registros. Versión de estáticos medident-static-v23.
- Validación: 53 pruebas aprobadas (33 integración de solicitudes, 6 plantillas, 5 seguridad MVC/CSRF, 2 migración H2, 1 migración PostgreSQL 18 real y 6 caché de estáticos). Cobertura: cuatro hijos, stock propio, permisos/clínica, idempotencia, doble envío/aprobación, solicitudes distintas concurrentes sin stock negativo, rechazo, falta de stock sin movimientos parciales, compatibilidad anterior y migración repetida conservando datos. Comandos: `./mvnw.cmd -q -Dtest=InventarioSolicitudIntegrationTest,InventarioSolicitudMigrationTest,InventarioSolicitudTemplateTest,InventarioSolicitudSecurityMvcTest test`; ejecuciones posteriores dirigidas de seguridad, integración/caché y `./mvnw.cmd -q -Dtest=InventarioSolicitudMigrationPostgresTest -Ddevolucion.test.postgres=true test`. La prueba PostgreSQL usa exclusivamente 127.0.0.1:55439, usuario codex_devolucion y esquemas desechables; no utiliza la configuración productiva.
- Navegador: HTML renderizado por Thymeleaf con datos ficticios y catálogo local de prueba. Se verificaron botón/color/orden, formulario, búsqueda, agregado de línea, disponible 10, rechazo HTML de cantidad 11 e historial sin reversión. Esta inspección de UI no representa una sesión integral contra producción. Compilación por hito y cierre con `./mvnw.cmd -q -DskipTests compile`.
- Pendiente obligatorio: Codex Security no disponible; la solicitud de instalación no se completó. Las pruebas y revisión local no sustituyen ese gate; no se declara cerrado para despliegue. No se modificaron datos productivos ni se desplegó.


### 2026-09-21 - Submódulos de Contabilidad/Certificaciones y navegación táctil
- Se amplía la corrección previa a las diez plantillas internas: honorarios, nómina (ambas variantes), historial de nómina, reportes mensual/gastos/insumos y los tres formularios de Certificaciones. Todas omitían `~{::pageStyles}` al invocar `pageWithAssets`. La prueba completa previa produjo diez errores de firma entre doce plantillas; después las doce renderizan con CSS versionado en head.
- El layout conserva el lienzo de escritorio de 1280 px también en teléfonos/tablets, sin cambiar colores, tipografía ni componentes. Se elimina el bloqueo de zoom y la reescritura del viewport al rotar/redimensionar; el documento táctil permite desplazamiento horizontal/vertical. El menú tiene scroll propio y su expansión deja espacio para el contenido. Versión central de estáticos v22, consumida por page.html; sin cambios de autorización, SQL ni lógica de caché.
- Verificación: 15 pruebas de TemplateAssetRenderingTest, 6 de PublicAssetCacheHeadersTest y 4 de PublicAssetCacheMvcTest aprobadas; tres pruebas Node de viewport aprobadas; compilación `./mvnw.cmd -q -DskipTests compile` correcta. Las pruebas de render usan datos ficticios vacíos y no verifican consultas productivas ni exportaciones PDF/Excel.
- Navegador local con HTML realmente renderizado por Thymeleaf: Honorarios y Buena Salud abren sin errores JS. A 390/768/1024 px, con entrada táctil simulada por la fixture, se alcanzan desplazamientos horizontales 890/512/256 px y el final del formulario; menú expandido alcanza su última opción (scroll 86 px), con margen de contenido de 236 px. Esto no equivale a emulación de hardware móvil: quedan pendientes gestos físicos, teclado móvil y comprobación tras despliegue. No se desplegó ni se escribieron datos clínicos.
- Bloques anteriores/nuevos y ubicaciones exactas de todos los cambios de código, incluidos archivos mayores de 500 líneas: `docs/verificacion/submodulos-tactil-2026-09-21.patch`.

### 2026-09-21 - Error 500 al abrir Contabilidad y Certificaciones
- Causa: ambas entradas invocaban `pageWithAssets` con cuatro argumentos aunque el layout exige cinco desde la extracción de estilos. Thymeleaf reproduce `Cannot resolve fragment` antes de renderizar la página.
- Corrección: en `contabilidad/index.html` y `certificaciones/lista.html`, líneas 7-8, se pasa de `~{::section}` a `~{::section}, ~{::pageStyles}`. Sin cambios en permisos, controladores, datos ni layout global.
- Verificación: prueba de regresión falla antes del arreglo; después pasan las tres pruebas de `TemplateAssetRenderingTest`, incluido render completo de ambas entradas como ADMIN y usuario sin submódulos, con CSS versionado dentro del head. `./mvnw.cmd -q -DskipTests compile` y `git diff --check` correctos. Validación local; despliegue y comprobación productiva pendientes.

### 2026-09-21 - Carga HTML por etapas y corrección de estilos tardíos
- Historial y solicitudes cargan estilos en head; layout compatible, viewport unificado, estilos compartidos y controles estáticos en servidor. Se extraen 86 CSS y 62 JS conservando ejecución y datos Thymeleaf privados. app.js normaliza solo subárboles añadidos; versión medident-static-v21 y caché mediante lista explícita de recursos públicos.
- Validación: compilación correcta; suite Java 181 aprobadas, 3 omitidas, cero fallos; tres pruebas Node de viewport y sintaxis de 63 JS correctas. Auditoría de extracción y atributos de formularios sin diferencias funcionales. Navegador local con seis páginas ficticias, menús, modales, apertura automática y calendario comprobados.
- Cinco cargas frías y cinco calientes por página/versión: transferencia repetida 69–79 % menor. Con CSS retrasado, CLS del historial baja de 0.0123218 a 0. En frío, load de historiales aumenta 68–77 ms en la fixture con latencia artificial; no se declara satisfecha la ausencia de regresiones.
- Pendientes de cierre: Codex Security (instalación no completada), carga fría bajo transporte representativo, pruebas funcionales integrales con datos controlados y medición real del servidor. No se modificó SQL ni se desplegó. Evidencia, límites, recursos y bloques exactos en docs/verificacion/carga-html-2026-09-21.md.

### 2026-09-18 - Error 500 al confirmar corrección de cuenta cerrada
- Causa confirmada en Render (16:28:54): `login_rate_limit_tipo_check` rechazaba `API`; Supabase conservaba el CHECK antiguo limitado a `USUARIO`/`IP`. El fallo ocurría en la protección de intentos antes del guardado de la corrección. La cuenta consultada conservaba cantidad y total originales.
- `LoginRateLimitConstraintMigration` incorpora el reemplazo atómico del CHECK para los tres valores del enum. Se preservan contadores, bloqueos, unicidad, clave no vacía e intentos no negativos. SQL puntual de producción: `docs/verificacion/cuenta-cerrada-rate-limit-2026-09-18.sql` (transacción con límites de espera).
- Validación: `./mvnw.cmd -q -DskipTests compile`; 5 pruebas de `CorreccionCuentaCerradaServiceTest`, 12 de `SecurityConfigApiAuthorizationTest` y 1 de `LoginRateLimitConstraintMigrationPostgresTest` aprobadas. PostgreSQL local 18 reproduce el rechazo previo y verifica aceptación de los tres tipos, idempotencia, conservación de contadores y rechazo de tipo desconocido, duplicados, clave vacía e intentos negativos. Ejecutar la prueba real con `-Dcuenta.postgres.enabled=true` sobre el cluster desechable local indicado en la prueba.
- Gate: Codex Security no disponible; solicitud de instalación no completada. El usuario autorizó expresamente esta corrección puntual como excepción al gate. Aplicada en Supabase mediante `fix_login_rate_limit_api_tipo_check`; consulta posterior confirmó el CHECK de `USUARIO`/`IP`/`API` validado y las demás restricciones intactas. No se modificaron cuentas ni credenciales; la confirmación final del formulario queda a cargo del usuario. El ajuste de arranque queda en el código local para el próximo despliegue; no hubo despliegue ni reinicio. Cluster temporal de pruebas detenido.

### 2026-09-18 - Estados y acciones uniformes en hijos; encabezado de Uso de Paciente Interno
- El historial compartido extiende a Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo las etiquetas Aceptada verde, Pendiente amarilla y Rechazada roja. Acciones compactas: Ver primero, seguido del icono de devolución/retorno cuando corresponde, con título y nombre accesible. Los envíos directos también tienen Ver; se conservan las condiciones de disponibilidad y los flujos existentes.
- Se comparte la distribución de columnas de General (destino 14%, acciones 12% en escritorio). El encabezado físico compartido distribuye título y acciones en dos columnas, con los botones arriba a la derecha; en móvil conserva una columna y botones adaptables. CSS específico v7.
- Validación: ./mvnw.cmd -q -DskipTests compile y siete pruebas existentes de renderizado aprobadas. Revisión en navegador del HTML Thymeleaf con datos ficticios a 1280 px: colores, orden de botones y encabezado de Uso de Paciente Interno correctos. Sin cambios en Java, SQL o datos, ni despliegue. Bloques anterior/nuevo en docs/verificacion/hijos-estados-encabezado-2026-09-18.md.

### 2026-09-18 - Estados y acciones compactas de Farmacia General
- Solo el historial de Farmacia General presenta etiquetas sutiles sobre las palabras Aceptada (verde), Pendiente (amarillo) y Rechazada (rojo). La bandeja Solicitudes utiliza la misma etiqueta amarilla para Pendiente.
- General muestra Ver primero y el icono de devolución después, sin su texto exterior y conservando el título y nombre accesible Ver devolución. Las acciones se alinean horizontalmente; Inventario asignado pasa a 14% y Acciones a 12% en escritorio. Se conservan las acciones administrativas y los inventarios hijos mantienen su presentación anterior.
- CSS específico versionado a v6; sin cambios de Java, SQL, permisos o existencias. Siete pruebas existentes de plantillas aprobadas y revisión visual de HTML renderizado por Thymeleaf con datos ficticios. Bloques anterior/nuevo en docs/verificacion/general-estados-acciones-2026-09-18.md. Sin despliegue.

### 2026-09-18 - Corrección del acceso al historial de inventarios hijos
- Causa reproducida en PostgreSQL 18.3 local: el filtro de destino terminaba en un parámetro JDBC y se concatenaba directamente con UNION ALL. El driver generaba `$2UNION`, rechazado con `trailing junk after parameter`; el padre no agregaba ese filtro y sí funcionaba. H2 no había detectado la incompatibilidad.
- Se agrega un salto de línea explícito al ensamblar la consulta en InventarioHistorialService. El manejador general redirigía a la página anterior ante el error SQL; Enfermería/Sala reutilizaban el título de error de stock. No se modifican existencias, permisos ni datos productivos.
- Se incorpora InventarioHistorialPostgresTest: seis casos ejecutables mediante -Dinventario.test.postgres=true contra una instancia aislada en 127.0.0.1:55438, usuario codex_historial, con tablas temporales por conexión. Cubren cuatro hijos, padre, estados, aislamiento, paginación y conservación del rechazo oculto. Antes del arreglo fallaron cinco casos y pasó el del padre.
- Compilación correcta y 32 pruebas aprobadas (6 PostgreSQL, 19 integración y 7 plantillas), documentadas en docs/verificacion/historial-postgres-2026-09-18.md. Instancia temporal detenida al finalizar. Codex Security permanece no disponible; gate pendiente. Sin despliegue.

### 2026-09-17 - Historial unificado y devolución única en inventarios hijos
- Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo sustituyen Mis solicitudes por el historial único. Los enlaces antiguos redirigen conservando página y apertura del formulario. Solicitud aprobada y requerimiento comparten fila; las devoluciones tienen fila vinculada y los envíos directos se conservan. Padre e hijos muestran todos los estados con paginación de 25 y orden estable incluso entre fuentes con fecha/ID coincidentes.
- El requerimiento bloqueado transaccionalmente admite una sola devolución pendiente o aprobada. Un rechazo permite reintentar; una aprobación parcial también cierra definitivamente nuevos retornos. Se conserva la idempotencia y se comprueba la regla al aprobar pendientes antiguas. Las devoluciones históricas múltiples permanecen consultables.
- Ver rechazo muestra motivo y exige dos aceptaciones para ocultarlo del hijo completo. POST /solicitudes-inventario/{scope}/{id}/ocultar valida sesión, CSRF, clínica, inventario y estado rechazado; la solicitud, partidas y motivo permanecen en el padre. Cancelar/cerrar no modifica datos. El cliente no confunde una redirección por sesión/CSRF con un guardado exitoso.
- Migración aditiva oculta_en_hijo BOOLEAN NOT NULL DEFAULT FALSE tanto en schema-prod.sql (pre-JPA) como en el runner de solicitudes; repetirla conserva marcas existentes. Excepción específica en .gitignore para incluir el SQL del runner, antes ignorado por *.sql. Sin modificaciones a SecurityConfig ni datos productivos. Formularios hijos sin columnas Pendiente/Saldo, cálculo interno conservado; Ver devolución muestra cantidades aprobadas y responsables. JS v4 y CSS v5 específicos.
- Verificación local: compilación por hitos; 51 pruebas dirigidas (19 integración de solicitudes, 20 requerimientos/concurrencia, 7 renderizado, 2 migración y 3 cadena real de seguridad), sintaxis JavaScript y revisión en navegador con datos ficticios. Se comprobó cancelar, doble aceptación, mensaje final, motivo tratado como texto y detalle de devolución. A 390 px el modal conserva scroll horizontal de tabla; el layout general mantiene su ancho mínimo previo de 1280 px.
- Codex Security sigue pendiente: no hay herramientas disponibles y la solicitud de instalación no se completó. Las pruebas locales no sustituyen ese gate; sin despliegue. Bloques anterior/nuevo y ubicación del template grande en docs/verificacion/inventario-historial-unificado-2026-09-17.md.

### 2026-09-14 - Formulario de requerimiento en inventarios hijos
- El modal compartido de Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo adopta la distribución de Farmacia General: destino fijo junto a persona encargada, sugerencias desplegables y columnas separadas de medicamento, presentación, disponible, cantidad y acción.
- Elegir un medicamento limpia las sugerencias y selecciona la cantidad; Enter permite elegir la primera opción disponible. Quitar una línea devuelve el foco al buscador. Destino de solo lectura; el servidor continúa determinándolo por el ámbito autorizado.
- El catálogo añade stockActual del medicamento ya consultado, sin consultas adicionales. Es informativo: enviar sigue creando una solicitud pendiente, sin mover ni reservar stock; la aprobación conserva sus validaciones. CSS v4 y JavaScript v3.
- Verificación: ./mvnw.cmd -q -DskipTests compile; node --check src/main/resources/static/js/inventario-solicitudes.js; 11 pruebas de integración y 4 de renderizado aprobadas. Navegador local con datos ficticios: destino fijo, búsqueda, selección, limpieza y eliminación verificados. Sin cambios de permisos, SQL, migraciones ni despliegue.

### 2026-09-13 - Ajustes de solicitudes e historial de inventario
- Segunda revisión visual: se retiran las etiquetas descriptivas independientes, se compacta el título/subtítulo de Solicitudes y Mis solicitudes, se usa el miniPager real de Pacientes en solicitudes e historial (20/25 registros), el acceso desde historial se vuelve morado y los encabezados de tablas verdes con letras blancas. CSS específico v3; cuatro pruebas de renderizado aprobadas y comprobación visual local con datos ficticios. Bloques exactos en docs/verificacion/solicitudes-compactas-2026-09-13.md.
- Mis solicitudes conserva pendientes, aceptadas y rechazadas por inventario; la bandeja de General conserva solo pendientes. El historial mantiene únicamente requerimientos ejecutados, sin solicitudes pendientes ni rechazadas.
- Pantallas compartidas de los cuatro inventarios: encabezados azul marino/blanco, separadores |, Ver verde oscuro, Historial verde azulado y etiquetas blancas con borde marino de 3 px. Píldora del topbar verde oscuro y cierre del modal rojo.
- La revisión usa basureros por línea y cantidades positivas, sin la leyenda de cero; quitar todas impide aprobar. Se conserva el original solicitado y el servidor registra cero para las líneas omitidas al aprobar.
- Estáticos específicos de solicitudes versionados a v2; no se modifican app.css/app.js ni permisos. Farmacia al Público queda fuera del proceso.
- Verificación: compilación correcta, sintaxis JavaScript correcta, 11 pruebas de integración y 4 de renderizado aprobadas. Revisión visual y eliminación de línea en navegador con datos ficticios. Detalle y bloque anterior/nuevo del topbar en docs/verificacion/solicitudes-ajustes-2026-09-13.md.

### 2026-09-12 - Caché pública acotada y medición opcional de tráfico
- Se reemplaza el filtro posterior a la respuesta que aplicaba un año e immutable a carpetas completas por una política de encabezados al confirmar la respuesta: cinco recursos empaquetados explícitos con versión vigente reciben public/max-age=86400; sin versión o versión antigua, no-cache; privados, uploads, APIs, errores y recursos no revisados, no-store. Se restaura el escritor estándar de caché de Spring Security sin modificar permisos ni login.
- La versión v20 se centraliza en PublicAssetCacheHeaders y se utiliza en layout, login, topbar y perfil; se corrige el alcance de la antigua variable definida únicamente en head y las referencias sin versión.
- TrafficMeasurements queda apagado por defecto y requiere fecha límite UTC absoluta para activarse hasta 24 horas. Solo agrega eventos por módulo/acción, bytes UTF-8, tiempos, comparaciones de JSON disponibles y resultado transaccional observable; no guarda cuerpos, SQL ni identificadores. Mide los persist de GM/EM/CM y renovaciones/aciertos del ranking sin modificar guardados, consultas, TTL, existencias o reglas clínicas.
- Las comparaciones ausentes de GM se declaran desconocidas, sin consultas extra. La duración de persist y sus bytes son aproximaciones, no bytes de red ni cobertura de todas las tablas. Se añade un sondeo HTTP público sin cookies para comprobar identity/gzip/br y equivalencia del contenido.
- Verificación: compilación por hitos y 149 pruebas aprobadas, incluidas la cadena real de SecurityConfig, renderizado de login/layout, respuesta 304, privacidad, vencimiento de medición, concurrencia, rollback, persistencias repetidas y ranking frío/caliente. Sondeo validado en 15 casos sintéticos locales; no es evidencia de compresión productiva.
- GET públicos posteriores en app.multimedicaquiche.com confirman gzip/Brotli operativo para CSS/JS, contenido descomprimido idéntico y ausencia de Cache-Control en los cinco estáticos, login y redirección anónima de inicio. Por tanto no se añadió compresión a Spring. No se obtuvo acceso a la sesión del navegador por un fallo de inicialización de la herramienta.
- Gate de Codex Security pendiente: herramienta no disponible e instalación no completada. Sin despliegue, activación de métricas, cambios de SQL ni datos productivos. Quedan pendientes el SHA desplegado, línea base diaria, sesión clínica y mediciones posteriores al despliegue. Evidencia y protocolo: docs/verificacion/TRAFICO_2026-09-12.md.

### 2026-09-04 - Habitaciones: medicamentos repetidos sin confirmación adicional
- Objetivo: eliminar el clic extra al registrar nuevamente un medicamento ya presente en una cuenta de GM, Emergencia o Cirugía Menor.
- Cambio: los tres POST de farmacia dejan de interrumpir el flujo con `Medicamento ya registrado`; cada envío válido pasa directamente al servicio y crea una línea independiente con su propio ID y la fecha/hora actuales. Se conservan la cantidad solicitada, origen de inventario, descuento transaccional de stock, auditoría e idempotencia contra doble envío accidental.
- Alcance: el modal compartido continúa disponible únicamente para insumos, cuyo comportamiento existente sí suma cantidad sobre la línea anterior. No se modificaron templates, esquema, endpoints ni reglas de autorización.
- Verificación: pruebas de controladores confirman agregado directo sin atributo de modal en los tres módulos; pruebas de servicio confirman dos líneas independientes y timestamps actuales. Compilación y suite completa sin errores.

### 2026-09-04 - Supabase: reducción de Egress en cuentas hospitalarias
- Objetivo: reducir el tráfico diario del Shared Pooler sin alterar inventarios, reglas clínicas, auditoría, idempotencia ni validación transaccional de stock.
- Consultas: los buscadores de Farmacia General/Público, Enfermería, Sala de Operaciones, inventarios físicos, insumos y laboratorios filtran por clínica, texto, activo y existencia en PostgreSQL y devuelven como máximo 15 resultados (10 para laboratorios). Los nuevos métodos limitados retornan listas directas para evitar consultas adicionales de conteo; los endpoints conservan el formato anterior cuando existe otro consumidor que no envía `limit`.
- Pantallas: GM, Emergencia y Cirugía Menor eliminan inicializaciones repetidas, conservan el último resultado por origen/texto, no vuelven a consultar al enfocar el mismo buscador y cancelan solicitudes obsoletas con `AbortController`. Los DTO de selección excluyen relaciones y campos no visibles; la comprobación definitiva de existencia continúa dentro del flujo transaccional al agregar.
- Catálogos y topbar: el ranking histórico de insumos y laboratorios se calcula como máximo una vez cada seis horas por clínica y solo se almacenan IDs de catálogo, nunca existencias. Citas y procedimientos del día usan `count` SQL y las alertas de Enfermería/Sala quedan limitadas a la clínica autenticada.
- Limpieza nocturna: `registro_actividad` conserva la retención de 15 días y el cron de las 02:20; el repositorio ejecuta ahora un único `DELETE` JPQL masivo con `@Modifying` dentro de la transacción existente, sin materializar miles de entidades y sin tocar `auditoria_evento`.
- Seguridad: todas las búsquedas nuevas usan parámetros enlazados y clínica obtenida del usuario autenticado; no se añadieron SQL nativo, migraciones, secretos ni caché de stock. `codex-security:security-scan` no está instalado ni disponible en la sesión, por lo que el gate se cubrió con revisión manual de alcance/autorización y la suite de seguridad existente.
- Verificación: compilación por hitos, pruebas específicas de límites/cancelación/limpieza masiva y suite completa con 131 pruebas, 0 fallos, 0 errores y 0 omitidas; `git diff --check` no reporta errores. No se desplegó ni se modificó la configuración o los datos de Supabase; la Etapa 2 queda condicionada a medir 24 horas y comparar siete días equivalentes después del despliegue de esta etapa.

### 2026-09-03 - Habitaciones: advertencia correcta para dosis repetidas
- Objetivo: aclarar que registrar nuevamente un medicamento en GM, Emergencia o Cirugía Menor crea otra dosis con su propia fecha y hora, sin acumularla sobre la línea anterior.
- Interfaz: el modal usa el título `Medicamento ya registrado`, explica que se agregará una nueva línea con la cantidad indicada y la fecha/hora actuales, y confirma con `Sí, agregar otra dosis`. La etiqueta es dinámica; los insumos conservan `Sí, sumar cantidad` porque comparten el modal y ese flujo sí puede acumular.
- Persistencia: no se modificaron servicios, inventarios, rutas ni esquema. Se verificó el comportamiento existente: cada servicio crea un objeto nuevo, asigna un ID independiente, registra `LocalDateTime.now()` y conserva intacta la dosis anterior.
- Verificación: pruebas focalizadas de controladores, servicios y estructura de los tres templates pasan. `./mvnw.cmd -q test` finaliza con 129 pruebas, 0 fallos, 0 errores y 0 omitidas.

### 2026-09-03 - Farmacia: edición y eliminación segura de requerimientos
- Objetivo: permitir que únicamente ADMIN corrija o elimine requerimientos desde el Historial de Farmacia General, conservando destino, persona encargada, fecha y usuario originales.
- Interfaz: el historial incorpora una columna compacta de acciones solo para requerimientos y ADMIN, con lápiz azul y X roja; ambos flujos usan modales centrados con blur, CSRF y confirmación. La edición permite buscar, agregar, cambiar cantidades y quitar medicamentos; una lista vacía pasa por la confirmación de eliminación. La tabla usa ancho fijo y cambia a tarjetas en pantallas estrechas para evitar scroll horizontal.
- Inventario e integridad: los nuevos endpoints resuelven siempre la clínica autenticada y el servicio vuelve a validar el rol. La edición calcula diferencias por medicamento y la eliminación devuelve todas las líneas; ambos bloquean el requerimiento y los inventarios en orden estable, validan todos los saldos antes del primer movimiento y operan atómicamente sobre Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo. Un faltante provoca rollback completo y un requerimiento de otra clínica se trata como inexistente.
- Persistencia: se conserva el encabezado y sus metadatos en las ediciones, se recalcula `cantidadTotal` y se eliminan encabezado/ítems únicamente al confirmar una lista vacía o la X. No se cambia el esquema ni se requiere migración Supabase.
- Seguridad: las acciones están ocultas para no ADMIN y envíos individuales, pero la autorización y pertenencia de clínica se imponen además en servidor. El plugin solicitado `codex-security:security-scan` no está instalado ni quedó disponible en esta sesión; la revisión manual no encontró SQL nativo, migraciones, secretos ni rutas sin CSRF, y las pruebas cubren rol, clínica, rollback y concurrencia.
- Verificación: pasan las pruebas focalizadas de servicio, concurrencia real con H2, cuatro destinos y estructura responsive del template; la sintaxis del JavaScript inline es válida. El arranque local con perfil `dev` en puerto `10001` y la redirección segura al login fueron correctos. `git diff --check`, suite completa y compilación final ejecutados sin errores.

### 2026-09-03 - Farmacia: reversión del requerimiento #253
- Objetivo: eliminar en producción el requerimiento `#253` enviado a Enfermería y devolver íntegramente sus artículos a Farmacia General.
- Cambio de datos: una transacción atómica en Supabase bloqueó y validó el requerimiento de clínica `1`, destino `ENFERMERIA`, sus 6 líneas y 34 unidades; devolvió 8 AMPICILINA, 10 NIFEDIPINO 20MG, 4 CEFTRIAXONA, 6 Dexketoprofeno, 3 Paracetamol y 3 Dipirona a Farmacia General, descontó las mismas cantidades de Enfermería y eliminó el encabezado con sus ítems en cascada.
- Seguridad: el SQL usó identificadores fijos, comprobó clínica, destino, total, cantidad de líneas, vínculos padre-hijo y stock suficiente, y abortaba la operación completa ante cualquier diferencia. El gate externo `codex-security:security-scan` no está instalado ni disponible en esta sesión; la revisión manual no encontró DDL, secretos ni escrituras fuera de los registros exactos autorizados.
- Verificación: Supabase confirma cero encabezados e ítems restantes para `#253`; los 6 saldos de Farmacia General quedaron en `13, 39, 97, 234, 71, 165` y los correspondientes de Enfermería en `4, 4, 10, 10, 4, 10`, con coincidencia entre el enlace físico y el registro de medicamento hijo.

### 2026-09-02 - Calidad: suite completa estabilizada
- Diagnóstico: los cinco resultados pendientes eran independientes del endurecimiento de seguridad. La confirmación de duplicados de farmacia tenía helpers y modales vigentes, pero los POST de GM, Emergencia y Cirugía Menor habían dejado de invocarlos; Pacientes se trasladó del sidebar al topbar sin actualizar su prueba estructural ni conservar allí la condición de permiso; y `PacienteRepositorySearchByClinicaTest` heredaba el perfil `prod`, intentando ejecutar en H2 un índice parcial exclusivo de PostgreSQL.
- Corrección: los tres controladores vuelven a detener el alta cuando encuentran un ítem existente y presentan el modal antes de consumir inventario; la confirmación explícita conserva el flujo e idempotencia actuales. El enlace superior de Pacientes ahora exige ADMIN o `PACIENTES`, su prueba valida la ubicación vigente, y la prueba JPA desactiva la inicialización SQL de producción para crear el esquema aislado con Hibernate/H2.
- Verificación: `./mvnw.cmd -q test` (OK: 107 pruebas, 0 fallos, 0 errores, 0 omitidas). También pasan las pruebas focalizadas de duplicados, navegación y búsqueda por clínica.

### 2026-09-02 - Seguridad: contención de sondeos WordPress y correcciones operativas
- Diagnóstico: los cientos de `ACCESO_DENEGADO [CSRF]` correspondían principalmente a sondeos automatizados contra rutas de WordPress inexistentes; Spring los detenía antes del controlador. En paralelo, la limpieza diaria de actividad fallaba porque el `deleteByFechaHoraBefore` se ejecutaba sin transacción, y Supabase exponía la función `SECURITY DEFINER public.rls_auto_enable()` a `anon` y `authenticated`.
- Supabase: se aplicó la migración registrada `20260903022328_restrict_rls_auto_enable_execute`, revocando `EXECUTE` a `PUBLIC`, `anon` y `authenticated`, y conservándolo para `postgres`/`service_role`. Verificación posterior: ambos roles públicos quedan en `false`, `service_role=true`, el evento `ensure_rls` continúa activo y el Security Advisor queda sin advertencias ni errores, únicamente avisos informativos de RLS sin políticas.
- Aplicación: la eliminación de actividad ahora es `@Transactional`, mantiene 15 días y el cron 02:20 `America/Guatemala`, y registra límite/cantidad eliminada. `BlockedProbePathFilter`, colocado antes de CSRF, responde 404 sin sesión ni auditoría persistente para `/wp-json`, `/wp`, `/wordpress`, `/blog`, `/wp-admin`, `/wp-login.php` y `/xmlrpc.php`; conserva conteos agregados y un log limitado por minuto.
- IP y reversión: `ClientIpResolver` centraliza seguridad y auditoría. Producción inicia con `medident.security.client-ip.mode=shadow`, preservando decisiones legacy y comparándolas contra `request.getRemoteAddr()` procesado por Spring; `canonical` queda disponible tras 24 horas de validación. `medident.security.blocked-probe-paths.enabled` permite apagar el filtro sin revertir código.
- Verificación: pruebas focalizadas de filtro, CSRF, autorización, rate limit, sesión, multipart, IPv4/IPv6, múltiples proxies, encabezados malformados y limpieza pasan; compilación por hito OK. Tras corregir por separado las regresiones ajenas descritas en la entrada anterior, la suite completa queda en 107 pruebas, 0 fallos y 0 errores. El plugin `codex-security` fue solicitado pero continúa no disponible; se realizó revisión manual y el despliegue de la fase sensible queda detenido hasta completar ese gate.

### 2026-09-01 - GM, Emergencia y Cirugía Menor: idempotencia renovada al volver desde historial
- Objetivo: evitar que Enfermería/Farmacia, Farmacia al Público e insumos aparenten aceptar un nuevo consumo, pero el servidor lo descarte como duplicado después de regresar a la cuenta con Atrás/Adelante del navegador.
- Causa: el evento `pageshow` rehabilitaba los botones cuando la página volvía desde la back-forward cache, pero conservaba en el campo oculto la clave de idempotencia del envío anterior. El siguiente POST reutilizaba esa clave y los controladores retornaban silenciosamente sin persistir el item.
- Cambio: los tres templates agrupan explícitamente todos los formularios idempotentes y, cuando `pageshow.persisted` es verdadero, limpian la clave usada antes de desbloquear los controles. El siguiente submit genera una clave nueva; se conserva intacta la contención de doble clic, la confirmación de duplicados y el guard específico de honorarios.
- Alcance seguro: no cambian endpoints, permisos, roles, CSRF, inventarios, descuentos de stock, laboratorios, servicios ni persistencia. El JavaScript es inline, por lo que no requiere subir `staticVersion`.
- Verificación: `IdempotencyBackForwardCacheTemplateTest` valida el reinicio de clave en GM, Emergencia y Cirugía Menor; junto con `HonorarioExternoTemplateTest` ejecuta 3 pruebas, 0 fallos. `git diff --check` sin errores y `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-08-31 - GM, Emergencia y Cirugía Menor: contención visual de doble envío
- Objetivo: reducir duplicaciones accidentales al agregar consumos de Enfermería/Farmacia, insumos y honorarios médicos, sin cambiar todavía la idempotencia ni las reglas de negocio del servidor.
- Cambio: Farmacia e insumos bloquean nuevos submits después del primer envío válido, deshabilitan el botón activado, exponen `aria-busy` y muestran `Agregando...`. Honorarios usa una protección propia que se activa únicamente en el envío final: la confirmación `No, guardar como externo` conserva la bandera `confirmarHonorarioExterno`, pasa por el helper final y luego bloquea el botón. Así el primer intento puede consultar coincidencias y abrir el modal sin quedar interceptado por el bloqueo genérico. Al restaurar una página desde el historial del navegador se rehabilitan los controles.
- Alcance seguro: no cambian endpoints, permisos, roles, inventarios, descuentos de stock, persistencia, totales ni la protección de idempotencia existente. El ajuste está contenido en los templates de detalle de GM, Emergencia y Cirugía Menor; al ser JavaScript inline no requiere cambio de `staticVersion`.
- Verificación: `HonorarioExternoTemplateTest` valida en GM, Emergencia y Cirugía Menor que la confirmación externa use el envío final protegido y que honorarios quede fuera del guard genérico (2 pruebas, 0 fallos); `./mvnw.cmd -q -DskipTests compile` (OK); arranque local con perfil `dev` en puerto `10000` (OK) y carga de login en navegador (OK). La prueba autenticada de los formularios queda para la validación operativa con sesión de usuario.

### 2026-08-27 - Emergencia: reemplazo correctivo de cuenta sin Anti Chlamydia
- Objetivo: corregir en produccion la cuenta de Emergencia de `DINA ZULAMITA IXCOTOYAC PU`, conservando paciente, habitacion, fecha/hora y pago en efectivo, pero excluyendo unicamente `Ac. Anti Chlamydia Trachomatis` por `Q160.00`.
- Cambio de datos: una transaccion atomica e idempotente en Supabase reemplazo el resumen original `#1988`/UUID `34d4c16c-737a-4ca1-9ead-a9622e5a6145` y cobro `#1932` de `Q1,490.00` por el resumen corregido `#1995`/UUID `28f878a0-1cbd-cd1d-31c4-4c120266589b` y cobro `#1938` de `Q1,330.00`. Se conservaron los timestamps originales, datos del paciente, habitacion, modulo `EMERGENCIA`, accion `FINALIZAR` y metodo `EFECTIVO`.
- Integridad financiera: se copiaron exactamente los cinco laboratorios permitidos y sus cinco movimientos por `Q1,330.00`; se retiro el pago original, sus seis movimientos y el resumen/cobro incorrectos dentro de la misma transaccion. Esto evita el borrado amplio por coincidencia temporal que habria ocurrido al eliminar posteriormente la cuenta original desde la interfaz. Se agrego auditoria `REEMPLAZAR_CUENTA_CORREGIDA` sin modificar inventarios ni esquema.
- Seguridad: la operacion bloqueo la cuenta origen, valido IDs, UUID, paciente, habitacion, totales, pago unico, seis movimientos, exclusion unica de `Q160.00` e inexistencia previa del UUID destino; cualquier diferencia abortaba toda la transaccion. El gate externo `codex-security:security-scan` no esta instalado ni disponible en esta sesion; la revision manual no encontro secretos, DDL ni escrituras fuera de los registros exactos autorizados.
- Verificacion: Supabase confirma un resumen, un cobro y un pago `EFECTIVO` por `Q1,330.00`, cinco laboratorios/movimientos que suman `Q1,330.00`, cero registros restantes del resumen `#1988`, cobro `#1932`, pago `#1887` y movimientos `#31510-#31515`, y una auditoria de resultado `OK`.

### 2026-08-25 - Backup General: reducción de picos de memoria en Render
- Objetivo: reducir consumo transitorio de RAM en el plan de 512 MB sin alterar el formato ZIP, el contenido respaldado ni la restauración vigente.
- Diagnóstico: OneDrive/rclone ya está desactivado y `ops/backup` no forma parte de la imagen final de Render, que contiene únicamente el JAR; eliminar esos scripts no produciría ahorro de RAM en producción. Los picos plausibles estaban en el flujo Java: la generación conservaba en memoria las filas de todas las tablas exportadas y la descarga convertía el ZIP completo a `byte[]` antes de responder.
- Cambio: `GeneralBackupService` conserva después de cada exportación únicamente las cinco tablas requeridas para generar los bundles por paciente; el resto queda liberable al avanzar a la tabla siguiente. La restauración lee cada JSON directamente desde archivo sin crear una copia binaria intermedia. `GeneralController` sirve el ZIP con `FileSystemResource`, evitando cargar el archivo completo en el heap durante la descarga. Se preservó la incorporación pendiente de `cm_habitacion_store` al backup de Cirugía Menor.
- Alcance seguro: no se eliminaron scripts heredados ni se impusieron límites nuevos a la JVM porque ninguna de esas acciones tiene beneficio demostrado sin métricas fiables del panel. No cambian rutas, permisos, estructura del ZIP, tablas incluidas, confirmaciones de restauración ni configuración de seguridad.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-08-25 - Nuevo módulo independiente de Cirugía Menor
- Objetivo: incorporar una atención ambulatoria rápida con la experiencia completa de Emergencia, pero con catálogo, correlativos, permiso, cuentas e históricos independientes.
- Núcleo: se agregaron persistencia JSON propia (`cm_habitacion_store`), modelos, repositorio, servicio, controlador y vistas bajo `/cirugia-menor/**`. El catálogo vacío crea idempotentemente `Cirugía Menor No.1`; ADMIN puede crear correlativos posteriores y alias canónicos. Cobros, crédito, pagos parciales/mixtos, comprobantes, PDF, inventarios, laboratorios, honorarios, notas, cierre y resumen usan el origen explícito `CIRUGIA_MENOR` y movimientos desde `3_000_000_000`, sin mezclarse con Emergencia.
- Traslado e inventario: Cirugía Menor puede trasladar la cuenta completa a una habitación GM disponible. El destino se persiste antes de liberar el origen y el traslado copia paciente, fechas, diagnóstico, plan, farmacia, insumos, laboratorios, honorarios y extras sin descontar ni devolver stock nuevamente. Cierre y crédito también conservan el consumo ya efectuado; la limpieza administrativa descartada mantiene su devolución normal.
- Acceso y datos: se añadió `MOD_CIRUGIA_MENOR` como permiso y módulo inicial independiente, con migración idempotente que lo hereda una sola vez desde `MOD_EMERGENCIA_247` y amplía el origen permitido de cobros. Las APIs compartidas conservan sus reglas por rol; eliminar espacios continúa exclusivo de ADMIN. Sidebar muestra Cirugía Menor con camilla donde estaba Pacientes, que permanece en el topbar. Backup, auditoría, actividad e historial clínico reconocen el nuevo origen.
- Historial y contabilidad: Historial General separa Cirugía Menor con subtotal, filtros y exportes; Historial Habitación divide la mitad izquierda entre Emergencia y Cirugía Menor y conserva GM a la derecha. Honorarios, Reporte Mensual y Reporte de Insumos/Farmacia incluyen el tercer módulo en filtros, totales, tablas, Excel y PDF; el mensual ordena `Gastos Médicos | Cirugía Menor | Emergencia` en una fila compacta.
- Seguridad y verificación: `CirugiaMenorHabitacionServiceCierreInventarioTest` cubre semilla/reinicio/correlativo, cierres, crédito y traslado sin doble movimiento de los seis inventarios; `SecurityConfigApiAuthorizationTest` valida permiso independiente, APIs compartidas, rechazo cruzado y eliminación ADMIN; `ContabilidadControllerReporteMensualExcelTest` valida el exporte afectado. Los tres conjuntos pasan y `git diff --check` no reporta errores. El gate externo `codex-security:security-scan` fue solicitado, pero su instalación no fue confirmada y sigue no disponible; se deja explícitamente pendiente y se realizó revisión manual de permisos, SQL idempotente, separación de orígenes y secuencia de traslado.

### 2026-08-25 - GM/Emergencia: todos los roles del modulo pueden agregar items permitidos
- Objetivo: corregir el rechazo al agregar items a cuentas con usuarios de rol Enfermeria y fijar la regla transversal por permiso de modulo.
- Causa: la validacion reciente de Farmacia General interpretaba en GM un origen vacio/no normalizado como `INTERNA`; para roles distintos de ADMIN/SECRETARIA activaba el bloqueo aunque el selector seguro correspondiera a Enfermeria.
- Cambio: `FarmaciaCuentaAccessPolicy` centraliza la lista de origenes, usa `ENFERMERIA` como fallback seguro y restringe por rol unicamente `INTERNA`. GM y Emergencia envian al servicio el origen validado; Enfermeria, Farmacia al Publico, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo quedan disponibles para cualquier rol que posea `MOD_GASTOS_MEDICOS` o `MOD_EMERGENCIA_247`.
- Interfaz y seguridad: Farmacia General continua sin renderizarse para roles distintos de ADMIN/SECRETARIA y el servidor conserva el bloqueo ante POST manipulado. Las APIs de los cinco inventarios y los POST de agregar siguen protegidos por el permiso del modulo y CSRF; no se ampliaron accesos a usuarios sin GM/Emergencia.
- Verificacion: `FarmaciaCuentaAccessPolicyTest` cubre los seis origenes para ROLE_ENFERMERIA y el acceso exclusivo a General; `SecurityConfigApiAuthorizationTest` valida APIs y POST con ambos permisos de cuenta. Conjunto focalizado: 13 pruebas, 0 fallos; `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-08-25 - Emergencia: cierre conserva consumo de inventarios y resumen diario consistente
- Objetivo: corregir items de Enfermeria que reaparecian en stock al cerrar una cuenta y alinear el total inferior diario de Emergencia con el Historial Financiero.
- Inventarios: el descuento sigue ocurriendo al agregar el item; cobrar o enviar a credito ahora limpia la cuenta sin devolver existencias. La regla cubre Enfermeria, Farmacia General, Farmacia al Publico, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo. La limpieza de una cuenta descartada conserva la devolucion de stock.
- Finanzas y persistencia: historial, cobro, movimientos de cierre y limpieza se ejecutan en una unica transaccion; ante un fallo se marca rollback y se restaura el snapshot activo en memoria. El almacenamiento JSON fuerza `saveAndFlush`, propaga el error y recupera el payload anterior en vez de ocultar una escritura fallida. El resumen inferior diario usa `gm_resumen_historico`, la misma fuente consolidada del historial financiero, incluyendo el desglose de Farmacia General/Publico desde el JSON historico; asi los cierres parciales legacy dejan de reducir el total mostrado.
- Seguridad y compatibilidad: no cambian permisos, rutas, esquema, SQL nativo ni namespaces. La skill recomendada por la matriz no esta instalada; la revision manual cubrio rollback, doble devolucion, credito y los seis origenes de inventario.
- Verificacion: `EmergenciaHabitacionServiceCierreInventarioTest` valida cobro y credito sin devolucion para los seis inventarios (2 pruebas, 0 fallos); `./mvnw.cmd -q -DskipTests compile` (OK) y `git diff --check` sin errores.

### 2026-08-25 - GM/Emergencia: Farmacia General exclusiva para ADMIN y SECRETARIA
- Objetivo: limitar en las cuentas de pacientes el consumo desde Farmacia General a usuarios con rol ADMIN o SECRETARIA, manteniendo disponibles los otros cuatro inventarios para los demas roles.
- Interfaz: los desplegables de GM y Emergencia renderizan Farmacia General solo cuando la politica compartida autoriza el rol. ADMIN/SECRETARIA ven las cinco opciones; los demas ven Enfermeria, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo, con Enfermeria como origen inicial seguro. La lista permitida de JavaScript se deriva de las opciones realmente renderizadas para no recuperar `INTERNA` desde `sessionStorage` de una sesion anterior.
- Servidor: ambos POST de agregar farmacia vuelven a validar el usuario autenticado y rechazan `INTERNA`/`FARMACIA_INTERNA` para cualquier rol distinto de ADMIN o SECRETARIA, evitando el bypass por manipulacion del formulario. No cambian permisos generales del modulo ni el acceso a los otros inventarios.
- Seguridad: el gate `codex-security:security-scan` no esta instalado ni disponible; la revision manual cubrio ocultamiento UI, manipulacion directa del origen, rol nulo, prefijo `ROLE_` y valor inicial persistido en navegador.
- Verificacion: pruebas nuevas de politica, contrato de templates y rechazo server-side en GM/Emergencia (4 pruebas, 0 fallos); `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-08-25 - Cierres GM/Emergencia/Farmacia: descuentos de inventario concurrentemente seguros
- Objetivo: corregir el reporte intermitente de cuentas cerradas sin descuento visible de inventario, con prioridad en Farmacia al Publico y cobertura de todos los inventarios consumidos por GM y Emergencia.
- Hallazgo: el descuento se realiza al agregar/cobrar, antes de limpiar la cuenta; Farmacia al Publico solo serializaba cobros dentro de una instancia del controlador, mientras GM y Emergencia actualizaban la misma fila por rutas independientes. Dos operaciones simultaneas podian leer el mismo stock y la ultima escritura ocultaba uno de los descuentos. Farmacia General, Enfermeria y Sala de Operaciones tenian el mismo patron de lectura-modificacion-escritura; Uso de Paciente Interno y Carrito Rojo ya usaban bloqueo de fila.
- Cambio: los repositorios de medicamentos, Enfermeria y Sala incorporan consultas `PESSIMISTIC_WRITE`; Farmacia al Publico bloquea por medicamento y clinica al cobrar y al devolver una venta; GM/Emergencia usan los bloqueos canonicos para consumir/devolver y agrupan movimiento de stock + persistencia de la cuenta en una sola transaccion. El cierre conserva su semantica: limpia la cuenta sin descontar por segunda vez.
- Seguridad: no cambian permisos, rutas, SQL nativo, esquema ni datos existentes. El gate `codex-security:security-scan` no esta instalado ni disponible; la revision manual confirmo aislamiento por clinica en el cobro publico, validacion del tipo de inventario, rechazo de stock insuficiente y rollback atomico.
- Verificacion: prueba JPA concurrente nueva confirma que dos descuentos simultaneos de 7 sobre stock 10 producen un exito, un rechazo y stock final 3; tambien pasan la concurrencia de inventarios fisicos hijos y la idempotencia/admin de Farmacia. La suite completa ejecuto 76 pruebas: 72 OK y conserva los 4 fallos preexistentes ya documentados (2 expectativas antiguas del modal de duplicados y 2 contextos H2 de busqueda de pacientes). `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-08-24 - Farmacia: copia corregida de venta #443 sin KIPP TABLETAS ni ENZIDEL PLUS
- Objetivo: duplicar en produccion la venta publica `#443` del `2026-08-24 12:45:32.014626`, conservando fecha/hora, cliente, NIT, caja y pago en efectivo, pero excluyendo unicamente `KIPP TABLETAS` y `ENZIDEL PLUS`.
- Cambio: el script transaccional e idempotente `ops/sql/correccion_venta_farmacia_443_2026-08-24.sql` creo la venta `#444` por `Q605.00` con cinco detalles (`BACLOR`, `DEXKETAL`, `DELTAFEN`, `LIXONE SYNDENT` y `METRICOM`), pago unico `EFECTIVO` por `Q605.00`, descuento de una unidad en cada medicamento duplicado y suma de `Q605.00` a `caja_farmacia.id=138`. La venta original `#443` quedo intacta.
- Seguridad: venta, caja e inventario se bloquearon dentro de una sola transaccion; se validaron clinica, caja, timestamp, siete detalles originales, las dos lineas excluidas, pago, total, inventario publico/activo, stock e inexistencia previa de la copia mediante llave de idempotencia. El gate `codex-security:security-scan` no esta instalado ni disponible en esta sesion; la revision manual no encontro secretos, DDL ni escrituras fuera de la clinica 1 y el script aborta todo ante cualquier precondicion fallida.
- Verificacion: Supabase confirma venta `#444`, misma fecha/hora, cinco detalles que suman `Q605.00`, cero lineas `KIPP TABLETAS`/`ENZIDEL PLUS`, pago unico en efectivo por `Q605.00`, caja 138 en `Q1415.00` y venta original `#443` intacta con siete detalles y total `Q810.00`.

### 2026-08-13 - Busqueda en vivo reforzada de pacientes registrados
- Objetivo: facilitar la seleccion de pacientes registrados por nombres en Consultas, Cirugias, Gastos Medicos y Emergencias, especialmente cuando existen muchas personas con nombres comunes.
- Backend: el autocompletado compartido de Pacientes/GM normaliza mayusculas, tildes y espacios antes de consultar por clinica; GM y Emergencias amplian de 20/10 a 50 las coincidencias devueltas. Se conserva el aislamiento por la clinica del usuario autenticado y no cambian rutas, permisos ni datos persistidos.
- Interfaz: Consultas y Cirugias comparan todas las palabras ingresadas contra nombres, apellidos, nombre completo, DPI, telefono y correo; ignoran tildes, mayusculas y espacios repetidos, y amplian de 8 a 50 las sugerencias navegables con el scroll existente.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK) y revision final de diff sin cambios en seguridad, SQL, esquema ni estaticos globales.

### 2026-08-09 - Inventarios: paginacion server-side de listados extensos
- Objetivo: evitar que los listados grandes degraden el rendimiento del navegador al renderizar todos los registros y al desplazarse hasta el final.
- Backend: Farmacia General, Farmacia al Publico, Enfermeria, Sala de Operaciones, Uso de Paciente Interno, Carrito Rojo, Hospitalizacion/Insumos y Laboratorios consultan paginas fijas de 20 elementos con conteo global, orden estable y aislamiento por clinica. Las busquedas se ejecutan en servidor y conservan su termino al cambiar de pagina; Insumos migra su filtro local a busqueda global por titulo o descripcion. Exportes, plantillas, importaciones, alertas y revision de duplicados siguen operando sobre el inventario completo.
- Interfaz: los siete templates que cubren los ocho inventarios reutilizan `layout/ui :: miniPager`, muestran el total real de coincidencias y conservan `size` y el filtro en cada enlace. No se modificaron estilos globales ni `staticVersion`.
- Compatibilidad y seguridad: no hubo cambios de esquema, rutas de escritura, permisos, CSRF ni namespaces; las nuevas consultas mantienen la clinica autenticada como limite obligatorio.
- Verificacion: compilacion por hitos OK; pruebas focalizadas de templates, paginacion de inventarios fisicos, alertas y soporte de Enfermeria pasan sin fallos; `git diff --check` y arranque dev se verifican al cierre.

### 2026-08-09 - Topbar: alertas de inventario compactas por origen
- Objetivo: evitar que el menu de alertas acumule visualmente todos los items con stock bajo y facilitar la revision de un inventario a la vez.
- Interfaz: el menu abre mostrando solo las etiquetas compactas de los inventarios afectados, conserva en cada una su cantidad y mantiene el contador del icono como total de items. La seleccion es exclusiva, un segundo clic cierra el grupo y cerrar el menu restablece la vista; la etiqueta activa muestra `|` y un basurero rojo que reutiliza el modal de descarte masivo. Los items filtrados conservan nombre, presentacion, stock actual/minimo e `Ir al stock`, sin descarte individual. El menu se amplia en escritorio y usa desplazamiento horizontal cuando las etiquetas no caben.
- Compatibilidad y seguridad: `AlertaStockBulkActionVm` expone el origen estable para enlazar etiqueta, color, listado y formulario existentes. No se modificaron consultas, persistencia, semantica de reactivacion, rutas ni permisos; los POST mantienen CSRF y solo ADMIN puede confirmar, mientras otros usuarios reciben el modal restringido. No fue necesario cambiar `app.css`, `app.js` ni `staticVersion`.
- Verificacion: `InventarioHijoAlertasTest` cubre el contrato del origen y la estructura compacta del topbar (4 pruebas, 0 fallos); compilacion por hito y final con `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-08-03 - Farmacia: copia corregida de venta #376 sin LIXONE SYNDENT
- Objetivo: duplicar en produccion la venta publica `#376` del `2026-08-02 11:37:53.125284`, conservando fecha/hora, cliente, NIT, caja y pago en efectivo, pero excluyendo unicamente `LIXONE SYNDENT`.
- Cambio: el script transaccional e idempotente `ops/sql/correccion_venta_farmacia_376_2026-08-02.sql` creo la venta `#380` por `Q545.00` con cuatro detalles (`CLAVUDEL BID`, `ARDIX`, `FERKEL F-800` y `NEOCURE`), pago unico `EFECTIVO` por `Q545.00`, descuento de una unidad en cada medicamento duplicado y suma de `Q545.00` a `caja_farmacia.id=116`. La venta original `#376` quedo intacta.
- Seguridad: se bloquearon venta, caja e inventario dentro de una sola transaccion; se validaron clinica, caja, timestamp, cinco detalles originales, linea exacta excluida, pago, total, inventario publico/activo, stock e inexistencia previa de la copia mediante llave de idempotencia. El gate `codex-security:security-scan` no esta instalado ni disponible en esta sesion; la revision manual no encontro exposicion de secretos ni escrituras fuera de la clinica 1 y aborta todo ante cualquier precondicion fallida.
- Verificacion: PostgreSQL confirma venta `#380`, misma fecha/hora y NIT, cuatro detalles que suman `Q545.00`, cero lineas `LIXONE SYNDENT`, un pago por `Q545.00`, stock final `CLAVUDEL BID=11`, `ARDIX=4`, `FERKEL F-800=0`, `NEOCURE=4`, `LIXONE SYNDENT=17` sin cambio y efectivo de caja 116 en `Q2445.00`.

### 2026-07-30 - GM/Emergencia: correlativos permanentes y edición por permiso de módulo
- Objetivo: ordenar las tarjetas con correlativos independientes y permitir crear/editar su configuración a todo usuario autorizado para Gastos Médicos o Emergencia, manteniendo la eliminación exclusiva de ADMIN.
- Datos y compatibilidad: los payloads JSON incorporan `numeroHabitacion` y `aliasHabitacion`; al cargar por primera vez se normalizan idempotentemente las habitaciones existentes según su orden visual. Gastos Médicos usa `Habitación No.N` y Emergencia `Emergencia No.N`, con sufijo opcional ` - Alias`. Cada serie avanza desde su máximo, no renumera ni reutiliza huecos, y la creación sincronizada evita duplicados concurrentes dentro de la instancia. No hubo DDL ni reescritura de históricos cerrados.
- Seguridad: GET/POST de creación y edición exigen `ROLE_ADMIN` o la autoridad exacta `MOD_GASTOS_MEDICOS`/`MOD_EMERGENCIA_247`; los POST de eliminación se interceptan antes con `ROLE_ADMIN`. El controlador ignora intentos de usuarios operativos de cambiar `mostrarBotonEliminarEnLista`, por lo que solo ADMIN habilita y ejecuta la X. Emergencia incorpora una ruta base explícita para que la X elimine una habitación disponible en vez de invocar la limpieza de cuenta. Se conserva CSRF. El gate `codex-security:security-scan` no está instalado ni disponible; se revisaron manualmente precedencia de matchers, acceso cruzado, POST directo, CSRF y manipulación de parámetros, sin hallazgos plausibles.
- Interfaz: Nueva/Editar quedan visibles para usuarios del módulo y recuperan el formulario simple anterior con un único campo `Nombre`, cuyo valor se agrega al correlativo sin permitir modificar el número; ADMIN conserva además el interruptor de la X. Se retiró el orden manual de Emergencia. La X se oculta totalmente a no ADMIN y las acciones se apilan como Eliminar, Editar, Trasladar cuenta y Agregar nota; la columna flota sobre el contenido en la esquina superior derecha para no aumentar el encabezado ni el tamaño de las tarjetas. En Emergencia el encamamiento conserva su flujo y adopta el tooltip `Trasladar cuenta`.
- Verificación: `HabitacionCorrelativoServiceTest`, `GmHabitacionTrasladoServiceTest` y `SecurityConfigApiAuthorizationTest` pasan; `git diff --check` sin errores y compilación por hito OK. La suite completa ejecutó 67 pruebas: conserva 4 fallos preexistentes ajenos al cambio (2 expectativas antiguas de duplicados y 2 contextos H2 por SQL PostgreSQL parcial).

### 2026-07-29 - Gastos Medicos: traslado completo entre habitaciones
- Objetivo: permitir trasladar una cuenta activa completa hacia una habitacion disponible sin cerrar la cuenta, alterar inventarios ni intervenir el modulo de Emergencia.
- Backend: `GmHabitacionService` valida origen ocupado y destino disponible dentro de una operacion sincronizada y transaccional; conserva el snapshot completo, UUID, notas, fechas, farmacia, insumos, laboratorios, honorarios y totales, mantiene la identidad/configuracion del destino, limpia el origen sin devolver stock y restaura ambos snapshots en memoria ante un fallo. Los procedimientos futuros asociados cambian al destino, mientras los historicos conservan su habitacion.
- Interfaz y sesion: la lista agrega entre Nota y Editar un boton circular de cama verde; el modal centrado con blur explica el alcance, lista solo destinos disponibles y solicita una segunda confirmacion. Tras confirmar regresa a la lista y mueve pagos parciales, resumen pendiente e idempotencia de la sesion activa al nuevo ID de habitacion.
- Seguridad y auditoria: el POST conserva CSRF y hereda `ROLE_ADMIN` o `MOD_GASTOS_MEDICOS`; el servidor revalida ambos estados para evitar destinos obsoletos y registra `TRASLADAR_CUENTA` sin copiar datos clinicos al detalle de auditoria. El gate automatizado `codex-security:security-scan` no esta instalado ni disponible en esta sesion, por lo que se realizo revision manual de permisos, CSRF, concurrencia, rollback y exposicion de datos.
- Verificacion: `GmHabitacionTrasladoServiceTest` cubre traslado completo, preservacion de identidad/configuracion, liberacion del origen, continuidad de fechas/UUID, ausencia de movimientos de inventario, procedimiento futuro y rechazo de destino ocupado; `SecurityConfigApiAuthorizationTest` confirma acceso con `MOD_GASTOS_MEDICOS`, rechazo sin permiso y CSRF obligatorio; JavaScript de `lista.html` valido y `git diff --check` sin errores. Compilacion final: `./mvnw.cmd -q -DskipTests compile`.

### 2026-07-26 - Usuarios: diagnostico visible al guardar permisos y roles
- Objetivo: corregir la recarga aparente del formulario cuando una validacion de permisos impide guardar cambios de rol, modulos o submodulos.
- Diagnostico confirmado: la base dev mostro que `JOCASTAN` conservaba solo `FARMACIA`. Los intentos reales quedaron registrados repetidamente como `SEGURIDAD / ACCESO_DENEGADO / /usuarios/6 [CSRF]`, incluido el ultimo a las 19:10:43. El manejador CSRF redirigia al `Referer`, explicando la recarga silenciosa sin entrada al controlador ni persistencia. La prueba HTTP previa no tenia activa la cadena completa de filtros y por eso no reproducia el rechazo.
- Causa y cambio: el token CSRF estaba dentro del cuerpo `multipart/form-data` usado por la foto; el filtro de seguridad intentaba validarlo antes de que Spring resolviera el multipart. `UsuarioMultipartSecurityConfig` registra un `MultipartFilter` limitado a `/usuarios/*` antes de la cadena de seguridad, permitiendo validar el token sin desactivar CSRF ni relajar permisos. La primera prueba real posterior descubrio un segundo limite de Tomcat: `FileCountLimitExceededException: attachment`, porque los datos, permisos y submodulos superaban el maximo predeterminado de partes. Se fija `server.tomcat.max-part-count=100`, manteniendo intactos los limites de tamano de archivo y peticion. `GET /usuarios/{id}` redirige ahora al formulario de edicion en lugar de producir 405 al recargar una URL de actualizacion.
- Persistencia jerarquica: el primer guardado real de `Inventario General / Enfermeria` llego hasta PostgreSQL y revelo que `usuario_modulos_modulo_check` solo admitia los 8 modulos historicos. Se agrega `UsuarioModuloConstraintMigration`, que verifica todos los valores actuales de `ModuloSistema` y solo recompone atomicamente la restriccion cuando falta alguno; asi futuros submodulos no dependen de una lista SQL manual separada ni se ejecuta DDL innecesario en cada arranque.
- Seguridad: `/usuarios/**` continua exclusivo de `ROLE_ADMIN`; no se conceden accesos, no se relajan jerarquias y `Inventario General` sigue exigiendo al menos un submodulo. El gate automatizado `codex-security:security-scan` no esta instalado ni disponible en esta sesion, por lo que se realizo revision manual de `SecurityConfig`, CSRF, auditoria y persistencia.
- Verificacion: consulta de auditoria CSRF y trazas multipart/constraint (causas confirmadas); prueba de orden y alcance del filtro multipart (OK); prueba de migracion confirma todos los valores del enum (OK); render Thymeleaf y redireccion segura de `GET /usuarios/{id}` (OK); prueba HTTP exacta de `JOCASTAN` con permisos jerarquicos (OK); conjunto critico de Usuarios/Seguridad (OK); y `./mvnw.cmd -q -DskipTests compile` (OK). La suite general ejecuto 62 pruebas: 58 OK y 4 fallos preexistentes ajenos a Usuarios (2 expectativas antiguas de duplicados GM/Emergencia y 2 contextos H2 por indice parcial PostgreSQL). PostgreSQL confirma la restriccion con los 37 modulos actuales y que el intento fallido no dejo permisos parciales. La instancia corregida PID 27876 usa perfil `dev` y Tomcat escucha en 10000.

### 2026-07-24 - Farmacia General: corrección de arranque del esquema productivo
- Objetivo: corregir el despliegue que abortaba al inicializar `schema-prod.sql` con `PSQLException: Unterminated dollar quote`.
- Causa y cambio: el inicializador SQL de Spring separaba por `;` el bloque PostgreSQL `DO $$` agregado para las restricciones de requerimientos. Se retira únicamente ese bloque del script productivo; tablas e índices permanecen idempotentes y `InventarioRequerimientoMigration` conserva la creación condicional de las tres restricciones después del arranque.
- Seguridad: la corrección no elimina validaciones persistentes ni cambia datos; permite que la migración Java aplique las restricciones faltantes incluso si el intento fallido ya creó tablas o índices. El gate automatizado `codex-security:security-scan` continúa sin estar instalado ni disponible en esta sesión.
- Verificación: `schema-prod.sql` queda sin bloques `DO $$`, `git diff --check` (OK) y `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-07-23 - Farmacia General: requerimientos agrupados hacia inventarios hijos
- Objetivo: enviar varios medicamentos en una sola operación atómica hacia Enfermería, Sala de Operaciones, Uso de Paciente Interno o Carrito Rojo, compartiendo destino y persona encargada, sin modificar el flujo individual `Enviar`.
- Persistencia y backend: se agregan cabecera y líneas de `InventarioRequerimiento`, numeración global por ID, snapshots, total, llave de idempotencia única, restricciones e índices; el servicio consolida duplicados, bloquea padres por ID ascendente, valida clínica/stock/cantidades y mueve todas las líneas dentro de una sola transacción. El historial combina envíos individuales y requerimientos, y el resumen queda aislado por la clínica autenticada.
- Interfaz: `Nuevo Requerimiento` aparece bajo `Nuevo registro` en amarillo oscuro; el modal responsivo permite buscar, agregar, editar y quitar medicamentos, revisar el resumen, regresar sin perder el borrador y confirmar una sola vez. El historial muestra `Requerimiento #N`, `VARIOS`, el total y un modal con blur que cierra por botón, `Escape` o backdrop.
- Seguridad: las nuevas rutas heredan `ROLE_ADMIN` o `MOD_INV_FARMACIA_INTERNA`, conservan CSRF y validan la clínica en servidor; se revisaron aislamiento, construcción DOM con `textContent`, idempotencia y bloqueo pesimista. El gate obligatorio `codex-security:security-scan` no estuvo instalado ni disponible en esta sesión, por lo que su evidencia automatizada queda bloqueada.
- Verificación: `./mvnw.cmd -q "-Dtest=InventarioRequerimientoServiceTest,InventarioRequerimientoConcurrencyTest,InventarioPadreHijoServiceEnvioHistorialTest,InventarioFisicoHijoServiceConcurrencyTest,MedicamentoControllerEnfermeriaSupportTest" test` (OK), validación sintáctica del JavaScript de ambas plantillas (OK), comprobación UTF-8/mojibake (OK) y `./mvnw.cmd -q -DskipTests compile` (OK). La suite completa conserva 4 fallos ajenos al cambio: 2 expectativas antiguas de `HabitacionesDuplicadoConfirmacionControllerTest` y 2 contextos H2 por un índice parcial PostgreSQL preexistente. La aplicación inició en 8080, pero la contraseña almacenada del usuario local `admin` no coincide con la semilla configurada, así que no se alteraron credenciales para forzar la revisión visual autenticada.

### 2026-07-23 - Inventarios hijos: bloqueo limpio y sincronización incremental
- Objetivo: eliminar las advertencias `HHH000444` del arranque, conservar la protección contra movimientos simultáneos y evitar reprocesar todos los medicamentos internos en cada despliegue.
- Archivos tocados: repositorios de `Medicamento`, Enfermería, Sala de Operaciones e inventarios físicos hijos; `InventarioFisicoHijoService`, `InventarioPadreHijoService`, `InventarioPadreHijoBootstrapSync`; y pruebas focalizadas de sincronización y concurrencia.
- Decisiones: las consultas `PESSIMISTIC_WRITE` conservan el bloqueo sobre la fila raíz pero ya no combinan `EntityGraph`; la sincronización obtiene primero los IDs ya vinculados y repara únicamente ausencias, recorriendo los padres por ID ascendente para mantener un orden estable de bloqueo. No se modificaron existencias, autenticación, migraciones ni esquema.
- Concurrencia: una prueba JPA con dos transferencias simultáneas de 7 unidades sobre un stock de 10 confirma un solo movimiento exitoso, rechazo del segundo y conservación final `3 + 7 = 10`.
- Seguridad: revisión manual sin hallazgos plausibles; se conservaron los bloqueos pesimistas y las restricciones únicas existentes. El gate automatizado `codex-security:security-scan` no estuvo instalado ni disponible en esta sesión.
- Verificación: `./mvnw.cmd -q "-Dtest=InventarioFisicoHijoServiceTest,InventarioFisicoHijoServiceConcurrencyTest,InventarioPadreHijoServiceEnvioHistorialTest" test` (11 pruebas, 0 fallos) y `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-07-22 - GM/Emergencia: configuración de habitaciones exclusiva para ADMIN
- Objetivo: impedir que usuarios con permiso operativo de GM o Emergencia creen, renombren, editen o eliminen la configuración base de habitaciones.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/resources/templates/gastos-medicos/habitaciones/lista.html`, `src/main/resources/templates/emergencia/lista.html` y `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`.
- Decisiones: las rutas GET de creación/edición y los POST de creación/actualización quedan protegidos explícitamente con `ROLE_ADMIN` antes de las reglas generales de ambos módulos; la eliminación base de GM también queda cubierta; los botones `Nueva habitación` y el lápiz solo se renderizan para ADMIN. El manejo operativo de cuentas conserva los permisos normales del módulo.
- Seguridad: revisión manual del orden de matchers, métodos HTTP, rutas y defensa UI/servidor sin hallazgos plausibles adicionales. El gate automatizado `codex-security:security-scan` no estuvo instalado ni disponible en esta sesión.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK) y `./mvnw.cmd -q -Dtest=SecurityConfigApiAuthorizationTest test` (7 pruebas, 0 fallos).

### 2026-07-22 - GM/Emergencia: columna de día, fecha y hora
- Objetivo: evitar que el nombre del día se parta dentro de la palabra en las filas de medicamentos agregados.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html` y `src/main/resources/templates/emergencia/habitacion.html`.
- Decisión: se modifica únicamente el ancho fijo de `gm-entry-meta`/`gm-farma-hour` de `56px` a `72px`, conservando contenido, tipografía, filas y acciones; así el día ocupa la primera línea, la fecha la segunda y la hora la tercera.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).

### 2026-07-22 - Inventarios físicos hijos: paridad visual con Enfermería
- Objetivo: alinear Uso de Paciente Interno y Carrito Rojo con los flujos visuales comunes de Enfermería, manteniendo existencias, rutas, permisos y movimientos independientes.
- Archivos tocados: `src/main/resources/templates/inventario-fisico-hijo/lista.html`, `src/main/resources/templates/medicamentos/selector.html`, `src/main/resources/templates/medicamentos/enfermeria.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html` y `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: las tarjetas muestran `Inventario físico`; el listado compartido incorpora búsqueda/limpieza, total, separadores, indicador de stock bajo, mínimos inline, importación con zona de carga y modales centrados con blur; la edición pregunta `SI/NO` si debe ajustar también Farmacia General; se omiten acciones administrativas heredadas no comunes.
- Identidad visual final: Uso de Paciente Interno y Carrito Rojo clonan el listado de Enfermería (contenedor de 1280 px, tarjeta global, título de 28 px, buscador, tabla, separadores, stock bajo y acciones compactas); botones e inputs adoptan la escala global de las referencias (`.85rem`, relleno compacto y sin altura mínima forzada), evitando que encabezado y filas crezcan. Se mantienen `Volver` azul marino, plantilla café, importar rojo oscuro, exportar verde, `Agregar desde General` azul marino y `Editar Cantidad` blanco con borde verde. En el selector, Uso de Paciente Interno usa el acceso blanco con borde oscuro de Farmacia al Público y Carrito Rojo el acceso verde oscuro con texto blanco de Sala de Operaciones.
- Responsive: estas dos páginas conservan su adaptación local al viewport y la tabla adopta las mismas proporciones fijas y comportamiento de Enfermería.
- Verificación: `InventarioFisicoHijoServiceTest` (5 pruebas, 0 fallos) de la implementación base y `./mvnw.cmd -q -DskipTests compile` (OK) después del ajuste final de escala; por indicación del usuario no se ejecutó una nueva comprobación visual.

### 2026-07-10 - Usuarios: guardado de permisos con modulo inicial deshabilitado
- Objetivo: corregir la recarga aparente sin guardado al editar accesos de usuarios, especialmente perfiles de Enfermeria con permisos jerarquicos de Inventario.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/UsuarioController.java`, `src/main/resources/templates/usuarios/form.html`, `src/test/java/com/medident/medident/controllers/UsuarioControllerPermisosJerarquicosTest.java`.
- Decisiones: la UI deshabilita opciones de inicio no habilitadas y vuelve a Inicio cuando se apaga el modulo seleccionado; el servidor normaliza el mismo estado antes de validar y persiste, manteniendo el rechazo de submodulos y de Administracion de Usuarios como modulo inicial.
- Verificacion: `./mvnw.cmd "-Dtest=UsuarioControllerPermisosJerarquicosTest" test` (5 pruebas, 0 fallos); `./mvnw.cmd -q -DskipTests compile` (OK).
- Seguridad: revision acotada del flujo confirma que la correccion no concede modulos ni omite las validaciones de jerarquia; solo elimina una referencia de inicio que ya no tiene permiso.

Bitacora activa corta (10-14 dias).
Historico mensual: `docs/bitacora-archivo/`.

### 2026-06-28 - Farmacia Interna: envios a inventarios hijos con historial operativo
- Objetivo: permitir que `Farmacia de Uso Interno` envie stock directamente a `Enfermeria` o `Sala de Operaciones`, dejando trazabilidad visible desde un historial separado.
- Archivos tocados: `src/main/java/com/medident/medident/model/HistorialEnvioInventario.java`, `src/main/java/com/medident/medident/model/HistorialEnvioInventarioDestino.java`, `src/main/java/com/medident/medident/repositories/HistorialEnvioInventarioRepository.java`, `src/main/java/com/medident/medident/services/InventarioPadreHijoService.java`, `src/main/java/com/medident/medident/controllers/MedicamentoController.java`, `src/main/java/com/medident/medident/config/HistorialEnvioInventarioMigration.java`, `src/main/resources/db/prod/schema-prod.sql`, `src/main/resources/db/local/schema-dev.sql`, `src/main/resources/templates/medicamentos/interna.html`, `src/main/resources/templates/medicamentos/interna-historial.html`, `src/test/java/com/medident/medident/services/InventarioPadreHijoServiceEnvioHistorialTest.java`.
- Decisiones: se reutiliza el modelo padre-hijo existente en `InventarioPadreHijoService` y se agrega un metodo orquestador `enviarDesdeInterna(...)` que valida cantidad/destino/recibe, mueve stock al inventario hijo correcto y guarda un snapshot persistente del envio con clinica, medicamento padre, destino, receptor, usuario y fecha; la tabla principal de interna oculta visualmente `Proveedor`, compacta `Stock`/`Minimo`, renombra `Agregar Items` a `Agregar`, cambia `Editar` a lapiz y agrega boton `Enviar` en verde oscuro; se agrega pantalla separada `Historial` ordenada por `fechaEnvio desc, id desc`.
- Persistencia: se crea tabla `historial_envio_inventario` con migracion Java idempotente y reflejo en `schema-prod.sql` + `schema-dev.sql`, usando constraint para destinos `ENFERMERIA` / `SALA_OPERACIONES`.
- Verificacion: `./mvnw.cmd -q -Dtest=InventarioPadreHijoServiceEnvioHistorialTest test` (OK) y `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en navegador el modal `Enviar`, la navegacion al `Historial` y el ajuste visual final de la fila de acciones en resoluciones intermedias; el gate `codex-security` queda pendiente de ejecucion interactiva en esta sesion.

### 2026-06-28 - GM/Emergencia: nota visible abre modal editable y eliminable
- Objetivo: evitar que al hacer click sobre la nota visible de la tarjeta se abra la cuenta; en su lugar la nota debe expandirse al centro con blur, permitir edicion y permitir eliminacion sin depender solo de la `x`.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/lista.html`, `src/main/resources/templates/emergencia/lista.html`.
- Decisiones: la nota tipo post-it pasa a comportarse como disparador accesible (`click`, `Enter`, `Espacio`) del mismo modal de nota ya existente; se conservan la `x` pequena y el boton de lapiz; el modal ahora muestra `Eliminar nota` solo cuando ya existe contenido; y `Escape` tambien cierra modal de nota y modal de eliminacion en ambos modulos.
- Verificacion: `./mvnw.cmd -q -DskipTests compile`.
- Pendientes: validacion manual en UI de click sobre nota, click fuera, `Escape`, edicion, eliminacion desde modal y no-regresion de navegacion normal de la tarjeta.

### 2026-06-27 - Usuarios: limpieza UTF-8 y correccion visual de permisos jerarquicos
- Objetivo: corregir la regresion del formulario de usuarios donde reaparecio mojibake, se duplicaban los modulos padre y la asignacion de permisos no respetaba bien el rol `ADMIN`.
- Archivos tocados: `src/main/resources/templates/usuarios/form.html`.
- Decisiones: se regraba el bloque visible del formulario en UTF-8 correcto; la seccion de permisos queda con una sola implementacion generica (sin restos del flujo viejo de Inventario); los modulos padre vuelven a renderizarse como tarjetas en matriz de 5 columnas; los paneles de submodulos solo se muestran cuando el padre esta activo; y toda la seccion de asignacion se oculta cuando el rol seleccionado es `ADMIN`.
- Verificacion: `powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\encoding\check-html-mojibake.ps1` y `if (Test-Path 'target') { Remove-Item -LiteralPath 'target' -Recurse -Force -ErrorAction Stop }; ./mvnw.cmd -q -DskipTests compile`.
- Pendientes: validacion manual del formulario `/usuarios/{id}/editar` confirmando matriz 5xN, aparicion/desaparicion de submodulos por padre y ocultacion inmediata al cambiar a `ADMIN`.

### 2026-06-26 - Usuarios/Seguridad: permisos jerarquicos por modulos y submodulos
- Objetivo: permitir que administracion habilite primero el modulo padre y, cuando aplique, seleccione de forma independiente los submodulos internos visibles para cada usuario.
- Archivos tocados: `src/main/java/com/medident/medident/model/ModuloSistema.java`, `src/main/java/com/medident/medident/controllers/UsuarioController.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/resources/templates/usuarios/form.html`, `src/main/resources/templates/contabilidad/index.html`, `src/main/resources/templates/general/index.html`, `src/main/resources/templates/certificaciones/lista.html`, y pruebas focalizadas de modelo/controlador/seguridad.
- Decisiones: `ModuloSistema` ahora modela jerarquia reusable (padres, hijos y submodulos requeridos); `Inventario General` sigue exigiendo al menos 1 submodulo, mientras `Contabilidad`, `Certificaciones` y `General` pueden abrir solo portada; `Recetas`, `Clinicas` y `Proveedores` pasan a colgar de sus padres; el formulario de usuarios mantiene tarjetas para modulos y muestra switches elegantes por grupo de submodulos; `SecurityConfig` separa portada de rutas internas para exigir authority exacta por submodulo.
- Verificacion: `./mvnw.cmd -q "-Dtest=ModuloSistemaHierarchyTest,UsuarioControllerPermisosJerarquicosTest,SecurityConfigApiAuthorizationTest" test` (OK) y `if (Test-Path 'target') { Remove-Item -LiteralPath 'target' -Recurse -Force -ErrorAction Stop }; ./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar manualmente en UI la seleccion/deseleccion de padres con hijos, la visibilidad de tarjetas bloqueadas en `Contabilidad`, `General` y `Certificaciones`, y continuar/cerrar el scan iniciado en Codex Security (`scanId 2b658841-e12a-43b2-9a88-eb0583ccaa15`).



### 2026-07-21 - Inventario General: Uso de Paciente Interno y Carrito Rojo
- Objetivo: incorporar dos inventarios físicos hijos de Farmacia General con el mismo ciclo operativo de Enfermería y Sala de Operaciones.
- Base de datos: se aplicó en Supabase la migración aditiva `add_inventarios_fisicos_hijos`; crea `inventario_fisico_hijo_items`, restricciones no negativas, unicidad clínica+padre+tipo, índices, RLS sin acceso Data API para `anon/authenticated`, backfill idempotente de dos filas por medicamento interno y ampliación del destino histórico.
- Backend: se agregaron entidad, enum, repositorio, servicio compartido, páginas y API con alcance por clínica; transferencias, devoluciones, ajuste físico/con padre, mínimos, plantilla, importación Agregar/Sustituir, errores y exportación Excel; altas/bajas del padre sincronizan ambos hijos.
- Seguridad e interfaz: permisos independientes `INV_USO_PACIENTE_INTERNO` y `INV_CARRITO_ROJO` (ADMIN inicial), rutas protegidas, seis tarjetas en Inventario General y renombre visible de la farmacia padre a `Farmacia General` conservando `INTERNA` y rutas internas.
- Cuentas y reportes: GM/Emergencia permiten consumir, incrementar, disminuir, eliminar parcial/total y devolver al limpiar/restaurar; el origen queda en JSON histórico y el Reporte de Insumos y Farmacia traduce `INTERNA` como `FARMACIA GENERAL` e incluye ambos orígenes nuevos.
- Etiquetas: Uso de Paciente Interno usa fondo turquesa claro, borde turquesa y texto turquesa oscuro; Carrito Rojo usa fondo rojo claro, borde rojo y texto rojo oscuro; ambas muestran siempre el nombre.
- Alertas: permanecen inactivas hasta la primera entrada y después participan en alertas individuales/masivas cuando `stock <= mínimo`; el topbar solo consulta cada inventario nuevo para ADMIN o usuarios con su permiso específico.
- Seguridad: movimientos con bloqueo pesimista y clínica autenticada, remitente vinculado a la clínica, importación acotada/transaccional con deltas bajo bloqueo, búsquedas de pacientes GM/Emergencia por clínica y selectores DOM construidos con `textContent` para impedir XSS almacenado.
- Verificación: migración remota verificada con 238 filas por tipo, stock cero, alertas inactivas y RLS habilitado; compilación final, compilación de pruebas y pruebas dirigidas de transferencia, importación Agregar/Sustituir, historial y restauración finalizaron correctamente. La verificación visual automática quedó limitada porque el perfil `dev` no abrió el puerto 8080 dentro de la ventana acotada.
### 2026-06-26 - GM/Emergencia: lapiz inline para cantidad de insumos
- Objetivo: agilizar la edicion de cantidades en `Hospitalizacion e insumos` sin cambiar el diseno actual de la cuenta del paciente.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega un boton de lapiz en `Acciones` a la izquierda de `Eliminar`; al activarlo la cantidad entra en modo edicion inline con `input` pequeno, autofocus y guardado por `Enter` o `blur`; `Escape`, valores invalidos o cantidad sin cambios cancelan sin request; el endpoint existente `.../hospitalizacion-insumos/{itemId}/cantidad` ahora acepta `cantidad` absoluta ademas de `delta` y mantiene la auditoria usando el before/after real.
- Verificacion: compilacion `./mvnw.cmd -q -DskipTests compile` y validacion manual prevista para `Enter`, `click afuera`, `Escape`, no-op, invalidos y regresion de `+/-` y `Eliminar`.
- Pendientes: validar manualmente en UI de ambos modulos la edicion de `1 -> 5`, `5 -> 2`, cancelacion con `Escape` y recalculo visual del total tras cada redirect.

### 2026-06-26 - GM/Emergencia: tooltip en boton de nota importante
- Objetivo: alinear el boton de nota importante de las tarjetas con el patron visible de ayuda por hover que ya usa `Editar habitacion`.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/lista.html`, `src/main/resources/templates/emergencia/lista.html`.
- Decisiones: se agrega `title` y `aria-label` con texto `Agregar nota` en el boton circular de nota importante de ambos listados, sin modificar estilos, posicion ni JS.
- Verificacion: revision estatica del markup y validacion manual prevista del hover en listas de GM y Emergencia.
- Pendientes: confirmar visualmente en UI que el miniletrero aparece al pasar el puntero sobre el icono de nota.

### 2026-06-28 - GM/Emergencia: lapiz inline para cantidad de laboratorios
- Objetivo: extender a `Laboratorios` la edicion rapida de cantidad para evitar entrar a flujos mas lentos cuando solo cambia el numero de unidades.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega lapiz inline en la columna `CANT` de Laboratorios, con input pequeno, autofocus y guardado por `Enter` o `blur`; `Escape`, valores invalidos o cantidad sin cambios cancelan sin request; ambos controllers incorporan `POST .../laboratorios/{itemId}/cantidad` con soporte `cantidad|delta`, validacion `>= 1` y auditoria `AJUSTAR_CANTIDAD_LABORATORIO`.
- Verificacion: compilacion `./mvnw.cmd -q -DskipTests compile` y validacion manual prevista en GM/Emergencia para `1 -> 5`, `5 -> 2`, `Escape`, no-op e invalidos.
- Pendientes: confirmar visualmente en UI la edicion inline de laboratorios y que el total se recalcula correctamente tras cada redirect.

### 2026-06-28 - GM/Emergencia: hotfix visual en edicion inline de laboratorios
- Objetivo: corregir el caso en que al presionar el lapiz de `Laboratorios` desaparecia la cantidad y el input no llegaba a mostrarse.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega la regla CSS faltante para que `gm-qty-inline-input` pase a `display:block` cuando el editor inline de laboratorio entra en estado `is-editing`.
- Verificacion: compilacion `./mvnw.cmd -q -DskipTests compile` y validacion manual prevista del lapiz en GM/Emergencia.
- Pendientes: confirmar en UI que al pulsar el lapiz ahora aparece el input con la cantidad actual y permite editar/guardar.

### 2026-06-16 - Farmacia: correccion operativa de venta publica #249
- Objetivo: reconstruir la venta publica correcta del `2026-06-15 17:28:41.386910` excluyendo `ARDIX`, para permitir anular despues desde la UI la venta equivocada sin desajustar caja ni stock.
- Archivos tocados: `ops/sql/correccion_venta_farmacia_249_2026-06-15.sql`.
- Decisiones: se deja script SQL transaccional con precondiciones sobre venta/caja/pago/detalle, se clona la venta `#249` a nueva venta `#250` con mismo `clinica_id`, `caja_id`, fecha/hora y pago `EFECTIVO`, total corregido `Q 1055.00`, 6 detalles sin `ARDIX`, descuento adicional de stock en los 6 medicamentos validos y suma de `Q 1055.00` a `caja_farmacia.total_efectivo`.
- Verificacion: consulta directa a PostgreSQL valida nueva `venta_farmacia.id=250`, 6 detalles sin `ARDIX`, `venta_farmacia_pago_detalle` en efectivo por `Q 1055.00`, stock actualizado (`DELTAFEN 18`, `KRONA C 5`, `KRONA ZINC 3`, `LIXONE SYNDENT 10`, `SITABET M 0`, `SULTADEL TABLETAS 26`) y `caja_farmacia.id=71` con `total_efectivo=3475.00`.
- Pendientes: anular manualmente desde el sistema la venta incorrecta `#249` para devolver `ARDIX` a stock, restar `Q 1155.00` de caja y dejar el neto correcto del dia.

### 2026-06-12 - Contabilidad/Gastos Internos: hotfix de paginacion en reporte
- Objetivo: eliminar el error interno inesperado al cambiar de pagina en `Reporte de Gastos Internos`.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`.
- Decisiones: `buildReporteGastosInternosPageQuerySuffix(...)` ahora devuelve el sufijo con `&` inicial para que el mini paginador genere URLs validas (`...&size=25&mesNumero=6&anio=2026`) y no concatene `size` con `mesNumero`.
- Verificación: revisión del log productivo (`MethodArgumentTypeMismatchException` por `size=25mesNumero=6`) y compilación `./mvnw.cmd -q -DskipTests compile`.
- Pendientes: validar manualmente en producción el cambio de página del reporte con y sin filtros de tabla activos.

### 2026-06-04 - Farmacia: idempotencia de cobros y contraseña ADMIN
- Objetivo: prevenir nuevas ventas duplicadas en historial financiero de Farmacia y permitir que cualquier usuario con rol ADMIN autorice acciones sensibles con su propia contraseña.
- Archivos tocados: `FarmaciaAtencionController`, `VentaFarmacia`, `VentaFarmaciaRepository`, `schema-prod.sql`, templates de Farmacia e Historial financiero, y prueba focalizada de controlador.
- Decisiones: `/farmacia/venta/cobrar` acepta `idempotencyKey`, guarda la llave en `venta_farmacia`, consulta ventas existentes por clínica+llave antes de descontar stock/caja y serializa cobros por instancia; producción agrega columna nullable e índice único parcial; eliminación/cierre/cuentas bancarias validan rol ADMIN activo y contraseña del usuario autenticado, manteniendo el parámetro interno `pin` para compatibilidad.
- Verificación: `./mvnw.cmd -q -Dtest=FarmaciaAtencionControllerIdempotenciaAdminTest test` (OK) y `./mvnw.cmd -q -DskipTests compile` (OK; reintento fuera de sandbox por `AccessDeniedException` al copiar recursos en `target/classes`).
- Pendientes: validar manualmente doble click/reintento de cobro, eliminación con distintos usuarios ADMIN y rechazo de usuario no ADMIN en ambiente con datos reales.

### 2026-05-22 - Pacientes/Nuevo: date picker con salto por año en Fecha de nacimiento
- Objetivo: mejorar la usabilidad de selección de fecha de nacimiento para evitar avanzar mes por mes cuando se requiere cambiar años lejanos.
- Archivos tocados: `src/main/resources/templates/pacientes/nuevo.html`, `src/main/resources/static/js/app.js`, `src/main/resources/templates/layout/page.html`.
- Decisiones: en el calendario de `Fecha nacimiento` se agregan botones `«` y `»` para navegar por año (además de `<` y `>` por mes); `app.js` incorpora soporte genérico para `data-md-nav-year`; se sube `staticVersion` a `medident-static-v19` para forzar recarga de JS en cliente.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validación manual en `/pacientes/nuevo` confirmando navegación rápida por año y selección final de fecha.

### 2026-05-22 - Inventarios hijos: filtros por clínica + sincronización en tiempo real desde Uso Interno
- Objetivo: eliminar duplicados/arrastre de ítems fuera del inventario actual en APIs de hijos y asegurar espejo inmediato cuando se crea/edita/elimina un maestro en `Uso Interno` sin depender del arranque.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaApiController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesApiController.java`, `src/main/java/com/medident/medident/controllers/MedicamentoController.java`, `src/main/java/com/medident/medident/services/InventarioPadreHijoService.java`, `src/main/java/com/medident/medident/repositories/InventarioEnfermeriaItemRepository.java`, `src/main/java/com/medident/medident/repositories/InventarioSalaOperacionesRepository.java`.
- Decisiones: APIs de Enfermería/Sala ahora resuelven `clinicaId` del usuario autenticado y listan/buscan solo registros vinculados a la clínica; el servicio padre-hijo deja de buscar por `parentMedicamentoId` global en Sala y usa lookup por clínica; se agregan métodos `sincronizarDesdeMaestroInterno` y `eliminarEspejosDeMaestroInterno`; `MedicamentoController` invoca sincronización en altas/ediciones/importaciones de `INTERNA` y limpieza de espejos al eliminar o mover fuera de `INTERNA`.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar manualmente en UI/API de Habitaciones y Emergencia que ya no aparecen items fuera de clínica y que crear/editar/eliminar en `Uso Interno` refleja de inmediato en Enfermería/Sala.

### 2026-05-20 - Pacientes/Historial clinico: incluir cobros cerrados con pacienteId inconsistente
- Objetivo: corregir el caso donde una cuenta cerrada aparece en historial financiero, pero no en historial clinico del paciente.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/PacienteController.java`.
- Decisiones: en `/pacientes/{id}/historial`, el fallback de `CobroCuentaHospitalaria` deja de limitarse a `pacienteId == null` y ahora acepta cobros cuyo `pacienteId` no coincide con el paciente actual, siempre que el match por DPI/nombre sea positivo; se mantiene deduplicacion por `id` de cobro.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar manualmente con el expediente de Juan Barrera Zarat que el cierre visible en historial financiero ya aparezca en historial clinico.

### 2026-05-18 - Usuarios: limite de creacion sube de 15 a 20
- Objetivo: permitir crear usuarios adicionales sin bloquear el alta al alcanzar 15 registros.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/UsuarioController.java`.
- Decisiones: se actualiza `MAX_USUARIOS` de `15L` a `20L` y se alinea el mensaje de validacion en formulario para mostrar el nuevo limite.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar manualmente en `/usuarios/nuevo` que el bloqueo ocurra al intentar crear el usuario 21.

### 2026-05-14 - Inventarios: alerta visual en Enfermeria y edicion masiva de minimos en Interna/Publico
- Objetivo: replicar en Enfermeria el indicador visual de stock bajo y habilitar en Inventario de Uso Interno/Farmacia al Publico la edicion masiva de `Minimo` desde lapiz en encabezado.
- Archivos tocados: `src/main/resources/templates/medicamentos/enfermeria.html`, `src/main/resources/templates/medicamentos/interna.html`, `src/main/resources/templates/medicamentos/publico.html`, `src/main/java/com/medident/medident/controllers/MedicamentoController.java`.
- Decisiones: Enfermeria agrega `low-stock-row` + badge `Bajo` cuando `stockEnfermeria < stockMinimo`; Interna/Publico agregan lapiz en columna `Minimo`, inputs por fila y cierre de edicion por `Enter`, `Esc` o click fuera; se agrega endpoint `POST /medicamentos/actualizar-minimos` para guardar en lote por `tipoFarmacia` (`INTERNA`/`PUBLICO`).
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validacion manual UX en Interna/Publico para confirmar guardado en lote y refresco visual por stock bajo.

### 2026-05-14 - Inventarios hijos: columna Minimo y edicion masiva con lapiz
- Objetivo: agregar columna `Minimo` en Enfermeria y habilitar edicion masiva de minimos en Enfermeria/Sala desde icono de lapiz en encabezado.
- Archivos tocados: `src/main/resources/templates/medicamentos/enfermeria.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`.
- Decisiones: en ambos listados se agrega lapiz junto a `Minimo` que activa inputs en todas las filas; al presionar `Enter`, `Esc` o click fuera se finaliza y se envian cambios por formulario a nuevos endpoints `POST /medicamentos/enfermeria/actualizar-minimos` y `POST /inventario/sala-operaciones/actualizar-minimos`; valores negativos se normalizan a `0`.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validacion manual de UX (foco inicial, cierre por eventos y persistencia de minimos) en ambos inventarios.

### 2026-05-14 - Inventarios hijos: Editar Cantidad con confirmacion opcional hacia Uso Interno
- Objetivo: mantener `Agregar desde Uso Interno` sin cambios y agregar en `Editar Cantidad` una confirmacion `SI/NO` para decidir si el ajuste tambien afecta el inventario padre (Uso Interno).
- Archivos tocados: `src/main/resources/templates/medicamentos/enfermeria.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`.
- Decisiones: se renombran acciones a `Agregar desde Uso Interno` y `Editar Cantidad`; al editar, si el nuevo stock sube o baja se abre modal centrado con blur y pregunta contextual (`+N descontar` / `-N devolver`) con botones rectangulares `SI` (rojo oscuro) y `NO` (azul marino); `SI` envia `ajustarUsoInterno=true` y ejecuta movimiento/devolucion contra padre, `NO` guarda solo el inventario hijo.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validacion manual en UI de ambos flujos (`SI` y `NO`) en Enfermeria y Sala para confirmar mensajes y saldo final esperado.

### 2026-05-13 - Inventarios padre-hijo: Uso Interno maestro, hijos restringidos y sincronizacion inicial de faltantes
- Objetivo: consolidar `Uso Interno` como inventario padre editable completo y restringir `Enfermeria`/`Sala de Operaciones` a manejo de cantidades (editar/agregar), con misma vista operativa en ambos hijos.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/java/com/medident/medident/services/InventarioPadreHijoService.java`, `src/main/java/com/medident/medident/config/InventarioPadreHijoBootstrapSync.java`, `src/main/resources/templates/medicamentos/enfermeria.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`.
- Decisiones: en hijos se bloquea creacion/eliminacion manual (incluye duplicados y borrado completo) y se mantiene solo `Agregar mas` + edicion de cantidad; en Sala se agrega endpoint `POST /inventario/sala-operaciones/actualizar-stock/{id}` para editar solo stock; se agrega sincronizacion idempotente al arranque que recorre padres `TipoFarmacia.INTERNA` y crea vinculos faltantes en ambos hijos con stock hijo en `0` sin alterar stock existente.
- UI: se dejan solo 4 botones superiores alineados a la derecha (`Volver`, `Descargar plantilla`, `Importar plantilla`, `Exportar a Excel`) con colores solicitados; se quitan columnas `Proveedor` y `Precio`; se elimina accion `Eliminar`; se ensancha columna `Nombre`; se centra contenido y encabezados.
- Verificacion: `mvn -q -DskipTests compile` (OK). Nota: durante la implementacion se corrigio un BOM accidental en `InventarioSalaOperacionesController.java` para restablecer compilacion.
- Pendientes: validar manualmente en UI que los botones visibles y restricciones de accion coincidan en ambos hijos y que la sincronizacion inicial no altere stock actual previo.

### 2026-05-13 - GM/Emergencia flujo limpieza-cobro: normalizacion UTF-8 en servicios y verificacion de templates
- Objetivo: cerrar el barrido end-to-end del flujo de limpieza/cobro (controllers, services y templates) eliminando mojibake residual.
- Archivos tocados: `src/main/java/com/medident/medident/services/GmHabitacionService.java`.
- Decisiones: se corrigieron literales y comentarios con codificacion rota en `GmHabitacionService` (habitacion/medicos/enfermeria/dias) para alinear mensajes operativos y excepciones con UTF-8; se verifico `EmergenciaHabitacionService` y templates `gastos-medicos/habitaciones/detalle.html` + `emergencia/habitacion.html` sin hallazgos adicionales.
- Verificacion: `rg -n "Ãƒ|Ã‚|Ã¢|ï¿½" <services/templates objetivo>` (sin resultados), `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: mantener ejecucion del check de encoding antes de cerrar tareas que toquen flujo GM/Emergencia.

### 2026-05-13 - Barrido UTF-8 en templates HTML + guardia preventiva anti-mojibake
- Objetivo: corregir tildes/simbolos corruptos en templates y dejar un mecanismo operativo para evitar recurrencia.
- Archivos tocados: `src/main/resources/templates/pacientes/atencion.html`, `scripts/encoding/check-html-mojibake.ps1`, `scripts/encoding/fix-html-mojibake.ps1`, `docs/GUIA_UTF8_HTML.md`.
- Decisiones: se aplico barrido sobre `src/main/resources/templates/**/*.html` y se corrigio mojibake real detectado en `atencion.html` (guion largo `â€”` y texto `atenciÃ³n`); se estandarizo eliminacion de BOM en ese template; se agrego check automatizado que falla con patrones de codificacion rota y script de reparacion segura `Windows-1252 -> UTF-8`.
- Verificacion: `powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\encoding\check-html-mojibake.ps1` (OK), `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: ejecutar el check de encoding como paso previo de cierre en cada tarea de UI/templates.

### 2026-05-13 - Inventarios y limpieza de habitaciones: correcciones operativas finales
- Objetivo: corregir tres incidencias de inventarios (eliminacion total, borrado de duplicados y confirmaciones) y asegurar que `Limpiar habitacion` funcione con fallback forzado cuando no se encuentre item de inventario.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/resources/templates/medicamentos/enfermeria.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se agregan endpoints `eliminar-inventario` (Enfermeria/Sala) con doble confirmacion en modal del sistema; en duplicados se elimina confirmacion nativa del navegador y se usa modal interno de confirmacion; se robustece eliminacion masiva de duplicados en Enfermeria para continuar aunque algunos registros fallen; en limpieza de habitacion se agrega ruta `forzar=true` para limpiar sin devolver stock y se redirige a detalle de la misma habitacion para mostrar segunda confirmacion operativa.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI los cuatro flujos: `Eliminar inventario` (doble confirmacion), `Eliminar duplicados` (modal interno sin popup navegador), `Limpiar habitacion` normal, y `Forzar limpieza` cuando aparezca error por item no encontrado.

### 2026-05-13 - Limpieza forzada en Habitacion/Emergencia cuando falla devolucion de stock
- Objetivo: evitar bloqueo de `Limpiar habitacion` cuando hay items de farmacia eliminados/duplicados y no se pueden devolver al inventario de origen.
- Archivos tocados: `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se agrega ruta de limpieza forzada (`forzar=true`) en ambos controladores; en modo normal se intenta devolver stock, y si falla se expone segunda confirmacion `Forzar limpieza` para limpiar cuenta sin devolver stock; se agrega metodo de servicio para limpiar sin devolucion y mensajes operativos diferenciados para auditoria/usuario.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI el caso real de item faltante en inventario (duplicado eliminado) para confirmar que el primer intento muestra `Forzar limpieza` y el segundo limpia sin regresar stock.

### 2026-05-13 - Inventarios: revision y eliminacion masiva de duplicados
- Objetivo: habilitar revison operativa de duplicados en inventarios y permitir eliminacion multiple seleccionada por usuario.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/resources/templates/medicamentos/enfermeria.html`.
- Decisiones: se agrega deteccion de duplicados por `nombre+presentacion` normalizado en ambos listados; nuevos endpoints POST `eliminar-duplicados` para borrado masivo por IDs seleccionados; nueva UI `Revisar duplicados` con modal, checkboxes y `Seleccionar todo`; en Enfermeria se agrega separador visual `|` centrado por CSS para cada columna de la tabla.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI que la seleccion multiple elimine solo los IDs marcados y que los separadores `|` se vean centrados en escritorio y movil.

### 2026-05-13 - Inventarios (Enfermeria/Sala): `Sustituir` ahora reemplaza inventario completo
- Objetivo: al importar Excel con modo `SUSTITUIR/REPLACE`, vaciar previamente el inventario destino y dejarlo exactamente con lo que viene en la importacion.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`.
- Decisiones: en ambos importadores se agrega limpieza previa por clinica cuando el modo es sustitucion; la limpieza lleva cada item existente a objetivo `0` via `InventarioPadreHijoService` y luego aplica las filas del Excel.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI que una importacion en modo `Sustituir` elimine items no presentes en el archivo y deje cantidades iguales a las importadas.

### 2026-05-13 - Sala de Operaciones: fix de eliminacion con transaccion activa
- Objetivo: corregir error al eliminar registros en inventario de Sala de Operaciones (`No EntityManager with actual transaction available for current thread`).
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesApiController.java`.
- Decisiones: se agrega `@Transactional` en los endpoints de eliminacion (web y API) para ejecutar `deleteById` dentro de una transaccion JPA activa.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI `/inventario/sala-operaciones` eliminando un item para confirmar respuesta OK y ausencia del error transaccional.

### 2026-05-13 - Inventario Enfermeria: hotfix de eliminacion de items duplicados
- Objetivo: corregir falla al eliminar items en inventario de enfermeria cuando existen duplicados y la eliminacion queda bloqueada por integridad referencial.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`.
- Decisiones: en `eliminar(...)` se invierte el orden de borrado (primero `InventarioEnfermeriaItem`, luego `Medicamento` solo si es inventario independiente) para evitar violacion de FK; se agrega manejo defensivo de excepcion para devolver mensaje controlado en UI en lugar de error 500.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI `/medicamentos/enfermeria` eliminando al menos un item duplicado y un item no-duplicado para confirmar comportamiento esperado.

## Formato

### 2026-05-12 - Sala de Operaciones: plantilla entera, modal de importacion alineado y acciones UI
- Objetivo: ajustar experiencia operativa en Sala de Operaciones (plantilla sin decimales, modal de importacion equivalente a Enfermeria, textos sin simbolos corruptos y acciones visuales consistentes).
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/main/resources/templates/medicamentos/interna.html`, `src/main/resources/templates/medicamentos/publico.html`, `src/main/resources/templates/medicamentos/enfermeria.html`.
- Decisiones: `buildNumberStyle` en Sala pasa de `0.00` a `0` para que `Padre ID`, `Disponible` y `Cantidad` salgan como enteros en la plantilla; en Sala se alinea la linea de botones a la derecha y se reemplaza el bloque de importacion por un modal tipo Enfermeria (drag/drop + modos Agregar/Sustituir + acciones al pie); se normalizan textos visibles de Sala para evitar mojibake; el boton `Agregar Items/Agregar mas` se unifica a fondo azul marino con texto blanco en inventarios principales.
- Verificacion: pendiente de recompilar con app detenida por bloqueo de archivo en `target/classes/templates/inventario-sala-operaciones/interna.html` (AccessDeniedException en Windows mientras el servicio local esta corriendo).
- Pendientes: detener/reiniciar servicio local y ejecutar `./mvnw.cmd -q -DskipTests compile`; validar visual en `/inventario/sala-operaciones`, `/medicamentos`, `/medicamentos/publico` y `/medicamentos/enfermeria`.

### 2026-05-12 - Inventario Enfermeria: hotfix de importacion, nombres de plantilla y alertas legibles
- Objetivo: resolver importaciones con `Aplicadas: 0`, quitar discrepancia de nombre de archivo con tilde y eliminar mojibake en alertas de importacion.
- Archivos tocados: `src/main/java/com/medident/medident/config/InventarioPadreHijoMigration.java`, `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`.
- Decisiones: se ajusta migracion runtime para recrear `medicamentos_tipo_farmacia_check` permitiendo `INTERNA`, `PUBLICO`, `ENFERMERIA` (corrige error SQLState `23514` al crear/actualizar hijo); la descarga de plantilla/export/no-importados de enfermeria usa nombres sin tilde (`import_enfermeria.xlsx`); los flash messages de importacion se normalizan a texto ASCII para evitar simbolos corruptos en UI.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: reiniciar aplicacion para ejecutar migracion y reintentar importacion en `/medicamentos/enfermeria` con la plantilla nueva.

### 2026-05-12 - Inventarios hijos: importaciÃ³n compatible y robusta para plantilla sin ID padre
- Objetivo: corregir fallo de importaciÃ³n en inventarios hijos (EnfermerÃ­a/Sala) cuando el Excel no trae `parentId` y todas las filas quedan como no importadas.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`.
- Decisiones: en ambos importadores se agrega `resolveParentId(...)`; primero usa `parentId` si viene en columna, y si estÃ¡ vacÃ­o resuelve por `nombre + presentaciÃ³n` en `TipoFarmacia.INTERNA` de la clÃ­nica con un lookup normalizado (ignora tildes, mayÃºsculas/minÃºsculas y espacios repetidos), incluyendo validaciÃ³n de coincidencia ambigua; se conserva el comportamiento existente de modos `SUMAR/ADD` y `SUSTITUIR/REPLACE`.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI importando `import_enfermerÃ­a.xlsx` en EnfermerÃ­a y Sala con casos mixtos (con y sin `parentId`) para confirmar filas aplicadas y errores residuales reales.

### 2026-05-12 - Backup General: compatibilidad cross-platform de ejecuciÃ³n PowerShell en producciÃ³n
- Objetivo: corregir falla en `General/Backup` en producciÃ³n Linux (`Cannot run program "powershell": error=2`) al ejecutar backup/restauraciÃ³n desde UI.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GeneralController.java`.
- Decisiones: `runPowerShellScript` ahora prueba ejecutables por entorno (`Windows: powershell -> pwsh`, `Linux: pwsh -> powershell`) con fallback automÃ¡tico; si no existe ninguno, lanza error claro con lista de binarios intentados.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en producciÃ³n que el host tenga `pwsh` instalado y que `General/Backup` ejecute `backup.ps1` correctamente desde UI.

### 2026-05-12 - Login: mensajes de restricciÃ³n mÃ¡s confiables (turno/horario/dÃ­a) y usuario case-insensitive
- Objetivo: evitar que usuarios sin turno/horario permitido vean mensaje genÃ©rico de credenciales y reduzcan reintentos innecesarios.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/UserDetailsServiceImpl.java`, `src/main/java/com/medident/medident/repositories/UsuarioRepository.java`.
- Decisiones: el resolver de mensaje de fallo ahora inspecciona la cadena de causas (`Throwable.getCause`) para detectar restricciones de turno/horario/dÃ­a incluso cuando la excepciÃ³n viene envuelta; ademÃ¡s la bÃºsqueda de usuario en autenticaciÃ³n pasa a comparaciÃ³n normalizada (`lower(trim(username))`) para evitar falsos `Usuario o contraseÃ±a incorrectos` por mayÃºsculas/minÃºsculas o espacios.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validaciÃ³n en UI de login con casos reales (`sin turno activo`, `fuera de horario`, `dÃ­a no permitido`) para confirmar texto mostrado en modal/alerta.

### 2026-05-12 - Seguridad login: mensaje operativo claro y bloqueo temporal reducido a 5 minutos
- Objetivo: aclarar para operaciÃ³n que el evento es un bloqueo temporal de seguridad (no falla del sistema) y reducir fricciÃ³n bajando la duraciÃ³n del bloqueo por intentos fallidos.
- Archivos tocados: `src/main/java/com/medident/medident/services/LoginRateLimitService.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`.
- Decisiones: `BLOQUEO_MINUTOS` pasa de `15` a `5`; mensajes visibles/fallback de `LockedException` se unifican a `Bloqueo temporal de seguridad por intentos fallidos...` para evitar confusiÃ³n en pantalla y bitÃ¡cora.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK, tras limpiar `target` bloqueado).
- Pendientes: validar en producciÃ³n que el banner/modal de login muestre el nuevo texto y que desbloquee automÃ¡ticamente a los 5 minutos en intentos reales.

### 2026-05-12 - Historial financiero por habitaciÃ³n: correcciÃ³n integral UTF-8 + acciones + mÃ©todo de pago
- Objetivo: corregir regresiÃ³n visual/funcional en `Historial HabitaciÃ³n` donde reapareciÃ³ mojibake, no se mostraban acciones de restaurar/eliminar y la vista de `MÃ©todo de Pago` quedaba vacÃ­a/incompleta.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`, `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/java/com/medident/medident/repositories/CobroCuentaHospitalariaRepository.java`.
- Decisiones: se recodifica plantilla `lista.html` a UTF-8 correcto (tildes/sÃ­mbolos institucionales); en historial se consulta cobros con `pagosDetalle` vÃ­a `LEFT JOIN FETCH` para evitar vacÃ­os por lazy-loading con `open-in-view=false`; `applyCobroToFila` ahora hereda `resumenUuid` desde cobro si la fila no lo trae, recuperando visibilidad de acciones cuando el identificador estaba ausente en el resumen; detecciÃ³n de admin acepta `ROLE_ADMIN` y `ADMIN` para no ocultar `Eliminar` por diferencia de authorities.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK, tras limpiar `target` bloqueado).
- Pendientes: validaciÃ³n funcional en navegador de producciÃ³n en ambas vistas (`Historial General` y `Historial HabitaciÃ³n`) sobre una cuenta finalizada real para confirmar restaurar/eliminar y detalles de pago (transacciÃ³n, cuenta, desglose mixto).

### 2026-05-12 - Usuarios: fix de render parcial en `/usuarios` por carga perezosa con `open-in-view=false`
- Objetivo: restaurar listado completo y acciones de AdministraciÃ³n de usuarios en producciÃ³n, donde la vista quedaba parcial (solo primer registro) y fallaba durante render.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/UsuarioRepository.java`.
- Decisiones: `findAllOrderedForView()` pasa a `LEFT JOIN FETCH u.clinica` para evitar acceso lazy de `u.clinica.nombre` durante Thymeleaf cuando `spring.jpa.open-in-view=false`; se mantiene orden funcional por rol/nombre sin cambios de seguridad.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK, tras limpiar `target` bloqueado en host local).
- Pendientes: desplegar y validar en `app.multimedicaquiche.com/usuarios` con `Ctrl+F5`; si persistiera, revisar que la instancia productiva activa corresponda al Ãºltimo build.

### 2026-05-12 - Usuarios: restauraciÃ³n visual de acciones en AdministraciÃ³n de usuarios
- Objetivo: recuperar visibilidad operativa de botones de gestiÃ³n en `/usuarios` (Editar, Horarios, Sesiones y eliminar) y evitar recorte horizontal de la columna `Acciones`.
- Archivos tocados: `src/main/resources/templates/usuarios/lista.html`.
- Decisiones: se aÃ±adiÃ³ clase especÃ­fica `usuarios-table` con `min-width` para conservar columnas completas en contenedores con scroll; se reforzÃ³ `td-acciones-usuarios` para evitar clipping por reglas globales y se forzÃ³ visibilidad (`display/visibility/opacity`) de botones de acciÃ³n para prevenir ocultamiento por colisiÃ³n de estilos.
- Pendientes: validar en producciÃ³n con hard refresh (`Ctrl+F5`) que la fila de cada usuario muestre todas las acciones y confirmar si la reducciÃ³n de usuarios visibles responde a datos (altas/bajas) y no a render.

### 2026-05-12 - General/Backup: migraciÃ³n de OneDrive a respaldo local descargable
- Objetivo: quitar la dependencia de OneDrive/rclone en la operaciÃ³n diaria de Backup General y dejar el flujo orientado a artefactos locales descargables en la computadora.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/backup-general.html`, `src/main/resources/templates/general/index.html`, `ops/backup/backup.ps1`, `ops/backup/backup.config.json`.
- Decisiones: `GeneralController` deja de listar/restaurar desde `backupRootOneDrive` y pasa a `backupRootLocal`; se agrega endpoint `GET /general/backup/download` para descargar `.7z` desde UI; la pantalla elimina referencias/estado de OneDrive-rclone y muestra ruta local con botÃ³n `Descargar`; `backup.ps1` se vuelve tolerante a `backupRootOneDrive` vacÃ­o (sin espejado ni retenciÃ³n OneDrive) y `backup.config.json` desactiva `cloudCopy` por defecto.
- Pendientes: validar en producciÃ³n permisos de escritura/lectura en `backupRootLocal` del host y confirmar descarga manual de un punto reciente desde la UI.

### 2026-05-12 - Contabilidad/Historial/UI: ajuste final de reporte insumos, robustez historial habitaciÃ³n y botones de acciÃ³n paciente
- Objetivo: cerrar ajustes funcionales/visuales solicitados en reporte de insumos-farmacia, eliminar 500 intermitente en historial por habitaciÃ³n y mejorar ergonomÃ­a de acciones crÃ­ticas en detalle de HabitaciÃ³n/Emergencia.
- Archivos tocados: `src/main/resources/templates/contabilidad/reporte-insumos-farmacia.html`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: en reporte de insumos-farmacia se renombra columna `Tipo` a `Inventario viene`, subtotal del paciente pasa a primera lÃ­nea de cada bloque (Ãºnico texto en negrita), se elimina resaltado verde del subtotal, cantidades quedan en enteros sin decimales (UI/Excel/PDF) y se compacta tabla para reducir espacios; en historial por habitaciÃ³n se cambia comportamiento por defecto para mostrar `todas las habitaciones` al abrir (sin obligar selecciÃ³n inicial) y se endurece procesamiento de filas/cobros con tolerancia a registros problemÃ¡ticos para evitar error 500; en detalle de HabitaciÃ³n/Emergencia los botones `Agendar procedimiento` y `Actualizar paciente` pasan a formato rectangular alto, uno al lado del otro.
- Pendientes: validar en producciÃ³n el caso reportado de `HabitaciÃ³n No.3` con datos reales para confirmar desapariciÃ³n total del 500 en navegaciÃ³n por habitaciÃ³n especÃ­fica.

### 2026-05-12 - Contabilidad: nuevo submodulo `Reporte de Insumos y Farmacia` + ajuste visual de acceso a Honorarios
- Objetivo: agregar trazabilidad operativa de salida de inventario clinico por paciente (Farmacia Global, Farmacia Publico e Insumos), con filtros tipo Excel, exportacion institucional y lectura agrupada sin repeticion visual de contexto.
- Archivos tocados: `src/main/resources/templates/contabilidad/index.html`, `src/main/resources/templates/contabilidad/reporte-insumos-farmacia.html`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/services/ContabilidadReporteInsumosFarmaciaService.java`.
- Decisiones: el boton `Entrar` de `Honorarios Medicos` se unifica al verde oscuro institucional; se agrega tarjeta de acceso al nuevo submodulo; se implementan endpoints `GET /contabilidad/reporte-insumos-farmacia`, `/excel` y `/pdf`; el reporte abre por defecto en rango `hoy-hoy`, permite filtros por columna con parametros `tf*`, agrupa por `Fecha + Paciente + Habitacion`, muestra esos campos solo una vez en negrita por bloque y agrega fila de subtotal por paciente al cierre de cada grupo (UI/Excel/PDF).
- Pendientes: validar en datos productivos si existen variantes adicionales de llaves JSON para nombre/cantidad en historicos antiguos y, si aparecen, ampliar parser sin romper el formato de salida actual.

### 2026-05-11 - Hardening prod JPA: `ddl-auto=validate` y `open-in-view` controlado por entorno
- Objetivo: reducir riesgo de cambios de esquema accidentales y cerrar superficie de carga perezosa en vista por defecto en producciÃ³n.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: `spring.jpa.hibernate.ddl-auto` pasa a default `validate` (`${JPA_DDL_AUTO:validate}`); `spring.jpa.open-in-view` queda controlado por variable de entorno con default endurecido (`${JPA_OPEN_IN_VIEW:false}`).
- Pendientes: validaciÃ³n funcional en entorno productivo sobre vistas que dependan de lazy-loading; rollback operativo inmediato disponible definiendo `JPA_OPEN_IN_VIEW=true` si se detecta regresiÃ³n puntual.

### 2026-05-11 - Seguridad API: incremento moderado de umbrales por volumen operativo (15 usuarios)
- Objetivo: reducir falsos bloqueos `429` en operaciÃ³n normal sin perder protecciÃ³n por abuso.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: se ajustan lÃ­mites por `IP+endpoint` a `DEFAULT=120`, `PACIENTES=100`, `DOCTORES=130`, `HONORARIOS=90`, `FARMACIA_EXTERNA=130`; alertas del tablero a `HIGH_24H=60` y `CRITICAL_24H=140`; no se modifica ninguna regla de horario/turno por usuario.
- Pendientes: monitorear 3-7 dÃ­as en `General/Actividad` (24h, top endpoints, top IPs) y recalibrar por endpoint si persisten falsos positivos o aparece abuso sostenido.

### 2026-05-11 - Seguridad API: activacion de perfil conservador unico de umbrales (sin automatizacion horaria)
- Objetivo: aplicar un baseline operativo seguro para rate-limit API sin introducir cambios por franja horaria que puedan confundirse con reglas de acceso por usuario.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: se ajustan defaults a perfil conservador unico (`DEFAULT=100`, `PACIENTES=80`, `DOCTORES=100`, `HONORARIOS=70`, `FARMACIA_EXTERNA=100`, `HIGH_24H=40`, `CRITICAL_24H=100`); no se modifica ninguna regla de `horarios por usuario`, `dias permitidos` ni `turnos 24h`.
- Pendientes: observar 3-7 dias el tablero `General/Actividad` y recalibrar incrementalmente por endpoint segun trafico real.

### 2026-05-11 - Seguridad operativa: guia de calibracion semanal de rate-limit API
- Objetivo: estandarizar como ajustar umbrales por horario y recalibrar cada 7 dias usando datos reales del tablero de actividad.
- Archivos tocados: `docs/GUIA_AJUSTE_RATE_LIMIT_API.md`, `docs/INDICE_OPERATIVO.md`.
- Decisiones: se publica guia con variables de entorno, valores iniciales (laboral/no laboral y perfil conservador unico), proceso de ajuste incremental (max 20% por iteracion), reglas de seguridad y checklist de cierre.
- Pendientes: si se decide automatizar perfiles por franja horaria, definir estrategia de cambio seguro de variables (scheduler/plataforma) y ventana de rollback.

### 2026-05-11 - Seguridad monitoreo: umbrales configurables y severidad visual para bloqueos API (24h)
- Objetivo: facilitar afinaciÃ³n operativa de rate limits con seÃ±ales claras de riesgo sin modificar cÃ³digo.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/RegistroActividadController.java`, `src/main/resources/templates/general/actividad.html`, `src/main/resources/application-prod.properties`.
- Decisiones: se agregan umbrales configurables (`security.api-rate-limit.alert.high-24h` y `security.api-rate-limit.alert.critical-24h`) para clasificar severidad (`normal/high/critical`) del conteo de `API_RATE_LIMIT` en Ãºltimas 24h; la vista muestra color de alerta y referencia explÃ­cita de ambos umbrales para facilitar ajustes en operaciÃ³n.
- Pendientes: despuÃ©s de 3-7 dÃ­as, recalibrar valores con trÃ¡fico real y fijar baseline por horario laboral/no laboral.

### 2026-05-11 - Seguridad monitoreo: tablero operativo `API_RATE_LIMIT` en General/Actividad
- Objetivo: dar visibilidad rÃ¡pida de abuso API sin revisar fila por fila la bitÃ¡cora.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/RegistroActividadRepository.java`, `src/main/java/com/medident/medident/services/RegistroActividadService.java`, `src/main/java/com/medident/medident/controllers/RegistroActividadController.java`, `src/main/resources/templates/general/actividad.html`.
- Decisiones: se agrega conteo real de bloqueos `429` en Ãºltimas 24h (`countByAccionAndFechaHoraGreaterThanEqual`), ranking top de endpoints e IPs bloqueadas en la vista `General/Actividad`, y badge visual dedicado para evento `API_RATE_LIMIT` en la tabla; la lÃ³gica se integra con datos ya filtrados de actividad para mantener costo operativo bajo.
- Pendientes: agregar exportaciÃ³n opcional de este resumen (Excel/PDF) y evaluar alertado visual cuando el conteo 24h supere umbral operativo.

### 2026-05-11 - Seguridad auditorÃ­a: throttling de eventos `API_RATE_LIMIT` para evitar ruido en bitÃ¡cora
- Objetivo: evitar crecimiento excesivo de entradas repetidas por bloqueos `429` manteniendo trazabilidad Ãºtil de abuso.
- Archivos tocados: `src/main/java/com/medident/medident/services/RegistroActividadService.java`, `src/main/resources/application-prod.properties`.
- Decisiones: `registrarApiRateLimitBloqueo` incorpora ventana de auditorÃ­a por `IP+endpoint` para registrar solo una entrada por intervalo configurable (`security.api-rate-limit.audit.window-minutes`, default 10 min); se aÃ±ade limpieza interna del cache de control para evitar acumulaciÃ³n en memoria.
- Pendientes: si se requiere precisiÃ³n multi-instancia para este throttling de auditorÃ­a, migrar la deduplicaciÃ³n de logs a persistencia central (DB/Redis) en una fase posterior.

### 2026-05-11 - Seguridad Fase 1: trazabilidad de bloqueos `429` y limpieza global de login rate-limit
- Objetivo: mejorar observabilidad de bloqueos por abuso API y formalizar retenciÃ³n automÃ¡tica de registros `login_rate_limit` (API/USUARIO/IP).
- Archivos tocados: `src/main/java/com/medident/medident/services/RegistroActividadService.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/LoginRateLimitCleanupService.java`, `src/main/resources/application-prod.properties`.
- Decisiones: se agrega acciÃ³n de auditorÃ­a `API_RATE_LIMIT` en `RegistroActividadService` para registrar cada denegaciÃ³n `429` con ruta/IP desde el filtro de seguridad; se incorpora `LoginRateLimitCleanupService` con `@Scheduled` para limpieza global por `updated_at` usando retenciÃ³n/cron configurables en propiedades; se mantiene la limpieza especÃ­fica de `API` para control fino adicional.
- Pendientes: exponer conteo de eventos `API_RATE_LIMIT` en tablero operativo y definir umbrales de alerta (por endpoint e IP) para respuesta temprana ante abuso sostenido.

### 2026-05-11 - Seguridad API: lÃ­mites configurables por endpoint y limpieza automÃ¡tica de rate-limit persistente
- Objetivo: habilitar control fino del rate limit por tipo de endpoint y evitar crecimiento indefinido de registros `API` en base de datos.
- Archivos tocados: `src/main/java/com/medident/medident/services/ApiRateLimitService.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/ApiRateLimitCleanupService.java`, `src/main/java/com/medident/medident/repositories/LoginRateLimitRepository.java`, `src/main/resources/application-prod.properties`, `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`.
- Decisiones: `ApiRateLimitService` ahora evalÃºa `permitido(ip, path)` con lÃ­mites diferenciados por endpoint (`pacientes`, `doctores`, `honorarios/coincidencia-doctor`, `farmacia-externa`) y fallback default configurable por propiedades; se agrega `ApiRateLimitCleanupService` con `@Scheduled` para borrar registros `API` antiguos segÃºn retenciÃ³n/cron configurables; `SecurityConfig` integra el nuevo contrato y las pruebas se ajustan al mÃ©todo actualizado.
- Pendientes: definir umbrales finales operativos con datos reales de trÃ¡fico y agregar mÃ©trica/auditorÃ­a de cuÃ¡ntos `429` se generan por endpoint para tuning continuo.

### 2026-05-11 - Seguridad runtime: guard de secretos en prod y rate limit API persistente en BD
- Objetivo: evitar arranques inseguros en producciÃ³n por configuraciÃ³n crÃ­tica faltante y asegurar que el rate limit de API no dependa de memoria local del proceso.
- Archivos tocados: `src/main/java/com/medident/medident/config/ProdSecurityGuard.java`, `src/main/java/com/medident/medident/services/ApiRateLimitService.java`, `src/main/java/com/medident/medident/model/LoginRateLimit.java`.
- Decisiones: se agrega `ProdSecurityGuard` para fallar temprano en perfil `prod` si faltan valores obligatorios de datasource y, cuando aplica, credenciales de Supabase Storage/seed admin; `ApiRateLimitService` migra de mapa en memoria a persistencia sobre tabla `login_rate_limit` (tipo `API`) con ventana temporal y bloqueo (`429`) compartidos por instancia; se normaliza la clave con prefijo `API|` y hash SHA-256 cuando excede longitud.
- Pendientes: agregar tarea periÃ³dica de limpieza especÃ­fica para registros `API` antiguos y definir umbrales por endpoint vÃ­a propiedades externas para ajuste fino operativo.

### 2026-05-11 - Seguridad DB/API: whitelist fija de roles, constraints de login_rate_limit y cobertura ampliada de autorizaciÃ³n
- Objetivo: reforzar seguridad de base de datos y control de acceso API para evitar permissive drift en roles y reducir riesgo de datos inconsistentes en controles de rate limit.
- Archivos tocados: `src/main/java/com/medident/medident/config/UsuarioRolConstraintMigration.java`, `src/main/java/com/medident/medident/config/LoginRateLimitConstraintMigration.java`, `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`.
- Decisiones: `usuarios_rol_check` deja de depender de roles presentes en datos y pasa a whitelist fija (`ADMIN, SECRETARIA, JEFE_ENFERMERIA, ENFERMERA, DOCTOR, FARMACIA, RECEPCION`); se agrega migraciÃ³n idempotente para `login_rate_limit` con checks `intentos_fallidos >= 0` y `clave` no vacÃ­a; se amplÃ­a suite `SecurityConfig*` para cubrir permisos de `/api/doctores` y `/api/farmacia-externa/medicamentos` ademÃ¡s de fallback denegado y rate limit `429`.
- Pendientes: evaluar constraints adicionales para integridad multi-tenant por `clinica_id` en tablas sensibles y planificar rate limit distribuido (persistente) para escenarios multi-instancia.

### 2026-05-11 - Seguridad UI: acceso denegado centrado con blur y mensaje a administraciÃ³n
- Objetivo: reforzar la claridad visual del bloqueo por permisos cuando un usuario intenta entrar a un mÃ³dulo no autorizado, manteniendo una experiencia consistente y explÃ­cita.
- Archivos tocados: `src/main/resources/templates/acceso-denegado.html`.
- Decisiones: se regraba plantilla en UTF-8 corrigiendo mojibake; la tarjeta de `acceso-denegado` queda centrada en pantalla con backdrop blur activo, texto principal orientado a permisos y mensaje explÃ­cito de â€œcontacta a administraciÃ³nâ€; se conserva acciÃ³n de cierre con retorno seguro (`history.back()` o `/inicio`).
- Pendientes: validaciÃ³n visual manual en escritorio/mÃ³vil con un usuario sin permisos para confirmar lectura y contraste final en entorno productivo.

### 2026-05-11 - Seguridad: hardening de APIs con autorizacion explicita y rate limit por IP
- Objetivo: reducir riesgo de exposicion de endpoints API no cubiertos y abuso por rÃ¡fagas de consultas, manteniendo mensajes detallados de login para administraciÃ³n.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/ApiRateLimitService.java`, `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`, `src/test/java/com/medident/medident/config/SecurityConfigSessionReplacementTest.java`, `pom.xml`.
- Decisiones: se agregan reglas de acceso explicitas para `/api/pacientes`, `/api/doctores`, `/api/doctores/roles`, `/api/honorarios/coincidencia-doctor` y `/api/farmacia-externa/medicamentos`; se cierra fallback con `requestMatchers("/api/**").denyAll()` para bloquear cualquier API nueva no autorizada explÃ­citamente; se agrega filtro de rate limit por IP+ruta (120 req/min) en endpoints API de bÃºsqueda sensible; se incorporan pruebas `MockMvc` para validar denegaciÃ³n por defecto en `/api/**`, control por permisos en `/api/pacientes` y respuesta `429` por rate limit.
- Pendientes: incorporar pruebas automÃ¡ticas de autorizaciÃ³n por endpoint y evaluar rate limit distribuido/persistente si se opera con mÃºltiples instancias.

### 2026-05-11 - Seguridad: auditoria DB/accesos y alineacion operativa de skills reales
- Objetivo: ejecutar revision integral de seguridad enfocada en BD, rate limits, roles/permisos, riesgo de SQL injection y exposicion de informacion sensible; ademas alinear el proceso operativo de skills/plugins a capacidades reales disponibles.
- Archivos tocados: `AGENTS.md`, `docs/MATRIZ_ACTIVACION_SKILLS_PLUGINS.md`.
- Decisiones: se audito `SecurityConfig`, `LoginRateLimitService`, repositorios SQL nativos y configuraciones `application*.properties`; se formaliza gate obligatorio para cambios sensibles (security-scan -> validation -> fix-finding segun aplique) y se reemplaza matriz de skills legacy por `codex-security:*` y `superpowers:*` vigentes en el entorno.
- Pendientes: implementar hardening tecnico derivado de hallazgos (mensajeria de login anti-enumeracion, rate limit por endpoint sensible fuera de login, cobertura automatizada de autorizacion por endpoint y rotacion/normalizacion de secretos dev heredados).

### 2026-05-11 - Backup General: programacion semanal administrable desde UI
- Objetivo: mover la programacion automatica del backup al propio modulo `General/Backup` para no depender de edicion manual externa.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/backup-general.html`.
- Decisiones: se agrega `POST /general/backup/schedule` para guardar `scheduleDayOfWeek` y `scheduleTime` en `ops/backup/backup.config.json`; la vista incorpora selector de dia/hora y opcion `Aplicar ahora en el sistema` para ejecutar `install-scheduled-task.ps1` desde la UI; se mantiene respaldo integral forzado al ejecutar backup manual.
- Pendientes: validacion final de permisos de Task Scheduler en host productivo para que `Aplicar ahora en el sistema` pueda crear/actualizar la tarea sin restricciones.

### 2026-05-11 - Backup General: respaldo integral forzado e identificacion de artefactos por punto
- Objetivo: asegurar que el submodulo `General/Backup` ejecute respaldo completo (DB + documentos) y muestre claramente la integridad documental de cada punto.
- Archivos tocados: `ops/backup/backup.ps1`, `ops/backup/backup.config.json`, `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/backup-general.html`.
- Decisiones: `backup.ps1` agrega switch `-ForceFullBackup` para anular `storageOnly` cuando se requiere backup integral; `GeneralController` ejecuta backup con ese switch y lista por punto si existen `checksum (.sha256)` y `manifest (.manifest.json)`; `backup.config.json` queda en `storageOnly=false` como base operativa para respaldos completos.
- Pendientes: validar en ventana operativa un backup integral real end-to-end con credenciales DB de backup (`BACKUP_DB_*`) y prueba de restauracion controlada.

### 2026-05-10 - General: nuevo submodulo Backup General con ejecucion y restauracion por punto
- Objetivo: habilitar una operacion centralizada en `General` para ejecutar respaldo integral y gestionar restauracion por punto usando el modulo operativo existente `ops/backup`.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/index.html`, `src/main/resources/templates/general/backup-general.html`.
- Decisiones: se agrega ruta `GET /general/backup` con panel de estado (OneDrive/rclone), listado de puntos de restauracion desde la carpeta `archives` de OneDrive y acciones `POST` para ejecutar `backup.ps1` y `restore.ps1`; la restauracion exige confirmacion explicita (`RESTAURAR`) y permite modo completo o solo documentos (`-SkipDatabaseRestore`); se corrige mojibake en `general/index.html` al regrabar en UTF-8 y se incorpora tarjeta de acceso rapido `Backup General`.
- Pendientes: cambiar `ops/backup/backup.config.json` de `storageOnly=true` a modo de backup completo cuando se valide ventana operativa y secretos DB en entorno objetivo; ajustar permisos del host para evitar `AccessDenied` en `backupRootLocal` durante ejecuciones automÃ¡ticas.
### YYYY-MM-DD - Titulo corto
- Objetivo:

### 2026-05-05 - Historial financiero por habitaciÃƒÂ³n: restauraciÃƒÂ³n de cuenta finalizada con confirmaciÃƒÂ³n blur
- Objetivo: permitir reabrir una cuenta cerrada por error desde el historial financiero por habitaciÃƒÂ³n, restaurando la habitaciÃƒÂ³n ÃƒÂºnicamente cuando siga disponible y sin volver a descontar inventario.
- Archivos tocados: `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`, `src/test/java/com/medident/medident/services/GmHabitacionServiceRestaurarCuentaTest.java`.
- Decisiones: el historial por habitaciÃƒÂ³n agrega un botÃƒÂ³n circular de restauraciÃƒÂ³n con icono de reciclaje y modal centrado con blur; el backend expone `POST /gastos-medicos/historial/cuentas/{resumenUuid}/restaurar`, valida que la habitaciÃƒÂ³n siga `DISPONIBLE`, restaura preferentemente desde el snapshot exacto tomado al finalizar (para recuperar UUID y fechas originales) y, como respaldo, reconstruye la cuenta desde el `GmResumenHistorico` sin tocar stock; al restaurar se eliminan cobro, movimientos y resumen histÃƒÂ³rico del cierre para que la cuenta vuelva a quedar activa en la habitaciÃƒÂ³n correspondiente.
- Pendientes: validaciÃƒÂ³n manual en navegador del flujo completo desde `Historial HabitaciÃƒÂ³n` para confirmar mensajes flash cuando la habitaciÃƒÂ³n ya no estÃƒÂ¡ disponible y revisar que la cuenta restaurada se vea correctamente en detalle.

### 2026-05-05 - Historial financiero por habitaciÃƒÂ³n: acciones compactas en una sola fila
- Objetivo: reducir el ancho visual de las acciones del historial por habitaciÃƒÂ³n para que PDF, restaurar y eliminar queden en una sola fila y ocupen menos espacio.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`.
- Decisiones: se compacta `row-actions` quitando el wrap y reduciendo gap; el botÃƒÂ³n `PDF` pasa a variante pill compacta (`.gmh-action-pdf`) y los botones circulares de restaurar/eliminar bajan a `26px` con iconografÃƒÂ­a mÃƒÂ¡s pequeÃƒÂ±a para conservar legibilidad sin romper la jerarquÃƒÂ­a visual.
- Pendientes: validaciÃƒÂ³n visual rÃƒÂ¡pida en navegador con nombres de paciente largos para confirmar que la columna de acciones mantiene una sola lÃƒÂ­nea en resoluciones operativas habituales.

### 2026-05-05 - Pacientes: bÃƒÂºsqueda normalizada sale de JPQL pesado para evitar OOM al arrancar en producciÃƒÂ³n
- Objetivo: corregir la caÃƒÂ­da de arranque en `prod` causada por `PacienteRepository` cuando Hibernate intentaba parsear consultas JPQL muy largas de bÃƒÂºsqueda normalizada y agotaba el heap durante la creaciÃƒÂ³n del bean.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/PacienteRepository.java`, `src/test/java/com/medident/medident/repositories/PacienteRepositorySearchByClinicaTest.java`.
- Decisiones: las consultas `searchNormalized` y `searchByClinica` pasan a SQL nativo para que Hibernate no las procese con el parser HQL de ANTLR; ademÃƒÂ¡s se centralizan los fragmentos de normalizaciÃƒÂ³n en constantes con Unicode seguro para evitar mojibake en literales de acentos y se alinea la prueba al contrato real del flujo, donde `PacienteController` ya envÃƒÂ­a `qNormalizada` sin espacios ni acentos.
- Pendientes: redeploy en Render para confirmar que `PacienteRepository` ya no dispara `BeanCreationException`/`Java heap space` en el arranque del perfil `prod`.
- Archivos tocados:
- Decisiones:
- Pendientes:

---
### 2026-05-05 - Pacientes: busqueda por Enter tolerante a acentos, mayusculas y espacios en nombre completo
- Objetivo: hacer que la busqueda de `\/pacientes` encuentre correctamente expedientes al presionar `Enter` aunque el usuario escriba nombre+apellido con mayusculas/minusculas mezcladas, con acentos omitidos o con espacios intermedios variables.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/PacienteController.java`, `src/main/java/com/medident/medident/repositories/PacienteRepository.java`, `src/test/java/com/medident/medident/repositories/PacienteRepositorySearchByClinicaTest.java`.
- Decisiones: el controlador normaliza el texto de busqueda y agrega una ruta rapida para coincidencias exactas numericas (`DPI`/`ID`) antes del filtro amplio; el repositorio deja de depender de coincidencias literales por campo y ahora compara `nombres`, `apellidos`, `nombre+apellido`, `dpi`, `telefono` y `email` ignorando acentos, mayusculas/minusculas y espacios, tanto en listado paginado como en exportacion; se agregan pruebas JPA que congelan los casos `Juan cac` contra `Juan` + `Cac` y `JosÃƒÂ© ÃƒÂngel PÃƒÂ©rez NÃƒÂºÃƒÂ±ez` contra `jose angel perez nunez`.
- Pendientes: validacion manual en navegador con combinaciones reales como `Juan cac`, `juancac`, `JUAN   CAC`, `Jose Perez` y busquedas exactas por `ID`/`DPI` sobre el modulo `\/pacientes`.

---
### 2026-05-05 - Contabilidad: detalle honorarios agrupa filas por paciente con ID visual
- Objetivo: reducir la sobrecarga visual de la hoja `Detalle honorarios` manteniendo el detalle de honorarios por profesional.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/test/java/com/medident/medident/controllers/ContabilidadControllerReporteMensualExcelTest.java`.
- Decisiones: la hoja agrega columna `ID` correlativa por paciente/caso; `Fecha`, `Paciente`, `Procedimiento` y `HabitaciÃƒÂ³n` solo se muestran en la primera fila de cada grupo y las siguientes quedan en blanco con el mismo estilo para facilitar lectura; el total final se recorre a las nuevas columnas y la prueba unitaria valida explÃƒÂ­citamente el agrupado visual.
- Pendientes: validaciÃƒÂ³n manual exportando abril 2026 para confirmar que el espaciado visual del grupo se perciba bien con casos de muchos honorarios.

---
### 2026-05-05 - Inventario EnfermerÃƒÂ­a: recuperaciÃƒÂ³n visual y carga propia independiente
- Objetivo: recuperar en la vista de enfermerÃƒÂ­a los items que seguÃƒÂ­an existiendo en `inventario_enfermeria_items` aunque ya no aparecÃƒÂ­an en el listado, y completar la separaciÃƒÂ³n para que la carga por plantilla deje de depender de farmacia interna.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/resources/templates/medicamentos/enfermeria.html`.
- Decisiones: el listado vuelve a leer directamente `InventarioEnfermeriaItem` y usa la vista especÃƒÂ­fica `medicamentos/enfermeria`, con lo que se recuperan los stocks que habitaciones seguÃƒÂ­a consumiendo; la plantilla Excel ahora se genera desde el inventario real de enfermerÃƒÂ­a y la importaciÃƒÂ³n crea/actualiza `Medicamento` con `TipoFarmacia.ENFERMERIA` sincronizando su stock con `stockEnfermeria`, sin descuentos sobre farmacia interna; se retira el traslado desde interna en UI/backend y las operaciones restantes de enfermerÃƒÂ­a (`sumar/actualizar/eliminar`) ya no devuelven ni descuentan stock de farmacia interna.
- Pendientes: validaciÃƒÂ³n manual en navegador del listado recuperado, una importaciÃƒÂ³n real con la nueva plantilla propia de enfermerÃƒÂ­a y confirmaciÃƒÂ³n de que ya no aparece ni funciona el traslado desde interna.

---
### 2026-05-04 - Contabilidad: reporte mensual Excel ejecutivo con dashboard, subtotales y neto clÃƒÂ­nica
- Objetivo: transformar la exportaciÃƒÂ³n Excel del reporte mensual en un libro ejecutivo-contable con identidad visual institucional, separaciÃƒÂ³n entre ingresos cobrados, honorarios por pagar y neto real para clÃƒÂ­nica.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/test/java/com/medident/medident/controllers/ContabilidadControllerReporteMensualExcelTest.java`.
- Decisiones: la exportaciÃƒÂ³n pasa de 3 a 5 hojas (`Dashboard`, `Ingresos por origen`, `Honorarios por pagar`, `Detalle pacientes`, `Detalle honorarios`); el dashboard incorpora logo institucional, encabezados oscuros, KPIs visuales y bloque por mÃƒÂ©todo de pago; los detalles ahora resaltan celdas con bordes suaves, zebra striping, filtros reales y totales marcados; `Detalle pacientes` agrega `Tipo atenciÃƒÂ³n`, `Honorarios por pagar` y `Neto clÃƒÂ­nica`; los honorarios se resumen por doctor/rol/origen/mÃƒÂ©todo de pago y mantienen hoja auditable separada; se agrega prueba unitaria que congela la nueva estructura del workbook exportado.
- Pendientes: validaciÃƒÂ³n manual con un Excel real de abril 2026 para revisar logo, anchos, legibilidad de encabezados oscuros y lectura ejecutiva en escritorio.

---
### 2026-05-04 - Date picker global: tipografia compacta e icono de Farmacia
- Objetivo: compactar el texto de los date picker para que la fecha completa se vea mejor y reutilizar en general el estilo de Farmacia.
- Archivos tocados: `src/main/resources/static/css/app.css`, `src/main/resources/static/js/app.js`, `src/main/resources/templates/layout/page.html`, `src/main/resources/templates/farmacia/atencion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: el trigger global reduce fuente, padding e iconografia para mejorar legibilidad; `app.js` completa icono/calendario y caret en cualquier `md-date-picker` que todavia no lo traiga; Farmacia amplÃƒÂ­a el ancho util del filtro de fecha y baja un poco mÃƒÂ¡s su tipografia local; GM detalle y Emergencia dejan `-` como placeholder explicito en ingreso/egreso.
- Pendientes: validacion visual/manual en Farmacia, GM detalle y Emergencia para confirmar que no quede fecha truncada y que ingreso/egreso mantengan `-` cuando falta fecha completa.

### 2026-05-04 - Inventarios: enfermeria independiente y listas fisicas con agregar items
- Objetivo: desacoplar el inventario de enfermerÃƒÂ­a de farmacia interna y unificar el patrÃƒÂ³n visual/operativo de los inventarios fÃƒÂ­sicos.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/MedicamentoController.java`, `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/resources/templates/medicamentos/selector.html`, `src/main/resources/templates/medicamentos/interna.html`, `src/main/resources/templates/medicamentos/publico.html`, `src/main/resources/templates/medicamentos/nuevo.html`, `src/main/resources/templates/medicamentos/editar.html`, `src/main/resources/templates/medicamentos/insumos.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/test/java/com/medident/medident/controllers/MedicamentoControllerEnfermeriaSupportTest.java`.
- Decisiones: enfermerÃƒÂ­a ahora lista y opera sobre `Medicamento` con `TipoFarmacia.ENFERMERIA`, reutilizando el formato de farmacia interna sin depender de traslados desde interna; `MedicamentoController` incorpora tÃƒÂ­tulos, rutas, nombre de plantilla y PDF propios para enfermerÃƒÂ­a; el index general renombra tarjetas a `Farmacia de Uso Interno` y `Farmacia al PÃƒÂºblico`; los listados fÃƒÂ­sicos eliminan la columna `Activo`, agregan columna visual separada con `|` y suman acciÃƒÂ³n `Agregar Items` con modal centrado + blur para aumentar stock en interna, enfermerÃƒÂ­a, pÃƒÂºblico y sala de operaciones.
- Pendientes: validaciÃƒÂ³n visual/manual en navegador de los modales de `Agregar Items`, revisiÃƒÂ³n puntual de inventarios no fÃƒÂ­sicos si se desea extender el separador `|` a mÃƒÂ¡s catÃƒÂ¡logos secundarios.

### 2026-04-30 - Login: correccion de mojibake en mensajes y etiquetas
- Objetivo: eliminar nuevamente los problemas de tildes, signos y `ÃƒÂ±` en el flujo de login, especialmente en mensajes de error y textos del modal.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/resources/templates/login.html`, `src/test/java/com/medident/medident/config/SecurityConfigEncodingTest.java`.
- Decisiones: `SecurityConfig` normaliza mensajes crÃƒÂ­ticos con escapes Unicode seguros para evitar que futuras regrabaciones rompan `contraseÃƒÂ±a`, `dÃƒÂ­a` y el mensaje CSRF; `login.html` queda persistido en UTF-8 correcto para tÃƒÂ­tulo, modal, labels y cadenas de detecciÃƒÂ³n; se agrega prueba unitaria de encoding para congelar esos textos.
- Pendientes: validaciÃƒÂ³n visual en producciÃƒÂ³n del modal de login y revisiÃƒÂ³n futura de otros archivos con historial de mojibake fuera de este flujo.

### 2026-04-30 - Login/Sesiones: reemplazo automatico de la sesion mas antigua
- Objetivo: evitar bloqueos por limite de sesiones dejando pasar el nuevo login y cerrando la sesion mas antigua del mismo usuario.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/test/java/com/medident/medident/config/SecurityConfigSessionReplacementTest.java`.
- Decisiones: el `login` ya no rechaza el ingreso cuando el usuario supera su tope; ahora identifica la sesion activa mas antigua, la expira y conserva la sesion actual; se agrega prueba unitaria para validar que un usuario normal quede con 3 sesiones activas y que la mas vieja sea la expulsada.
- Pendientes: validacion funcional manual con el flujo real de dos equipos o navegadores para confirmar el comportamiento esperado del recambio.

### 2026-04-30 - Login/Sesiones: mensajes por causa y verificacion de persistencia al cerrar pestana
- Objetivo: dejar mensajes predeterminados claros en login y documentar por que las sesiones llegan rapido al limite.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/UserDetailsServiceImpl.java`, `src/main/resources/templates/login.html`.
- Decisiones: `SecurityConfig` ahora distingue el caso `sin turno activo`, mantiene mensajes separados para `fuera de horario`, `dia no permitido`, `usuario inactivo`, `usuario/contrasena incorrectos` y `limite de sesiones`; la verificacion tecnica confirma que cerrar solo la pestana no ejecuta `logout` y en produccion la sesion puede seguir viva hasta `server.servlet.session.timeout=8h`.
- Pendientes: definir si conviene bajar el timeout de sesion en produccion o agregar una estrategia explicita de limpieza para reducir falsos topes de 3 sesiones.

### 2026-04-30 - Pacientes/Atencion: vista rapida arriba + lista clasica abajo y autoguardado clinico
- Objetivo: combinar el dashboard rapido con la operativa tradicional del modulo de pacientes, y simplificar el flujo de atencion eliminando guardados manuales repetitivos.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`, `src/main/resources/templates/pacientes/atencion.html`.
- Decisiones: `\/pacientes` conserva tarjeta de vista rapida en la parte superior y recupera buscador+tabla clasica en bloque inferior; la seleccion de paciente para vista rapida se dispara desde boton por fila `Ver rapido`; en atencion se habilita autoguardado por debounce en formularios clinicos (`datos`, `historia`, `plan`) y se retiran botones `Guardar`, dejando `Finalizar Atencion`; el modal de finalizar se ajusta a mensaje explicito (Atencion/Laboratorio/Imagenes) con backdrop blur; en tab `Imagenes / Plan` se agrega acceso rapido `Crear Receta`.
- Pendientes: validacion UX manual de autoguardado (tiempos y concurrencia por pestaÃƒÆ’Ã‚Â±a) y confirmacion con equipo clinico de redaccion final del modal.

### 2026-04-30 - Pacientes dashboard: refinamiento visual y vista general por defecto
- Objetivo: mejorar legibilidad y percepciÃƒÆ’Ã‚Â³n de estado activo en el dashboard de pacientes, evitando autoselecciÃƒÆ’Ã‚Â³n de expediente al abrir el mÃƒÆ’Ã‚Â³dulo.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/PacienteController.java`.
- Decisiones: se ordena `Ficha rÃƒÆ’Ã‚Â¡pida` en pares limpios `campo | valor`; los estados activos de tarjeta paciente y tabs (`Resumen/Timeline`) pasan a azul marino con texto blanco; `Revisar duplicados` pasa a azul marino; se agrega botÃƒÆ’Ã‚Â³n `Info` en cabecera central con enlace a `\/pacientes/{id}/info`; se quita fallback a paciente inicial en controller para mostrar una vista general del mÃƒÆ’Ã‚Â³dulo con mini grÃƒÆ’Ã‚Â¡fica base cuando no hay selecciÃƒÆ’Ã‚Â³n.
- Pendientes: validar en navegador mÃƒÆ’Ã‚Â³vil que el bloque de barras del resumen general mantenga proporciones y que el botÃƒÆ’Ã‚Â³n `Info` no se superponga en anchos reducidos.

### 2026-04-29 - Pacientes: dashboard operativo con resumen clinico, timeline y acciones rapidas
- Objetivo: reemplazar `\/pacientes` como listado tradicional por una vista dashboard que permita buscar paciente, ver contexto clinico inmediato y ejecutar acciones clave sin navegar entre modulos.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/PacienteController.java`, `src/main/java/com/medident/medident/controllers/CitaController.java`.
- Decisiones: `\/pacientes` ahora renderiza layout de 3 paneles (busqueda/lista, resumen+timeline, acciones rapidas); se agregan endpoints de solo lectura `GET /pacientes/{id}/dashboard-resumen` y `GET /pacientes/{id}/dashboard-timeline`; `Agendar Consulta` redirige a `\/citas/nueva-consulta` con paciente registrado precargado mediante `tipoPaciente=REGISTRADO&pacienteId=...`; se conservan rutas existentes de atenciÃƒÆ’Ã‚Â³n/historial/receta sin romper contratos.
- Pendientes: validar UX final en navegador (desktop/movil), ajustar copy clÃƒÆ’Ã‚Â­nico segÃƒÆ’Ã‚Âºn feedback de mÃƒÆ’Ã‚Â©dicos y decidir si timeline debe incluir mÃƒÆ’Ã‚Â¡s tipos de eventos en V1.1.

### 2026-04-29 - Calendario: vista predeterminada cambia a Semana
- Objetivo: hacer que el mÃƒÆ’Ã‚Â³dulo `Calendario` abra por defecto en la vista semanal al entrar desde `/citas` o cuando no se envÃƒÆ’Ã‚Â­a un parÃƒÆ’Ã‚Â¡metro `view` vÃƒÆ’Ã‚Â¡lido.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/CitaController.java`.
- Decisiones: se cambia la redirecciÃƒÆ’Ã‚Â³n base de `/citas` a `view=semana`; `normalizeView` ahora cae a `semana` cuando `view` viene nulo o invÃƒÆ’Ã‚Â¡lido, manteniendo intactas las vistas existentes `dÃƒÆ’Ã‚Â­a`, `semana` y `mes`.
- Pendientes: validaciÃƒÆ’Ã‚Â³n manual en navegador confirmando que la sidebar abra `Semana` como pestaÃƒÆ’Ã‚Â±a activa y que `DÃƒÆ’Ã‚Â­a`/`Mes` sigan navegando normal.

### 2026-04-27 - GM/Emergencia: bloque Paciente recupera matriz de 4 filas bajo tipo de paciente
- Objetivo: corregir la regresiÃƒÆ’Ã‚Â³n de layout que dejÃƒÆ’Ã‚Â³ campos arrancando a la derecha de `Tipo de paciente` y mezclÃƒÆ’Ã‚Â³ `DiagnÃƒÆ’Ã‚Â³stico`/`MÃƒÆ’Ã‚Â©dico Tratante` con `TelÃƒÆ’Ã‚Â©fono`/`DPI`/`Correo`.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se toma como base el bloque previo sano; se elimina el contenedor extra que envolvÃƒÆ’Ã‚Â­a `Tipo de paciente` y `Buscar paciente`; se reconstruye la matriz con 4 filas fijas: `Nombres | Apellidos | Edad | SelecciÃƒÆ’Ã‚Â³n`, `TelÃƒÆ’Ã‚Â©fono | DPI | Correo ElectrÃƒÆ’Ã‚Â³nico`, `DiagnÃƒÆ’Ã‚Â³stico | MÃƒÆ’Ã‚Â©dico Tratante`, `Plan de Tratamiento | botones`.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual manual en navegador local tras reiniciar el servidor para confirmar que ambos templates rendericen la matriz correcta.

### 2026-04-27 - GM/Emergencia: paciente conserva nombres/apellidos y edad por unidad
- Objetivo: evitar que al actualizar datos del paciente se unan nombres y apellidos en el campo de nombres, y reemplazar el campo de meses por selector de unidad.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/test/java/com/medident/medident/model/GmHabitacionPacienteCamposTest.java`.
- Decisiones: GM agrega snapshot separado `pacienteNombres`/`pacienteApellidos` compatible con `pacienteNombre`; el autoguardado de GM conserva ambos campos; en GM y Emergencia la UI muestra `Edad` como numero positivo y `Unidad` como selector (`AÃƒÆ’Ã‚Â±os`, `Meses`, `DÃƒÆ’Ã‚Â­as`) mapeando meses al campo existente.
- Pendientes: validacion manual en navegador de ambas vistas confirmando actualizar paciente existente y guardar paciente nuevo con unidad `AÃƒÆ’Ã‚Â±os`/`Meses`.

### 2026-04-21 - Guia de migracion para nueva empresa (clon por empresa)
- Objetivo: documentar una ruta unica, ejecutable y reversible para adaptar el sistema a una nueva empresa y habilitar pruebas locales + preparacion de produccion.
- Archivos tocados: `docs/GUIA_MIGRACION_NUEVA_EMPRESA.md`.
- Decisiones: se define guia en 9 bloques (alcance, datos obligatorios, adaptacion tecnica minima, pruebas locales, produccion Render+Supabase, riesgos, checklist Go/No-Go, bitacora y comandos de referencia); se mantiene compatibilidad interna `com.medident...` y `medident.*` sin enfoque multitenant.
- Pendientes: completar datos reales de la nueva empresa (branding, dominio, correo, buckets y secretos) y ejecutar smoke test en entorno clonado.

### 2026-04-21 - GM/Emergencia: encabezado vuelve a flujo normal (sin sticky) y tarjeta centrada en contenedor propio
- Objetivo: retirar el comportamiento sticky del encabezado para evitar traslapes y dejar la tarjeta de encabezado centrada con separaciÃƒÆ’Ã‚Â³n uniforme dentro de su propio contenedor.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega `gm-head-container` (centrado con padding simÃƒÆ’Ã‚Â©trico de 4 lados), se mantiene la tarjeta de encabezado como bloque normal de la pÃƒÆ’Ã‚Â¡gina, `setupStickyHeadBehavior()` pasa a modo no-op (solo limpia clases/placeholders), y la navegaciÃƒÆ’Ã‚Â³n activa por scroll se recalibra usando offset del `topbar` sin lÃƒÆ’Ã‚Â³gica `fixed`.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual en ambas vistas (desktop + sidebar abierta) confirmando centrado del encabezado y que los hipervÃƒÆ’Ã‚Â­nculos sigan cambiando de estado al bajar por secciones.

### 2026-04-21 - GM/Emergencia: encabezado sin tarjeta visual y altura compacta
- Objetivo: quitar el aspecto de tarjeta del encabezado superior y compactar su altura para aprovechar mÃƒÆ’Ã‚Â¡s espacio vertical.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: el bloque superior deja de renderizarse como `card`; se conserva el contenedor dedicado (`gm-head-container`) y se imprimen tÃƒÆ’Ã‚Â­tulo/acciones/tabs directamente en ÃƒÆ’Ã‚Â©l con estilos planos (`background/border/shadow: none`) y paddings/mÃƒÆ’Ã‚Â¡rgenes reducidos en desktop y mÃƒÆ’Ã‚Â³vil.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual rÃƒÆ’Ã‚Â¡pida con sidebar abierta/cerrada para confirmar alineaciÃƒÆ’Ã‚Â³n y densidad vertical esperada.

### 2026-04-21 - Pacientes: busqueda en vivo server-side global y simplificacion de acciones
- Objetivo: hacer que la busqueda en vivo consulte toda la base de pacientes (no solo filas visibles en pagina) y simplificar acciones de filtro.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`.
- Decisiones: se elimina el boton `Buscar`; `liveSearch` ahora dispara envio del formulario con debounce (320ms) para reutilizar el filtro server-side existente (`/pacientes?buscar=...`), se retira la fila auxiliar de "coincidencias en esta pagina", y `Exportar Excel` cambia a fondo verde oscuro.
- Pendientes: validacion manual en navegador confirmando que al escribir se refresca listado desde servidor y que `Limpiar`/`Exportar Excel` mantienen el flujo esperado.

### 2026-04-20 - Cache busting global: `staticVersion` a `medident-static-v15`
- Objetivo: forzar recarga de estÃƒÆ’Ã‚Â¡ticos (`app.js`/`app.css`) tras ajustes de comportamiento en vistas de GM/Emergencia.
- Archivos tocados: `src/main/resources/templates/layout/page.html`.
- Decisiones: se incrementa `staticVersion` de `medident-static-v14` a `medident-static-v15`.
- Pendientes: validaciÃƒÆ’Ã‚Â³n rÃƒÆ’Ã‚Â¡pida en navegador con hard refresh para confirmar entrega de assets versionados.

### 2026-04-20 - GM/Emergencia: autoguardado inmediato de fecha/hora ingreso-egreso
- Objetivo: persistir en servidor `fechaHoraIngreso` y `fechaHoraEgreso` en el momento de seleccionar fecha/hora, sin esperar submit manual.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`.
- Decisiones: se amplÃƒÆ’Ã‚Â­a `POST /{id}/paciente/autoguardar` para aceptar `fechaHoraIngreso` y `fechaHoraEgreso`; `setupCanonicoFechaHora()` ahora sincroniza hidden + dispara autoguardado con debounce corto (250ms) al cambiar fecha/hora, enviando CSRF y mostrando estado en `gmAutoSaveStatus`.
- Pendientes: validaciÃƒÆ’Ã‚Â³n manual en ambas vistas confirmando persistencia inmediata al recargar y que no se rompa el autoguardado existente de diagnÃƒÆ’Ã‚Â³stico/plan.

### 2026-04-20 - GM detalle: script fuera de fragmento por cierre `</div>` extra
- Objetivo: restaurar la ejecuciÃƒÆ’Ã‚Â³n completa de JS en `gastos-medicos/habitaciones/detalle` para reactivar botones, modales y cargas de farmacia/insumos/laboratorios.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se elimina un `</div>` sobrante inmediatamente antes del bloque `<script>`; ese cierre adelantaba el fin de `th:fragment="content"` y dejaba el script fuera del DOM renderizado, causando `window.__gmTotalInterv = undefined`, ausencia de `fetch` a `/api/...` y botones sin respuesta.
- Pendientes: validaciÃƒÆ’Ã‚Â³n manual en navegador de GM detalle (hard refresh) confirmando que `window.__gmTotalInterv` ya tenga valor numÃƒÆ’Ã‚Â©rico y que los listados salgan de ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œCargando...ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â.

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
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual rÃƒÆ’Ã‚Â¡pida en formularios con date picker para confirmar consistencia del placeholder.

### 2026-04-20 - GM modal de ingreso: correccion de anidado HTML
- Objetivo: restaurar visibilidad del modal centrado+blur de ingreso requerido en Gastos MÃƒÆ’Ã‚Â©dicos.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se corrige cierre faltante de `</div>` en `gmModalPacienteRequerido` para evitar que `gmModalIngresoRequerido` quedara anidado dentro de un modal oculto.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual en GM repitiendo intento de agregar ÃƒÆ’Ã‚Â­tem sin ingreso.

### 2026-04-20 - Modal requerido: apertura server-side sin depender de JS
- Objetivo: garantizar visualizaciÃƒÆ’Ã‚Â³n del modal centrado+blur de ingreso/egreso requerido aunque el script del navegador falle.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: `gmModalIngresoRequerido` y `gmModalEgresoRequerido` ahora agregan `is-open` desde Thymeleaf con `th:classappend` cuando vienen flashes `showIngresoRequeridoModal`/`showEgresoRequeridoModal`.
- Pendientes: validar flujo final en navegador en ambos mÃƒÆ’Ã‚Â³dulos con cuenta sin ingreso y sin egreso.

### 2026-04-20 - GM/Emergencia: guard-rail server para ingreso/egreso con apertura modal por flash
- Objetivo: asegurar que el mensaje centrado+blur aparezca aunque falle cualquier validaciÃƒÆ’Ã‚Â³n JS en cliente.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: los endpoints de agregar ÃƒÆ’Ã‚Â­tems/honorarios y finalizar ahora validan en backend `fechaHoraIngreso`/`fechaHoraEgreso`; cuando falta dato se redirige con flash (`showIngresoRequeridoModal` / `showEgresoRequeridoModal`) y la vista abre automÃƒÆ’Ã‚Â¡ticamente el modal requerido al cargar.
- Pendientes: validar en QA ambos escenarios (agregar sin ingreso / finalizar sin egreso) en GM y Emergencia, incluyendo intento desde honorarios manuales.

### 2026-04-20 - GM/Emergencia: bloqueo por ingreso/egreso reforzado y cache busting global
- Objetivo: restaurar aviso de bloqueo al agregar ÃƒÆ’Ã‚Â­tems sin ingreso y al finalizar cuenta sin egreso en paciente ya asignado/registrado.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/layout/page.html`.
- Decisiones: validaciones de ingreso/egreso ahora priorizan el campo canÃƒÆ’Ã‚Â³nico oculto (`gmFechaHoraIngreso`/`gmFechaHoraEgreso`) para evitar falsos positivos en controles separados; en alta de honorarios se reemplaza `form.submit()` por `requestSubmit()` (con fallback) para no saltar bloqueos; se incrementa `staticVersion` a `medident-static-v13`.
- Pendientes: validaciÃƒÆ’Ã‚Â³n manual en navegador con hard refresh (Ctrl+F5) en GM y Emergencia para confirmar modales en casos sin ingreso/sin egreso.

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
- Decisiones: se agregan campos dinamicos para Cirujano/Ayudante/AnestesiÃƒÆ’Ã‚Â³logo/Instrumentista/Circulante con controles `+`/`x` pequenos apilados a la derecha (verde oscuro y rojo); se persisten como texto multilinea en `equipo_*`; PDF incorpora bloque de equipo, corrige etiquetas con acentos (`aÃƒÆ’Ã‚Â±os`, `EvoluciÃƒÆ’Ã‚Â³n`, `QuirÃƒÆ’Ã‚Âºrgico`, `TÃƒÆ’Ã‚Â­tulo`) y omite secciones de entradas guardadas sin datos.
- Pendientes: validacion funcional en UI para multiples filas por rol y revision visual de PDF con casos reales de hospitalizacion y cirugia directa.

### 2026-04-19 - Notas de evoluciÃƒÆ’Ã‚Â³n: exportaciÃƒÆ’Ã‚Â³n PDF solo con entradas guardadas y opciÃƒÆ’Ã‚Â³n de imÃƒÆ’Ã‚Â¡genes
- Objetivo: al exportar desde Notas de EvoluciÃƒÆ’Ã‚Â³n, imprimir solo entradas guardadas de evoluciÃƒÆ’Ã‚Â³n y permitir incluir imÃƒÆ’Ã‚Â¡genes adjuntas solo cuando existan.
- Archivos tocados: `CirugiasController`, `HabitacionNotasOperatoriasController`, `templates/gastos-medicos/habitaciones/notas-evolucion-cuenta.html`.
- Decisiones: en PDF general de notas operatorias se elimina la secciÃƒÆ’Ã‚Â³n duplicada `EvoluciÃƒÆ’Ã‚Â³n (Nota actual)` y queda solo `EvoluciÃƒÆ’Ã‚Â³n (Entradas guardadas)`; en Notas de EvoluciÃƒÆ’Ã‚Â³n se agregan dos botones: `Exportar Notas a PDF` (todo) y `Exportar Notas de EvoluciÃƒÆ’Ã‚Â³n` (solo evoluciÃƒÆ’Ã‚Â³n, morado), ambos con modal centrado+blur para incluir imÃƒÆ’Ã‚Â¡genes ÃƒÆ’Ã‚Âºnicamente cuando existen.
- Pendientes: validar en QA PDF de evoluciÃƒÆ’Ã‚Â³n con 0/1/N imÃƒÆ’Ã‚Â¡genes y confirmar paginaciÃƒÆ’Ã‚Â³n visual cuando hay muchas imÃƒÆ’Ã‚Â¡genes.

### 2026-04-19 - PDF notas: normalizaciÃƒÆ’Ã‚Â³n de tildes y sÃƒÆ’Ã‚Â­mbolos
- Objetivo: eliminar mojibake en textos exportados a PDF (acentos, ÃƒÆ’Ã‚Â± y viÃƒÆ’Ã‚Â±etas).
- Archivos tocados: `CirugiasController`.
- Decisiones: se normalizan literales del generador PDF usando escapes Unicode (`\u00..`) para evitar dependencia de codificaciÃƒÆ’Ã‚Â³n del archivo fuente.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual con muestra real de PDF descargado en navegador.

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
- Objetivo: corregir definitivamente acentos, tildes, ÃƒÆ’Ã‚Â± y simbolos corruptos que estaban saliendo peor en PDF/Excel de notas.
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
- Decisiones: en "Registro afectado" se normaliza etiqueta para mostrar solo nombre de habitacion (removiendo duplicado "HabitaciÃƒÆ’Ã‚Â³n HabitaciÃƒÆ’Ã‚Â³n" y sufijo de id `(#...)`); se recentran encabezados/datos de "Fecha y hora" y "Detalle"; boton "Ver detalle" queda centrado; se redistribuyen anchos de columnas para hacer mas estrechas Fecha/Estado y ampliar Resumen.
- Pendientes: validacion visual en navegador con distintos largos de texto para confirmar que no haya truncamientos no deseados.

### 2026-04-21 - GM/Emergencia: navegaciÃƒÆ’Ã‚Â³n lateral por secciones y ampliaciÃƒÆ’Ã‚Â³n de listados a 15
- Objetivo: reducir scroll manual en cuentas largas con acceso rÃƒÆ’Ã‚Â¡pido por secciones y mejorar visibilidad/selecciÃƒÆ’Ã‚Â³n de items frecuentes en farmacia e insumos.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega sidebar derecho fijo con botones por secciÃƒÆ’Ã‚Â³n (estado activo dinÃƒÆ’Ã‚Â¡mico por scroll + click), se mantiene compatibilidad con tabs superiores existentes, se amplÃƒÆ’Ã‚Â­a a 15 el despliegue inicial en Farmacia Global/Farmacia al PÃƒÆ’Ã‚Âºblico/HospitalizaciÃƒÆ’Ã‚Â³n e insumos, y se agrega contenedor con scroll vertical visible para la tabla de items agregados en Farmacia Global.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual en navegador desktop/mÃƒÆ’Ã‚Â³vil para confirmar superposiciÃƒÆ’Ã‚Â³n nula del sidebar y fluidez del resaltado activo en scroll prolongado.

### 2026-04-21 - GM/Emergencia: criterio server-side deterministico por frecuencia real para top de farmacia/insumos
- Objetivo: mover al backend el criterio de priorizacion para que los listados iniciales de Farmacia Global/Farmacia al PÃƒÆ’Ã‚Âºblico/HospitalizaciÃƒÆ’Ã‚Â³n e insumos sean estables y basados en uso real.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/MedicamentoRepository.java`, `src/main/java/com/medident/medident/services/GmFarmaciaInternaService.java`, `src/main/java/com/medident/medident/controllers/GmFarmaciaInternaApiController.java`, `src/main/java/com/medident/medident/controllers/EmFarmaciaExternaApiController.java`, `src/main/java/com/medident/medident/repositories/InsumoRepository.java`, `src/main/java/com/medident/medident/services/InsumoService.java`, `src/main/java/com/medident/medident/controllers/InsumoApiController.java`.
- Decisiones: farmacia interna/publica ahora se ordena por suma historica de cantidad consumida/vendida (subquery sobre `VentaFarmaciaDetalle`) con desempate por nombre; insumos se ordenan por frecuencia acumulada de historico GM (`insumosDetalleJson`) + cuentas activas GM/EM (`cargosExtras` tipo `INSUMO`) y desempate deterministico por titulo/id; los endpoints API de insumos y farmacia elevan limite a 15.
- Pendientes: validacion funcional en navegador con datos reales para confirmar que el top refleja patron operativo esperado por clinica y ajustar ventana temporal si se requiere (actual 18 meses en insumos).

### 2026-04-21 - GM/Emergencia: navegaciÃƒÆ’Ã‚Â³n superior sticky (sin sidebar) y botÃƒÆ’Ã‚Â³n limpiar con icono
- Objetivo: recuperar espacio horizontal eliminando sidebar, mantener navegaciÃƒÆ’Ã‚Â³n rÃƒÆ’Ã‚Â¡pida desde hipervÃƒÆ’Ã‚Â­nculos superiores y mejorar acciÃƒÆ’Ã‚Â³n de limpieza con iconografÃƒÆ’Ã‚Â­a compacta.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se retira sidebar lateral; la barra de hipervÃƒÆ’Ã‚Â­nculos superior pasa a contenedor `sticky` con estilo activo/inactivo institucional (activo verde oscuro con texto blanco, inactivo blanco con contorno verde grueso), animaciÃƒÆ’Ã‚Â³n hover y estado activo sincronizado por scroll + click con offset por altura sticky para evitar secciones tapadas; botÃƒÆ’Ã‚Â³n superior `Limpiar habitaciÃƒÆ’Ã‚Â³n` cambia a versiÃƒÆ’Ã‚Â³n circular rojo oscuro con icono de escoba y `aria-label`/`title` de accesibilidad.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual final en navegador con distintas resoluciones para calibrar con precisiÃƒÆ’Ã‚Â³n la distancia `top` del sticky respecto al header global.

### 2026-04-21 - GM/Emergencia: encabezado sticky completo y correcciÃƒÆ’Ã‚Â³n de hipervÃƒÆ’Ã‚Â­nculos por scroll/click
- Objetivo: fijar el bloque superior completo (tÃƒÆ’Ã‚Â­tulo + acciones + navegaciÃƒÆ’Ã‚Â³n), recuperar navegaciÃƒÆ’Ã‚Â³n funcional por anclas y depurar espacio en Emergencia.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se convierte en sticky el encabezado completo solicitado; los hipervÃƒÆ’Ã‚Â­nculos superiores vuelven a navegaciÃƒÆ’Ã‚Â³n nativa por ancla (sin bloqueo de click) y el estado activo se sincroniza con `scroll/hash`; se agrega `scroll-margin-top` en secciones para compensar el sticky; en Emergencia se elimina el hipervÃƒÆ’Ã‚Â­nculo `Encamamiento` de la barra superior.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual en navegador con scroll largo para confirmar offsets exactos del sticky segÃƒÆ’Ã‚Âºn resoluciÃƒÆ’Ã‚Â³n.

### 2026-04-23 - GM/Emergencia/Laboratorios/Pacientes: ajuste de encabezado, top de laboratorios y bÃƒÆ’Ã‚Âºsqueda por Enter
- Objetivo: eliminar duplicaciÃƒÆ’Ã‚Â³n de texto en encabezado de habitaciÃƒÆ’Ã‚Â³n, actualizar laboratorios a top 10 por uso y quitar la bÃƒÆ’Ã‚Âºsqueda en vivo del listado de pacientes para evitar recargas por cada tecla.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/LaboratorioApiController.java`, `src/main/java/com/medident/medident/services/LaboratorioService.java`.
- Decisiones: el tÃƒÆ’Ã‚Â­tulo ahora muestra solo el nombre limpio de habitaciÃƒÆ’Ã‚Â³n (sin prefijo duplicado `Habitacion`); en GM/Emergencia se sube de 5 a 10 el despliegue inicial/render de laboratorios; se implementa `LaboratorioService` con orden determinÃƒÆ’Ã‚Â­stico por uso real (histÃƒÆ’Ã‚Â³rico + cuentas activas GM/EM) y lÃƒÆ’Ã‚Â­mite 10 en API; en Pacientes se elimina el debounce/input listener para mantener bÃƒÆ’Ã‚Âºsqueda solo con Enter (submit del formulario).
- Pendientes: validaciÃƒÆ’Ã‚Â³n manual en UI de GM/Emergencia para confirmar que el top inicial de laboratorios refleja prioridades operativas esperadas por clÃƒÆ’Ã‚Â­nica.

### 2026-04-23 - Dev local: Supabase queda desactivado por perfil aunque existan variables globales
- Objetivo: evitar caÃƒÆ’Ã‚Â­da de arranque en entorno `dev` por variables `SUPABASE_*` globales del sistema, manteniendo Supabase exclusivo de producciÃƒÆ’Ã‚Â³n.
- Archivos tocados: `src/main/java/com/medident/medident/config/SupabaseConfig.java`.
- Decisiones: en `supabaseRestClient(...)` se fuerza `supabase.storage.enabled=false` cuando el perfil activo es `dev`; ademÃƒÆ’Ã‚Â¡s, el `RestClient` en modo storage desactivado se construye sin headers de Supabase y con base URL segura por defecto (`http://localhost`) para evitar NPE por `supabase.url` ausente.
- Pendientes: validar en IntelliJ (perfil `dev`) que el arranque ya no falle por `supabase.storage.bucket.*` aunque haya variables `SUPABASE_*` en el entorno de usuario.

### 2026-04-24 - Paciente registrado: scroll invisible en listas de coincidencias (GM, Emergencia, Nueva Consulta, Nuevo Procedimiento)
- Objetivo: habilitar desplazamiento cuando hay muchas coincidencias al buscar paciente registrado, manteniendo la barra de scroll oculta para preservar el diseÃƒÆ’Ã‚Â±o.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/citas/nueva-consulta.html`, `src/main/resources/templates/citas/nuevo-procedimiento.html`.
- Decisiones: en los paneles de sugerencias de paciente (`.gm-ac-panel`, `.ac-list`, `.suggest-list`) se reemplaza `overflow` bloqueante por `overflow-y:auto` + `overflow-x:hidden` y se aplica ocultamiento cross-browser de barra (`scrollbar-width:none`, `-ms-overflow-style:none`, `::-webkit-scrollbar{width:0;height:0}`) para mantener scroll funcional sin barra visible.
- Pendientes: validaciÃƒÆ’Ã‚Â³n manual en UI con bÃƒÆ’Ã‚Âºsquedas de 6+ coincidencias (ej. "Sebastian") en los cuatro flujos para confirmar comportamiento consistente con mouse wheel/touchpad/tÃƒÆ’Ã‚Â¡ctil.

### 2026-04-24 - Consultas: acciÃƒÆ’Ã‚Â³n "Paciente" renombrada a "Atencion" con estilo azul marino
- Objetivo: ajustar la acciÃƒÆ’Ã‚Â³n por fila en el mÃƒÆ’Ã‚Â³dulo de Consultas para que el acceso al expediente/atenciÃƒÆ’Ã‚Â³n del paciente use la etiqueta "Atencion" con identidad visual solicitada (azul marino + texto blanco).
- Archivos tocados: `src/main/resources/templates/citas/consultas.html`.
- Decisiones: se renombra el texto del enlace de acciÃƒÆ’Ã‚Â³n de `Paciente` a `Atencion`; se agrega clase dedicada `.action-link-atencion` con fondo/borde `#0b1f3f`, texto blanco y hover `#0a1830`, manteniendo `Editar` y eliminar sin cambios.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual en lista de consultas para confirmar contraste/legibilidad en escritorio y mÃƒÆ’Ã‚Â³vil.

### 2026-04-27 - GM/Emergencia: campo manual de Dr. asignado y ajuste compacto en tarjetas
- Objetivo: agregar `Dr. asignado` en el bloque de paciente de Gastos MÃƒÆ’Ã‚Â©dicos y Emergencia, hacerlo visible en tarjetas de habitaciones y subir un poco la altura de `Plan de Tratamiento`.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/model/EmHabitacion.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/lista.html`, `src/main/resources/templates/emergencia/lista.html`.
- Decisiones: `doctorAsignado` se persiste como texto manual en ambas entidades, viaja por submit normal y autoguardado junto con diagnÃƒÆ’Ã‚Â³stico/plan; en detalle se ubica debajo de DiagnÃƒÆ’Ã‚Â³stico y `Plan de Tratamiento` sube a `rows=3` con altura mÃƒÆ’Ã‚Â­nima; en las tarjetas se compacta la primera fila para mostrar `Estado | Dr.` sin aumentar tamaÃƒÆ’Ã‚Â±o del card, usando truncado para nombres largos.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual/manual en navegador de ambos mÃƒÆ’Ã‚Â³dulos para confirmar que la fila `Estado | Dr.` mantiene orden y no desborda con nombres extensos.
### 2026-04-27 - PDF institucional: verde y azul mÃƒÆ’Ã‚Â¡s pÃƒÆ’Ã‚Â¡lidos para impresiÃƒÆ’Ã‚Â³n
- Objetivo: suavizar los tonos principales de exportaciÃƒÆ’Ã‚Â³n PDF para mejorar legibilidad y resultado en impresora sin romper la identidad institucional.
- Archivos tocados: `src/main/java/com/medident/medident/services/pdf/PdfEstiloInstitucional.java`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/controllers/CirugiasController.java`.
- Decisiones: se aclaran los colores base `COLOR_BANNER` y `COLOR_HEADER_TABLA` junto con su borde institucional; ademÃƒÆ’Ã‚Â¡s, Contabilidad y CirugÃƒÆ’Ã‚Â­as dejan de usar valores RGB duros para reutilizar la paleta centralizada y mantener consistencia entre exportables.
- Pendientes: validaciÃƒÆ’Ã‚Â³n visual con 1-2 PDFs reales impresos o en vista previa para confirmar que el contraste siga siendo cÃƒÆ’Ã‚Â³modo con texto blanco.
### 2026-05-04 - GM/Emergencia: listas unificadas con dÃƒÂ­a/hora real por item y botones verdes de agregado
- Objetivo: unificar el patrÃƒÂ³n visual de listas agregadas en GM y Emergencia para Farmacia Global, Farmacia al PÃƒÂºblico, HospitalizaciÃƒÂ³n/Insumos, Laboratorios y Honorarios, mostrando `dÃƒÂ­a | hora | detalle` por fila y mejorando la legibilidad operativa.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/model/EmHabitacion.java`, `src/main/java/com/medident/medident/model/GmHonorarioMedicoItem.java`, `src/main/java/com/medident/medident/model/EmHonorarioMedicoItem.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: `CargoExtra` y `HonorarioMedicoItem` ahora guardan `fechaAgregado` real al crear registros nuevos; Farmacia reutiliza su timestamp existente; controllers exponen mapas de `dia/hora` con fallback legacy uniforme (`Sin fecha`, `--:--`) sin inventar fechas histÃƒÂ³ricas; las tablas mantienen compatibilidad pero convierten la primera columna en un bloque visual consistente con mini-tÃƒÂ­tulo del dÃƒÂ­a, hora y separador `|`; los botones de agregar/seleccionar adoptan clase dedicada verde claro con borde verde oscuro para no contaminar otros `btn-primary`.
- Pendientes: validaciÃƒÂ³n manual en navegador de ambas pantallas para confirmar alineaciÃƒÂ³n vertical del separador, lectura de filas antiguas sin timestamp y consistencia visual de botones verdes en escritorio/mÃƒÂ³vil.



### 2026-05-11 - Contabilidad: Excel de Gastos Internos con portada elegante y subtotal por categoria
- Objetivo: mejorar la exportacion Excel del reporte de Gastos Internos con portada institucional (logo + encabezado ejecutivo) y subtotalizacion por categoria tanto en Resumen como en la hoja Detalle.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/resources/templates/contabilidad/reporte-gastos-internos.html`.
- Decisiones: en Excel se aplico portada con logo institucional, titulo/subtitulo, fecha de generacion y bloque de KPI; en Resumen se agrego seccion de subtotales por categoria; en Detalle se agrupan filas por categoria y se inserta fila de subtotal por cada grupo con formato destacado; en UI la columna `Categoria` ahora es presionable y activa/desactiva subtotal dinamico por categoria sobre las filas visibles.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validacion visual de UX en la tabla cuando se activa "Categoria (Subtotal activo)" para confirmar preferencia operativa del equipo contable.

### 2026-05-12 - Historial financiero por habitaciÃ³n: recuperaciÃ³n de acciones, mÃ©todo de pago y agrupaciÃ³n correcta por habitaciÃ³n
- Objetivo: corregir regresiÃ³n visual/funcional donde no aparecÃ­an acciones (restaurar/eliminar), el mÃ©todo de pago y los encabezados por habitaciÃ³n quedaban separados de sus pacientes.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`.
- Decisiones: se repone `esAdmin` en el `Model` para habilitar render de acciones de eliminaciÃ³n en UI; el filtro por habitaciÃ³n ahora consulta cobros/resÃºmenes con IDs de fallback (caso mapeo de habitaciÃ³n de emergencia) para evitar vacÃ­os al seleccionar una habitaciÃ³n especÃ­fica; `formatMetodoPagoLabel` normaliza etiquetas (`Efectivo`, `Tarjeta`, `Transferencia`, `Mixto`) para que la tabla de pagos pinte correctamente; en la vista, el encabezado de habitaciÃ³n y sus pacientes/cobros se renderizan dentro del mismo ciclo para evitar que los tÃ­tulos aparezcan agrupados arriba y las filas aparte.
- Pendientes: validaciÃ³n visual en producciÃ³n en ambos modos (`todas` y habitaciÃ³n especÃ­fica) para confirmar que cuentas histÃ³ricas antiguas sin `resumenUuid` mantengan al menos acciÃ³n PDF y mÃ©todo de pago cuando exista cobro asociado.

### 2026-05-12 - Backup General: flujo simplificado local con restauraciÃ³n desde carpeta y doble confirmaciÃ³n
- Objetivo: reducir complejidad operativa del submÃ³dulo dejando un flujo directo: generar backup, descargar a computadora local y restaurar desde archivos locales cuando sea necesario.
- Archivos tocados: `src/main/resources/templates/general/backup-general.html`, `src/main/java/com/medident/medident/controllers/GeneralController.java`.
- Decisiones: se elimina el bloque visual `Estado de conexiÃ³n`; se conserva generaciÃ³n y descarga de backups por punto; se agrega endpoint `POST /general/backup/restore-local` que acepta archivo `.7z` directo o carpeta de archivos (detectando el `.7z`), ejecuta `restore.ps1` con archivo temporal y exige doble confirmaciÃ³n (`RESTAURAR` y `SI RESTAURAR`); se mantiene opciÃ³n de restauraciÃ³n completa o solo documentos.
- 2026-06-11: Inventarios hijos (Enfermeria/Sala) ahora muestran modal centrado con blur cuando no se puede agregar stock desde Uso Interno por disponibilidad insuficiente. Se atrapa la validacion de `InventarioEnfermeriaController#sumarStock` para convertir el rechazo del servicio en `flash msgError`, y las vistas `medicamentos/enfermeria.html` e `inventario-sala-operaciones/interna.html` renderizan un modal server-side de error al recargar. Verificacion: `./mvnw.cmd -q -Dtest=InventarioHijoAlertasTest test` (OK) y `./mvnw.cmd -q -DskipTests compile` (OK).

- Pendientes: validaciÃ³n manual en navegador objetivo de soporte para selecciÃ³n de carpeta (`webkitdirectory`) y confirmaciÃ³n funcional con un backup real reciente.


- 2026-05-12: Calendario (/citas/calendario) corrige error 500 por LazyInitializationException de Doctor al mapear citas. CitaRepository ahora usa EntityGraph con paciente, doctorAgenda y doctor en findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc para cargar relaciones dentro de la sesion activa. Validado con mvn -q -DskipTests compile OK.

- 2026-05-12: Calendario refuerza fix de LazyInitializationException agregando @Transactional(readOnly=true) en GET /citas/calendario para mantener sesiÃ³n activa durante el mapeo de Doctor/DoctorAgenda. CompilaciÃ³n: mvn -q -DskipTests compile OK.

- 2026-05-12: Hotfix estabilidad post-hardening seguridad para errores 500 por LazyInitializationException en producciÃ³n: FarmaciaAtencionController /farmacia/atencion se ejecuta en transacciÃ³n de lectura; PacienteController /pacientes/{id}/historial se ejecuta en transacciÃ³n readOnly; VentaFarmaciaRepository carga pagosDetalle con EntityGraph en consulta diaria. CompilaciÃ³n: mvn -q -DskipTests compile OK.

- 2026-05-12: Hardening integral post-seguridad para eliminar 500 por bloqueos/validaciones y lazy loading: se habilita open-in-view en prod (con override por env), se alinea acceso web de /pacientes/** con roles operativos (MOD_EMERGENCIA_247 y MOD_GASTOS_MEDICOS), y se agrega GlobalExceptionHandler para traducir excepciones de negocio/permisos a 400/401/403/404 en lugar de 500 (JSON en API y redirect con flash en MVC). CompilaciÃ³n: mvn -q -DskipTests compile OK.

- 2026-05-12: Ajuste final de GlobalExceptionHandler para manejar NoResourceFoundException como 404 (sin convertir a 500), preservando pruebas de autorizaciÃ³n API y evitando falsos positivos de seguridad.

### 2026-05-12 - Inventario EnfermerÃ­a: habilita alta directa con botÃ³n Nuevo registro
- Objetivo: permitir crear un Ã­tem nuevo directamente desde Inventario de EnfermerÃ­a, ya que en la pantalla principal no existÃ­a acceso para alta individual.
- Archivos tocados: src/main/resources/templates/medicamentos/enfermeria.html, src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java.
- Decisiones: se agrega botÃ³n visible Nuevo registro en acciones de cabecera apuntando a @{/medicamentos/nuevo(tipoFarmacia=)}; la ruta legacy GET /medicamentos/enfermeria/nuevo se deja funcional redirigiendo al flujo estÃ¡ndar (/medicamentos/nuevo?tipoFarmacia=ENFERMERIA) para evitar vista faltante (medicamentos/enfermeria-nuevo).
- VerificaciÃ³n: ./mvnw.cmd -q -DskipTests compile (OK).
- Pendientes: validar en UI que el botÃ³n abra el formulario y que, al guardar, el nuevo Ã­tem aparezca en el listado de enfermerÃ­a.

### 2026-05-12 - Inventarios padre-hijo: EnfermerÃ­a y Sala operan desde Uso Interno con importaciÃ³n por plantilla padre
- Objetivo: convertir Uso Interno en inventario padre operativo y que EnfermerÃ­a + Sala de Operaciones reciban stock mediante movimientos que descuentan del padre.
- Archivos tocados: src/main/java/com/medident/medident/model/InventarioEnfermeriaItem.java, src/main/java/com/medident/medident/model/InventarioSalaOperaciones.java, src/main/java/com/medident/medident/repositories/InventarioEnfermeriaItemRepository.java, src/main/java/com/medident/medident/repositories/InventarioSalaOperacionesRepository.java, src/main/java/com/medident/medident/config/InventarioPadreHijoMigration.java, src/main/java/com/medident/medident/services/InventarioPadreHijoService.java, src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java, src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java, src/main/resources/templates/inventario-sala-operaciones/interna.html.
- Decisiones: se agrega vÃ­nculo fijo parent_medicamento_id en hijos (migraciÃ³n Java idempotente); gregar/sumar en EnfermerÃ­a y gregar-stock en Sala descuentan stock desde padre; suggest de EnfermerÃ­a busca en Uso Interno.
- Plantillas/importaciÃ³n: 	emplate-excel en EnfermerÃ­a y Sala ahora se basa en inventario padre con columnas Padre ID | Nombre | PresentaciÃ³n | Disponible en Uso Interno | Cantidad para hijo; importaciÃ³n procesa filas vÃ¡lidas y omite invÃ¡lidas, con resumen de procesadas/aplicadas/error.
- Errores: se habilita descarga de no importados en Sala (/inventario/sala-operaciones/no-importados-excel) y se conserva en EnfermerÃ­a, incluyendo fila, nombre, presentaciÃ³n, cantidad y motivo.
- VerificaciÃ³n: ./mvnw.cmd -q -DskipTests compile (OK).
- Pendientes: validar flujo UI completo en ambos hijos (nuevo registro/manual + importar en modos Agregar/Sustituir) con casos de stock insuficiente y revisar textos UTF-8 visibles en modales.

### 2026-05-12 - Backup General: ZIP estructurado nativo en Java (sin PowerShell) con restauraciÃ³n por manifest
- Objetivo: eliminar dependencia de scripts PowerShell para el flujo web de `General/Backup` y habilitar backup/restauraciÃ³n end-to-end con `.zip` estructurado por mÃ³dulos.
- Archivos tocados: `src/main/java/com/medident/medident/services/GeneralBackupService.java`, `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/backup-general.html`.
- Decisiones: se crea `GeneralBackupService` para generar `BackupGeneralddMMyyyyNoN.zip` en `backupRootLocal/archives`, con `manifest.json` versionado, resumen por mÃ³dulos y checksum SHA-256 por archivo exportado; se exportan tablas existentes del pack clÃ­nico-operativo y, en `Pacientes`, subcarpetas por paciente (`Nombre_Apellido__ID`) con `paciente_bundle.json`; `GeneralController` cambia `POST /general/backup/run` a ejecuciÃ³n nativa Java y `POST /general/backup/restore-local`/`POST /general/backup/restore` a restauraciÃ³n desde ZIP validando manifest y rutas seguras anti path traversal; UI migra de `.7z` a `.zip` y corrige textos con mojibake.
- VerificaciÃ³n: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: ejecutar prueba funcional en UI (generar, descargar y restaurar ZIP real) y correr gate `codex-security` en sesiÃ³n con herramientas del plugin disponibles.

### 2026-05-13 - Backup General: estabilizacion de pool JDBC en produccion
- Objetivo: eliminar falla recurrente `Failed to obtain JDBC Connection` al ejecutar `General/Backup` en produccion.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: se incrementa `spring.datasource.hikari.maximum-pool-size` de `1` a `4` para dar margen de concurrencia al flujo de backup y evitar agotamiento de la unica conexion disponible durante ejecuciones web simultaneas.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: desplegar a produccion y validar ejecucion real de `Ejecutar Backup General Ahora` con generacion y descarga de ZIP.

- 2026-05-14: Inventario Sala de Operaciones corrige listado por clinica en vista principal (filtra por parentMedicamentoId valido y pertenencia a clinica actual), alineando el total con el modelo padre-hijo de Uso Interno/Enfermeria y evitando conteos inflados por registros legacy/globales.

### 2026-06-09 - GM/Emergencia: cantidades directas en cuentas y eliminacion parcial
- Objetivo: quitar confirmacion de duplicado en farmacia global/publico y facilitar ajuste de cantidades por fila en cuentas de Gastos Medicos y Emergencia.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: farmacia interna/publico deja de abrir modal de item duplicado y vuelve a sumar directo sobre el item existente; se agregan endpoints/servicios para ajustar cantidad con delta (`+/-`) en farmacia e insumos sin recargar por cada click (debounce en frontend); eliminar en filas con cantidad mayor a 1 abre modal para elegir cuantas unidades quitar o eliminar todo; el modal de duplicado permanece solo para insumos; se preserva ancla/tab activa con `data-keep-hash` y se agregan `csrf` hidden en formularios nuevos.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en navegador el comportamiento visual del debounce `+/-` y el modal de eliminacion parcial con stock real en ambos modulos.

### 2026-06-09 - GM/Emergencia: farmacia agrega siempre una nueva linea por administracion
- Objetivo: permitir que cada uso del boton `Agregar` en farmacia cree una fila nueva con su propia fecha/hora, aunque sea el mismo medicamento.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`.
- Decisiones: se elimina la fusion automatica por medicamento/origen en farmacia para GM y Emergencia; el boton `Agregar` siempre crea una nueva linea y los controles `+/-` quedan como mecanismo para ajustar esa linea especifica; auditoria vuelve a registrar `ADICION` en este flujo.
- Pendientes: validar en UI que dos altas consecutivas del mismo medicamento generen dos filas separadas con timestamps distintos y que `+/-` siga operando sobre la fila correcta.

### 2026-08-09 - Navegacion y tarjetas visibles segun permisos
- Objetivo: enfocar la interfaz de cada usuario mostrando solo los modulos y submodulos que tiene asignados.
- Archivos tocados: `src/main/resources/templates/layout/sidebar.html`, `src/main/resources/templates/contabilidad/index.html`, `src/main/resources/templates/certificaciones/lista.html`, `src/main/resources/templates/general/index.html`, `src/test/java/com/medident/medident/controllers/NavegacionPermisosTemplateTest.java`.
- Decisiones: `Inicio` permanece visible para toda sesion autenticada; cada enlace del sidebar requiere ADMIN o el permiso padre exacto; Pacientes no se muestra por permisos auxiliares de Emergencia/Gastos Medicos; las tarjetas sin permiso dejan de renderizarse y los selectores muestran un estado vacio cuando no hay submodulos asignados. Inventario conserva sus ocho filtros y estado vacio existentes. No se modifican rutas ni reglas de Spring Security.
- Verificacion: `./mvnw.cmd -q '-Dtest=NavegacionPermisosTemplateTest,SecurityConfigApiAuthorizationTest' test` (OK); `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validacion visual opcional con cuentas reales ADMIN y restringida.

### 2026-08-09 - Alertas descartadas: constraint compatible con inventarios hijos
- Objetivo: corregir el fallo de produccion que impedia descartar alertas de Carrito Rojo y Uso de Paciente Interno.
- Hallazgo: la prueba real de Carrito Rojo fue rechazada por PostgreSQL con `alertas_stock_descartadas_inventario_origen_check`; la restriccion legacy no admitia `CARRITO_ROJO` ni `USO_PACIENTE_INTERNO`.
- Archivos tocados: `src/main/java/com/medident/medident/config/AlertaStockOrigenConstraintMigration.java`, `src/test/java/com/medident/medident/config/AlertaStockOrigenConstraintMigrationTest.java`.
- Decisiones: se agrega migracion de arranque idempotente, protegida por existencia de tabla, que sincroniza el CHECK con todos los valores de `AlertaStockDescartada.InventarioOrigen`; no elimina alertas ni modifica stock. La semantica de descarte y reaparicion permanece sin cambios.
- Verificacion: `./mvnw.cmd -q '-Dtest=AlertaStockOrigenConstraintMigrationTest,InventarioHijoAlertasTest' test` (OK); `./mvnw.cmd -q -DskipTests compile` (OK); arranque local contra PostgreSQL y puerto 10000 (OK).
- Pendientes: desplegar la version y repetir el descarte masivo de Carrito Rojo en produccion.

### 2026-08-31 - Historial financiero y Cirugia Menor: orden natural y totales diarios
- Objetivo: recuperar el orden vertical numerico de las habitaciones en el Historial Financiero y mostrar en Cirugia Menor los totales de las cuentas cerradas durante la fecha seleccionada.
- Hallazgos: el historial comparaba los nombres como texto, colocando `Habitacion No.10` antes de `Habitacion No.2`; el resumen diario de Cirugia Menor filtraba por el literal `cirugia-menor`, aunque los cierres persisten el nombre visible de la habitacion.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/java/com/medident/medident/controllers/CirugiaMenorHabitacionesController.java`.
- Decisiones: las habitaciones se ordenan por el primer numero de su nombre, con nombre e ID como desempates deterministas; Cirugia Menor identifica sus resumenes historicos mediante `isMovimientoHabitacionIdDeCirugiaMenor`, el mismo rango interno estable usado por el historial consolidado.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK); arranque local con perfil `dev` en puerto 10000 (OK); la ruta protegida redirige correctamente a Login. No se modificaron SQL, migraciones, autenticacion ni autorizacion. El plugin `codex-security` exigido por la matriz no estaba instalado/invocable en esta sesion.
- Pendientes: validacion visual autenticada con cierres reales del 31-08-2026 para confirmar montos y orden en ambas pantallas.

### 2026-08-31 - Correccion auditable de cuentas cerradas
- Objetivo: permitir corregir cantidades en cuentas cerradas de GM, Emergencia, Cirugia Menor y Farmacia sin alterar precios ni admitir productos nuevos.
- Implementacion: se agregan editor modal con blur y recalculo en vivo, endpoints DTO protegidos, autorizacion puntual por credenciales de un ADMIN activo de la misma clinica, bloqueo pesimista y versionado optimista, ajuste transaccional de existencias/caja/pagos y auditoria completa antes/despues. El historial muestra solo la ultima etiqueta `Editado: ADMIN | operador`; PDF, Excel y acumulados consumen los valores historicos ya corregidos.
- Retornos: Emergencia y Cirugia Menor incorporan `Retornar a la habitacion` cuando su espacio esta libre, restaurando el ultimo estado corregido sin repetir movimientos de inventario; GM conserva el flujo existente.
- Persistencia y seguridad: `schema-prod.sql` agrega de forma idempotente las versiones y `correccion_cuenta_cerrada`; las solicitudes no aceptan precios/productos y las contrasenas no se persisten ni registran. Se agrego limite especifico de reintentos, CSRF y autorizacion por modulo tanto en Spring Security como en servicio.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK); `./mvnw.cmd -q "-Dtest=CorreccionCuentaCerradaServiceTest,SecurityConfigApiAuthorizationTest" test` (OK, incluye Farmacia, cuenta hospitalaria, stock, credenciales, concurrencia/version, CSRF y rate limit). La suite completa conserva fallos ajenos al cambio en `HabitacionesDuplicadoConfirmacionControllerTest`, `NavegacionPermisosTemplateTest` y `PacienteRepositorySearchByClinicaTest` (esta ultima por SQL PostgreSQL preexistente no compatible con H2).
- Gate: se solicito instalar/invocar `codex-security`, pero el plugin no quedo disponible en esta sesion. Se realizo revision manual de autenticacion, autorizacion, CSRF, aislamiento por clinica, concurrencia, DTOs, secretos y transaccionalidad; durante ella se reforzo el acceso cruzado por modulo.
- Pendientes: ejecutar el gate oficial `codex-security` cuando el plugin este disponible y hacer validacion UI autenticada con datos reales y respaldo previo en ambiente controlado antes de desplegar a produccion.




- 2026-11-28: Doctores incorpora alta de enfermeros y enfermeras en la base compartida; la descripción se almacena en subespecialidad y se muestra en las cuentas vinculadas. Honorarios Médicos usa etiquetas neutrales para profesionales.
