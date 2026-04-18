# MATRIZ_ACTIVACION_SKILLS_PLUGINS

Objetivo: activar minimo contexto por tarea.

## Regla operativa
- Activar 1 skill/plugin principal por tarea.
- Activar secundario solo si existe cruce real de dominio.
- No cargar/citar capacidades no usadas.

## Matriz por dominio
| Dominio | Skill/Plugin principal | Secundario permitido | Cuando activar secundario |
|---|---|---|---|
| Seguridad general | `medident-security-guardian` | `medident-spring-security-auditor` | Solo si toca login/sesiones/rutas Spring Security |
| Spring Security | `medident-spring-security-auditor` | `medident-security-guardian` | Solo si hay hardening adicional o abuso/performance |
| Arquitectura/refactor | `medident-architecture-guardian` | `medident-clinical-data-guardian` | Solo si la refactorizacion toca integridad clinica |
| UI/layout | `medident-visual-guardian` | `medident-architecture-guardian` | Solo si hay cambios estructurales backend vinculados a UI |
| Reportes/KPIs | `medident-reporting-architect` | `medident-export-auditor` | Solo si se agregan/modifican exportaciones |
| Exportaciones | `medident-export-auditor` | `medident-reporting-architect` | Solo si cambia logica de armado analitico |
| Datos clinicos | `medident-clinical-data-guardian` | `medident-security-guardian` | Solo si se tocan permisos o trazabilidad sensible |

## Orden de prioridad en cruces
1. Seguridad/acceso
2. Arquitectura/mantenibilidad
3. UI/consistencia
4. Reportes/analitica
5. Exportaciones
6. Integridad clinica
