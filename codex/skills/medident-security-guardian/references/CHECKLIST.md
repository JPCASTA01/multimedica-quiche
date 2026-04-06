# CHECKLIST — MEDIDENT Security Guardian

## Seguridad
- Validación backend presente
- Restricción por rol correcta
- Sin IDOR
- Sin exposición innecesaria de datos sensibles
- Sin secretos ni datos sensibles en logs
- Manejo seguro de archivos
- Acciones destructivas protegidas
- Exportaciones revisadas
- Sesiones revisadas
- CSRF/headers/restricciones revisadas cuando aplique

## Rate limiting / abuso
- Login protegido
- Exportaciones protegidas
- Búsquedas en vivo controladas
- Subidas de archivo controladas
- Endpoints costosos protegidos
- Acciones masivas protegidas
- Cooldown o debounce si aplica
- Auditoría de eventos sensibles si aplica

## Performance
- Sin N+1 evidente
- DTO si conviene
- Paginación si conviene
- Filtros obligatorios en listados/reportes pesados
- Query razonable
- Carga de frontend razonable
- Sin recargas repetitivas innecesarias
- Exportación razonable para memoria/tiempo

## MEDIDENT
- No romper operación del hospital
- No bloquear flujos críticos sin alternativa
- Mantener equilibrio entre seguridad y usabilidad