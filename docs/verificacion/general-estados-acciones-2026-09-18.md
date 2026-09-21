# Bloques de entrega: estados y acciones de General

Verificación: siete pruebas existentes de plantillas aprobadas; inspección visual de General y Solicitudes renderizados con Thymeleaf y datos ficticios. CSS específico v6.

## Historial

Archivo: `src/main/resources/templates/medicamentos/interna-historial.html`, línea 493. Bloque de la tarjeta hasta antes del paginador.

### Anterior

```html
    <div class="card inv-wrap sol-history-shell">
        <div class="inv-header">
            <div class="inv-title">
                <h1 th:text="${'Historial · ' + nombreInventario}">Historial</h1>
                <div class="sub">Solicitudes, requerimientos y devoluciones.</div>
            </div>

            <div class="inv-actions">
                <a class="btn btn-back-custom" th:href="${scope == 'general' ? '/medicamentos/interna' : (scope == 'enfermeria' ? '/medicamentos/enfermeria' : '/inventario/' + scope)}">Volver a inventario</a>
                <a th:if="${scope == 'general'}" class="btn sol-requests" th:href="@{/solicitudes-inventario/general}">Solicitudes</a>
                <button th:if="${scope != 'general'}" class="btn sol-accept" type="button" onclick="SolInv.nueva()">Nuevo Requerimiento</button>
            </div>
        </div>

        <div class="inv-table-wrap">
            <table class="inv-table">
                <thead>
                <tr>
                    <th class="col-date">Fecha/Hora</th>
                    <th class="col-sep">|</th>
                    <th class="col-name">Solicitud / Requerimiento</th>
                    <th class="col-sep">|</th>
                    <th class="col-presentation">Estado / Presentación</th>
                    <th class="col-sep">|</th>
                    <th class="col-quantity">Cantidad</th>
                    <th class="col-sep">|</th>
                    <th class="col-person">Persona encargada</th>
                    <th class="col-sep">|</th>
                    <th class="col-destination">Inventario asignado</th>
                    <th class="col-sep" th:if="${esAdmin}">|</th>
                    <th class="col-actions">Acciones</th>
                </tr>
                </thead>
                <tbody>
                <tr class="history-empty-row" th:if="${#lists.isEmpty(historialEnvios)}">
                    <td class="empty-box"
                        th:attr="colspan=${esAdmin ? 13 : 12}">No hay registros para mostrar.</td>
                </tr>
                <tr class="history-data-row" th:each="item : ${historialEnvios}">
                    <td class="col-date" data-label="Fecha/Hora">
                        <div><span th:text="${#temporals.format(item.fechaEnvio, 'dd/MM/yyyy HH:mm')}"></span>
                        <small class="sol-user"
                               th:text="${#strings.isEmpty(item.usernameEnvio) ? 'Usuario no registrado' : item.usernameEnvio}"></small></div>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="td-name col-name" data-label="Solicitud / Requerimiento">
                        <a th:if="${item.requerimiento}"
                           class="history-request-link"
                           href="#"
                           th:text="${item.medicamentoNombre}"
                           th:attr="data-numero=${item.requerimientoNumero}"
                           onclick="SolInv.recibido(event, this)">
                            Requerimiento #1
                        </a>
                        <span th:unless="${item.requerimiento}"
                              th:text="${item.medicamentoNombre}">
                            Enoxaparina 40mg
                        </span>
                        <small th:if="${item.solicitudId != null and item.requerimiento}" th:text="${'Solicitud #S-' + item.solicitudId}"></small>
                        <small th:if="${item.tipoSolicitud == 'DEVOLUCION'}" th:text="${'Devolución · Requerimiento #' + item.requerimientoNumero}"></small>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="col-presentation" data-label="Estado / Presentación">
                        <span th:if="${item.requerimiento or item.solicitudId != null}"
                              th:text="${item.estado == 'PENDIENTE' ? 'Pendiente' : (item.estado == 'APROBADA' ? 'Aceptada' : 'Rechazada')}"></span>
                        <span th:unless="${item.requerimiento or item.solicitudId != null}" th:text="${item.medicamentoPresentacion}"></span>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="col-quantity" data-label="Cantidad" th:text="${item.cantidad}">3</td>
                    <td class="col-sep">|</td>
                    <td class="col-person" data-label="Persona encargada" th:text="${item.personaRecibe}">Lic. Andrea</td>
                    <td class="col-sep">|</td>
                    <td class="col-destination" data-label="Inventario asignado" th:switch="${item.destino.name()}">
                        <span th:case="'ENFERMERIA'">Enfermería</span>
                        <span th:case="'SALA_OPERACIONES'">Sala de Operaciones</span>
                        <span th:case="'USO_PACIENTE_INTERNO'">Uso de Paciente Interno</span>
                        <span th:case="'CARRITO_ROJO'">Carrito Rojo</span>
                    </td>
                    <td class="col-sep" th:if="${esAdmin}">|</td>
                    <td class="col-actions" data-label="Acciones">
                        <button th:if="${item.requerimiento and item.devoluciones}" type="button" class="sol-return"
                                title="Ver devolución" aria-label="Ver devolución"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.devoluciones(event, this)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12" transform="translate(0 -2)"/></svg></button>
                        <small th:if="${item.requerimiento and item.devoluciones}">Ver devolución</small>
                        <button th:if="${item.requerimiento and scope != 'general' and !item.protegido}" type="button" class="sol-return"
                                title="Retornar medicamentos" aria-label="Retornar medicamentos"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.recibido(event, this, true)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12" transform="translate(0 -2)"/></svg></button>
                        <small th:if="${item.requerimiento and scope != 'general' and !item.protegido}">Retornar</small>
                        <button th:if="${item.solicitudId != null}" type="button" class="btn sol-accept"
                                th:attr="data-id=${item.solicitudId}" onclick="SolInv.ver(this.dataset.id)"
                                th:text="${item.estado == 'RECHAZADA' ? 'Ver rechazo' : 'Ver solicitud'}">Ver solicitud</button>
                        <div class="history-row-actions" th:if="${item.requerimiento and esAdmin and !item.protegido}">
                            <button type="button"
                                    class="history-action-btn history-action-edit"
                                    title="Editar requerimiento"
                                    th:attr="data-numero=${item.requerimientoNumero}"
                                    onclick="HistorialInv.openEdit(event, this)"
                                    aria-label="Editar requerimiento">
                                <svg viewBox="0 0 24 24" aria-hidden="true">
                                    <path fill="currentColor" d="M4 17.25V20h2.75L17.81 8.94l-2.75-2.75L4 17.25Zm15.71-10.04a1 1 0 0 0 0-1.42l-1.5-1.5a1 1 0 0 0-1.42 0l-1.17 1.17 2.75 2.75 1.34-1Z"/>
                                </svg>
                            </button>
                            <button type="button"
                                    class="history-action-btn history-action-delete"
                                    title="Eliminar requerimiento"
                                    th:attr="data-numero=${item.requerimientoNumero}"
                                    onclick="HistorialInv.openDelete(event, this)"
                                    aria-label="Eliminar requerimiento">×</button>
                        </div>
                        <span th:if="${!item.requerimiento and item.solicitudId == null}">—</span>
                    </td>
                </tr>
                </tbody>
            </table>
        </div>
    </div>
```

