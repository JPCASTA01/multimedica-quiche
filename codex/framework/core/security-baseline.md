# Security Baseline

## Reglas base
- Autorizacion real en backend, no solo UI.
- Validacion de entradas en controlador/servicio.
- Evitar exposicion de datos sensibles en logs y respuestas.
- Aplicar principio de minimo privilegio.

## Controles minimos
- Revisar authz por ruta para endpoints nuevos.
- Evaluar rate limit para login, exportaciones y endpoints costosos.
- Auditar eventos de acceso denegado y acciones sensibles.

## Salida esperada
- Riesgos detectados
- Mitigaciones concretas
- Validaciones propuestas
