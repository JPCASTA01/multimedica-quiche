# Bloques de entrega: historial de inventarios

Comandos de verificación local (resultado correcto):

```powershell
./mvnw.cmd -q -DskipTests compile
./mvnw.cmd -q "-Dtest=InventarioSolicitudIntegrationTest,InventarioSolicitudTemplateTest,InventarioRequerimientoHistorialTemplateTest,InventarioRequerimientoServiceTest,InventarioRequerimientoConcurrencyTest,InventarioSolicitudMigrationTest,InventarioSolicitudSecurityMvcTest" test
node --check src/main/resources/static/js/inventario-solicitudes.js
```

Resultado conjunto: 51 pruebas, cero fallos, errores u omisiones. Registro local en `target/inventario-unificado-final-tests.log` y reportes en `target/surefire-reports`. La revisión de navegador usó HTML renderizado por MockMvc y respuestas ficticias locales; no constituye una prueba contra producción. El gate de Codex Security permanece pendiente, según la bitácora.

Archivo: `src/main/resources/templates/medicamentos/interna-historial.html`. Ubicación actual: línea 493, desde la tarjeta `sol-history-shell` hasta la inclusión del modal compartido, antes de `historyRequestModal`.

Estos bloques aíslan los cambios de esta tarea sobre el archivo que ya contenía cambios locales.

## Bloque anterior

```html
    <div class="card inv-wrap sol-history-shell">
        <div class="inv-header">
            <div class="inv-title">
                <h1 th:text="${'Historial · ' + nombreInventario}">Historial</h1>
                <div class="sub">Requerimientos recibidos y sus devoluciones aprobadas.</div>
            </div>

            <div class="inv-actions">
                <a class="btn btn-back-custom" th:href="${scope == 'general' ? '/medicamentos/interna' : (scope == 'enfermeria' ? '/medicamentos/enfermeria' : '/inventario/' + scope)}">Volver a inventario</a>
                <a class="btn sol-requests" th:href="@{/solicitudes-inventario/{s}(s=${scope})}" th:text="${scope == 'general' ? 'Solicitudes' : 'Mis solicitudes'}">Solicitudes</a>
            </div>
        </div>

        <div class="inv-table-wrap">
            <table class="inv-table">
                <thead>
                <tr>
                    <th class="col-date">Fecha/Hora</th>
                    <th class="col-sep">|</th>
                    <th class="col-name">Medicamento</th>
                    <th class="col-sep">|</th>
                    <th class="col-presentation">Presentacion</th>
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
                        th:attr="colspan=${esAdmin ? 13 : 12}">No hay envíos registrados todavía.</td>
                </tr>
                <tr class="history-data-row" th:each="item : ${historialEnvios}">
                    <td class="col-date" data-label="Fecha/Hora">
                        <div><span th:text="${#temporals.format(item.fechaEnvio, 'dd/MM/yyyy HH:mm')}"></span>
                        <small class="sol-user" th:if="${item.requerimiento}"
                               th:text="${#strings.isEmpty(item.usernameEnvio) ? 'Usuario no registrado' : item.usernameEnvio}"></small></div>
                    </td>
                    <td class="col-sep">|</td>
                    <td class="td-name col-name" data-label="Medicamento">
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
                    </td>
                    <td class="col-sep">|</td>
                    <td class="col-presentation" data-label="Presentación"
                        th:text="${item.medicamentoPresentacion != null && !#strings.isEmpty(item.medicamentoPresentacion) ? item.medicamentoPresentacion : '—'}">Ampollas</td>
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
                                title="Ver devoluciones aprobadas" aria-label="Ver devoluciones aprobadas"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.devoluciones(event, this)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12" transform="translate(0 -2)"/></svg></button>
                        <button th:if="${item.requerimiento and scope != 'general'}" type="button" class="sol-return"
                                title="Retornar medicamentos" aria-label="Retornar medicamentos"
                                th:attr="data-numero=${item.requerimientoNumero}" onclick="SolInv.recibido(event, this, true)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M9 5 4 10l5 5M4 10h10a6 6 0 0 1 0 12" transform="translate(0 -2)"/></svg></button>
                        <small th:if="${item.requerimiento and scope != 'general'}">Retornar</small>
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
                        <span th:unless="${item.requerimiento}">—</span>
                    </td>
                </tr>
                </tbody>
            </table>
        </div>
    </div>

    <div th:replace="~{layout/ui :: miniPager(${scope == 'general' ? '/medicamentos/interna/historial' : '/solicitudes-inventario/' + scope + '/historial'}, ${historialPage.number + 1}, ${historialPage.totalPages}, 25, '')}"></div>
    <th:block th:replace="~{inventario-solicitudes/fragmentos :: modal(${scope})}"></th:block>
```

