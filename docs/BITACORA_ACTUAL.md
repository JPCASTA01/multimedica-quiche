# BITACORA_ACTUAL

Bitacora activa corta (10-14 dias).
Historico mensual: `docs/bitacora-archivo/`.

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
- Verificacion: `rg -n "Ã|Â|â|�" <services/templates objetivo>` (sin resultados), `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: mantener ejecucion del check de encoding antes de cerrar tareas que toquen flujo GM/Emergencia.

### 2026-05-13 - Barrido UTF-8 en templates HTML + guardia preventiva anti-mojibake
- Objetivo: corregir tildes/simbolos corruptos en templates y dejar un mecanismo operativo para evitar recurrencia.
- Archivos tocados: `src/main/resources/templates/pacientes/atencion.html`, `scripts/encoding/check-html-mojibake.ps1`, `scripts/encoding/fix-html-mojibake.ps1`, `docs/GUIA_UTF8_HTML.md`.
- Decisiones: se aplico barrido sobre `src/main/resources/templates/**/*.html` y se corrigio mojibake real detectado en `atencion.html` (guion largo `—` y texto `atención`); se estandarizo eliminacion de BOM en ese template; se agrego check automatizado que falla con patrones de codificacion rota y script de reparacion segura `Windows-1252 -> UTF-8`.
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

### 2026-05-12 - Inventarios hijos: importación compatible y robusta para plantilla sin ID padre
- Objetivo: corregir fallo de importación en inventarios hijos (Enfermería/Sala) cuando el Excel no trae `parentId` y todas las filas quedan como no importadas.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`.
- Decisiones: en ambos importadores se agrega `resolveParentId(...)`; primero usa `parentId` si viene en columna, y si está vacío resuelve por `nombre + presentación` en `TipoFarmacia.INTERNA` de la clínica con un lookup normalizado (ignora tildes, mayúsculas/minúsculas y espacios repetidos), incluyendo validación de coincidencia ambigua; se conserva el comportamiento existente de modos `SUMAR/ADD` y `SUSTITUIR/REPLACE`.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en UI importando `import_enfermería.xlsx` en Enfermería y Sala con casos mixtos (con y sin `parentId`) para confirmar filas aplicadas y errores residuales reales.

### 2026-05-12 - Backup General: compatibilidad cross-platform de ejecución PowerShell en producción
- Objetivo: corregir falla en `General/Backup` en producción Linux (`Cannot run program "powershell": error=2`) al ejecutar backup/restauración desde UI.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GeneralController.java`.
- Decisiones: `runPowerShellScript` ahora prueba ejecutables por entorno (`Windows: powershell -> pwsh`, `Linux: pwsh -> powershell`) con fallback automático; si no existe ninguno, lanza error claro con lista de binarios intentados.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validar en producción que el host tenga `pwsh` instalado y que `General/Backup` ejecute `backup.ps1` correctamente desde UI.

### 2026-05-12 - Login: mensajes de restricción más confiables (turno/horario/día) y usuario case-insensitive
- Objetivo: evitar que usuarios sin turno/horario permitido vean mensaje genérico de credenciales y reduzcan reintentos innecesarios.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/UserDetailsServiceImpl.java`, `src/main/java/com/medident/medident/repositories/UsuarioRepository.java`.
- Decisiones: el resolver de mensaje de fallo ahora inspecciona la cadena de causas (`Throwable.getCause`) para detectar restricciones de turno/horario/día incluso cuando la excepción viene envuelta; además la búsqueda de usuario en autenticación pasa a comparación normalizada (`lower(trim(username))`) para evitar falsos `Usuario o contraseña incorrectos` por mayúsculas/minúsculas o espacios.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validación en UI de login con casos reales (`sin turno activo`, `fuera de horario`, `día no permitido`) para confirmar texto mostrado en modal/alerta.

### 2026-05-12 - Seguridad login: mensaje operativo claro y bloqueo temporal reducido a 5 minutos
- Objetivo: aclarar para operación que el evento es un bloqueo temporal de seguridad (no falla del sistema) y reducir fricción bajando la duración del bloqueo por intentos fallidos.
- Archivos tocados: `src/main/java/com/medident/medident/services/LoginRateLimitService.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`.
- Decisiones: `BLOQUEO_MINUTOS` pasa de `15` a `5`; mensajes visibles/fallback de `LockedException` se unifican a `Bloqueo temporal de seguridad por intentos fallidos...` para evitar confusión en pantalla y bitácora.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK, tras limpiar `target` bloqueado).
- Pendientes: validar en producción que el banner/modal de login muestre el nuevo texto y que desbloquee automáticamente a los 5 minutos en intentos reales.

### 2026-05-12 - Historial financiero por habitación: corrección integral UTF-8 + acciones + método de pago
- Objetivo: corregir regresión visual/funcional en `Historial Habitación` donde reapareció mojibake, no se mostraban acciones de restaurar/eliminar y la vista de `Método de Pago` quedaba vacía/incompleta.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`, `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/java/com/medident/medident/repositories/CobroCuentaHospitalariaRepository.java`.
- Decisiones: se recodifica plantilla `lista.html` a UTF-8 correcto (tildes/símbolos institucionales); en historial se consulta cobros con `pagosDetalle` vía `LEFT JOIN FETCH` para evitar vacíos por lazy-loading con `open-in-view=false`; `applyCobroToFila` ahora hereda `resumenUuid` desde cobro si la fila no lo trae, recuperando visibilidad de acciones cuando el identificador estaba ausente en el resumen; detección de admin acepta `ROLE_ADMIN` y `ADMIN` para no ocultar `Eliminar` por diferencia de authorities.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK, tras limpiar `target` bloqueado).
- Pendientes: validación funcional en navegador de producción en ambas vistas (`Historial General` y `Historial Habitación`) sobre una cuenta finalizada real para confirmar restaurar/eliminar y detalles de pago (transacción, cuenta, desglose mixto).

### 2026-05-12 - Usuarios: fix de render parcial en `/usuarios` por carga perezosa con `open-in-view=false`
- Objetivo: restaurar listado completo y acciones de Administración de usuarios en producción, donde la vista quedaba parcial (solo primer registro) y fallaba durante render.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/UsuarioRepository.java`.
- Decisiones: `findAllOrderedForView()` pasa a `LEFT JOIN FETCH u.clinica` para evitar acceso lazy de `u.clinica.nombre` durante Thymeleaf cuando `spring.jpa.open-in-view=false`; se mantiene orden funcional por rol/nombre sin cambios de seguridad.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK, tras limpiar `target` bloqueado en host local).
- Pendientes: desplegar y validar en `app.multimedicaquiche.com/usuarios` con `Ctrl+F5`; si persistiera, revisar que la instancia productiva activa corresponda al último build.

### 2026-05-12 - Usuarios: restauración visual de acciones en Administración de usuarios
- Objetivo: recuperar visibilidad operativa de botones de gestión en `/usuarios` (Editar, Horarios, Sesiones y eliminar) y evitar recorte horizontal de la columna `Acciones`.
- Archivos tocados: `src/main/resources/templates/usuarios/lista.html`.
- Decisiones: se añadió clase específica `usuarios-table` con `min-width` para conservar columnas completas en contenedores con scroll; se reforzó `td-acciones-usuarios` para evitar clipping por reglas globales y se forzó visibilidad (`display/visibility/opacity`) de botones de acción para prevenir ocultamiento por colisión de estilos.
- Pendientes: validar en producción con hard refresh (`Ctrl+F5`) que la fila de cada usuario muestre todas las acciones y confirmar si la reducción de usuarios visibles responde a datos (altas/bajas) y no a render.

### 2026-05-12 - General/Backup: migración de OneDrive a respaldo local descargable
- Objetivo: quitar la dependencia de OneDrive/rclone en la operación diaria de Backup General y dejar el flujo orientado a artefactos locales descargables en la computadora.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/backup-general.html`, `src/main/resources/templates/general/index.html`, `ops/backup/backup.ps1`, `ops/backup/backup.config.json`.
- Decisiones: `GeneralController` deja de listar/restaurar desde `backupRootOneDrive` y pasa a `backupRootLocal`; se agrega endpoint `GET /general/backup/download` para descargar `.7z` desde UI; la pantalla elimina referencias/estado de OneDrive-rclone y muestra ruta local con botón `Descargar`; `backup.ps1` se vuelve tolerante a `backupRootOneDrive` vacío (sin espejado ni retención OneDrive) y `backup.config.json` desactiva `cloudCopy` por defecto.
- Pendientes: validar en producción permisos de escritura/lectura en `backupRootLocal` del host y confirmar descarga manual de un punto reciente desde la UI.

### 2026-05-12 - Contabilidad/Historial/UI: ajuste final de reporte insumos, robustez historial habitación y botones de acción paciente
- Objetivo: cerrar ajustes funcionales/visuales solicitados en reporte de insumos-farmacia, eliminar 500 intermitente en historial por habitación y mejorar ergonomía de acciones críticas en detalle de Habitación/Emergencia.
- Archivos tocados: `src/main/resources/templates/contabilidad/reporte-insumos-farmacia.html`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: en reporte de insumos-farmacia se renombra columna `Tipo` a `Inventario viene`, subtotal del paciente pasa a primera línea de cada bloque (único texto en negrita), se elimina resaltado verde del subtotal, cantidades quedan en enteros sin decimales (UI/Excel/PDF) y se compacta tabla para reducir espacios; en historial por habitación se cambia comportamiento por defecto para mostrar `todas las habitaciones` al abrir (sin obligar selección inicial) y se endurece procesamiento de filas/cobros con tolerancia a registros problemáticos para evitar error 500; en detalle de Habitación/Emergencia los botones `Agendar procedimiento` y `Actualizar paciente` pasan a formato rectangular alto, uno al lado del otro.
- Pendientes: validar en producción el caso reportado de `Habitación No.3` con datos reales para confirmar desaparición total del 500 en navegación por habitación específica.

### 2026-05-12 - Contabilidad: nuevo submodulo `Reporte de Insumos y Farmacia` + ajuste visual de acceso a Honorarios
- Objetivo: agregar trazabilidad operativa de salida de inventario clinico por paciente (Farmacia Global, Farmacia Publico e Insumos), con filtros tipo Excel, exportacion institucional y lectura agrupada sin repeticion visual de contexto.
- Archivos tocados: `src/main/resources/templates/contabilidad/index.html`, `src/main/resources/templates/contabilidad/reporte-insumos-farmacia.html`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/services/ContabilidadReporteInsumosFarmaciaService.java`.
- Decisiones: el boton `Entrar` de `Honorarios Medicos` se unifica al verde oscuro institucional; se agrega tarjeta de acceso al nuevo submodulo; se implementan endpoints `GET /contabilidad/reporte-insumos-farmacia`, `/excel` y `/pdf`; el reporte abre por defecto en rango `hoy-hoy`, permite filtros por columna con parametros `tf*`, agrupa por `Fecha + Paciente + Habitacion`, muestra esos campos solo una vez en negrita por bloque y agrega fila de subtotal por paciente al cierre de cada grupo (UI/Excel/PDF).
- Pendientes: validar en datos productivos si existen variantes adicionales de llaves JSON para nombre/cantidad en historicos antiguos y, si aparecen, ampliar parser sin romper el formato de salida actual.

