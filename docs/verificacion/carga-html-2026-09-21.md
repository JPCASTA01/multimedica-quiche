# Carga HTML: verificación del 21 de septiembre de 2026

Estado: implementación local y validación parcial. No desplegado. No se cierra el gate de seguridad ni el criterio de ausencia de regresión de carga fría.

## Cambios

- Layout compatible: conserva page(...) y añade pageWithAssets(..., pageStyles). Los estilos específicos llegan en el head, antes de pintar tablas. El modal de solicitudes deja de insertar CSS tardío.
- CSS compartido del layout, sidebar y encabezado en app.css, conservando orden y especificidad; las reglas propias del layout se delimitan con :where para no afectar páginas independientes.
- Viewport decidido en head y reutilizado al redimensionar; eliminado el literal 666. El comportamiento táctil escalado se prueba aparte del cambio de tamaño de escritorio.
- 86 hojas CSS y 62 scripts extraídos por página/módulo. Datos variables permanecen en JSON serializado por Thymeleaf dentro del HTML privado. Los scripts de módulos conservan su lugar de ejecución. app.js usa defer y contiene el comportamiento del encabezado, evitando otra solicitud global.
- Controles de eliminación y adornos estáticos del selector de fecha renderizados en servidor. El observador normaliza subárboles añadidos y no todas las tablas ante cada inserción.
- Versión medident-static-v21 y lista explícita de recursos públicos. Se preservan las restricciones de método, dispatcher, manejador de recursos, estado HTTP y versión única vigente; páginas privadas, archivos subidos y errores mantienen no-store. No hay cambios de SQL, rutas de negocio ni namespaces.

## Evidencia automática

- Suite completa: ./mvnw.cmd -q test, salida 0: 184 casos, 181 aprobados, 3 omitidos, cero fallos/errores. Las omisiones condicionadas no se presentan como pruebas ejecutadas.
- Repetición dirigida después de mover el script del encabezado: InventarioHijoAlertasTest, TemplateAssetRenderingTest, InventarioSolicitudTemplateTest y PublicAssetCache*Test, salida 0.
- Compilación final: ./mvnw.cmd -q -DskipTests compile, salida 0.
- node --test src/test/js/viewport.test.cjs: tres pruebas aprobadas (móvil, estabilidad del tablet escalado y escritorio).
- node --check: 62 scripts extraídos y app.js válidos.
- Comparación contra la copia previa: los 148 recursos extraídos coinciden exactamente con sus bloques originales, descontando únicamente la sustitución declarada de datos Thymeleaf por configuración JSON. Los atributos action, th:action, method, onsubmit, onclick y name del marcado permanecen iguales.
- Fragmentos pageStyles renderizados con Thymeleaf: referencias existentes, versionadas y sin scripts ejecutables incrustados. Prueba de JSON hostil con cierre de script: el texto conserva su valor y no puede cerrar el contenedor.
- Caché: pruebas de todos los recursos de la lista, versión obsoleta, archivo inexistente, páginas privadas y errores. Estas pruebas no sustituyen Codex Security.
- Las 108 plantillas se inventariaron estáticamente. Se renderizaron completas seis páginas representativas, sin identificadores duplicados antes ni después. No se afirma haber recorrido todos los estados renderizados de las 108 plantillas.

## Navegador

Se usó HTML Thymeleaf con datos ficticios y respuestas API de prueba; no se escribió en la base de datos ni en cuentas clínicas.

- Menú de usuario, detalle de devolución aprobada, motivo de rechazo, segunda confirmación y cancelación, formulario de retorno y Nuevo Requerimiento: operativos.
- Apertura automática del formulario con abrirNueva=true y navegación atrás/adelante: operativas.
- Calendario: cambio A.M./P.M. y apertura del selector de fecha operativos. En GM, cambio a honorario externo muestra los campos manuales.
- Uso de Paciente Interno a 390, 768, 1024 y 1280 px: encabezado y acciones conservan comportamiento. A 768 px conserva el ancho interior de 1280 px que ya tenía la versión anterior; no se rediseñó ese comportamiento. El test de tamaño de escritorio no emula hardware táctil.
- No se validaron escrituras completas de cada flujo clínico en navegador, ni persistencia real mediante estas respuestas API ficticias. Las pruebas existentes cubren la lógica que no fue modificada; queda pendiente recorrido integral con datos controlados en un entorno de aplicación.

