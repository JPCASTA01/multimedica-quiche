# Performance Baseline

## Reglas
- Evitar N+1 en listados y reportes.
- Paginar cuando el volumen lo requiera.
- Limitar cargas iniciales por defecto.
- Preferir consultas agregadas con filtros explicitos.

## Verificaciones
- Revisar tiempo de respuesta en endpoints costosos.
- Revisar impacto de exportaciones grandes en memoria.
- Confirmar que no haya recalculo innecesario en cada request.
