# Architecture Baseline

## Objetivo
Mantener separacion clara de responsabilidades.

## Reglas
- Controllers: orquestacion y validacion de entrada.
- Services: logica de negocio.
- Repositories: acceso a datos.
- DTOs: salida para vistas/reportes complejos.
- Evitar logica pesada en templates y controllers.

## Criterios
- Nombres claros y cohesion por dominio.
- Reutilizacion de servicios compartidos.
- Reduccion de deuda tecnica incremental.
