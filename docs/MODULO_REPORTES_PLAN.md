# MODULO_REPORTES_PLAN

## Objetivo
Construir el modulo Reportes por fases, con arquitectura desacoplada, enfoque en performance y compatibilidad con produccion.

## Principios
- No mezclar toda la logica en controller.
- Usar servicios especializados por dominio.
- Salidas complejas via DTOs de reporte.
- Exportaciones separadas en servicio dedicado.
- Para cargas pesadas: filtros de fecha obligatorios.

## Arquitectura recomendada

### Controller principal
- `ReportesController`
- Responsabilidad: validacion de entrada, orquestacion de servicios, respuestas web/API.

### Servicios especializados
- `ReporteDashboardService`
- `ReporteFinancieroService`
- `ReporteHonorariosService`
- `ReportePacientesService`
- `ReporteConsultasService`
- `ReporteCirugiasService`
- `ReporteFarmaciaService`

### DTOs de reporte
- DTO por vista/tabla/grafica.
- No exponer entidades JPA crudas en vistas analiticas.
- Incluir metadatos minimos de filtros y periodo.

### Export service
- `ReporteExportService`
- Entradas: dataset ya filtrado + metadata de filtros.
- Salidas: Excel/PDF consistentes y seguras.

## Fases

### Fase 1 - Fundacion
- Definir rutas base de Reportes.
- Crear DTOs base y contratos de filtros.
- Implementar KPIs ejecutivos de bajo costo.

### Fase 2 - Reportes especializados
- Finanzas e ingresos por modulo.
- Honorarios por doctor con subtotales.
- Productividad clinica (consultas/cirugias).

### Fase 3 - Exportaciones y trazabilidad
- Excel/PDF con estilo institucional.
- Resumen de filtros aplicados.
- Auditoria de exportaciones sensibles si aplica.

### Fase 4 - Optimizacion
- Afinar queries agregadas.
- Reducir tiempos de carga inicial.
- Revisar N+1, indices y paginacion.

## Reglas de seguridad y performance
- En reportes pesados, exigir rango de fechas.
- Evitar consultas sin limites por defecto.
- Aplicar control de permisos por rol en backend.
- Evitar exponer datos sensibles innecesarios en exportables.

## Criterios de aceptacion por fase
- Compilacion verde: `./mvnw.cmd -q -DskipTests compile`
- No regresiones funcionales en modulos existentes.
- Tiempo de respuesta razonable para volumen operativo.
- Exportaciones consistentes con dataset visible.

## Checklist rapido antes de implementar cambios
1. Se definio el servicio especializado correcto.
2. Se crearon/ajustaron DTOs de salida.
3. El controller no concentra logica pesada.
4. Hay filtros suficientes para evitar cargas masivas.
5. Se documento impacto en `docs/BITACORA_ACTUAL.md`.
