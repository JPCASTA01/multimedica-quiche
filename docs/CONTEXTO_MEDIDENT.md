# CONTEXTO_MEDIDENT

## Proyecto
Multimedica Quiche (compatibilidad tecnica legacy: MEDIDENT)

## Objetivo general
Sistema hospitalario/clinico en Java + Spring Boot con enfoque administrativo, clinico, financiero y operativo, con estetica canonica consistente entre modulos.

## Identidad y alcance
- Nombre oficial: `Multimedica Quiche`.
- Regla de compatibilidad en esta fase: mantener `com.medident...` y `medident.*`.
- El sistema esta en produccion: priorizar cambios seguros, reversibles y con validacion tecnica.

## Stack principal
- Java 21
- Spring Boot
- Spring MVC
- Thymeleaf
- Spring Data JPA / Hibernate
- PostgreSQL
- HTML con layout fragmentado reutilizable
- CSS/JS globales para estandarizacion visual y de comportamiento

## Base visual y layout canonico
Archivos globales principales:
- `src/main/resources/templates/layout/page.html`
- `src/main/resources/templates/layout/sidebar.html`
- `src/main/resources/templates/layout/topbar.html`
- `src/main/resources/templates/layout/ui.html`
- `src/main/resources/static/css/app.css`
- `src/main/resources/static/js/app.js`

### Reglas del layout
- Sidebar izquierda + topbar superior.
- Mantener estructura consistente en todos los modulos.
- No romper jerarquia, espaciado ni comportamiento general.

## Reglas visuales obligatorias
- Toda vista debe respetar el estandar visual institucional.
- Base cromatica: azul marino y verde oscuro.
- Consistencia en botones, cards, tablas, titulos y separacion visual.
- Selector de fecha premium centrado con blur es parte del canon.

## Reglas operativas de trabajo
- Trabajo paso a paso.
- Revisar archivos con cuidado cuando el cambio sea sensible.
- Entregar codigo completo cuando sea razonable.
- Si un archivo supera ~500 lineas, entregar bloque anterior + bloque nuevo + ubicacion exacta.
- Para ahorro de tokens, usar primero:
  - `docs/BITACORA_OPERATIVA.md`
  - `docs/INDICE_OPERATIVO.md`
  - `docs/PROTOCOLO_TOKEN_GATING.md`

## Regla especial de assets estaticos
Si hay cambios fuertes en `app.css` o `app.js`, actualizar `staticVersion` en `page.html`.
Ejemplo:

```html
staticVersion='medident-static-v1'
```

## Marco reusable (core + overlays)
- `codex/framework/core`: reglas comunes multiempresa (seguridad, arquitectura, reportes, performance, tokens).
- `codex/framework/overlays/multimedica-quiche`: branding y reglas operativas especificas del cliente.
- Base preparada para replicar en nuevas empresas con overlays adicionales.