### Nuevo

```html
    <div class="card inv-wrap sol-history-shell" th:classappend="${scope == 'general' ? 'sol-general-history' : ''}">
        <div class="inv-header">
            <div class="inv-title">
                <h1 th:text="${'Historial · ' + nombreInventario}">Historial</h1>
                <div class="sub">Solicitudes, requerimientos y devoluciones.</div>
            </div>

            <div class="inv-actions">
                <a class="btn btn-back-custom" th:href="${scope == 'general' ? '/medicamentos/interna' : (scope == 'enfermeria' ? '/medicamentos/enfermeria' : '/inventario/' + scope)}">Volver a inventario</a>
                <a th:if="${scope == 'general'}" class="btn sol-requests" th:href="@{/solicitudes-inventario/general}">Solicitudes</a>
                <button th:if="${scope != 'general'}" class="btn sol-accept" type="button" onclick="SolInv.nueva()">Nuevo Requerimiento</button>
            </div>
        </div>

        <div class="inv-table-wrap">
            <table class="inv-table">
                <thead>
                <tr>
                    <th class="col-date">Fecha/Hora</th>
                    <th class="col-sep">|</th>
                    <th class="col-name">Solicitud / Requerimiento</th>
                    <th class="col-sep">|</th>
                    <th class="col-presentation">Estado / Presentación</th>
                    <th class="col-sep">|</th>
                    <th class="col-quantity">Cantidad</th>
                    <th class="col-sep">|</th>
                    <th class="col-person">Persona encargada</th>
                    <th class="col-sep">|</th>
                    <th class="col-destination">Inventario asignado</th>
                    <th class="col-sep" th:if="${esAdmin}">|</th>
                    <th class="col-actions">Acciones</th>
                </tr>
                </thead>
                <tbody>
                <tr class="history-empty-row" th:if="${#lists.isEmpty(historialEnvios)}">
                    <td class="empty-box"
                        th:attr="colspan=${esAdmin ? 13 : 12}">No hay registros para mostrar.</td>
                </tr>
                <tr class="history-data-row" th:each="item : ${historialEnvios}">
                    <td class="col-date" data-label="Fecha/Hora">
                        <div><span th:text="${#temporals.format(item.fechaEnvio, 'dd/MM/yyyy HH:mm')}"></span>
                        <small class="sol-user"
                               th:text="${#strings.isEmpty(item.usernameEnvio) ? 'Usuario no registrado' : item.usernameEnvio}"></small></div>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="td-name col-name" data-label="Solicitud / Requerimiento">
                        <a th:if="${item.requerimiento}"
                           class="history-request-link"
                           href="#"
                           th:text="${item.medicamentoNombre}"
                           th:attr="data-numero=${item.requerimientoNumero}"
                           onclick="SolInv.recibido(event, this)">
                            Requerimiento #1
                        </a>
                        <span th:unless="${item.requerimiento}"
                              th:text="${item.medicamentoNombre}">
                            Enoxaparina 40mg
                        </span>
                        <small th:if="${item.solicitudId != null and item.requerimiento}" th:text="${'Solicitud #S-' + item.solicitudId}"></small>
                        <small th:if="${item.tipoSolicitud == 'DEVOLUCION'}" th:text="${'Devolución · Requerimiento #' + item.requerimientoNumero}"></small>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="col-presentation" data-label="Estado / Presentación">
                        <span th:if="${item.requerimiento or item.solicitudId != null}"
                              th:class="${scope == 'general' ? 'sol-state sol-state-' + #strings.toLowerCase(item.estado) : null}"
                              th:text="${item.estado == 'PENDIENTE' ? 'Pendiente' : (item.estado == 'APROBADA' ? 'Aceptada' : 'Rechazada')}"></span>
                        <span th:unless="${item.requerimiento or item.solicitudId != null}" th:text="${item.medicamentoPresentacion}"></span>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="col-quantity" data-label="Cantidad" th:text="${item.cantidad}">3</td>
                    <td class="col-sep">|</td>
                    <td class="col-person" data-label="Persona encargada" th:text="${item.personaRecibe}">Lic. Andrea</td>
                    <td class="col-sep">|</td>
                    <td class="col-destination" data-label="Inventario asignado" th:switch="${item.destino.name()}">
                        <span th:case="'ENFERMERIA'">Enfermería</span>
                        <span th:case="'SALA_OPERACIONES'">Sala de Operaciones</span>
                        <span th:case="'USO_PACIENTE_INTERNO'">Uso de Paciente Interno</span>
                        <span th:case="'CARRITO_ROJO'">Carrito Rojo</span>
                    </td>
                    <td class="col-sep" th:if="${esAdmin}">|</td>
                    <td class="col-actions" data-label="Acciones">
                        <div class="sol-general-actions" th:remove="${scope == 'general' ? 'none' : 'tag'}">
                        <button th:if="${scope == 'general' and item.solicitudId != null}" type="button" class="btn sol-accept"
                                th:attr="data-id=${item.solicitudId}" onclick="SolInv.ver(this.dataset.id)"
                                th:title="${item.estado == 'RECHAZADA' ? 'Ver rechazo' : 'Ver solicitud'}">Ver</button>
                        <button th:if="${scope == 'general' and item.requerimiento and item.solicitudId == null}" type="button" class="btn sol-accept"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.recibido(event, this)" title="Ver requerimiento">Ver</button>
                        <button th:if="${item.requerimiento and item.devoluciones}" type="button" class="sol-return"
                                title="Ver devolución" aria-label="Ver devolución"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.devoluciones(event, this)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12" transform="translate(0 -2)"/></svg></button>
                        <small th:if="${scope != 'general' and item.requerimiento and item.devoluciones}">Ver devolución</small>
                        <button th:if="${item.requerimiento and scope != 'general' and !item.protegido}" type="button" class="sol-return"
                                title="Retornar medicamentos" aria-label="Retornar medicamentos"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.recibido(event, this, true)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12" transform="translate(0 -2)"/></svg></button>
                        <small th:if="${item.requerimiento and scope != 'general' and !item.protegido}">Retornar</small>
                        <button th:if="${scope != 'general' and item.solicitudId != null}" type="button" class="btn sol-accept"
                                th:attr="data-id=${item.solicitudId}" onclick="SolInv.ver(this.dataset.id)"
                                th:text="${item.estado == 'RECHAZADA' ? 'Ver rechazo' : 'Ver solicitud'}">Ver solicitud</button>
                        <div class="history-row-actions" th:if="${item.requerimiento and esAdmin and !item.protegido}">
                            <button type="button"
                                    class="history-action-btn history-action-edit"
                                    title="Editar requerimiento"
                                    th:attr="data-numero=${item.requerimientoNumero}"
                                    onclick="HistorialInv.openEdit(event, this)"
                                    aria-label="Editar requerimiento">
                                <svg viewBox="0 0 24 24" aria-hidden="true">
                                    <path fill="currentColor" d="M4 17.25V20h2.75L17.81 8.94l-2.75-2.75L4 17.25Zm15.71-10.04a1 1 0 0 0 0-1.42l-1.5-1.5a1 1 0 0 0-1.42 0l-1.17 1.17 2.75 2.75 1.34-1Z"/>
                                </svg>
                            </button>
                            <button type="button"
                                    class="history-action-btn history-action-delete"
                                    title="Eliminar requerimiento"
                                    th:attr="data-numero=${item.requerimientoNumero}"
                                    onclick="HistorialInv.openDelete(event, this)"
                                    aria-label="Eliminar requerimiento">×</button>
                        </div>
                        <span th:if="${!item.requerimiento and item.solicitudId == null}">—</span>
                        </div>
                    </td>
                </tr>
                </tbody>
            </table>
        </div>
    </div>
```

