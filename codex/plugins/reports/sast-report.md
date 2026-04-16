# SAST Report (Report-Only)

Date: 2026-04-14
Mode: report_only
Scope: static code pattern scan (Java + Thymeleaf templates)

## Findings Summary
- High: 0 direct critical patterns found (`Runtime.getRuntime`, `ProcessBuilder`, `ObjectInputStream`, raw `createNativeQuery`) in current scan.
- Medium: 3 templates using `th:utext` with JSON payloads (requires strict server-side JSON encoding discipline).
- Low: Multiple `onclick`/inline handlers in templates (maintainability and CSP-hardening concern).
- Low: `permitAll()` entries found in security config; appear tied to login/static resources and should remain documented.

## Notable Locations
- `src/main/resources/templates/citas/editar.html` (`th:utext`)
- `src/main/resources/templates/citas/nueva-consulta.html` (`th:utext`)
- `src/main/resources/templates/citas/nuevo-procedimiento.html` (`th:utext`)
- `src/main/java/com/medident/medident/config/SecurityConfig.java` (`permitAll`, redirects, headers)

## Recommendations
1. Keep `th:utext` only for JSON blocks and validate JSON serialization path end-to-end.
2. Start phased migration from inline `onclick` to delegated JS in `app.js` for CSP hardening.
3. Keep an explicit allowlist doc for current `permitAll` routes.

## Evidence Files
- `sast-surface-java.txt`
- `sast-surface-templates.txt`
