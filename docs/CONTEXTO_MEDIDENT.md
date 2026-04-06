# CONTEXTO_MEDIDENT

## Proyecto
MEDIDENT / Multimédica Quiché

## Objetivo general
Sistema hospitalario/clinico desarrollado en Java + Spring Boot con enfoque administrativo, clínico, financiero y operativo, manteniendo una estética visual canónica consistente entre todos los módulos.

## Stack principal
- Java 21
- Spring Boot
- Spring MVC
- Thymeleaf
- Spring Data JPA / Hibernate
- PostgreSQL
- HTML fragmentado con layout reutilizable
- CSS/JS globales para estandarización visual y comportamiento del sistema

## Base visual y layout canónico
Los archivos globales principales del sistema son:

- `src/main/resources/templates/layout/page.html`
- `src/main/resources/templates/layout/sidebar.html`
- `src/main/resources/templates/layout/topbar.html`
- `src/main/resources/templates/layout/ui.html`
- `src/main/resources/static/css/app.css`
- `src/main/resources/static/js/app.js`

### Reglas del layout
- Navbar/layout canónico = sidebar izquierda + topbar superior
- Debe mantenerse la misma estructura en todos los módulos
- No romper jerarquía, espaciados ni comportamiento general
- En caso de duda, priorizar la estructura del layout base ya existente

## Reglas visuales obligatorias
- Toda vista debe respetar el estándar visual MEDIDENT
- Usar colores corporativos azul marino y verde oscuro
- Mantener consistencia en botones, cards, tablas, títulos y separación visual
- No mezclar estilos nuevos improvisados con el estándar ya definido
- El selector de fecha premium centrado con blur es parte del canon visual global

## Reglas del usuario para cambios
- Trabajar paso a paso
- Pedir o revisar archivos uno por uno o máximo dos a la vez cuando el cambio sea delicado
- Entregar código completo cuando sea razonable
- Si el archivo supera ~500 líneas, preferir:
    - bloque anterior
    - bloque nuevo
    - explicación exacta de ubicación
- Mostrar código listo para copiar y reemplazar
- No entregar archivos descargables como salida principal
- Si el usuario vuelve a escribir en el mismo chat, asumir que los cambios anteriores ya fueron aplicados

## Regla especial de assets estáticos
Cuando se hagan cambios fuertes en:
- `app.css`
- `app.js`

Debe actualizarse en `page.html`:

```html
staticVersion='medident-static-v1'