# BITACORA_OPERATIVA

Objetivo: lectura diaria de bajo costo de tokens.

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


