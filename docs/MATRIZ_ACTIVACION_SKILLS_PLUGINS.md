# MATRIZ_ACTIVACION_SKILLS_PLUGINS

Objetivo: activar minimo contexto por tarea.

## Regla operativa
- Activar 1 skill/plugin principal por tarea.
- Activar secundario solo si existe cruce real de dominio.
- No cargar/citar capacidades no usadas.

## Matriz por dominio
| Dominio | Skill/Plugin principal | Secundario permitido | Cuando activar secundario |
|---|---|---|---|
| Seguridad general | `codex-security:security-scan` | `codex-security:validation` | Cuando haya hallazgos plausibles que requieran confirmar explotabilidad real |
| Spring Security | `codex-security:security-scan` | `codex-security:fix-finding` | Si se aplica hardening/correccion de autenticacion, sesiones o autorizacion |
| SQL/migraciones | `codex-security:security-scan` | `codex-security:validation` | Si hay SQL nativo o cambios de constraints/DDL |
| Datos clinicos y permisos | `codex-security:security-scan` | `codex-security:threat-model` | Si el cambio afecta acceso a datos sensibles entre modulos/roles |
| Arquitectura/refactor | `superpowers:writing-plans` | `codex-security:security-scan` | Si la refactorizacion toca rutas de acceso, repositorios o servicios sensibles |
| UI/layout | `superpowers:brainstorming` | `codex-security:security-scan` | Solo si el cambio UI altera flujos de auth/sesion o endpoints protegidos |
| Reportes/exportaciones | `codex-security:security-scan` | `codex-security:validation` | Si hay salida de datos sensibles (PII/clinicos) a PDF/Excel/API |

## Orden de prioridad en cruces
1. Seguridad/acceso
2. Arquitectura/mantenibilidad
3. UI/consistencia
4. Reportes/analitica
5. Exportaciones
6. Integridad clinica

## Secuencia minima para cambios de seguridad
1. `codex-security:security-scan`
2. `codex-security:validation` (solo con hallazgos plausibles)
3. `codex-security:fix-finding` (solo si se implementa correccion)