## Bitácora

Archivo: `docs/BITACORA_ACTUAL.md`, línea 1. Inserción tras el título.

### Anterior

```markdown
# BITACORA_ACTUAL

### 2026-09-18 - Corrección del acceso al historial de inventarios hijos
```

### Nuevo

```markdown
# BITACORA_ACTUAL

### 2026-09-18 - Estados y acciones compactas de Farmacia General
- Solo el historial de Farmacia General presenta etiquetas sutiles sobre las palabras Aceptada (verde), Pendiente (amarillo) y Rechazada (rojo). La bandeja Solicitudes utiliza la misma etiqueta amarilla para Pendiente.
- General muestra Ver primero y el icono de devolución después, sin su texto exterior y conservando el título y nombre accesible Ver devolución. Las acciones se alinean horizontalmente; Inventario asignado pasa a 14% y Acciones a 12% en escritorio. Se conservan las acciones administrativas y los inventarios hijos mantienen su presentación anterior.
- CSS específico versionado a v6; sin cambios de Java, SQL, permisos o existencias. Siete pruebas existentes de plantillas aprobadas y revisión visual de HTML renderizado por Thymeleaf con datos ficticios. Bloques anterior/nuevo en docs/verificacion/general-estados-acciones-2026-09-18.md. Sin despliegue.

### 2026-09-18 - Corrección del acceso al historial de inventarios hijos
```
