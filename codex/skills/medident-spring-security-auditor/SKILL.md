---
name: medident-spring-security-auditor
description: Login/logout/sesiones/concurrencia/roles/permisos y rutas Spring Security.
---

# Skill Contract

## Cuando usar
- Cambios de SecurityConfig, login, sesiones, horarios, permisos por ruta o rol.

## Que revisar
- `requestMatchers` y minimo privilegio.
- Concurrencia de sesiones y expiracion.
- Mensajes de error sin fuga de informacion.
- Coherencia UI vs backend.

## Salida minima (strict)
1. Riesgos
2. Recomendacion principal
3. Cambios por capa
4. Validaciones
5. Supuestos

## Referencias
- `codex/framework/core/security-baseline.md`
- `codex/framework/core/safe-change-policy.md`
- `codex/framework/core/token-policy.md`