### 2026-05-11 - Hardening prod JPA: `ddl-auto=validate` y `open-in-view` controlado por entorno
- Objetivo: reducir riesgo de cambios de esquema accidentales y cerrar superficie de carga perezosa en vista por defecto en producción.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: `spring.jpa.hibernate.ddl-auto` pasa a default `validate` (`${JPA_DDL_AUTO:validate}`); `spring.jpa.open-in-view` queda controlado por variable de entorno con default endurecido (`${JPA_OPEN_IN_VIEW:false}`).
- Pendientes: validación funcional en entorno productivo sobre vistas que dependan de lazy-loading; rollback operativo inmediato disponible definiendo `JPA_OPEN_IN_VIEW=true` si se detecta regresión puntual.

### 2026-05-11 - Seguridad API: incremento moderado de umbrales por volumen operativo (15 usuarios)
- Objetivo: reducir falsos bloqueos `429` en operación normal sin perder protección por abuso.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: se ajustan límites por `IP+endpoint` a `DEFAULT=120`, `PACIENTES=100`, `DOCTORES=130`, `HONORARIOS=90`, `FARMACIA_EXTERNA=130`; alertas del tablero a `HIGH_24H=60` y `CRITICAL_24H=140`; no se modifica ninguna regla de horario/turno por usuario.
- Pendientes: monitorear 3-7 días en `General/Actividad` (24h, top endpoints, top IPs) y recalibrar por endpoint si persisten falsos positivos o aparece abuso sostenido.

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
- Objetivo: facilitar afinación operativa de rate limits con señales claras de riesgo sin modificar código.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/RegistroActividadController.java`, `src/main/resources/templates/general/actividad.html`, `src/main/resources/application-prod.properties`.
- Decisiones: se agregan umbrales configurables (`security.api-rate-limit.alert.high-24h` y `security.api-rate-limit.alert.critical-24h`) para clasificar severidad (`normal/high/critical`) del conteo de `API_RATE_LIMIT` en últimas 24h; la vista muestra color de alerta y referencia explícita de ambos umbrales para facilitar ajustes en operación.
- Pendientes: después de 3-7 días, recalibrar valores con tráfico real y fijar baseline por horario laboral/no laboral.

### 2026-05-11 - Seguridad monitoreo: tablero operativo `API_RATE_LIMIT` en General/Actividad
- Objetivo: dar visibilidad rápida de abuso API sin revisar fila por fila la bitácora.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/RegistroActividadRepository.java`, `src/main/java/com/medident/medident/services/RegistroActividadService.java`, `src/main/java/com/medident/medident/controllers/RegistroActividadController.java`, `src/main/resources/templates/general/actividad.html`.
- Decisiones: se agrega conteo real de bloqueos `429` en últimas 24h (`countByAccionAndFechaHoraGreaterThanEqual`), ranking top de endpoints e IPs bloqueadas en la vista `General/Actividad`, y badge visual dedicado para evento `API_RATE_LIMIT` en la tabla; la lógica se integra con datos ya filtrados de actividad para mantener costo operativo bajo.
- Pendientes: agregar exportación opcional de este resumen (Excel/PDF) y evaluar alertado visual cuando el conteo 24h supere umbral operativo.

### 2026-05-11 - Seguridad auditoría: throttling de eventos `API_RATE_LIMIT` para evitar ruido en bitácora
- Objetivo: evitar crecimiento excesivo de entradas repetidas por bloqueos `429` manteniendo trazabilidad útil de abuso.
- Archivos tocados: `src/main/java/com/medident/medident/services/RegistroActividadService.java`, `src/main/resources/application-prod.properties`.
- Decisiones: `registrarApiRateLimitBloqueo` incorpora ventana de auditoría por `IP+endpoint` para registrar solo una entrada por intervalo configurable (`security.api-rate-limit.audit.window-minutes`, default 10 min); se añade limpieza interna del cache de control para evitar acumulación en memoria.
- Pendientes: si se requiere precisión multi-instancia para este throttling de auditoría, migrar la deduplicación de logs a persistencia central (DB/Redis) en una fase posterior.

### 2026-05-11 - Seguridad Fase 1: trazabilidad de bloqueos `429` y limpieza global de login rate-limit
- Objetivo: mejorar observabilidad de bloqueos por abuso API y formalizar retención automática de registros `login_rate_limit` (API/USUARIO/IP).
- Archivos tocados: `src/main/java/com/medident/medident/services/RegistroActividadService.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/LoginRateLimitCleanupService.java`, `src/main/resources/application-prod.properties`.
- Decisiones: se agrega acción de auditoría `API_RATE_LIMIT` en `RegistroActividadService` para registrar cada denegación `429` con ruta/IP desde el filtro de seguridad; se incorpora `LoginRateLimitCleanupService` con `@Scheduled` para limpieza global por `updated_at` usando retención/cron configurables en propiedades; se mantiene la limpieza específica de `API` para control fino adicional.
- Pendientes: exponer conteo de eventos `API_RATE_LIMIT` en tablero operativo y definir umbrales de alerta (por endpoint e IP) para respuesta temprana ante abuso sostenido.

### 2026-05-11 - Seguridad API: límites configurables por endpoint y limpieza automática de rate-limit persistente
- Objetivo: habilitar control fino del rate limit por tipo de endpoint y evitar crecimiento indefinido de registros `API` en base de datos.
- Archivos tocados: `src/main/java/com/medident/medident/services/ApiRateLimitService.java`, `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/ApiRateLimitCleanupService.java`, `src/main/java/com/medident/medident/repositories/LoginRateLimitRepository.java`, `src/main/resources/application-prod.properties`, `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`.
- Decisiones: `ApiRateLimitService` ahora evalúa `permitido(ip, path)` con límites diferenciados por endpoint (`pacientes`, `doctores`, `honorarios/coincidencia-doctor`, `farmacia-externa`) y fallback default configurable por propiedades; se agrega `ApiRateLimitCleanupService` con `@Scheduled` para borrar registros `API` antiguos según retención/cron configurables; `SecurityConfig` integra el nuevo contrato y las pruebas se ajustan al método actualizado.
- Pendientes: definir umbrales finales operativos con datos reales de tráfico y agregar métrica/auditoría de cuántos `429` se generan por endpoint para tuning continuo.

### 2026-05-11 - Seguridad runtime: guard de secretos en prod y rate limit API persistente en BD
- Objetivo: evitar arranques inseguros en producción por configuración crítica faltante y asegurar que el rate limit de API no dependa de memoria local del proceso.
- Archivos tocados: `src/main/java/com/medident/medident/config/ProdSecurityGuard.java`, `src/main/java/com/medident/medident/services/ApiRateLimitService.java`, `src/main/java/com/medident/medident/model/LoginRateLimit.java`.
- Decisiones: se agrega `ProdSecurityGuard` para fallar temprano en perfil `prod` si faltan valores obligatorios de datasource y, cuando aplica, credenciales de Supabase Storage/seed admin; `ApiRateLimitService` migra de mapa en memoria a persistencia sobre tabla `login_rate_limit` (tipo `API`) con ventana temporal y bloqueo (`429`) compartidos por instancia; se normaliza la clave con prefijo `API|` y hash SHA-256 cuando excede longitud.
- Pendientes: agregar tarea periódica de limpieza específica para registros `API` antiguos y definir umbrales por endpoint vía propiedades externas para ajuste fino operativo.