## Mediciones

Cinco cargas frías y cinco calientes por versión y por página; caché fría mediante prefijos únicos, calentamiento excluido. HTML sintético local sin compresión, 80 ms artificiales por recurso. Se miden transferencia y navegador, no consultas SQL ni tiempo real de los controladores. El TTFB de la fixture está en el JSON y no debe usarse como evidencia del rendimiento de producción.

Medianas, antes → después:

| Página | Transferencia caliente (bytes) | Reducción | FCP frío (ms) | load frío (ms) | load caliente (ms) | Solicitudes de red frías |
|---|---:|---:|---:|---:|---:|---:|
| historial | 127406 → 37165 | 70.8 % | 164 → 160 | 166.6 → 234.3 | 140.5 → 43.8 | 7 → 9 |
| hijo | 121584 → 31343 | 74.2 % | 160 → 168 | 170.2 → 247.4 | 142.2 → 50.5 | 7 → 9 |
| inventario | 69862 → 21299 | 69.5 % | 168 → 172 | 155.4 → 170.5 | 47.6 → 43 | 5 → 7 |
| calendario | 114520 → 24505 | 78.6 % | 164 → 184 | 169 → 191.3 | 46.3 → 51.7 | 5 → 7 |
| farmacia | 145545 → 42806 | 70.6 % | 180 → 164 | 183.9 → 184.8 | 53.2 → 54.1 | 5 → 7 |
| clinica | 234021 → 68970 | 70.5 % | 148 → 172 | 196.6 → 190.6 | 66.5 → 62.6 | 9 → 12 |

Todas estas muestras registraron cero errores JavaScript y CLS=0. Las métricas completas, incluidas solicitudes totales, TTFB y muestras individuales, están en carga-html-2026-09-21-metricas.json.

Prueba adicional de CSS tardío, con 650 ms para hojas de estilo y respuesta HTML fragmentada a 900 ms: historial anterior FCP=700 ms, load=1589.5 ms, CLS=0.0123218; historial nuevo FCP=708 ms, load=925.3 ms, CLS=0. Esta prueba reproduce el problema de presentación y confirma que el CSS ya participa antes de mostrar la tabla.

La transferencia repetida mejora 69–79 %, pero el evento load en frío de los historiales aumenta aproximadamente 68–77 ms bajo la latencia artificial. La primera presentación se mantiene cercana. No se considera cumplido el criterio de mejora sin regresión consistente: falta optimizar la cantidad de solicitudes o medir con el transporte, compresión y latencia del entorno de despliegue. No se ha cambiado la fixture para esconder esa diferencia.

## Pendientes explícitos

1. Codex Security no está instalado ni expone herramientas en esta sesión. La solicitud de instalación no se completó. El gate pedido para cabeceras/caché permanece pendiente; no se sustituye por una revisión manual ni se aplica la excepción de otra tarea.
2. Resolver/verificar carga fría de historiales con las condiciones indicadas arriba.
3. Validación integral en un entorno de aplicación con datos controlados: escrituras clínicas, búsquedas con resultados, filtros/paginación poblados y dispositivos táctiles reales. Medir respuesta del servidor separada del navegador.

## Trazabilidad y reversibilidad

carga-html-2026-09-21-cambios.patch contiene los bloques anteriores/nuevos y ubicaciones exactas de los archivos existentes modificados, incluidos los de más de 500 líneas. carga-html-2026-09-21-recursos.json relaciona cada bloque extraído con su plantilla de origen y archivo nuevo; el contenido nuevo completo está en esos archivos. La lógica de negocio y SQL quedan fuera del cambio. No aplicar una reversión ciega sobre trabajo posterior.

Las etapas están documentadas, pero comparten el layout y la versión de recursos; no se hicieron commits ni despliegues independientes. La validación pendiente debe completarse antes del cierre productivo.
