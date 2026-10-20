/* Solicitudes: isolated from inventory editors and existing stock movements. */
window.SolInv = (() => {
    'use strict';
    const context = document.getElementById('solicitudesContext');
    const base = context.dataset.base;
    const scope = context.dataset.scope;
    const dialog = document.getElementById('solDialog');
    const form = document.getElementById('solForm');
    const body = document.getElementById('solBody');
    const accept = document.getElementById('solAccept');
    const reject = document.getElementById('solReject');
    const error = document.getElementById('solError');
    const meta = document.getElementById('solMeta');
    const stockDialog = document.getElementById('solStockDialog');
    document.getElementById('solStockClose').addEventListener('click', () => stockDialog.close());
    function stockWarning(message) {
        document.getElementById('solStockMessage').textContent = message;
        if (!stockDialog.open) stockDialog.showModal();
    }
    let action = null, busy = false, version = 0, controller = null, timer;
    const selected = new Map();
    const label = v => ({ENFERMERIA:'Enfermería', SALA_OPERACIONES:'Sala de Operaciones',
        USO_PACIENTE_INTERNO:'Uso de Paciente Interno', CARRITO_ROJO:'Carrito Rojo'})[v] || v;
    const date = v => v ? new Date(v).toLocaleString('es-GT') : '—';
    function el(tag, text, cls) {
        const node = document.createElement(tag);
        if (text != null) node.textContent = text;
        if (cls) node.className = cls;
        return node;
    }
    function fail(message) {
        error.textContent = message; error.hidden = !message;
        if (/stock insuficiente|existencias insuficientes/i.test(message)) stockWarning(message);
    }
    function close() {
        if (busy) return;
        version++; clearTimeout(timer); controller?.abort(); dialog.close();
    }
    dialog.querySelectorAll('[data-sol-close]').forEach(b => b.addEventListener('click', close));
    dialog.addEventListener('cancel', e => { e.preventDefault(); close(); });
    function open(title) {
        version++; controller?.abort(); clearTimeout(timer); selected.clear();
        dialog.classList.remove('sol-new-request');
        document.getElementById('solTitle').textContent = title;
        body.replaceChildren(); meta.textContent = ''; fail('');
        accept.hidden = true; reject.hidden = true; action = null;
        accept.textContent = 'Aceptar'; reject.onclick = null;
        if (!dialog.open) dialog.showModal();
        return version;
    }
    async function get(path) {
        const response = await fetch(base + path, {headers:{Accept:'application/json'}});
        if (!response.ok) {
            let data; try { data = await response.json(); } catch (_) {}
            throw new Error(data?.error || 'No se pudo cargar el detalle. Verifica tu sesión e intenta nuevamente.');
        }
        return response.json();
    }
    async function send(path, data, message) {
        if (busy) return;
        busy = true; fail('');
        form.querySelectorAll('button').forEach(b => { b.disabled = true; });
        try {
            const csrf = document.getElementById('solicitudesCsrf');
            data.set(csrf.name, csrf.value);
            const response = await fetch(base + path, {method:'POST', body:data, headers:{Accept:'application/json'}});
            let result; try { result = await response.json(); } catch (_) {}
            if (!response.ok || response.redirected || !result || (result.id == null && result.ok !== true))
                throw new Error(result?.error || 'No se pudo guardar. Verifica tu sesión y actualiza antes de reintentar.');
            sessionStorage.setItem('inventarioSolicitudMensaje', message || (result?.id ? 'Solicitud #S-' + result.id + ' enviada a Farmacia General.' : 'Solicitud respondida correctamente.'));
            // A successful submission must not reopen the new request dialog on refresh.
            const url = new URL(location.href); url.searchParams.delete('nuevo'); url.searchParams.delete('devolucion');
            location.assign(url.toString());
        } catch (ex) {
            const stockInsuficiente = /stock insuficiente/i.test(ex.message);
            fail(ex.message + (stockInsuficiente && path.endsWith('/aprobar')
                ? '\nLa solicitud sigue pendiente: no se descontó ni se sumó ningún artículo. Ajusta la cantidad o quita el artículo sin existencias y vuelve a aprobar.' : ''));
        }
        finally { busy = false; form.querySelectorAll('button').forEach(b => { b.disabled = false; }); }
    }
    function table(headers) {
        const wrap = el('div', null, 'sol-table-wrap'), t = el('table', null, 'sol-table');
        const head = el('thead'), row = el('tr');
        headers.forEach(h => row.append(el('th', h))); separators(row); head.append(row);
        const tb = el('tbody'); t.append(head, tb); wrap.append(t); body.append(wrap); return tb;
    }
    function separators(row) {
        [...row.children].slice(1).forEach(cell => {
            const sep = el(cell.tagName.toLowerCase(), '|', 'col-sep');
            sep.setAttribute('aria-hidden', 'true'); row.insertBefore(sep, cell);
        });
    }
    function trash(name, remove) {
        const button = el('button', null, 'sol-trash');
        button.type = 'button'; button.title = 'Quitar ' + name; button.setAttribute('aria-label', button.title);
        button.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7M14 10v7"/></svg>';
        button.onclick = remove; return button;
    }
    function qty(row, id, value, max) {
        const cell = el('td'), input = el('input');
        input.type = 'number'; input.min = '0'; input.step = '1'; input.value = value; input.required = true;
        input.dataset.med = id; input.setAttribute('aria-label', 'Cantidad del medicamento');
        input.max = String(max == null ? 2147483647 : max);
        cell.append(input); row.append(cell); return input;
    }
    function quantities() {
        const data = new URLSearchParams();
        let total = 0;
        body.querySelectorAll('input[data-med]').forEach(input => {
            const n = Number(input.value);
            if (!Number.isInteger(n) || n < 0 || !input.checkValidity()) throw new Error('Revisa las cantidades indicadas.');
            if (n > 0) { data.append('medicamentoIds', input.dataset.med); data.append('cantidades', String(n)); total += n; }
        });
        if (!total || total > 2147483647) throw new Error('Indica al menos una cantidad positiva dentro del límite permitido.');
        return data;
    }
    form.addEventListener('submit', e => {
        e.preventDefault();
        if (busy || !action) return;
        try { action(); } catch (ex) { fail(ex.message); }
    });
    form.addEventListener('invalid', e => {
        if (e.target.matches('input[data-med]') && e.target.validity.rangeOverflow) {
            e.preventDefault();
            stockWarning('La cantidad supera las existencias o el saldo disponible. Máximo: ' + e.target.max + '.');
        }
    }, true);
    function nueva(tipo = 'NUEVO_REQUERIMIENTO') {
        const devolucion = tipo === 'DEVOLUCION';
        if (scope === 'general') return;
        const token = open(devolucion ? 'Nueva Devolución' : 'Nuevo Requerimiento');
        dialog.classList.add('sol-new-request');
        meta.textContent = devolucion ? 'Devuelve medicamentos de este inventario a Farmacia General. Las existencias se validarán nuevamente al aprobar.' : 'Farmacia General debe aprobar el envío. Al aprobar se descuenta de Farmacia General y se suma a este inventario. Una solicitud pendiente no reserva existencias.';
        const grid = el('div', null, 'sol-request-grid');
        const destinationField = el('label', devolucion ? 'Inventario origen' : 'Inventario destino', 'sol-field'), destination = el('input');
        destination.value = label(scope.toUpperCase().replaceAll('-', '_')); destination.readOnly = true;
        destinationField.append(destination);
        const personField = el('label', 'Persona encargada', 'sol-field'), person = el('input');
        person.required = true; person.maxLength = 180; personField.append(person);
        grid.append(destinationField, personField);
        if (devolucion) {
            const field = el('label', 'Inventario destino', 'sol-field'), target = el('input');
            target.value = 'Farmacia General'; target.readOnly = true; field.append(target); grid.append(field);
        }
        body.append(grid);
        const searchWrap = el('div', null, 'sol-request-search');
        const searchField = el('label', 'Agregar medicamento', 'sol-field'), search = el('input');
        search.placeholder = 'Busca por nombre o presentación...'; search.maxLength = 100; search.autocomplete = 'off'; searchField.append(search);
        const results = el('div', null, 'sol-results'); results.hidden = true;
        searchWrap.append(searchField, results); body.append(searchWrap);
        const rows = table(['Medicamento', 'Presentación', 'Disponible', 'Cantidad', 'Acción']);
        const empty = el('tr'), emptyCell = el('td', devolucion ? 'Busca y agrega los medicamentos a devolver.' : 'Busca y agrega los medicamentos del requerimiento.');
        emptyCell.colSpan = 9; empty.append(emptyCell); rows.append(empty);
        search.addEventListener('keydown', e => {
            if (e.key === 'Enter') { e.preventDefault(); results.querySelector('button:not(:disabled)')?.click(); }
            if (e.key === 'Escape' && !results.hidden) { e.preventDefault(); e.stopPropagation(); results.hidden = true; }
        });
        searchWrap.addEventListener('focusout', e => { if (!searchWrap.contains(e.relatedTarget)) results.hidden = true; });
        const key = crypto.randomUUID();
        search.addEventListener('input', () => {
            clearTimeout(timer); controller?.abort(); results.replaceChildren(); results.hidden = true;
            const q = search.value.trim(); if (q.length < 2) return;
            timer = setTimeout(async () => {
                controller = new AbortController();
                try {
                    const response = await fetch(base + '/catalogo?tipo=' + encodeURIComponent(tipo) + '&q=' + encodeURIComponent(q), {signal:controller.signal,headers:{Accept:'application/json'}});
                    if (!response.ok) throw new Error('No se pudo consultar el catálogo.');
                    const data = await response.json();
                    if (token !== version || search.value.trim() !== q) return;
                    results.hidden = false;
                    if (!data.length) results.append(el('p','No se encontraron medicamentos.'));
                    data.forEach(m => {
                        const stock = m.stockActual == null ? '—' : m.stockActual;
                        const b = el('button', null, 'sol-suggestion'); b.type = 'button';
                        b.append(el('b', m.nombre), el('small', (m.presentacion || 'Sin presentación') + ' · Disponible: ' + stock));
                        b.disabled = selected.has(m.id);
                        b.addEventListener('click', () => {
                            if (selected.has(m.id) || selected.size >= 200) return;
                            if (!(m.stockActual > 0)) {
                                stockWarning('No hay existencias disponibles de ' + m.nombre + ' en el inventario origen.');
                                return;
                            }
                            selected.set(m.id, m); const row = el('tr');
                            const name = el('td'); name.append(el('b', m.nombre));
                            row.append(name, el('td', m.presentacion || '—'), el('td', stock));
                            const input = qty(row, m.id, 1, devolucion ? m.stockActual : null); input.min = '1';
                            input.setAttribute('aria-label', 'Cantidad de ' + m.nombre);
                            const td = el('td'), remove = trash(m.nombre, () => {
                                selected.delete(m.id); row.remove(); empty.hidden = selected.size > 0; search.focus();
                            });
                            td.append(remove); row.append(td); separators(row); rows.append(row); empty.hidden = true;
                            search.value = ''; results.replaceChildren(); results.hidden = true; fail(''); input.focus(); input.select();
                        }); results.append(b);
                    });
                } catch (ex) { if (ex.name !== 'AbortError' && token === version) fail(ex.message); }
            }, 300);
        });
        accept.hidden = false; accept.textContent = 'Enviar';
        action = () => {
            for (const input of rows.querySelectorAll('input[data-med]')) {
                const m = selected.get(Number(input.dataset.med));
                if (Number(input.value) > (m.stockActual || 0)) {
                    stockWarning('Stock insuficiente para ' + m.nombre + '. Solicitado: ' + input.value + ', disponible: ' + (m.stockActual || 0) + '.');
                    return;
                }
            }
            const data = quantities(); data.set('tipo', tipo); data.set('personaRecibe', person.value.trim()); data.set('idempotencyKey', key);
            send('', data);
        };
    }
    async function ver(id) {
        const token = open('Solicitud #S-' + id);
        meta.textContent = 'Cargando…';
        try {
            const s = await get('/' + id); if (token !== version) return;
            meta.textContent = label(s.destino) + ' | ' + (s.tipo === 'DEVOLUCION' ? 'Devolución' : 'Nuevo Requerimiento') +
                '\nSolicitante: ' + s.solicitante + ' | ' + date(s.fecha) + '\nPersona encargada: ' + s.personaRecibe +
                (s.requerimientoId ? '\nRequerimiento #' + s.requerimientoId : '') + (s.motivo ? '\nMotivo: ' + s.motivo : '');
            meta.textContent += '\nEstado: ' + ({PENDIENTE:'Pendiente de aprobación; todavía no se han movido existencias.',
                APROBADA:'Aprobada; se ejecutó el movimiento entre inventarios.', RECHAZADA:'Rechazada; no se movieron existencias.'}[s.estado] || s.estado);
            const editable = scope === 'general' && s.estado === 'PENDIENTE';
            const headers = ['Medicamento / Presentación', 'Solicitado', editable ? 'Aprobar' : 'Aprobado'];
            if (editable) headers.push('Quitar');
            const rows = table(headers);
            s.items.forEach(i => {
                const row = el('tr'); row.append(el('td', i.nombre + ' | ' + (i.presentacion || '—')), el('td', i.solicitada));
                if (editable) {
                    qty(row, i.medicamentoId, i.solicitada).min = '1';
                    const cell = el('td'); cell.append(trash(i.nombre, () => row.remove())); row.append(cell);
                } else row.append(el('td', i.aprobada == null ? '—' : i.aprobada));
                separators(row); rows.append(row);
            });
            if (editable) {
                accept.hidden = false; reject.hidden = false;
                action = () => send('/' + id + '/aprobar', quantities());
                reject.onclick = () => {
                    send('/' + id + '/rechazar', new URLSearchParams(), 'Solicitud rechazada. Se conserva en el historial de Farmacia General.');
                };
            }
            if (s.estado === 'RECHAZADA' && scope !== 'general') {
                accept.hidden = false;
                action = () => {
                    open('Eliminar solicitud del historial');
                    body.append(el('p', 'La solicitud #S-' + id + ' se eliminará del historial de este inventario. Farmacia General conservará el registro y el motivo del rechazo.'));
                    accept.hidden = false;
                    action = () => send('/' + id + '/ocultar', new URLSearchParams(), 'Solicitud eliminada del historial de este inventario.');
                };
            }
        } catch (ex) { if (token === version) { meta.textContent = ''; fail(ex.message); } }
    }
    async function recibido(event, button, retornar = false) {
        event?.preventDefault();
        const id = button.dataset.numero, token = open((retornar ? 'Retornar · ' : '') + 'Requerimiento #' + id);
        meta.textContent = 'Cargando…';
        try {
            const r = await get('/requerimientos/' + id); if (token !== version) return;
            if (retornar && !r.puedeRetornar) {
                fail('Este requerimiento ya tiene una devolución pendiente o aprobada. Actualiza el historial.');
                meta.textContent = ''; return;
            }
            meta.textContent = label(r.destino) + ' | ' + date(r.fecha) + '\nResponsable: ' + (r.responsable || 'Usuario no registrado') +
                '\nSolicitante: ' + (r.solicitante || 'Usuario no registrado') + ' | Persona encargada: ' + r.personaRecibe;
            const headers = ['Medicamento / Presentación', 'Recibido', 'Devuelto'];
            if (scope === 'general') headers.push('Pendiente', 'Saldo');
            if (retornar) headers.push('Retornar');
            const rows = table(headers);
            r.items.forEach(i => {
                const row = el('tr');
                [i.nombre + ' | ' + (i.presentacion || '—'), i.recibida, i.devuelta].forEach(v => row.append(el('td',v)));
                if (scope === 'general') [i.pendiente, i.saldo].forEach(v => row.append(el('td',v)));
                if (retornar) qty(row, i.medicamentoId, 0, i.saldo);
                separators(row); rows.append(row);
            });
            if (retornar && scope !== 'general') {
                body.append(el('p','Al aceptar se envía una solicitud de devolución. Las existencias se validan al aprobar.'));
                const key = crypto.randomUUID(); accept.hidden = false;
                action = () => {
                    const data = quantities(); data.set('requerimientoId', id); data.set('idempotencyKey', key);
                    send('', data);
                };
            }
        } catch (ex) { if (token === version) { meta.textContent = ''; fail(ex.message); } }
    }
    async function devoluciones(event, button) {
        event?.preventDefault();
        const token = open('Devoluciones · Requerimiento #' + button.dataset.numero);
        meta.textContent = 'Cargando…';
        try {
            const data = await get('/requerimientos/' + button.dataset.numero + '/devoluciones');
            if (token !== version) return; meta.textContent = 'Devoluciones aprobadas';
            if (!data.length) body.append(el('p','Este requerimiento no tiene devoluciones aprobadas.'));
            data.forEach(s => {
                body.append(el('h3', '#S-' + s.id + ' | ' + date(s.fechaResolucion)));
                body.append(el('p', 'Aprobó: ' + s.aprobador + ' | Solicitó: ' + s.solicitante));
                const rows = table(['Medicamento / Presentación', 'Cantidad devuelta']);
                s.items.filter(i => i.aprobada > 0).forEach(i => {
                    const row = el('tr'); row.append(el('td',i.nombre + ' | ' + (i.presentacion || '—')),el('td',i.aprobada)); separators(row); rows.append(row);
                });
            });
        } catch (ex) { if (token === version) { meta.textContent = ''; fail(ex.message); } }
    }
    const notice = sessionStorage.getItem('inventarioSolicitudMensaje');
    if (notice) {
        const box = document.getElementById('solNotice') || el('p',null,'sol-notice');
        box.textContent = notice; box.hidden = false;
        if (!box.isConnected) context.before(box);
        sessionStorage.removeItem('inventarioSolicitudMensaje');
    }
    return {nueva, ver, recibido, devoluciones};
})();
