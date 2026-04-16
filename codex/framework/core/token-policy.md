# Token Policy

## Modos
- `strict` (default): compacto, focalizado, minimo contexto repetido.
- `balanced`: detalle medio para cambios con mas incertidumbre.
- `deep`: analisis extenso bajo solicitud explicita.

## Reglas de strict
- Leer primero archivos criticos, no todo el arbol.
- Evitar repetir contexto ya establecido.
- Entregar resumentes accionables y diff minimo.
- Escalar detalle solo cuando el usuario lo pida.
- En Multimedica Quiche, priorizar `docs/BITACORA_OPERATIVA.md` + `docs/INDICE_OPERATIVO.md` antes de abrir historial completo.

## Checklist anti-costo
1. No abrir archivos completos si basta bloque dirigido.
2. No duplicar explicaciones de decisiones ya tomadas.
3. Priorizar salidas con riesgos + accion + validacion.
4. Compilar por hitos funcionales, no por microajustes.
