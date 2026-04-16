---
name: medident-clinical-data-guardian
description: Integridad y trazabilidad de datos clinicos entre modulos.
---

# Skill Contract

## Cuando usar
- Pacientes, historial clinico, consultas, cirugias, emergencia, habitaciones y documentos clinicos.

## Que revisar
- Relacion paciente/doctor/origen/fecha.
- Riesgo de romper historial clinico.
- Coherencia entre dato clinico y operativo/financiero.
- Trazabilidad de eventos.

## Salida minima (strict)
1. Riesgos
2. Recomendacion principal
3. Capas a tocar
4. Validaciones
5. Supuestos

## Referencias
- `codex/framework/core/security-baseline.md`
- `codex/framework/core/architecture-baseline.md`
- `codex/framework/core/token-policy.md`
