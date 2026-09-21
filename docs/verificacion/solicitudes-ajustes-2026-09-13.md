# Ajustes de solicitudes — 2026-09-13

## Evidencia
- `./mvnw.cmd -q -DskipTests compile`: correcto.
- `node --check src/main/resources/static/js/inventario-solicitudes.js`: correcto.
- `./mvnw.cmd -q "-Dtest=InventarioSolicitudIntegrationTest,InventarioSolicitudTemplateTest" test`: 15 pruebas, sin fallos.
- Los cuatro destinos conservan solicitudes aprobadas en Mis solicitudes; General deja de mostrarlas en pendientes. El historial permanece vacío antes de aprobar.
- En navegador, con datos ficticios: encabezado marino, separadores, etiquetas delineadas, Ver verde, píldora verde; el basurero elimina la línea y aprobar sin líneas muestra error sin enviar.
- Sin cambios de permisos, login ni existencias productivas en este ajuste. El gate codex-security del desarrollo original sigue pendiente; esta revisión local no lo sustituye.

## Bloque modificado en archivo de más de 500 líneas
Archivo: `src/main/resources/templates/layout/topbar.html`.
Ubicación: enlace `/solicitudes-inventario/general`, atributo style (línea 1027).

Anterior:
```html
       style="position:relative;display:inline-flex;text-decoration:none"
```

Nuevo:
```html
       style="position:relative;display:inline-flex;text-decoration:none;background:#214535 !important;border-color:#214535 !important"
```

El resto de los ajustes se concentra en los componentes compartidos de solicitudes y en la selección de estados de InventarioSolicitudService.