### 2026-05-11 - Seguridad DB/API: whitelist fija de roles, constraints de login_rate_limit y cobertura ampliada de autorización
- Objetivo: reforzar seguridad de base de datos y control de acceso API para evitar permissive drift en roles y reducir riesgo de datos inconsistentes en controles de rate limit.
- Archivos tocados: `src/main/java/com/medident/medident/config/UsuarioRolConstraintMigration.java`, `src/main/java/com/medident/medident/config/LoginRateLimitConstraintMigration.java`, `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`.
- Decisiones: `usuarios_rol_check` deja de depender de roles presentes en datos y pasa a whitelist fija (`ADMIN, SECRETARIA, JEFE_ENFERMERIA, ENFERMERA, DOCTOR, FARMACIA, RECEPCION`); se agrega migración idempotente para `login_rate_limit` con checks `intentos_fallidos >= 0` y `clave` no vacía; se amplía suite `SecurityConfig*` para cubrir permisos de `/api/doctores` y `/api/farmacia-externa/medicamentos` además de fallback denegado y rate limit `429`.
- Pendientes: evaluar constraints adicionales para integridad multi-tenant por `clinica_id` en tablas sensibles y planificar rate limit distribuido (persistente) para escenarios multi-instancia.

### 2026-05-11 - Seguridad UI: acceso denegado centrado con blur y mensaje a administración
- Objetivo: reforzar la claridad visual del bloqueo por permisos cuando un usuario intenta entrar a un módulo no autorizado, manteniendo una experiencia consistente y explícita.
- Archivos tocados: `src/main/resources/templates/acceso-denegado.html`.
- Decisiones: se regraba plantilla en UTF-8 corrigiendo mojibake; la tarjeta de `acceso-denegado` queda centrada en pantalla con backdrop blur activo, texto principal orientado a permisos y mensaje explícito de “contacta a administración”; se conserva acción de cierre con retorno seguro (`history.back()` o `/inicio`).
- Pendientes: validación visual manual en escritorio/móvil con un usuario sin permisos para confirmar lectura y contraste final en entorno productivo.

