# Solicitudes compactas

Verificación: cuatro pruebas de InventarioSolicitudTemplateTest aprobadas; revisión de título/subtítulo, encabezado verde y navegación de historial en navegador con datos ficticios. Conserva paginación en servidor de 20 solicitudes y 25 registros de historial.

## Bloques en interna-historial.html (>500 líneas)
Ruta: src/main/resources/templates/medicamentos/interna-historial.html.

Ubicación: contenedor principal, línea 492.

Anterior:
```html
    <div class="card inv-wrap">
```
Nuevo:
```html
    <div class="card inv-wrap sol-history-shell">
```

Ubicación: enlace de solicitudes en inv-actions, línea 501.

Anterior:
```html
                <a class="btn" th:href="@{/solicitudes-inventario/{s}(s=${scope})}" th:text="${scope == 'general' ? 'Solicitudes' : 'Mis solicitudes'}">Solicitudes</a>
```
Nuevo:
```html
                <a class="btn sol-requests" th:href="@{/solicitudes-inventario/{s}(s=${scope})}" th:text="${scope == 'general' ? 'Solicitudes' : 'Mis solicitudes'}">Solicitudes</a>
```

Ubicación: paginación después del contenedor principal, línea 599.

Anterior:
```html
    <nav class="sol-pagination" aria-label="Paginación del historial">
        <a class="btn" th:if="${historialPage.hasPrevious()}" th:href="@{''(page=${historialPage.number})}">Anterior</a>
        <span th:text="${'Página ' + (historialPage.number + 1) + ' de ' + (historialPage.totalPages == 0 ? 1 : historialPage.totalPages) + ' · ' + historialPage.totalElements + ' registros · 25 por página'}"></span>
        <a class="btn" th:if="${historialPage.hasNext()}" th:href="@{''(page=${historialPage.number + 2})}">Siguiente</a>
    </nav>
```
Nuevo:
```html
    <div th:replace="~{layout/ui :: miniPager(${scope == 'general' ? '/medicamentos/interna/historial' : '/solicitudes-inventario/' + scope + '/historial'}, ${historialPage.number + 1}, ${historialPage.totalPages}, 25, '')}"></div>
```
