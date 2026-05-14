# GUIA_UTF8_HTML

Objetivo: evitar mojibake (tildes/simbolos corruptos) en templates HTML.

## Regla operativa
- Todos los `.html` deben mantenerse en UTF-8.
- Antes de cerrar una tarea que toque UI/templates, ejecutar:
  - `powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\encoding\check-html-mojibake.ps1`
- Si hay hallazgos, corregir con:
  - `powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\encoding\fix-html-mojibake.ps1`
- Repetir el check y luego compilar:
  - `./mvnw.cmd -q -DskipTests compile`

## Scripts disponibles
- `scripts/encoding/check-html-mojibake.ps1`: falla (`exit 1`) si detecta patrones tipicos de codificacion rota (`Ã`, `Â`, `â`, `ð`, `�`) en `src/main/resources/templates/**/*.html`.
- `scripts/encoding/fix-html-mojibake.ps1`: intenta reparacion segura (`Windows-1252 -> UTF-8`) solo en archivos con marcadores.

## Alcance
- Esta guia aplica especificamente a templates HTML.
- Para otros artefactos (`.js`, `.css`, `.java`, `.md`, `.properties`), mantener la misma disciplina UTF-8 segun AGENTS.