### 2026-05-11 - Seguridad: hardening de APIs con autorizacion explicita y rate limit por IP
- Objetivo: reducir riesgo de exposicion de endpoints API no cubiertos y abuso por ráfagas de consultas, manteniendo mensajes detallados de login para administración.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/java/com/medident/medident/services/ApiRateLimitService.java`, `src/test/java/com/medident/medident/config/SecurityConfigApiAuthorizationTest.java`, `src/test/java/com/medident/medident/config/SecurityConfigSessionReplacementTest.java`, `pom.xml`.
- Decisiones: se agregan reglas de acceso explicitas para `/api/pacientes`, `/api/doctores`, `/api/doctores/roles`, `/api/honorarios/coincidencia-doctor` y `/api/farmacia-externa/medicamentos`; se cierra fallback con `requestMatchers("/api/**").denyAll()` para bloquear cualquier API nueva no autorizada explícitamente; se agrega filtro de rate limit por IP+ruta (120 req/min) en endpoints API de búsqueda sensible; se incorporan pruebas `MockMvc` para validar denegación por defecto en `/api/**`, control por permisos en `/api/pacientes` y respuesta `429` por rate limit.
- Pendientes: incorporar pruebas automáticas de autorización por endpoint y evaluar rate limit distribuido/persistente si se opera con múltiples instancias.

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
- Pendientes: cambiar `ops/backup/backup.config.json` de `storageOnly=true` a modo de backup completo cuando se valide ventana operativa y secretos DB en entorno objetivo; ajustar permisos del host para evitar `AccessDenied` en `backupRootLocal` durante ejecuciones automáticas.
### YYYY-MM-DD - Titulo corto
- Objetivo:

### 2026-05-05 - Historial financiero por habitaciÃ³n: restauraciÃ³n de cuenta finalizada con confirmaciÃ³n blur
- Objetivo: permitir reabrir una cuenta cerrada por error desde el historial financiero por habitaciÃ³n, restaurando la habitaciÃ³n Ãºnicamente cuando siga disponible y sin volver a descontar inventario.
- Archivos tocados: `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`, `src/test/java/com/medident/medident/services/GmHabitacionServiceRestaurarCuentaTest.java`.
- Decisiones: el historial por habitaciÃ³n agrega un botÃ³n circular de restauraciÃ³n con icono de reciclaje y modal centrado con blur; el backend expone `POST /gastos-medicos/historial/cuentas/{resumenUuid}/restaurar`, valida que la habitaciÃ³n siga `DISPONIBLE`, restaura preferentemente desde el snapshot exacto tomado al finalizar (para recuperar UUID y fechas originales) y, como respaldo, reconstruye la cuenta desde el `GmResumenHistorico` sin tocar stock; al restaurar se eliminan cobro, movimientos y resumen histÃ³rico del cierre para que la cuenta vuelva a quedar activa en la habitaciÃ³n correspondiente.
- Pendientes: validaciÃ³n manual en navegador del flujo completo desde `Historial HabitaciÃ³n` para confirmar mensajes flash cuando la habitaciÃ³n ya no estÃ¡ disponible y revisar que la cuenta restaurada se vea correctamente en detalle.

### 2026-05-05 - Historial financiero por habitaciÃ³n: acciones compactas en una sola fila
- Objetivo: reducir el ancho visual de las acciones del historial por habitaciÃ³n para que PDF, restaurar y eliminar queden en una sola fila y ocupen menos espacio.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`.
- Decisiones: se compacta `row-actions` quitando el wrap y reduciendo gap; el botÃ³n `PDF` pasa a variante pill compacta (`.gmh-action-pdf`) y los botones circulares de restaurar/eliminar bajan a `26px` con iconografÃ­a mÃ¡s pequeÃ±a para conservar legibilidad sin romper la jerarquÃ­a visual.
- Pendientes: validaciÃ³n visual rÃ¡pida en navegador con nombres de paciente largos para confirmar que la columna de acciones mantiene una sola lÃ­nea en resoluciones operativas habituales.

### 2026-05-05 - Pacientes: bÃºsqueda normalizada sale de JPQL pesado para evitar OOM al arrancar en producciÃ³n
- Objetivo: corregir la caÃ­da de arranque en `prod` causada por `PacienteRepository` cuando Hibernate intentaba parsear consultas JPQL muy largas de bÃºsqueda normalizada y agotaba el heap durante la creaciÃ³n del bean.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/PacienteRepository.java`, `src/test/java/com/medident/medident/repositories/PacienteRepositorySearchByClinicaTest.java`.
- Decisiones: las consultas `searchNormalized` y `searchByClinica` pasan a SQL nativo para que Hibernate no las procese con el parser HQL de ANTLR; ademÃ¡s se centralizan los fragmentos de normalizaciÃ³n en constantes con Unicode seguro para evitar mojibake en literales de acentos y se alinea la prueba al contrato real del flujo, donde `PacienteController` ya envÃ­a `qNormalizada` sin espacios ni acentos.
- Pendientes: redeploy en Render para confirmar que `PacienteRepository` ya no dispara `BeanCreationException`/`Java heap space` en el arranque del perfil `prod`.
- Archivos tocados:
- Decisiones:
- Pendientes:

---
### 2026-05-05 - Pacientes: busqueda por Enter tolerante a acentos, mayusculas y espacios en nombre completo
- Objetivo: hacer que la busqueda de `\/pacientes` encuentre correctamente expedientes al presionar `Enter` aunque el usuario escriba nombre+apellido con mayusculas/minusculas mezcladas, con acentos omitidos o con espacios intermedios variables.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/PacienteController.java`, `src/main/java/com/medident/medident/repositories/PacienteRepository.java`, `src/test/java/com/medident/medident/repositories/PacienteRepositorySearchByClinicaTest.java`.
- Decisiones: el controlador normaliza el texto de busqueda y agrega una ruta rapida para coincidencias exactas numericas (`DPI`/`ID`) antes del filtro amplio; el repositorio deja de depender de coincidencias literales por campo y ahora compara `nombres`, `apellidos`, `nombre+apellido`, `dpi`, `telefono` y `email` ignorando acentos, mayusculas/minusculas y espacios, tanto en listado paginado como en exportacion; se agregan pruebas JPA que congelan los casos `Juan cac` contra `Juan` + `Cac` y `JosÃ© Ãngel PÃ©rez NÃºÃ±ez` contra `jose angel perez nunez`.
- Pendientes: validacion manual en navegador con combinaciones reales como `Juan cac`, `juancac`, `JUAN   CAC`, `Jose Perez` y busquedas exactas por `ID`/`DPI` sobre el modulo `\/pacientes`.

---
### 2026-05-05 - Contabilidad: detalle honorarios agrupa filas por paciente con ID visual
- Objetivo: reducir la sobrecarga visual de la hoja `Detalle honorarios` manteniendo el detalle de honorarios por profesional.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/test/java/com/medident/medident/controllers/ContabilidadControllerReporteMensualExcelTest.java`.
- Decisiones: la hoja agrega columna `ID` correlativa por paciente/caso; `Fecha`, `Paciente`, `Procedimiento` y `HabitaciÃ³n` solo se muestran en la primera fila de cada grupo y las siguientes quedan en blanco con el mismo estilo para facilitar lectura; el total final se recorre a las nuevas columnas y la prueba unitaria valida explÃ­citamente el agrupado visual.
- Pendientes: validaciÃ³n manual exportando abril 2026 para confirmar que el espaciado visual del grupo se perciba bien con casos de muchos honorarios.

---
### 2026-05-05 - Inventario EnfermerÃ­a: recuperaciÃ³n visual y carga propia independiente
- Objetivo: recuperar en la vista de enfermerÃ­a los items que seguÃ­an existiendo en `inventario_enfermeria_items` aunque ya no aparecÃ­an en el listado, y completar la separaciÃ³n para que la carga por plantilla deje de depender de farmacia interna.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/resources/templates/medicamentos/enfermeria.html`.
- Decisiones: el listado vuelve a leer directamente `InventarioEnfermeriaItem` y usa la vista especÃ­fica `medicamentos/enfermeria`, con lo que se recuperan los stocks que habitaciones seguÃ­a consumiendo; la plantilla Excel ahora se genera desde el inventario real de enfermerÃ­a y la importaciÃ³n crea/actualiza `Medicamento` con `TipoFarmacia.ENFERMERIA` sincronizando su stock con `stockEnfermeria`, sin descuentos sobre farmacia interna; se retira el traslado desde interna en UI/backend y las operaciones restantes de enfermerÃ­a (`sumar/actualizar/eliminar`) ya no devuelven ni descuentan stock de farmacia interna.
- Pendientes: validaciÃ³n manual en navegador del listado recuperado, una importaciÃ³n real con la nueva plantilla propia de enfermerÃ­a y confirmaciÃ³n de que ya no aparece ni funciona el traslado desde interna.

---
### 2026-05-04 - Contabilidad: reporte mensual Excel ejecutivo con dashboard, subtotales y neto clÃ­nica
- Objetivo: transformar la exportaciÃ³n Excel del reporte mensual en un libro ejecutivo-contable con identidad visual institucional, separaciÃ³n entre ingresos cobrados, honorarios por pagar y neto real para clÃ­nica.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/test/java/com/medident/medident/controllers/ContabilidadControllerReporteMensualExcelTest.java`.
- Decisiones: la exportaciÃ³n pasa de 3 a 5 hojas (`Dashboard`, `Ingresos por origen`, `Honorarios por pagar`, `Detalle pacientes`, `Detalle honorarios`); el dashboard incorpora logo institucional, encabezados oscuros, KPIs visuales y bloque por mÃ©todo de pago; los detalles ahora resaltan celdas con bordes suaves, zebra striping, filtros reales y totales marcados; `Detalle pacientes` agrega `Tipo atenciÃ³n`, `Honorarios por pagar` y `Neto clÃ­nica`; los honorarios se resumen por doctor/rol/origen/mÃ©todo de pago y mantienen hoja auditable separada; se agrega prueba unitaria que congela la nueva estructura del workbook exportado.
- Pendientes: validaciÃ³n manual con un Excel real de abril 2026 para revisar logo, anchos, legibilidad de encabezados oscuros y lectura ejecutiva en escritorio.

---
### 2026-05-04 - Date picker global: tipografia compacta e icono de Farmacia
- Objetivo: compactar el texto de los date picker para que la fecha completa se vea mejor y reutilizar en general el estilo de Farmacia.
- Archivos tocados: `src/main/resources/static/css/app.css`, `src/main/resources/static/js/app.js`, `src/main/resources/templates/layout/page.html`, `src/main/resources/templates/farmacia/atencion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: el trigger global reduce fuente, padding e iconografia para mejorar legibilidad; `app.js` completa icono/calendario y caret en cualquier `md-date-picker` que todavia no lo traiga; Farmacia amplÃ­a el ancho util del filtro de fecha y baja un poco mÃ¡s su tipografia local; GM detalle y Emergencia dejan `-` como placeholder explicito en ingreso/egreso.
- Pendientes: validacion visual/manual en Farmacia, GM detalle y Emergencia para confirmar que no quede fecha truncada y que ingreso/egreso mantengan `-` cuando falta fecha completa.

### 2026-05-04 - Inventarios: enfermeria independiente y listas fisicas con agregar items
- Objetivo: desacoplar el inventario de enfermerÃ­a de farmacia interna y unificar el patrÃ³n visual/operativo de los inventarios fÃ­sicos.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/MedicamentoController.java`, `src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java`, `src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java`, `src/main/resources/templates/medicamentos/selector.html`, `src/main/resources/templates/medicamentos/interna.html`, `src/main/resources/templates/medicamentos/publico.html`, `src/main/resources/templates/medicamentos/nuevo.html`, `src/main/resources/templates/medicamentos/editar.html`, `src/main/resources/templates/medicamentos/insumos.html`, `src/main/resources/templates/inventario-sala-operaciones/interna.html`, `src/test/java/com/medident/medident/controllers/MedicamentoControllerEnfermeriaSupportTest.java`.
- Decisiones: enfermerÃ­a ahora lista y opera sobre `Medicamento` con `TipoFarmacia.ENFERMERIA`, reutilizando el formato de farmacia interna sin depender de traslados desde interna; `MedicamentoController` incorpora tÃ­tulos, rutas, nombre de plantilla y PDF propios para enfermerÃ­a; el index general renombra tarjetas a `Farmacia de Uso Interno` y `Farmacia al PÃºblico`; los listados fÃ­sicos eliminan la columna `Activo`, agregan columna visual separada con `|` y suman acciÃ³n `Agregar Items` con modal centrado + blur para aumentar stock en interna, enfermerÃ­a, pÃºblico y sala de operaciones.
- Pendientes: validaciÃ³n visual/manual en navegador de los modales de `Agregar Items`, revisiÃ³n puntual de inventarios no fÃ­sicos si se desea extender el separador `|` a mÃ¡s catÃ¡logos secundarios.

### 2026-04-30 - Login: correccion de mojibake en mensajes y etiquetas
- Objetivo: eliminar nuevamente los problemas de tildes, signos y `Ã±` en el flujo de login, especialmente en mensajes de error y textos del modal.
- Archivos tocados: `src/main/java/com/medident/medident/config/SecurityConfig.java`, `src/main/resources/templates/login.html`, `src/test/java/com/medident/medident/config/SecurityConfigEncodingTest.java`.
- Decisiones: `SecurityConfig` normaliza mensajes crÃ­ticos con escapes Unicode seguros para evitar que futuras regrabaciones rompan `contraseÃ±a`, `dÃ­a` y el mensaje CSRF; `login.html` queda persistido en UTF-8 correcto para tÃ­tulo, modal, labels y cadenas de detecciÃ³n; se agrega prueba unitaria de encoding para congelar esos textos.
- Pendientes: validaciÃ³n visual en producciÃ³n del modal de login y revisiÃ³n futura de otros archivos con historial de mojibake fuera de este flujo.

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
- Pendientes: validacion UX manual de autoguardado (tiempos y concurrencia por pestaÃƒÂ±a) y confirmacion con equipo clinico de redaccion final del modal.

### 2026-04-30 - Pacientes dashboard: refinamiento visual y vista general por defecto
- Objetivo: mejorar legibilidad y percepciÃƒÂ³n de estado activo en el dashboard de pacientes, evitando autoselecciÃƒÂ³n de expediente al abrir el mÃƒÂ³dulo.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/PacienteController.java`.
- Decisiones: se ordena `Ficha rÃƒÂ¡pida` en pares limpios `campo | valor`; los estados activos de tarjeta paciente y tabs (`Resumen/Timeline`) pasan a azul marino con texto blanco; `Revisar duplicados` pasa a azul marino; se agrega botÃƒÂ³n `Info` en cabecera central con enlace a `\/pacientes/{id}/info`; se quita fallback a paciente inicial en controller para mostrar una vista general del mÃƒÂ³dulo con mini grÃƒÂ¡fica base cuando no hay selecciÃƒÂ³n.
- Pendientes: validar en navegador mÃƒÂ³vil que el bloque de barras del resumen general mantenga proporciones y que el botÃƒÂ³n `Info` no se superponga en anchos reducidos.

### 2026-04-29 - Pacientes: dashboard operativo con resumen clinico, timeline y acciones rapidas
- Objetivo: reemplazar `\/pacientes` como listado tradicional por una vista dashboard que permita buscar paciente, ver contexto clinico inmediato y ejecutar acciones clave sin navegar entre modulos.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/PacienteController.java`, `src/main/java/com/medident/medident/controllers/CitaController.java`.
- Decisiones: `\/pacientes` ahora renderiza layout de 3 paneles (busqueda/lista, resumen+timeline, acciones rapidas); se agregan endpoints de solo lectura `GET /pacientes/{id}/dashboard-resumen` y `GET /pacientes/{id}/dashboard-timeline`; `Agendar Consulta` redirige a `\/citas/nueva-consulta` con paciente registrado precargado mediante `tipoPaciente=REGISTRADO&pacienteId=...`; se conservan rutas existentes de atenciÃƒÂ³n/historial/receta sin romper contratos.
- Pendientes: validar UX final en navegador (desktop/movil), ajustar copy clÃƒÂ­nico segÃƒÂºn feedback de mÃƒÂ©dicos y decidir si timeline debe incluir mÃƒÂ¡s tipos de eventos en V1.1.

### 2026-04-29 - Calendario: vista predeterminada cambia a Semana
- Objetivo: hacer que el mÃƒÂ³dulo `Calendario` abra por defecto en la vista semanal al entrar desde `/citas` o cuando no se envÃƒÂ­a un parÃƒÂ¡metro `view` vÃƒÂ¡lido.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/CitaController.java`.
- Decisiones: se cambia la redirecciÃƒÂ³n base de `/citas` a `view=semana`; `normalizeView` ahora cae a `semana` cuando `view` viene nulo o invÃƒÂ¡lido, manteniendo intactas las vistas existentes `dÃƒÂ­a`, `semana` y `mes`.
- Pendientes: validaciÃƒÂ³n manual en navegador confirmando que la sidebar abra `Semana` como pestaÃƒÂ±a activa y que `DÃƒÂ­a`/`Mes` sigan navegando normal.

### 2026-04-27 - GM/Emergencia: bloque Paciente recupera matriz de 4 filas bajo tipo de paciente
- Objetivo: corregir la regresiÃƒÂ³n de layout que dejÃƒÂ³ campos arrancando a la derecha de `Tipo de paciente` y mezclÃƒÂ³ `DiagnÃƒÂ³stico`/`MÃƒÂ©dico Tratante` con `TelÃƒÂ©fono`/`DPI`/`Correo`.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se toma como base el bloque previo sano; se elimina el contenedor extra que envolvÃƒÂ­a `Tipo de paciente` y `Buscar paciente`; se reconstruye la matriz con 4 filas fijas: `Nombres | Apellidos | Edad | SelecciÃƒÂ³n`, `TelÃƒÂ©fono | DPI | Correo ElectrÃƒÂ³nico`, `DiagnÃƒÂ³stico | MÃƒÂ©dico Tratante`, `Plan de Tratamiento | botones`.
- Pendientes: validaciÃƒÂ³n visual manual en navegador local tras reiniciar el servidor para confirmar que ambos templates rendericen la matriz correcta.

### 2026-04-27 - GM/Emergencia: paciente conserva nombres/apellidos y edad por unidad
- Objetivo: evitar que al actualizar datos del paciente se unan nombres y apellidos en el campo de nombres, y reemplazar el campo de meses por selector de unidad.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/test/java/com/medident/medident/model/GmHabitacionPacienteCamposTest.java`.
- Decisiones: GM agrega snapshot separado `pacienteNombres`/`pacienteApellidos` compatible con `pacienteNombre`; el autoguardado de GM conserva ambos campos; en GM y Emergencia la UI muestra `Edad` como numero positivo y `Unidad` como selector (`AÃƒÂ±os`, `Meses`, `DÃƒÂ­as`) mapeando meses al campo existente.
- Pendientes: validacion manual en navegador de ambas vistas confirmando actualizar paciente existente y guardar paciente nuevo con unidad `AÃƒÂ±os`/`Meses`.

### 2026-04-21 - Guia de migracion para nueva empresa (clon por empresa)
- Objetivo: documentar una ruta unica, ejecutable y reversible para adaptar el sistema a una nueva empresa y habilitar pruebas locales + preparacion de produccion.
- Archivos tocados: `docs/GUIA_MIGRACION_NUEVA_EMPRESA.md`.
- Decisiones: se define guia en 9 bloques (alcance, datos obligatorios, adaptacion tecnica minima, pruebas locales, produccion Render+Supabase, riesgos, checklist Go/No-Go, bitacora y comandos de referencia); se mantiene compatibilidad interna `com.medident...` y `medident.*` sin enfoque multitenant.
- Pendientes: completar datos reales de la nueva empresa (branding, dominio, correo, buckets y secretos) y ejecutar smoke test en entorno clonado.

### 2026-04-21 - GM/Emergencia: encabezado vuelve a flujo normal (sin sticky) y tarjeta centrada en contenedor propio
- Objetivo: retirar el comportamiento sticky del encabezado para evitar traslapes y dejar la tarjeta de encabezado centrada con separaciÃƒÂ³n uniforme dentro de su propio contenedor.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega `gm-head-container` (centrado con padding simÃƒÂ©trico de 4 lados), se mantiene la tarjeta de encabezado como bloque normal de la pÃƒÂ¡gina, `setupStickyHeadBehavior()` pasa a modo no-op (solo limpia clases/placeholders), y la navegaciÃƒÂ³n activa por scroll se recalibra usando offset del `topbar` sin lÃƒÂ³gica `fixed`.
- Pendientes: validaciÃƒÂ³n visual en ambas vistas (desktop + sidebar abierta) confirmando centrado del encabezado y que los hipervÃƒÂ­nculos sigan cambiando de estado al bajar por secciones.

### 2026-04-21 - GM/Emergencia: encabezado sin tarjeta visual y altura compacta
- Objetivo: quitar el aspecto de tarjeta del encabezado superior y compactar su altura para aprovechar mÃƒÂ¡s espacio vertical.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: el bloque superior deja de renderizarse como `card`; se conserva el contenedor dedicado (`gm-head-container`) y se imprimen tÃƒÂ­tulo/acciones/tabs directamente en ÃƒÂ©l con estilos planos (`background/border/shadow: none`) y paddings/mÃƒÂ¡rgenes reducidos en desktop y mÃƒÂ³vil.
- Pendientes: validaciÃƒÂ³n visual rÃƒÂ¡pida con sidebar abierta/cerrada para confirmar alineaciÃƒÂ³n y densidad vertical esperada.

### 2026-04-21 - Pacientes: busqueda en vivo server-side global y simplificacion de acciones
- Objetivo: hacer que la busqueda en vivo consulte toda la base de pacientes (no solo filas visibles en pagina) y simplificar acciones de filtro.
- Archivos tocados: `src/main/resources/templates/pacientes/lista.html`.
- Decisiones: se elimina el boton `Buscar`; `liveSearch` ahora dispara envio del formulario con debounce (320ms) para reutilizar el filtro server-side existente (`/pacientes?buscar=...`), se retira la fila auxiliar de "coincidencias en esta pagina", y `Exportar Excel` cambia a fondo verde oscuro.
- Pendientes: validacion manual en navegador confirmando que al escribir se refresca listado desde servidor y que `Limpiar`/`Exportar Excel` mantienen el flujo esperado.

### 2026-04-20 - Cache busting global: `staticVersion` a `medident-static-v15`
- Objetivo: forzar recarga de estÃƒÂ¡ticos (`app.js`/`app.css`) tras ajustes de comportamiento en vistas de GM/Emergencia.
- Archivos tocados: `src/main/resources/templates/layout/page.html`.
- Decisiones: se incrementa `staticVersion` de `medident-static-v14` a `medident-static-v15`.
- Pendientes: validaciÃƒÂ³n rÃƒÂ¡pida en navegador con hard refresh para confirmar entrega de assets versionados.

### 2026-04-20 - GM/Emergencia: autoguardado inmediato de fecha/hora ingreso-egreso
- Objetivo: persistir en servidor `fechaHoraIngreso` y `fechaHoraEgreso` en el momento de seleccionar fecha/hora, sin esperar submit manual.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`.
- Decisiones: se amplÃƒÂ­a `POST /{id}/paciente/autoguardar` para aceptar `fechaHoraIngreso` y `fechaHoraEgreso`; `setupCanonicoFechaHora()` ahora sincroniza hidden + dispara autoguardado con debounce corto (250ms) al cambiar fecha/hora, enviando CSRF y mostrando estado en `gmAutoSaveStatus`.
- Pendientes: validaciÃƒÂ³n manual en ambas vistas confirmando persistencia inmediata al recargar y que no se rompa el autoguardado existente de diagnÃƒÂ³stico/plan.

### 2026-04-20 - GM detalle: script fuera de fragmento por cierre `</div>` extra
- Objetivo: restaurar la ejecuciÃƒÂ³n completa de JS en `gastos-medicos/habitaciones/detalle` para reactivar botones, modales y cargas de farmacia/insumos/laboratorios.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se elimina un `</div>` sobrante inmediatamente antes del bloque `<script>`; ese cierre adelantaba el fin de `th:fragment="content"` y dejaba el script fuera del DOM renderizado, causando `window.__gmTotalInterv = undefined`, ausencia de `fetch` a `/api/...` y botones sin respuesta.
- Pendientes: validaciÃƒÂ³n manual en navegador de GM detalle (hard refresh) confirmando que `window.__gmTotalInterv` ya tenga valor numÃƒÂ©rico y que los listados salgan de Ã¢â‚¬Å“Cargando...Ã¢â‚¬Â.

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
- Pendientes: validaciÃƒÂ³n visual rÃƒÂ¡pida en formularios con date picker para confirmar consistencia del placeholder.

### 2026-04-20 - GM modal de ingreso: correccion de anidado HTML
- Objetivo: restaurar visibilidad del modal centrado+blur de ingreso requerido en Gastos MÃƒÂ©dicos.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`.
- Decisiones: se corrige cierre faltante de `</div>` en `gmModalPacienteRequerido` para evitar que `gmModalIngresoRequerido` quedara anidado dentro de un modal oculto.
- Pendientes: validaciÃƒÂ³n visual en GM repitiendo intento de agregar ÃƒÂ­tem sin ingreso.

### 2026-04-20 - Modal requerido: apertura server-side sin depender de JS
- Objetivo: garantizar visualizaciÃƒÂ³n del modal centrado+blur de ingreso/egreso requerido aunque el script del navegador falle.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: `gmModalIngresoRequerido` y `gmModalEgresoRequerido` ahora agregan `is-open` desde Thymeleaf con `th:classappend` cuando vienen flashes `showIngresoRequeridoModal`/`showEgresoRequeridoModal`.
- Pendientes: validar flujo final en navegador en ambos mÃƒÂ³dulos con cuenta sin ingreso y sin egreso.

### 2026-04-20 - GM/Emergencia: guard-rail server para ingreso/egreso con apertura modal por flash
- Objetivo: asegurar que el mensaje centrado+blur aparezca aunque falle cualquier validaciÃƒÂ³n JS en cliente.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: los endpoints de agregar ÃƒÂ­tems/honorarios y finalizar ahora validan en backend `fechaHoraIngreso`/`fechaHoraEgreso`; cuando falta dato se redirige con flash (`showIngresoRequeridoModal` / `showEgresoRequeridoModal`) y la vista abre automÃƒÂ¡ticamente el modal requerido al cargar.
- Pendientes: validar en QA ambos escenarios (agregar sin ingreso / finalizar sin egreso) en GM y Emergencia, incluyendo intento desde honorarios manuales.

### 2026-04-20 - GM/Emergencia: bloqueo por ingreso/egreso reforzado y cache busting global
- Objetivo: restaurar aviso de bloqueo al agregar ÃƒÂ­tems sin ingreso y al finalizar cuenta sin egreso en paciente ya asignado/registrado.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/layout/page.html`.
- Decisiones: validaciones de ingreso/egreso ahora priorizan el campo canÃƒÂ³nico oculto (`gmFechaHoraIngreso`/`gmFechaHoraEgreso`) para evitar falsos positivos en controles separados; en alta de honorarios se reemplaza `form.submit()` por `requestSubmit()` (con fallback) para no saltar bloqueos; se incrementa `staticVersion` a `medident-static-v13`.
- Pendientes: validaciÃƒÂ³n manual en navegador con hard refresh (Ctrl+F5) en GM y Emergencia para confirmar modales en casos sin ingreso/sin egreso.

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
- Decisiones: se agregan campos dinamicos para Cirujano/Ayudante/AnestesiÃƒÂ³logo/Instrumentista/Circulante con controles `+`/`x` pequenos apilados a la derecha (verde oscuro y rojo); se persisten como texto multilinea en `equipo_*`; PDF incorpora bloque de equipo, corrige etiquetas con acentos (`aÃƒÂ±os`, `EvoluciÃƒÂ³n`, `QuirÃƒÂºrgico`, `TÃƒÂ­tulo`) y omite secciones de entradas guardadas sin datos.
- Pendientes: validacion funcional en UI para multiples filas por rol y revision visual de PDF con casos reales de hospitalizacion y cirugia directa.

### 2026-04-19 - Notas de evoluciÃƒÂ³n: exportaciÃƒÂ³n PDF solo con entradas guardadas y opciÃƒÂ³n de imÃƒÂ¡genes
- Objetivo: al exportar desde Notas de EvoluciÃƒÂ³n, imprimir solo entradas guardadas de evoluciÃƒÂ³n y permitir incluir imÃƒÂ¡genes adjuntas solo cuando existan.
- Archivos tocados: `CirugiasController`, `HabitacionNotasOperatoriasController`, `templates/gastos-medicos/habitaciones/notas-evolucion-cuenta.html`.
- Decisiones: en PDF general de notas operatorias se elimina la secciÃƒÂ³n duplicada `EvoluciÃƒÂ³n (Nota actual)` y queda solo `EvoluciÃƒÂ³n (Entradas guardadas)`; en Notas de EvoluciÃƒÂ³n se agregan dos botones: `Exportar Notas a PDF` (todo) y `Exportar Notas de EvoluciÃƒÂ³n` (solo evoluciÃƒÂ³n, morado), ambos con modal centrado+blur para incluir imÃƒÂ¡genes ÃƒÂºnicamente cuando existen.
- Pendientes: validar en QA PDF de evoluciÃƒÂ³n con 0/1/N imÃƒÂ¡genes y confirmar paginaciÃƒÂ³n visual cuando hay muchas imÃƒÂ¡genes.

### 2026-04-19 - PDF notas: normalizaciÃƒÂ³n de tildes y sÃƒÂ­mbolos
- Objetivo: eliminar mojibake en textos exportados a PDF (acentos, ÃƒÂ± y viÃƒÂ±etas).
- Archivos tocados: `CirugiasController`.
- Decisiones: se normalizan literales del generador PDF usando escapes Unicode (`\u00..`) para evitar dependencia de codificaciÃƒÂ³n del archivo fuente.
- Pendientes: validaciÃƒÂ³n visual con muestra real de PDF descargado en navegador.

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
- Objetivo: corregir definitivamente acentos, tildes, ÃƒÂ± y simbolos corruptos que estaban saliendo peor en PDF/Excel de notas.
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
- Decisiones: en "Registro afectado" se normaliza etiqueta para mostrar solo nombre de habitacion (removiendo duplicado "HabitaciÃƒÂ³n HabitaciÃƒÂ³n" y sufijo de id `(#...)`); se recentran encabezados/datos de "Fecha y hora" y "Detalle"; boton "Ver detalle" queda centrado; se redistribuyen anchos de columnas para hacer mas estrechas Fecha/Estado y ampliar Resumen.
- Pendientes: validacion visual en navegador con distintos largos de texto para confirmar que no haya truncamientos no deseados.

### 2026-04-21 - GM/Emergencia: navegaciÃƒÂ³n lateral por secciones y ampliaciÃƒÂ³n de listados a 15
- Objetivo: reducir scroll manual en cuentas largas con acceso rÃƒÂ¡pido por secciones y mejorar visibilidad/selecciÃƒÂ³n de items frecuentes en farmacia e insumos.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se agrega sidebar derecho fijo con botones por secciÃƒÂ³n (estado activo dinÃƒÂ¡mico por scroll + click), se mantiene compatibilidad con tabs superiores existentes, se amplÃƒÂ­a a 15 el despliegue inicial en Farmacia Global/Farmacia al PÃƒÂºblico/HospitalizaciÃƒÂ³n e insumos, y se agrega contenedor con scroll vertical visible para la tabla de items agregados en Farmacia Global.
- Pendientes: validaciÃƒÂ³n visual en navegador desktop/mÃƒÂ³vil para confirmar superposiciÃƒÂ³n nula del sidebar y fluidez del resaltado activo en scroll prolongado.

### 2026-04-21 - GM/Emergencia: criterio server-side deterministico por frecuencia real para top de farmacia/insumos
- Objetivo: mover al backend el criterio de priorizacion para que los listados iniciales de Farmacia Global/Farmacia al PÃƒÂºblico/HospitalizaciÃƒÂ³n e insumos sean estables y basados en uso real.
- Archivos tocados: `src/main/java/com/medident/medident/repositories/MedicamentoRepository.java`, `src/main/java/com/medident/medident/services/GmFarmaciaInternaService.java`, `src/main/java/com/medident/medident/controllers/GmFarmaciaInternaApiController.java`, `src/main/java/com/medident/medident/controllers/EmFarmaciaExternaApiController.java`, `src/main/java/com/medident/medident/repositories/InsumoRepository.java`, `src/main/java/com/medident/medident/services/InsumoService.java`, `src/main/java/com/medident/medident/controllers/InsumoApiController.java`.
- Decisiones: farmacia interna/publica ahora se ordena por suma historica de cantidad consumida/vendida (subquery sobre `VentaFarmaciaDetalle`) con desempate por nombre; insumos se ordenan por frecuencia acumulada de historico GM (`insumosDetalleJson`) + cuentas activas GM/EM (`cargosExtras` tipo `INSUMO`) y desempate deterministico por titulo/id; los endpoints API de insumos y farmacia elevan limite a 15.
- Pendientes: validacion funcional en navegador con datos reales para confirmar que el top refleja patron operativo esperado por clinica y ajustar ventana temporal si se requiere (actual 18 meses en insumos).

### 2026-04-21 - GM/Emergencia: navegaciÃƒÂ³n superior sticky (sin sidebar) y botÃƒÂ³n limpiar con icono
- Objetivo: recuperar espacio horizontal eliminando sidebar, mantener navegaciÃƒÂ³n rÃƒÂ¡pida desde hipervÃƒÂ­nculos superiores y mejorar acciÃƒÂ³n de limpieza con iconografÃƒÂ­a compacta.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se retira sidebar lateral; la barra de hipervÃƒÂ­nculos superior pasa a contenedor `sticky` con estilo activo/inactivo institucional (activo verde oscuro con texto blanco, inactivo blanco con contorno verde grueso), animaciÃƒÂ³n hover y estado activo sincronizado por scroll + click con offset por altura sticky para evitar secciones tapadas; botÃƒÂ³n superior `Limpiar habitaciÃƒÂ³n` cambia a versiÃƒÂ³n circular rojo oscuro con icono de escoba y `aria-label`/`title` de accesibilidad.
- Pendientes: validaciÃƒÂ³n visual final en navegador con distintas resoluciones para calibrar con precisiÃƒÂ³n la distancia `top` del sticky respecto al header global.

### 2026-04-21 - GM/Emergencia: encabezado sticky completo y correcciÃƒÂ³n de hipervÃƒÂ­nculos por scroll/click
- Objetivo: fijar el bloque superior completo (tÃƒÂ­tulo + acciones + navegaciÃƒÂ³n), recuperar navegaciÃƒÂ³n funcional por anclas y depurar espacio en Emergencia.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: se convierte en sticky el encabezado completo solicitado; los hipervÃƒÂ­nculos superiores vuelven a navegaciÃƒÂ³n nativa por ancla (sin bloqueo de click) y el estado activo se sincroniza con `scroll/hash`; se agrega `scroll-margin-top` en secciones para compensar el sticky; en Emergencia se elimina el hipervÃƒÂ­nculo `Encamamiento` de la barra superior.
- Pendientes: validaciÃƒÂ³n visual en navegador con scroll largo para confirmar offsets exactos del sticky segÃƒÂºn resoluciÃƒÂ³n.

### 2026-04-23 - GM/Emergencia/Laboratorios/Pacientes: ajuste de encabezado, top de laboratorios y bÃƒÂºsqueda por Enter
- Objetivo: eliminar duplicaciÃƒÂ³n de texto en encabezado de habitaciÃƒÂ³n, actualizar laboratorios a top 10 por uso y quitar la bÃƒÂºsqueda en vivo del listado de pacientes para evitar recargas por cada tecla.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/pacientes/lista.html`, `src/main/java/com/medident/medident/controllers/LaboratorioApiController.java`, `src/main/java/com/medident/medident/services/LaboratorioService.java`.
- Decisiones: el tÃƒÂ­tulo ahora muestra solo el nombre limpio de habitaciÃƒÂ³n (sin prefijo duplicado `Habitacion`); en GM/Emergencia se sube de 5 a 10 el despliegue inicial/render de laboratorios; se implementa `LaboratorioService` con orden determinÃƒÂ­stico por uso real (histÃƒÂ³rico + cuentas activas GM/EM) y lÃƒÂ­mite 10 en API; en Pacientes se elimina el debounce/input listener para mantener bÃƒÂºsqueda solo con Enter (submit del formulario).
- Pendientes: validaciÃƒÂ³n manual en UI de GM/Emergencia para confirmar que el top inicial de laboratorios refleja prioridades operativas esperadas por clÃƒÂ­nica.

### 2026-04-23 - Dev local: Supabase queda desactivado por perfil aunque existan variables globales
- Objetivo: evitar caÃƒÂ­da de arranque en entorno `dev` por variables `SUPABASE_*` globales del sistema, manteniendo Supabase exclusivo de producciÃƒÂ³n.
- Archivos tocados: `src/main/java/com/medident/medident/config/SupabaseConfig.java`.
- Decisiones: en `supabaseRestClient(...)` se fuerza `supabase.storage.enabled=false` cuando el perfil activo es `dev`; ademÃƒÂ¡s, el `RestClient` en modo storage desactivado se construye sin headers de Supabase y con base URL segura por defecto (`http://localhost`) para evitar NPE por `supabase.url` ausente.
- Pendientes: validar en IntelliJ (perfil `dev`) que el arranque ya no falle por `supabase.storage.bucket.*` aunque haya variables `SUPABASE_*` en el entorno de usuario.

### 2026-04-24 - Paciente registrado: scroll invisible en listas de coincidencias (GM, Emergencia, Nueva Consulta, Nuevo Procedimiento)
- Objetivo: habilitar desplazamiento cuando hay muchas coincidencias al buscar paciente registrado, manteniendo la barra de scroll oculta para preservar el diseÃƒÂ±o.
- Archivos tocados: `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/citas/nueva-consulta.html`, `src/main/resources/templates/citas/nuevo-procedimiento.html`.
- Decisiones: en los paneles de sugerencias de paciente (`.gm-ac-panel`, `.ac-list`, `.suggest-list`) se reemplaza `overflow` bloqueante por `overflow-y:auto` + `overflow-x:hidden` y se aplica ocultamiento cross-browser de barra (`scrollbar-width:none`, `-ms-overflow-style:none`, `::-webkit-scrollbar{width:0;height:0}`) para mantener scroll funcional sin barra visible.
- Pendientes: validaciÃƒÂ³n manual en UI con bÃƒÂºsquedas de 6+ coincidencias (ej. "Sebastian") en los cuatro flujos para confirmar comportamiento consistente con mouse wheel/touchpad/tÃƒÂ¡ctil.

### 2026-04-24 - Consultas: acciÃƒÂ³n "Paciente" renombrada a "Atencion" con estilo azul marino
- Objetivo: ajustar la acciÃƒÂ³n por fila en el mÃƒÂ³dulo de Consultas para que el acceso al expediente/atenciÃƒÂ³n del paciente use la etiqueta "Atencion" con identidad visual solicitada (azul marino + texto blanco).
- Archivos tocados: `src/main/resources/templates/citas/consultas.html`.
- Decisiones: se renombra el texto del enlace de acciÃƒÂ³n de `Paciente` a `Atencion`; se agrega clase dedicada `.action-link-atencion` con fondo/borde `#0b1f3f`, texto blanco y hover `#0a1830`, manteniendo `Editar` y eliminar sin cambios.
- Pendientes: validaciÃƒÂ³n visual en lista de consultas para confirmar contraste/legibilidad en escritorio y mÃƒÂ³vil.

### 2026-04-27 - GM/Emergencia: campo manual de Dr. asignado y ajuste compacto en tarjetas
- Objetivo: agregar `Dr. asignado` en el bloque de paciente de Gastos MÃƒÂ©dicos y Emergencia, hacerlo visible en tarjetas de habitaciones y subir un poco la altura de `Plan de Tratamiento`.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/model/EmHabitacion.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`, `src/main/resources/templates/gastos-medicos/habitaciones/lista.html`, `src/main/resources/templates/emergencia/lista.html`.
- Decisiones: `doctorAsignado` se persiste como texto manual en ambas entidades, viaja por submit normal y autoguardado junto con diagnÃƒÂ³stico/plan; en detalle se ubica debajo de DiagnÃƒÂ³stico y `Plan de Tratamiento` sube a `rows=3` con altura mÃƒÂ­nima; en las tarjetas se compacta la primera fila para mostrar `Estado | Dr.` sin aumentar tamaÃƒÂ±o del card, usando truncado para nombres largos.
- Pendientes: validaciÃƒÂ³n visual/manual en navegador de ambos mÃƒÂ³dulos para confirmar que la fila `Estado | Dr.` mantiene orden y no desborda con nombres extensos.
### 2026-04-27 - PDF institucional: verde y azul mÃƒÂ¡s pÃƒÂ¡lidos para impresiÃƒÂ³n
- Objetivo: suavizar los tonos principales de exportaciÃƒÂ³n PDF para mejorar legibilidad y resultado en impresora sin romper la identidad institucional.
- Archivos tocados: `src/main/java/com/medident/medident/services/pdf/PdfEstiloInstitucional.java`, `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/java/com/medident/medident/controllers/CirugiasController.java`.
- Decisiones: se aclaran los colores base `COLOR_BANNER` y `COLOR_HEADER_TABLA` junto con su borde institucional; ademÃƒÂ¡s, Contabilidad y CirugÃƒÂ­as dejan de usar valores RGB duros para reutilizar la paleta centralizada y mantener consistencia entre exportables.
- Pendientes: validaciÃƒÂ³n visual con 1-2 PDFs reales impresos o en vista previa para confirmar que el contraste siga siendo cÃƒÂ³modo con texto blanco.
### 2026-05-04 - GM/Emergencia: listas unificadas con dÃ­a/hora real por item y botones verdes de agregado
- Objetivo: unificar el patrÃ³n visual de listas agregadas en GM y Emergencia para Farmacia Global, Farmacia al PÃºblico, HospitalizaciÃ³n/Insumos, Laboratorios y Honorarios, mostrando `dÃ­a | hora | detalle` por fila y mejorando la legibilidad operativa.
- Archivos tocados: `src/main/java/com/medident/medident/model/GmHabitacion.java`, `src/main/java/com/medident/medident/model/EmHabitacion.java`, `src/main/java/com/medident/medident/model/GmHonorarioMedicoItem.java`, `src/main/java/com/medident/medident/model/EmHonorarioMedicoItem.java`, `src/main/java/com/medident/medident/services/GmHabitacionService.java`, `src/main/java/com/medident/medident/services/EmergenciaHabitacionService.java`, `src/main/java/com/medident/medident/controllers/GastosMedicosHabitacionesController.java`, `src/main/java/com/medident/medident/controllers/EmergenciaHabitacionesController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/detalle.html`, `src/main/resources/templates/emergencia/habitacion.html`.
- Decisiones: `CargoExtra` y `HonorarioMedicoItem` ahora guardan `fechaAgregado` real al crear registros nuevos; Farmacia reutiliza su timestamp existente; controllers exponen mapas de `dia/hora` con fallback legacy uniforme (`Sin fecha`, `--:--`) sin inventar fechas histÃ³ricas; las tablas mantienen compatibilidad pero convierten la primera columna en un bloque visual consistente con mini-tÃ­tulo del dÃ­a, hora y separador `|`; los botones de agregar/seleccionar adoptan clase dedicada verde claro con borde verde oscuro para no contaminar otros `btn-primary`.
- Pendientes: validaciÃ³n manual en navegador de ambas pantallas para confirmar alineaciÃ³n vertical del separador, lectura de filas antiguas sin timestamp y consistencia visual de botones verdes en escritorio/mÃ³vil.



### 2026-05-11 - Contabilidad: Excel de Gastos Internos con portada elegante y subtotal por categoria
- Objetivo: mejorar la exportacion Excel del reporte de Gastos Internos con portada institucional (logo + encabezado ejecutivo) y subtotalizacion por categoria tanto en Resumen como en la hoja Detalle.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/ContabilidadController.java`, `src/main/resources/templates/contabilidad/reporte-gastos-internos.html`.
- Decisiones: en Excel se aplico portada con logo institucional, titulo/subtitulo, fecha de generacion y bloque de KPI; en Resumen se agrego seccion de subtotales por categoria; en Detalle se agrupan filas por categoria y se inserta fila de subtotal por cada grupo con formato destacado; en UI la columna `Categoria` ahora es presionable y activa/desactiva subtotal dinamico por categoria sobre las filas visibles.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: validacion visual de UX en la tabla cuando se activa "Categoria (Subtotal activo)" para confirmar preferencia operativa del equipo contable.

### 2026-05-12 - Historial financiero por habitación: recuperación de acciones, método de pago y agrupación correcta por habitación
- Objetivo: corregir regresión visual/funcional donde no aparecían acciones (restaurar/eliminar), el método de pago y los encabezados por habitación quedaban separados de sus pacientes.
- Archivos tocados: `src/main/java/com/medident/medident/controllers/GastosMedicosHistorialController.java`, `src/main/resources/templates/gastos-medicos/habitaciones/historial/lista.html`.
- Decisiones: se repone `esAdmin` en el `Model` para habilitar render de acciones de eliminación en UI; el filtro por habitación ahora consulta cobros/resúmenes con IDs de fallback (caso mapeo de habitación de emergencia) para evitar vacíos al seleccionar una habitación específica; `formatMetodoPagoLabel` normaliza etiquetas (`Efectivo`, `Tarjeta`, `Transferencia`, `Mixto`) para que la tabla de pagos pinte correctamente; en la vista, el encabezado de habitación y sus pacientes/cobros se renderizan dentro del mismo ciclo para evitar que los títulos aparezcan agrupados arriba y las filas aparte.
- Pendientes: validación visual en producción en ambos modos (`todas` y habitación específica) para confirmar que cuentas históricas antiguas sin `resumenUuid` mantengan al menos acción PDF y método de pago cuando exista cobro asociado.

### 2026-05-12 - Backup General: flujo simplificado local con restauración desde carpeta y doble confirmación
- Objetivo: reducir complejidad operativa del submódulo dejando un flujo directo: generar backup, descargar a computadora local y restaurar desde archivos locales cuando sea necesario.
- Archivos tocados: `src/main/resources/templates/general/backup-general.html`, `src/main/java/com/medident/medident/controllers/GeneralController.java`.
- Decisiones: se elimina el bloque visual `Estado de conexión`; se conserva generación y descarga de backups por punto; se agrega endpoint `POST /general/backup/restore-local` que acepta archivo `.7z` directo o carpeta de archivos (detectando el `.7z`), ejecuta `restore.ps1` con archivo temporal y exige doble confirmación (`RESTAURAR` y `SI RESTAURAR`); se mantiene opción de restauración completa o solo documentos.
- Pendientes: validación manual en navegador objetivo de soporte para selección de carpeta (`webkitdirectory`) y confirmación funcional con un backup real reciente.


- 2026-05-12: Calendario (/citas/calendario) corrige error 500 por LazyInitializationException de Doctor al mapear citas. CitaRepository ahora usa EntityGraph con paciente, doctorAgenda y doctor en findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc para cargar relaciones dentro de la sesion activa. Validado con mvn -q -DskipTests compile OK.

- 2026-05-12: Calendario refuerza fix de LazyInitializationException agregando @Transactional(readOnly=true) en GET /citas/calendario para mantener sesión activa durante el mapeo de Doctor/DoctorAgenda. Compilación: mvn -q -DskipTests compile OK.

- 2026-05-12: Hotfix estabilidad post-hardening seguridad para errores 500 por LazyInitializationException en producción: FarmaciaAtencionController /farmacia/atencion se ejecuta en transacción de lectura; PacienteController /pacientes/{id}/historial se ejecuta en transacción readOnly; VentaFarmaciaRepository carga pagosDetalle con EntityGraph en consulta diaria. Compilación: mvn -q -DskipTests compile OK.

- 2026-05-12: Hardening integral post-seguridad para eliminar 500 por bloqueos/validaciones y lazy loading: se habilita open-in-view en prod (con override por env), se alinea acceso web de /pacientes/** con roles operativos (MOD_EMERGENCIA_247 y MOD_GASTOS_MEDICOS), y se agrega GlobalExceptionHandler para traducir excepciones de negocio/permisos a 400/401/403/404 en lugar de 500 (JSON en API y redirect con flash en MVC). Compilación: mvn -q -DskipTests compile OK.

- 2026-05-12: Ajuste final de GlobalExceptionHandler para manejar NoResourceFoundException como 404 (sin convertir a 500), preservando pruebas de autorización API y evitando falsos positivos de seguridad.

### 2026-05-12 - Inventario Enfermería: habilita alta directa con botón Nuevo registro
- Objetivo: permitir crear un ítem nuevo directamente desde Inventario de Enfermería, ya que en la pantalla principal no existía acceso para alta individual.
- Archivos tocados: src/main/resources/templates/medicamentos/enfermeria.html, src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java.
- Decisiones: se agrega botón visible Nuevo registro en acciones de cabecera apuntando a @{/medicamentos/nuevo(tipoFarmacia=)}; la ruta legacy GET /medicamentos/enfermeria/nuevo se deja funcional redirigiendo al flujo estándar (/medicamentos/nuevo?tipoFarmacia=ENFERMERIA) para evitar vista faltante (medicamentos/enfermeria-nuevo).
- Verificación: ./mvnw.cmd -q -DskipTests compile (OK).
- Pendientes: validar en UI que el botón abra el formulario y que, al guardar, el nuevo ítem aparezca en el listado de enfermería.

### 2026-05-12 - Inventarios padre-hijo: Enfermería y Sala operan desde Uso Interno con importación por plantilla padre
- Objetivo: convertir Uso Interno en inventario padre operativo y que Enfermería + Sala de Operaciones reciban stock mediante movimientos que descuentan del padre.
- Archivos tocados: src/main/java/com/medident/medident/model/InventarioEnfermeriaItem.java, src/main/java/com/medident/medident/model/InventarioSalaOperaciones.java, src/main/java/com/medident/medident/repositories/InventarioEnfermeriaItemRepository.java, src/main/java/com/medident/medident/repositories/InventarioSalaOperacionesRepository.java, src/main/java/com/medident/medident/config/InventarioPadreHijoMigration.java, src/main/java/com/medident/medident/services/InventarioPadreHijoService.java, src/main/java/com/medident/medident/controllers/InventarioEnfermeriaController.java, src/main/java/com/medident/medident/controllers/InventarioSalaOperacionesController.java, src/main/resources/templates/inventario-sala-operaciones/interna.html.
- Decisiones: se agrega vínculo fijo parent_medicamento_id en hijos (migración Java idempotente); gregar/sumar en Enfermería y gregar-stock en Sala descuentan stock desde padre; suggest de Enfermería busca en Uso Interno.
- Plantillas/importación: 	emplate-excel en Enfermería y Sala ahora se basa en inventario padre con columnas Padre ID | Nombre | Presentación | Disponible en Uso Interno | Cantidad para hijo; importación procesa filas válidas y omite inválidas, con resumen de procesadas/aplicadas/error.
- Errores: se habilita descarga de no importados en Sala (/inventario/sala-operaciones/no-importados-excel) y se conserva en Enfermería, incluyendo fila, nombre, presentación, cantidad y motivo.
- Verificación: ./mvnw.cmd -q -DskipTests compile (OK).
- Pendientes: validar flujo UI completo en ambos hijos (nuevo registro/manual + importar en modos Agregar/Sustituir) con casos de stock insuficiente y revisar textos UTF-8 visibles en modales.

### 2026-05-12 - Backup General: ZIP estructurado nativo en Java (sin PowerShell) con restauración por manifest
- Objetivo: eliminar dependencia de scripts PowerShell para el flujo web de `General/Backup` y habilitar backup/restauración end-to-end con `.zip` estructurado por módulos.
- Archivos tocados: `src/main/java/com/medident/medident/services/GeneralBackupService.java`, `src/main/java/com/medident/medident/controllers/GeneralController.java`, `src/main/resources/templates/general/backup-general.html`.
- Decisiones: se crea `GeneralBackupService` para generar `BackupGeneralddMMyyyyNoN.zip` en `backupRootLocal/archives`, con `manifest.json` versionado, resumen por módulos y checksum SHA-256 por archivo exportado; se exportan tablas existentes del pack clínico-operativo y, en `Pacientes`, subcarpetas por paciente (`Nombre_Apellido__ID`) con `paciente_bundle.json`; `GeneralController` cambia `POST /general/backup/run` a ejecución nativa Java y `POST /general/backup/restore-local`/`POST /general/backup/restore` a restauración desde ZIP validando manifest y rutas seguras anti path traversal; UI migra de `.7z` a `.zip` y corrige textos con mojibake.
- Verificación: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: ejecutar prueba funcional en UI (generar, descargar y restaurar ZIP real) y correr gate `codex-security` en sesión con herramientas del plugin disponibles.

### 2026-05-13 - Backup General: estabilizacion de pool JDBC en produccion
- Objetivo: eliminar falla recurrente `Failed to obtain JDBC Connection` al ejecutar `General/Backup` en produccion.
- Archivos tocados: `src/main/resources/application-prod.properties`.
- Decisiones: se incrementa `spring.datasource.hikari.maximum-pool-size` de `1` a `4` para dar margen de concurrencia al flujo de backup y evitar agotamiento de la unica conexion disponible durante ejecuciones web simultaneas.
- Verificacion: `./mvnw.cmd -q -DskipTests compile` (OK).
- Pendientes: desplegar a produccion y validar ejecucion real de `Ejecutar Backup General Ahora` con generacion y descarga de ZIP.

- 2026-05-14: Inventario Sala de Operaciones corrige listado por clinica en vista principal (filtra por parentMedicamentoId valido y pertenencia a clinica actual), alineando el total con el modelo padre-hijo de Uso Interno/Enfermeria y evitando conteos inflados por registros legacy/globales.