## Bloque nuevo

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

    <div th:replace="~{layout/ui :: miniPager(${scope == 'general' ? '/medicamentos/interna/historial' : '/solicitudes-inventario/' + scope + '/historial'}, ${historialPage.number + 1}, ${historialPage.totalPages}, 25, '')}"></div>
    <th:block th:replace="~{inventario-solicitudes/fragmentos :: modal(${scope})}"></th:block>
    <script th:if="${abrirNueva == true}">SolInv.nueva();</script>
```

## Inserción en bitácora grande

Archivo: `docs/BITACORA_ACTUAL.md`, línea 1. Inserción tras el título, antes de la entrada del 14 de septiembre; las entradas previas se conservan.

### Bloque anterior

```markdown
# BITACORA_ACTUAL

### 2026-09-14 - Formulario de requerimiento en inventarios hijos
```

### Bloque nuevo

```markdown
# BITACORA_ACTUAL

### 2026-09-17 - Historial unificado y devolución única en inventarios hijos
- Enfermería, Sala de Operaciones, Uso de Paciente Interno y Carrito Rojo sustituyen Mis solicitudes por el historial único. Los enlaces antiguos redirigen conservando página y apertura del formulario. Solicitud aprobada y requerimiento comparten fila; las devoluciones tienen fila vinculada y los envíos directos se conservan. Padre e hijos muestran todos los estados con paginación de 25 y orden estable incluso entre fuentes con fecha/ID coincidentes.
- El requerimiento bloqueado transaccionalmente admite una sola devolución pendiente o aprobada. Un rechazo permite reintentar; una aprobación parcial también cierra definitivamente nuevos retornos. Se conserva la idempotencia y se comprueba la regla al aprobar pendientes antiguas. Las devoluciones históricas múltiples permanecen consultables.
- Ver rechazo muestra motivo y exige dos aceptaciones para ocultarlo del hijo completo. POST /solicitudes-inventario/{scope}/{id}/ocultar valida sesión, CSRF, clínica, inventario y estado rechazado; la solicitud, partidas y motivo permanecen en el padre. Cancelar/cerrar no modifica datos. El cliente no confunde una redirección por sesión/CSRF con un guardado exitoso.
- Migración aditiva oculta_en_hijo BOOLEAN NOT NULL DEFAULT FALSE tanto en schema-prod.sql (pre-JPA) como en el runner de solicitudes; repetirla conserva marcas existentes. Excepción específica en .gitignore para incluir el SQL del runner, antes ignorado por *.sql. Sin modificaciones a SecurityConfig ni datos productivos. Formularios hijos sin columnas Pendiente/Saldo, cálculo interno conservado; Ver devolución muestra cantidades aprobadas y responsables. JS v4 y CSS v5 específicos.
- Verificación local: compilación por hitos; 51 pruebas dirigidas (19 integración de solicitudes, 20 requerimientos/concurrencia, 7 renderizado, 2 migración y 3 cadena real de seguridad), sintaxis JavaScript y revisión en navegador con datos ficticios. Se comprobó cancelar, doble aceptación, mensaje final, motivo tratado como texto y detalle de devolución. A 390 px el modal conserva scroll horizontal de tabla; el layout general mantiene su ancho mínimo previo de 1280 px.
- Codex Security sigue pendiente: no hay herramientas disponibles y la solicitud de instalación no se completó. Las pruebas locales no sustituyen ese gate; sin despliegue. Bloques anterior/nuevo y ubicación del template grande en docs/verificacion/inventario-historial-unificado-2026-09-17.md.

### 2026-09-14 - Formulario de requerimiento en inventarios hijos
```
