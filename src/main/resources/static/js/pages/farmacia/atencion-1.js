const mdConfig_farmacia_atencion_1 = JSON.parse(document.getElementById('md-config-farmacia-atencion-1').textContent);

        const CSRF_HEADER = mdConfig_farmacia_atencion_1.v0;
        const CSRF_TOKEN  = mdConfig_farmacia_atencion_1.v1;

        const Fx = (() => {
            const state = {
                items: new Map(),
                lastVentaId: null,
                lastPdfUrl: null,
                lastCliente: '',
                lastNit: '',
                initialTableHtml: '',
                caja: null,
                selectedCuentaId: null,
                cuentasTransferencia: [],
                cobroEnCurso: false
            };

            const fmt = (n) => (Number(n || 0)).toFixed(2);

            const fmtDateInput = (date) => {
                const y = date.getFullYear();
                const m = String(date.getMonth() + 1).padStart(2, '0');
                const d = String(date.getDate()).padStart(2, '0');
                return `${y}-${m}-${d}`;
            };

            const formatFechaHora = (value) => {
                if (!value) return '—';
                const parsed = new Date(value);
                if (Number.isNaN(parsed.getTime())) return value;

                const dd = String(parsed.getDate()).padStart(2, '0');
                const mm = String(parsed.getMonth() + 1).padStart(2, '0');
                const yyyy = parsed.getFullYear();
                const hh = String(parsed.getHours()).padStart(2, '0');
                const mi = String(parsed.getMinutes()).padStart(2, '0');

                return `${dd}-${mm}-${yyyy}, ${hh}:${mi}`;
            };

            const openModal = (id) => document.getElementById(id).classList.add('is-open');
            const closeModal = (id) => {
                document.getElementById(id).classList.remove('is-open');
                ['fxErrAbrir','fxErrCobro','fxErrCerrar','fxErrTransferencia','fxErrAddCuenta'].forEach(eid => {
                    const el = document.getElementById(eid);
                    if (el) el.classList.remove('is-show');
                });
            };

            const showErr = (id, msg) => {
                const el = document.getElementById(id);
                if (!el) return;
                if (msg) el.textContent = msg;
                el.classList.add('is-show');
            };

            const showMessage = (title, msg) => {
                const t = document.getElementById('fxMsgTitle');
                const b = document.getElementById('fxMsgBody');
                if (t) t.textContent = title || 'Mensaje';
                if (b) b.textContent = msg || '';
                openModal('modalMsg');
            };

            const nuevaLlaveIdempotencia = () => {
                if (window.crypto && typeof window.crypto.randomUUID === 'function') {
                    return window.crypto.randomUUID();
                }
                return 'farmacia-' + Date.now() + '-' + Math.random().toString(36).slice(2, 12);
            };

            const setCobroEnCurso = (activo, botonId) => {
                state.cobroEnCurso = activo;
                ['fxBtnConfirmarCobro', 'fxBtnConfirmarTransferencia'].forEach(id => {
                    const btn = document.getElementById(id);
                    if (!btn) return;
                    btn.disabled = activo;
                    btn.textContent = activo && id === botonId ? 'Procesando...' : 'Confirmar';
                });
            };

            const exportarTotales = () => {
                const fecha = document.getElementById('fxResumenFecha')?.value || '';
                const q = fecha ? ('?fecha=' + encodeURIComponent(fecha)) : '';
                window.location.href = '/farmacia/atencion/exportar-totales' + q;
            };

            const submitResumenDate = () => {
                const fecha = document.getElementById('fxResumenFecha')?.value || '';
                const url = new URL(window.location.href);

                if (fecha) {
                    url.searchParams.set('fecha', fecha);
                } else {
                    url.searchParams.delete('fecha');
                }

                window.location.href = url.toString();
            };

            const changeResumenDate = (delta) => {
                const input = document.getElementById('fxResumenFecha');
                if (!input || !input.value) return;

                const date = new Date(input.value + 'T00:00:00');
                if (Number.isNaN(date.getTime())) return;

                date.setDate(date.getDate() + delta);
                input.value = fmtDateInput(date);
                submitResumenDate();
            };

            const setCajaUI = () => {
                const abierta = state.caja && state.caja.abierta;
                const estadoEl = document.getElementById('fxEstado');
                estadoEl.textContent = abierta ? 'Abierta' : 'Cerrada';
                estadoEl.classList.toggle('fx-estado-abierta', !!abierta);
                estadoEl.classList.toggle('fx-estado-cerrada', !abierta);
                document.getElementById('fxOperacion').textContent = abierta ? 'Venta habilitada' : 'Sin cuenta abierta';
                document.getElementById('fxInicio').textContent = (state.caja && state.caja.abiertaAt)
                    ? formatFechaHora(state.caja.abiertaAt)
                    : '—';
                document.getElementById('fxMontoInicial').textContent = 'Q. ' + fmt(state.caja ? state.caja.efectivoInicial : 0);

                const inicial = Number(state.caja ? state.caja.efectivoInicial : 0);
                const ventasEfectivo = Number(state.caja ? (state.caja.totalEfectivo || 0) : 0);
                document.getElementById('fxMontoActual').textContent = 'Q. ' + fmt(inicial + ventasEfectivo);
            };

            const recalc = () => {
                let total = 0;
                state.items.forEach(it => total += (it.precio * it.cant));
                document.getElementById('fxTotal').textContent = 'Q. ' + fmt(total);
            };

            const renderCart = () => {
                const tbody = document.getElementById('fxCarrito');
                tbody.innerHTML = '';
                if (state.items.size === 0) {
                    const tr = document.createElement('tr');
                    tr.id = 'fxCarritoVacio';
                    tr.innerHTML = `<td colspan="4" class="fx-empty">Agrega productos para iniciar una venta.</td>`;
                    tbody.appendChild(tr);
                    recalc();
                    return;
                }
                state.items.forEach((it) => {
                    const sub = it.precio * it.cant;
                    const tr = document.createElement('tr');
                    tr.innerHTML = `
                      <td>
                        <div style="font-weight:900;">${it.nombre}</div>
                        <div class="fx-muted">${it.pres || ''}</div>
                        <div class="fx-muted">PU: Q. ${fmt(it.precio)}</div>
                      </td>
                      <td class="fx-right">
                        <input type="number" min="1" step="1" value="${it.cant}"
                               style="width:72px; padding:8px 10px; border-radius:12px; border:1px solid rgba(15,23,42,.12); height:38px;"
                               onchange="Fx.setQty(${it.id}, this.value)">
                      </td>
                      <td class="fx-right">Q. ${fmt(sub)}</td>
                      <td class="fx-right">
                        <button type="button" class="btn btn-secondary" onclick="Fx.removeItem(${it.id})">Quitar</button>
                      </td>
                    `;
                    tbody.appendChild(tr);
                });
                recalc();
            };

            const addFromRow = (btn) => {
                if (!state.caja || !state.caja.abierta) { Fx.showMessage('Atención', 'Primero debes abrir la cuenta para iniciar ventas.'); return; }
                const tr = btn.closest('tr');
                const id = Number(tr.getAttribute('data-id'));
                const nombre = tr.getAttribute('data-nombre');
                const pres = tr.getAttribute('data-pres');
                const precio = Number(tr.getAttribute('data-precio') || 0);
                const stock = Number(tr.getAttribute('data-stock') || 0);

                const existing = state.items.get(id);
                const nextCant = existing ? (existing.cant + 1) : 1;
                if (nextCant > stock) { Fx.showMessage('Stock insuficiente.'); return; }

                state.items.set(id, { id, nombre, pres, precio, cant: nextCant });
                renderCart();
            };

            const setQty = (id, v) => {
                const n = Number(v);
                const it = state.items.get(id);
                if (!it) return;
                it.cant = (!isFinite(n) || n <= 0) ? 1 : Math.floor(n);
                state.items.set(id, it);
                renderCart();
            };

            const removeItem = (id) => { state.items.delete(id); renderCart(); };
            const clearCart = () => { state.items.clear(); renderCart(); };

            // ✅ Helpers voucher
            const fileToBase64 = (file) => new Promise((resolve, reject) => {
                if (!file) return resolve(null);
                const reader = new FileReader();
                reader.onload = () => {
                    const res = String(reader.result || '');
                    const comma = res.indexOf(',');
                    resolve(comma >= 0 ? res.substring(comma + 1) : res);
                };
                reader.onerror = () => reject(new Error('No se pudo leer el archivo.'));
                reader.readAsDataURL(file);
            });

            const parseBackendError = async (res) => {
                try{
                    const ct = (res.headers.get('content-type') || '').toLowerCase();
                    const txt = await res.text();

                    // Si viene JSON, extraer mensaje útil
                    if (ct.includes('application/json')) {
                        try{
                            const j = txt ? JSON.parse(txt) : {};
                            return (j.message || j.error || j.detail || ('HTTP ' + res.status));
                        }catch(e){
                            // Si no parsea, devolvemos texto plano
                            return (txt && txt.trim()) ? txt : ('HTTP ' + res.status);
                        }
                    }

                    // Texto normal
                    return (txt && txt.trim()) ? txt : ('HTTP ' + res.status);

                }catch(e){
                    return 'HTTP ' + res.status;
                }
            };
            // ✅ UI: mostrar/ocultar voucher box según método
            const calcCartTotal = () => {
                let total = 0;
                state.items.forEach(it => total += (it.precio * it.cant));
                return Number(total.toFixed(2));
            };

            const readMontoMixto = (id) => {
                const raw = (document.getElementById(id)?.value || '').trim();
                if (!raw) return 0;
                const n = Number(raw);
                return Number.isFinite(n) ? n : NaN;
            };

            const renderMixtoCuentas = () => {
                const select = document.getElementById('fxMixtoCuenta');
                if (!select) return;
                const current = (select.value || '').trim();
                select.innerHTML = '<option value="">Selecciona una cuenta</option>';
                (state.cuentasTransferencia || []).forEach(c => {
                    const opt = document.createElement('option');
                    opt.value = String(c.id);
                    opt.textContent = `${c.banco || 'Banco'} | ${c.numeroCuenta || 'Sin numero'}`;
                    if (current && current === opt.value) opt.selected = true;
                    select.appendChild(opt);
                });
                if (!select.value && state.selectedCuentaId) {
                    select.value = String(state.selectedCuentaId);
                }
            };

            const cargarCuentasMixto = async () => {
                try {
                    const res = await fetch('/farmacia/transferencia/cuentas', {
                        method: 'GET',
                        headers: { 'Accept': 'application/json' },
                        cache: 'no-store'
                    });
                    if (!res.ok) throw new Error('No se pudieron cargar las cuentas.');
                    const data = await res.json();
                    state.cuentasTransferencia = Array.isArray(data) ? data : [];
                    renderMixtoCuentas();
                } catch (e) {
                    showErr('fxErrCobro', e?.message || 'No se pudieron cargar las cuentas bancarias.');
                }
            };

            const buildPagosMixtos = () => {
                const efectivo = readMontoMixto('fxMixtoEfectivo');
                const tarjeta = readMontoMixto('fxMixtoTarjeta');
                const transferencia = readMontoMixto('fxMixtoTransferencia');
                const txTarjeta = (document.getElementById('fxMixtoTxTarjeta')?.value || '').trim();
                const txTransferencia = (document.getElementById('fxMixtoTxTransferencia')?.value || '').trim();
                const cuenta = (document.getElementById('fxMixtoCuenta')?.value || '').trim();

                if ([efectivo, tarjeta, transferencia].some(v => !Number.isFinite(v) || v < 0)) {
                    return { ok: false, error: 'Debes ingresar montos mixtos validos (sin negativos).' };
                }

                const items = [];
                if (efectivo > 0) items.push({ metodoPago: 'EFECTIVO', monto: Number(efectivo.toFixed(2)) });
                if (tarjeta > 0) {
                    if (!txTarjeta) return { ok: false, error: 'Debes ingresar transaccion para la parte de tarjeta.' };
                    items.push({ metodoPago: 'TARJETA', monto: Number(tarjeta.toFixed(2)), numeroTransaccion: txTarjeta });
                }
                if (transferencia > 0) {
                    if (!txTransferencia) return { ok: false, error: 'Debes ingresar transaccion para la parte de transferencia.' };
                    if (!cuenta) return { ok: false, error: 'Debes seleccionar la cuenta bancaria para transferencia en mixto.' };
                    items.push({
                        metodoPago: 'TRANSFERENCIA',
                        monto: Number(transferencia.toFixed(2)),
                        numeroTransaccion: txTransferencia,
                        cuentaBancariaId: Number(cuenta)
                    });
                }

                if (items.length < 2) {
                    return { ok: false, error: 'El cobro mixto requiere al menos dos metodos con monto mayor a 0.' };
                }

                const totalMixto = Number((efectivo + tarjeta + transferencia).toFixed(2));
                const totalVenta = calcCartTotal();
                if (Math.abs(totalMixto - totalVenta) > 0.009) {
                    return { ok: false, error: 'La suma del cobro mixto debe coincidir con el total del carrito.' };
                }

                return { ok: true, items };
            };

            const syncVoucherBox = () => {
                const metodo = document.querySelector('input[name="metodoPago"]:checked')?.value || 'EFECTIVO';
                const txBox = document.getElementById('fxTxBox');
                const mixtoBox = document.getElementById('fxMixtoBox');

                if (txBox) {
                    txBox.style.display = (metodo === 'TARJETA') ? '' : 'none';
                    if (metodo !== 'TARJETA') {
                        const nt = document.getElementById('fxNumeroTransaccion');
                        const vf = document.getElementById('fxVoucherFile');
                        if (nt) nt.value = '';
                        if (vf) vf.value = '';
                    }
                }

                if (mixtoBox) {
                    mixtoBox.style.display = (metodo === 'MIXTO') ? '' : 'none';
                }
            };

            const openConfirmCobro = async () => {
                if (!state.caja || !state.caja.abierta) { Fx.showMessage('Primero debes Abrir cuenta.'); return; }
                if (state.items.size === 0) { Fx.showMessage('El carrito esta vacio.'); return; }
                openModal('modalConfirmCobro');
                syncVoucherBox();
                await cargarCuentasMixto();
            };

            const confirmarCobro = async () => {
                if (state.cobroEnCurso) return;
                const metodo = document.querySelector('input[name="metodoPago"]:checked')?.value || 'EFECTIVO';

                if (metodo === 'TRANSFERENCIA') {
                    closeModal('modalConfirmCobro');
                    state.selectedCuentaId = null;
                    await Fx.openModalTransferencia();
                    return;
                }

                const cliente = (document.getElementById('fxCliente').value || '').trim();
                const nit = (document.getElementById('fxNit').value || '').trim();
                state.lastCliente = cliente;
                state.lastNit = nit;

                const meds = Array.from(state.items.values())
                    .filter(i => Number(i.id) > 0)
                    .map(i => ({ medicamentoId: i.id, cantidad: i.cant }));

                const insumos = Array.from(state.items.values())
                    .filter(i => Number(i.id) < 0 && i.tipo === 'INSUMO')
                    .map(i => ({ insumoId: i.sourceId, titulo: i.nombre, costo: i.precio, cantidad: i.cant }));

                const payload = { idempotencyKey: nuevaLlaveIdempotencia(), cliente, nit, metodoPago: metodo, items: meds };
                if (insumos && insumos.length > 0) payload.insumos = insumos;

                if (metodo === 'TARJETA') {
                    const nt = (document.getElementById('fxNumeroTransaccion')?.value || '').trim();
                    if (!nt) { showErr('fxErrCobro', 'Debe ingresar el numero de transaccion.'); return; }
                    payload.numeroTransaccion = nt;

                    const file = document.getElementById('fxVoucherFile')?.files?.[0] || null;
                    if (file) {
                        payload.voucherBase64 = await fileToBase64(file);
                        payload.voucherNombreArchivo = file.name || null;
                        payload.voucherTipoContenido = file.type || null;
                    }
                } else if (metodo === 'MIXTO') {
                    const mixto = buildPagosMixtos();
                    if (!mixto.ok) { showErr('fxErrCobro', mixto.error); return; }
                    payload.pagosMixtos = mixto.items;
                }

                try {
                    setCobroEnCurso(true, 'fxBtnConfirmarCobro');
                    const res = await fetch('/farmacia/venta/cobrar', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                            [CSRF_HEADER]: CSRF_TOKEN
                        },
                        body: JSON.stringify(payload)
                    });

                    if (!res.ok) {
                        const msg = await parseBackendError(res);
                        throw new Error(msg);
                    }

                    const data = await res.json();
                    state.lastVentaId = data.ventaId;
                    state.lastPdfUrl = data.pdfUrl;
                    state.caja = data.caja;

                    setCajaUI();
                    closeModal('modalConfirmCobro');
                    pintarResumen(data);
                    openModal('modalResumen');

                    clearCart();
                    document.getElementById('fxCliente').value = '';
                    document.getElementById('fxNit').value = '';
                    await buscarLive(document.getElementById('fxBuscar').value || '');
                } catch (e) {
                    const msg = String(e?.message || '');
                    showErr('fxErrCobro', msg.length > 0 ? msg : 'No se pudo cobrar.');
                } finally {
                    setCobroEnCurso(false, 'fxBtnConfirmarCobro');
                }
            };

            const pintarResumen = (data) => {
                const box = document.getElementById('fxResumenBox');
                const total = data.total || 0;

                const cli = (data.cliente != null ? data.cliente : state.lastCliente) || '';
                const nit = (data.nit != null ? data.nit : state.lastNit) || '';

                let html = `
                  <h4>Detalle</h4>
                  <div class="fx-kv"><span>Fecha</span><b>${data.fechaHora || ''}</b></div>
                  <div class="fx-kv"><span>Método</span><b>${data.metodoPago}</b></div>
                `;

                // ✅ nuevo: No. transacción si viene
                if (data.numeroTransaccion) {
                    html += `<div class="fx-kv"><span>No. Transacción</span><b>${data.numeroTransaccion}</b></div>`;
                }

                if (cli) html += `<div class="fx-kv"><span>Cliente</span><b>${cli}</b></div>`;
                if (nit) html += `<div class="fx-kv"><span>NIT</span><b>${nit}</b></div>`;

                html += `<div style="margin-top:10px;"><table class="fx-table" style="width:100%;">
                    <thead>
                      <tr><th>Item</th><th class="fx-right">Cant</th><th class="fx-right">P. Unit</th><th class="fx-right">Subtotal</th></tr>
                    </thead><tbody>`;

                (data.items || []).forEach(i => {
                    html += `<tr>
                      <td><b>${i.nombre}</b><div class="fx-muted">${i.presentacion || ''}</div></td>
                      <td class="fx-right">${i.cantidad}</td>
                      <td class="fx-right">Q. ${fmt(i.precioUnitario)}</td>
                      <td class="fx-right">Q. ${fmt(i.subtotal)}</td>
                    </tr>`;
                });

                html += `</tbody></table></div>
                         <div style="margin-top:10px;" class="fx-kv"><span>Total</span><b>Q. ${fmt(total)}</b></div>`;

                box.innerHTML = html;
            };

            const cerrarResumen = () => closeModal('modalResumen');

            const abrirPdfVenta = () => {
                if (!state.lastPdfUrl) return;
                window.open(state.lastPdfUrl, '_blank');
            };

            const abrirCuenta = async () => {
                const v = Number(document.getElementById('fxInputInicial').value);
                if (!isFinite(v) || v < 0) {
                    showErr('fxErrAbrir', 'Por favor ingresa un monto válido.');
                    return;
                }

                try {
                    const res = await fetch('/farmacia/caja/abrir', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                            [CSRF_HEADER]: CSRF_TOKEN
                        },
                        body: JSON.stringify({ montoInicial: v })
                    });

                    if (!res.ok) {
                        const msg = await parseBackendError(res);
                        throw new Error(msg);
                    }

                    state.caja = await res.json();
                    setCajaUI();
                    closeModal('modalAbrir');
                } catch (e) {
                    showErr('fxErrAbrir', 'No se pudo abrir la cuenta. ' + (e?.message || ''));
                }
            };

            const openCerrarCuenta = () => {
                if (!state.caja || !state.caja.abierta) { Fx.showMessage('La caja no está abierta.'); return; }

                document.getElementById('fxErrCerrar')?.classList.remove('is-show');
                const help = document.getElementById('fxCierreHelp');
                if (help) help.textContent = 'Paso 1: Ingresa montos contados y continúa.';

                const p1 = document.getElementById('fxCierrePaso1');
                const p2 = document.getElementById('fxCierrePaso2');
                if (p1) p1.style.display = '';
                if (p2) p2.style.display = 'none';

                const b1 = document.getElementById('fxBtnContinuarCierre');
                const b2 = document.getElementById('fxBtnVolverCierre');
                const b3 = document.getElementById('fxBtnCerrarDia');
                if (b1) b1.style.display = '';
                if (b2) b2.style.display = 'none';
                if (b3) b3.style.display = 'none';

                const prev = document.getElementById('fxCuadrePreview');
                if (prev) prev.innerHTML = '';
                const pin = document.getElementById('fxPin');
                if (pin) pin.value = '';

                const d = state.caja;
                const inEf = document.getElementById('fxContadoEfectivo');
                const inTa = document.getElementById('fxContadoTarjeta');
                const inTr = document.getElementById('fxContadoTransferencia');

                if (inEf) inEf.value = '';
                if (inTa) inTa.value = '';
                if (inTr) inTr.value = '';

                const html = `
<h4>Resumen del día</h4>
<div class="fx-kv"><span>Efectivo inicial</span><b>Q. ${fmt(d.efectivoInicial)}</b></div>
<div class="fx-kv"><span>Ventas en efectivo</span><b>Q. ${fmt(d.totalEfectivo)}</b></div>
<div class="fx-kv"><span>Ventas en tarjeta</span><b>Q. ${fmt(d.totalTarjeta)}</b></div>
<div class="fx-kv"><span>Ventas en transferencias</span><b>Q. ${fmt(d.totalTransferencia)}</b></div>
<div class="fx-kv"><span><b>Efectivo esperado</b></span><b>Q. ${fmt(d.efectivoEsperado)}</b></div>
<div class="fx-kv"><span><b>Tarjeta esperada</b></span><b>Q. ${fmt(d.totalTarjeta)}</b></div>
<div class="fx-kv"><span><b>Transferencias esperadas</b></span><b>Q. ${fmt(d.totalTransferencia)}</b></div>
<div class="fx-help" style="margin-top:8px;">
  Los montos esperados se muestran solo como referencia. Ingresa manualmente lo contado para hacer el cuadre.
</div>
`;
                document.getElementById('fxResumenDia').innerHTML = html;

                openModal('modalCerrar');
            };

            const continuarCierre = () => {
                const d = state.caja;
                if (!d) return;

                const rawE = (document.getElementById('fxContadoEfectivo')?.value || '').trim();
                const rawT = (document.getElementById('fxContadoTarjeta')?.value || '').trim();
                const rawTr = (document.getElementById('fxContadoTransferencia')?.value || '').trim();

                if (rawE === '' || rawT === '' || rawTr === '') {
                    Fx.showMessage('Campos incompletos', 'Debes ingresar manualmente efectivo, tarjeta y transferencias antes de continuar.');
                    return;
                }

                const contadoE = Number(rawE);
                const contadoT = Number(rawT);
                const contadoTr = Number(rawTr);

                if (!isFinite(contadoE) || !isFinite(contadoT) || !isFinite(contadoTr) ||
                    contadoE < 0 || contadoT < 0 || contadoTr < 0) {
                    Fx.showMessage('Montos inválidos', 'Revisa los montos ingresados. No se permiten valores negativos ni vacíos.');
                    return;
                }

                const espE = Number(d.efectivoEsperado || 0);
                const espT = Number(d.totalTarjeta || 0);
                const espTr = Number(d.totalTransferencia || 0);

                const difE = contadoE - espE;
                const difT = contadoT - espT;
                const difTr = contadoTr - espTr;

                const r2 = (x) => Math.round((Number(x) || 0) * 100) / 100;
                const difE2 = r2(difE), difT2 = r2(difT), difTr2 = r2(difTr);
                const hayDesfase = (Math.abs(difE2) > 0.009) || (Math.abs(difT2) > 0.009) || (Math.abs(difTr2) > 0.009);

                const badgeClass = hayDesfase ? 'fx-alert bad' : 'fx-alert ok';
                const titulo = hayDesfase ? '⚠️ Hay desfase en el cuadre' : '✅ Cuadre correcto';

                const html = `
      <div class="${badgeClass}">
        <div>${titulo}</div>
        <div class="fx-mini">Revisa antes de cerrar el día. Si todo está bien, ingresa tu contraseña de administrador.</div>
      </div>

      <h4 style="margin-top:10px;">Cuadre</h4>

      <div class="fx-kv"><span>Efectivo esperado</span><b>Q. ${fmt(espE)}</b></div>
      <div class="fx-kv"><span>Efectivo contado</span><b>Q. ${fmt(contadoE)}</b></div>
      <div class="fx-kv"><span><b>Diferencia efectivo</b></span><b>Q. ${fmt(difE2)}</b></div>

      <div style="height:8px;"></div>

      <div class="fx-kv"><span>Tarjeta esperada</span><b>Q. ${fmt(espT)}</b></div>
      <div class="fx-kv"><span>Tarjeta contada</span><b>Q. ${fmt(contadoT)}</b></div>
      <div class="fx-kv"><span><b>Diferencia tarjeta</b></span><b>Q. ${fmt(difT2)}</b></div>

      <div style="height:8px;"></div>

      <div class="fx-kv"><span>Transferencias esperadas</span><b>Q. ${fmt(espTr)}</b></div>
      <div class="fx-kv"><span>Transferencias contadas</span><b>Q. ${fmt(contadoTr)}</b></div>
      <div class="fx-kv"><span><b>Diferencia transferencias</b></span><b>Q. ${fmt(difTr2)}</b></div>
    `;

                const prev = document.getElementById('fxCuadrePreview');
                if (prev) prev.innerHTML = html;

                document.getElementById('fxCierrePaso1').style.display = 'none';
                document.getElementById('fxCierrePaso2').style.display = '';

                document.getElementById('fxBtnContinuarCierre').style.display = 'none';
                document.getElementById('fxBtnVolverCierre').style.display = '';
                document.getElementById('fxBtnCerrarDia').style.display = '';

                const help = document.getElementById('fxCierreHelp');
                if (help) help.textContent = 'Paso 2: Confirma el cuadre y luego ingresa la contraseña de administrador para cerrar el día.';

                setTimeout(() => document.getElementById('fxPin')?.focus(), 50);
            };

            const volverCierre = () => {
                document.getElementById('fxErrCerrar')?.classList.remove('is-show');

                document.getElementById('fxCierrePaso1').style.display = '';
                document.getElementById('fxCierrePaso2').style.display = 'none';

                document.getElementById('fxBtnContinuarCierre').style.display = '';
                document.getElementById('fxBtnVolverCierre').style.display = 'none';
                document.getElementById('fxBtnCerrarDia').style.display = 'none';

                const help = document.getElementById('fxCierreHelp');
                if (help) help.textContent = 'Paso 1: Ingresa montos contados y continúa.';
            };

            const cerrarCuenta = async () => {
                const pin = (document.getElementById('fxPin').value || '').trim();

                const rawE = (document.getElementById('fxContadoEfectivo')?.value || '').trim();
                const rawT = (document.getElementById('fxContadoTarjeta')?.value || '').trim();
                const rawTr = (document.getElementById('fxContadoTransferencia')?.value || '').trim();

                if (rawE === '' || rawT === '' || rawTr === '') {
                    showMessage('Campos incompletos', 'Debes ingresar manualmente todos los montos antes de cerrar el día.');
                    return;
                }

                try {
                    const res = await fetch('/farmacia/caja/cerrar', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                            [CSRF_HEADER]: CSRF_TOKEN
                        },
                        body: JSON.stringify({
                            pin,
                            efectivoContado: Number(rawE),
                            tarjetaContado: Number(rawT),
                            transferenciaContado: Number(rawTr)
                        })
                    });

                    if (!res.ok) {
                        const msg = await parseBackendError(res);
                        throw new Error(msg);
                    }

                    await res.json();
                    window.location.reload();
                } catch (e) {
                    showMessage('No se pudo cerrar la cuenta', e?.message || 'Ocurrió un error al cerrar la cuenta.');
                }
            };

            const buscarLive = async (q) => {
                const tbody = document.getElementById('fxTablaBody');
                const empty = document.getElementById('fxEmptyListado');

                const texto = (q || '').trim();
                if (texto.length < 2) {
                    // ✅ mostrar la lista inicial (10 items server-side)
                    tbody.innerHTML = state.initialTableHtml;
                    empty.style.display = 'none';
                    return;
                }

                try {
                    const res = await fetch('/farmacia/atencion/suggest?q=' + encodeURIComponent(texto));
                    if (!res.ok) throw new Error('fail');
                    const data = await res.json();

                    tbody.innerHTML = '';
                    if (!data || data.length === 0) {
                        empty.style.display = '';
                        return;
                    }
                    empty.style.display = 'none';

                    data.forEach(m => {
                        const tr = document.createElement('tr');
                        tr.setAttribute('data-id', m.id);
                        tr.setAttribute('data-nombre', m.nombre);
                        tr.setAttribute('data-pres', m.presentacion || '');
                        tr.setAttribute('data-precio', m.precioVenta || 0);
                        tr.setAttribute('data-stock', m.stock || 0);

                        tr.innerHTML = `
                          <td><b>${m.nombre}</b></td>
                          <td>${m.presentacion || ''}</td>
                          <td class="fx-right">Q. ${fmt(m.precioVenta)}</td>
                          <td class="fx-right">${m.stock}</td>
                          <td class="fx-right"><button class="btn btn-secondary" type="button">Agregar</button></td>
                        `;
                        tr.querySelector('button').addEventListener('click', (ev) => Fx.addFromRow(ev.target));
                        tbody.appendChild(tr);
                    });

                } catch (e) { }
            };

            const setupSearch = () => {
                const input = document.getElementById('fxBuscar');
                let searchTimer = null;
                input.addEventListener('input', () => {
                    clearTimeout(searchTimer);
                    searchTimer = setTimeout(() => buscarLive(input.value || ''), 500);
                });
            };

            // =========================
            // ✅ Insumos/Hospitalización
            // =========================
            const toggleInsumos = () => {
                const box = document.getElementById('fxInsumosBox');
                const btn = document.getElementById('fxInsumosToggleBtn');
                if (!box || !btn) return;
                const isOpen = box.style.display !== 'none';
                box.style.display = isOpen ? 'none' : 'block';
                btn.textContent = isOpen ? 'Oculto' : 'Visible';
            };

            const loadInsumos = async (q) => {
                const body = document.getElementById('fxInsumosBody');
                const texto = (q || '').trim();
                if (!body) return;

                if (texto.length < 2) {
                    body.innerHTML = '<tr><td colspan="6" class="fx-empty">Escribe para buscar insumos…</td></tr>';
                    return;
                }

                try{
                    const res = await fetch('/api/insumos?q=' + encodeURIComponent(texto));
                    if(!res.ok) throw new Error('HTTP ' + res.status);
                    const data = await res.json();

                    body.innerHTML = '';
                    if(!data || data.length === 0){
                        body.innerHTML = '<tr><td colspan="6" class="fx-empty">No hay resultados.</td></tr>';
                        return;
                    }

                    data.forEach(i => {
                        const id = Number(i.id);
                        const titulo = (i.titulo || '').trim();
                        const descripcion = (i.descripcion || '').trim();
                        const costo = Number(i.costo || 0);

                        const tr = document.createElement('tr');
                        tr.innerHTML = `
                            <td>${id}</td>
                            <td><b>${titulo || '—'}</b></td>
                            <td class="fx-muted">${descripcion || '—'}</td>
                            <td class="fx-right">Q. ${fmt(costo)}</td>
                            <td class="fx-right">
                                <input type="number" min="1" step="1" value="1"
                                       style="width:72px; padding:8px 10px; border-radius:12px; border:1px solid rgba(15,23,42,.12); height:38px;">
                            </td>
                            <td class="fx-right">
                                <button type="button" class="btn btn-primary">Agregar</button>
                            </td>
                        `;
                        const qtyInput = tr.querySelector('input');
                        tr.querySelector('button').addEventListener('click', () => {
                            const qty = Number(qtyInput?.value || 1);
                            Fx.addInsumo({ id, titulo, descripcion, costo, cantidad: qty });
                        });
                        body.appendChild(tr);
                    });
                }catch(e){
                    body.innerHTML = '<tr><td colspan="6" class="fx-empty">No se pudo cargar la lista de insumos.</td></tr>';
                }
            };

            const setupInsumos = () => {
                const input = document.getElementById('fxInsumoBuscar');
                if(!input) return;
                let searchTimer = null;
                input.addEventListener('input', () => {
                    clearTimeout(searchTimer);
                    searchTimer = setTimeout(() => loadInsumos(input.value || ''), 500);
                });
            };

            const addInsumo = (insumo) => {
                if (!state.caja || !state.caja.abierta) { Fx.showMessage('Atención', 'Primero debes abrir la cuenta para iniciar ventas.'); return; }
                const srcId = Number(insumo?.id);
                if (!isFinite(srcId) || srcId <= 0) return;

                const id = -srcId;
                const nombre = (insumo.titulo || '').trim() || ('Insumo #' + srcId);
                const pres = 'Insumo/Hospitalización';
                const precio = Number(insumo.costo || 0);
                const cant = Math.max(1, Math.floor(Number(insumo.cantidad || 1)));

                const existing = state.items.get(id);
                const nextCant = existing ? (existing.cant + cant) : cant;

                state.items.set(id, { id, nombre, pres, precio, cant: nextCant, tipo: 'INSUMO', sourceId: srcId });
                renderCart();
            };

            // =========================
            // ✅ UI helpers pin (igual que tu versión)
            // =========================
            let __pinResolve = null;

            const uiMessage = (title, msg) => {
                const t = document.getElementById('fxMsgTitle');
                const b = document.getElementById('fxMsgBody');
                if (t) t.textContent = title || 'Mensaje';
                if (b) b.textContent = msg || '';
                openModal('modalMsg');
            };

            const pedirPin = (titulo) => {
                const title = document.getElementById('fxPinTitle');
                const input = document.getElementById('fxPinInput');
                const err = document.getElementById('fxErrPin');

                if (title) title.textContent = titulo || 'Contraseña de administrador';
                if (input) input.value = '';
                if (err) err.classList.remove('is-show');

                openModal('modalPin');

                return new Promise((resolve) => {
                    __pinResolve = resolve;
                    setTimeout(() => input && input.focus(), 50);
                });
            };

            const pinCancel = () => {
                closeModal('modalPin');
                if (__pinResolve) __pinResolve(null);
                __pinResolve = null;
            };

            const pinOk = () => {
                const input = document.getElementById('fxPinInput');
                const err = document.getElementById('fxErrPin');
                const pin = (input?.value || '').trim();

                if (pin.length < 3) {
                    if (err) {
                        err.textContent = 'Contraseña inválida.';
                        err.classList.add('is-show');
                    }
                    return;
                }
                closeModal('modalPin');
                if (__pinResolve) __pinResolve(pin);
                __pinResolve = null;
            };

            // =========================
            // ✅ Transferencia bancaria
            // =========================
            const openModalTransferencia = async () => {
                openModal('modalTransferencia');

                // limpiar campos de transacción en transferencia
                const nt = document.getElementById('fxNumeroTransaccionTr');
                const vf = document.getElementById('fxVoucherFileTr');
                if (nt) nt.value = '';
                if (vf) vf.value = '';

                const err = document.getElementById('fxErrTransferencia');
                if (err) err.classList.remove('is-show');

                const body = document.getElementById('fxCuentasBody');
                if (body) body.innerHTML = '<tr><td colspan="6" class="fx-empty">Cargando cuentas…</td></tr>';

                try {
                    const res = await fetch('/farmacia/transferencia/cuentas', {
                        method: 'GET',
                        headers: { 'Accept': 'application/json' },
                        cache: 'no-store'
                    });

                    const ct = (res.headers.get('content-type') || '').toLowerCase();
                    if (!res.ok) throw new Error('HTTP ' + res.status);

                    if (!ct.includes('application/json')) {
                        throw new Error('RESPUESTA_NO_JSON');
                    }

                    const data = await res.json();
                    state.cuentasTransferencia = Array.isArray(data) ? data : [];
                    renderCuentasTransferencia();

                } catch (e) {
                    if (body) {
                        body.innerHTML = '<tr><td colspan="6" class="fx-empty">No se pudieron cargar las cuentas.</td></tr>';
                    }
                    if (String(e?.message || '').includes('RESPUESTA_NO_JSON')) {
                        uiMessage('Sesión / Seguridad', 'El endpoint no devolvió JSON (probable redirect al login o error). Revisa en Network qué está respondiendo /farmacia/transferencia/cuentas.');
                    }
                }
            };

            const renderCuentasTransferencia = () => {
                const body = document.getElementById('fxCuentasBody');
                if (!body) return;

                body.innerHTML = '';

                if (!state.cuentasTransferencia || state.cuentasTransferencia.length === 0) {
                    body.innerHTML = '<tr><td colspan="6" class="fx-empty">No hay cuentas activas. Agrega una cuenta.</td></tr>';
                    return;
                }

                state.cuentasTransferencia.forEach((c) => {
                    const tr = document.createElement('tr');

                    const selected = (state.selectedCuentaId != null && Number(state.selectedCuentaId) === Number(c.id));

                    tr.innerHTML = `
      <td>${c.id}</td>
      <td><b>${(c.banco || '—')}</b></td>
      <td><span class="fx-badge">${(c.tipo || '—')}</span></td>
      <td>${(c.nombre || '—')}</td>
      <td><b>${(c.numeroCuenta || '—')}</b></td>
      <td class="fx-right">
        <div class="fx-actions-row">
          <button type="button" class="fx-select ${selected ? 'is-on' : ''}" title="Seleccionar">
            <svg viewBox="0 0 20 20" aria-hidden="true">
              <path d="M7.6 14.2 3.7 10.3l1.4-1.4 2.5 2.5 7.2-7.2 1.4 1.4z"></path>
            </svg>
          </button>
          <button type="button" class="btn btn-primary">Editar</button>
          <button type="button" class="btn fx-btn-cancelar" style="height:38px; padding:0 14px;">Eliminar</button>
        </div>
      </td>
    `;

                    const btnSelect = tr.querySelector('.fx-select');
                    const btnEdit   = tr.querySelectorAll('button.btn')[0];
                    const btnDel    = tr.querySelectorAll('button.btn')[1];

                    btnSelect.addEventListener('click', () => {
                        state.selectedCuentaId = Number(c.id);
                        renderCuentasTransferencia();
                    });

                    btnEdit.addEventListener('click', async () => {
                        const pin = await pedirPin('Editar cuenta');
                        if (!pin) return;
                        uiMessage('Editar cuenta', 'Contraseña validada. Editar cuenta se integra después (backend PUT).');
                    });

                    btnDel.addEventListener('click', async () => {
                        const pin = await pedirPin('Eliminar cuenta');
                        if (!pin) return;
                        uiMessage('Eliminar cuenta', 'Contraseña validada. Eliminar cuenta se integra después (backend DELETE).');
                    });

                    body.appendChild(tr);
                });
            };

            const confirmarTransferencia = async () => {
                if (state.cobroEnCurso) return;
                if (!state.selectedCuentaId) {
                    showErr('fxErrTransferencia', 'Debes seleccionar una cuenta para continuar.');
                    return;
                }

                const nt = (document.getElementById('fxNumeroTransaccionTr')?.value || '').trim();
                if (!nt) {
                    showErr('fxErrTransferencia', 'Debe ingresar el número de transacción.');
                    return;
                }

                const cliente = (document.getElementById('fxCliente').value || '').trim();
                const nit = (document.getElementById('fxNit').value || '').trim();
                state.lastCliente = cliente;
                state.lastNit = nit;

                const meds = Array.from(state.items.values())
                    .filter(i => Number(i.id) > 0)
                    .map(i => ({ medicamentoId: i.id, cantidad: i.cant }));

                const insumos = Array.from(state.items.values())
                    .filter(i => Number(i.id) < 0 && i.tipo === 'INSUMO')
                    .map(i => ({ insumoId: i.sourceId, titulo: i.nombre, costo: i.precio, cantidad: i.cant }));

                const payload = {
                    idempotencyKey: nuevaLlaveIdempotencia(),
                    cliente,
                    nit,
                    metodoPago: 'TRANSFERENCIA',
                    cuentaBancariaId: Number(state.selectedCuentaId),
                    numeroTransaccion: nt,
                    items: meds,
                    insumos
                };

                const file = document.getElementById('fxVoucherFileTr')?.files?.[0] || null;
                if (file) {
                    payload.voucherBase64 = await fileToBase64(file);
                    payload.voucherNombreArchivo = file.name || null;
                    payload.voucherTipoContenido = file.type || null;
                }

                try {
                    setCobroEnCurso(true, 'fxBtnConfirmarTransferencia');
                    const res = await fetch('/farmacia/venta/cobrar', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                            [CSRF_HEADER]: CSRF_TOKEN
                        },
                        body: JSON.stringify(payload)
                    });

                    if (!res.ok) {
                        const msg = await parseBackendError(res);
                        throw new Error(msg);
                    }

                    const data = await res.json();
                    state.lastVentaId = data.ventaId;
                    state.lastPdfUrl = data.pdfUrl;
                    state.caja = data.caja;

                    setCajaUI();

                    closeModal('modalTransferencia');
                    pintarResumen(data);
                    openModal('modalResumen');

                    clearCart();
                    document.getElementById('fxCliente').value = '';
                    document.getElementById('fxNit').value = '';
                    await buscarLive(document.getElementById('fxBuscar').value || '');

                } catch (e) {
                    const msg = (e && e.message) ? e.message : 'Error desconocido';
                    showErr('fxErrTransferencia', msg);
                } finally {
                    setCobroEnCurso(false, 'fxBtnConfirmarTransferencia');
                }
            };

            const openNuevaCuenta = async () => {
                const pin = await pedirPin('Agregar cuenta');
                if (!pin) return;

                state.__pinTmp = pin;

                const err = document.getElementById('fxErrAddCuenta');
                if (err) err.classList.remove('is-show');

                ['fxAddBanco','fxAddTipo','fxAddNombre','fxAddNumero'].forEach(id => {
                    const el = document.getElementById(id);
                    if (el) el.value = '';
                });

                openModal('modalAddCuenta');
            };

            const guardarNuevaCuenta = async () => {
                const banco = (document.getElementById('fxAddBanco')?.value || '').trim();
                const tipo = (document.getElementById('fxAddTipo')?.value || '').trim();
                const nombre = (document.getElementById('fxAddNombre')?.value || '').trim();
                const numeroCuenta = (document.getElementById('fxAddNumero')?.value || '').trim();
                const pin = (state.__pinTmp || '').trim();

                const err = document.getElementById('fxErrAddCuenta');
                if (err) err.classList.remove('is-show');

                if (!banco || !tipo || !nombre || !numeroCuenta) {
                    showErr('fxErrAddCuenta', 'Completa todos los campos.');
                    return;
                }

                if (!pin) {
                    showErr('fxErrAddCuenta', 'Debes ingresar la contraseña del administrador.');
                    return;
                }

                try {
                    const res = await fetch('/farmacia/transferencia/cuentas', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json',
                            [CSRF_HEADER]: CSRF_TOKEN
                        },
                        body: JSON.stringify({ pin, banco, tipo, nombre, numeroCuenta })
                    });

                    if (!res.ok) {
                        const msg = await parseBackendError(res);
                        throw new Error(msg);
                    }

                    closeModal('modalAddCuenta');
                    state.__pinTmp = null;

                    await openModalTransferencia();

                    Fx.showMessage('Listo', 'Cuenta agregada correctamente.');
                } catch (e) {
                    showErr('fxErrAddCuenta', e?.message || 'No se pudo guardar la cuenta.');
                }
            };

            const resetSearch = () => {
                const input = document.getElementById('fxBuscar');
                input.value = '';
                buscarLive('');
            };

            const init = () => {
                setupSearch();
                setupInsumos();
                renderCart();

                const tbody = document.getElementById('fxTablaBody');
                state.initialTableHtml = tbody.innerHTML;

                // ✅ listeners del modal cobro para mostrar/ocultar voucher
                document.querySelectorAll('input[name="metodoPago"]').forEach(r => {
                    r.addEventListener('change', syncVoucherBox);
                });

                const cajaAbierta = mdConfig_farmacia_atencion_1.v2;
                if (cajaAbierta) {
                    state.caja = {
                        abierta: true,
                        efectivoInicial: Number(mdConfig_farmacia_atencion_1.v3),
                        totalEfectivo: Number(mdConfig_farmacia_atencion_1.v4),
                        totalTarjeta: Number(mdConfig_farmacia_atencion_1.v5),
                        totalTransferencia: Number(mdConfig_farmacia_atencion_1.v6),
                        efectivoEsperado: Number(mdConfig_farmacia_atencion_1.v7),
                        abiertaAt: mdConfig_farmacia_atencion_1.v8
                    };
                } else {
                    state.caja = {
                        abierta: false,
                        efectivoInicial: 0,
                        totalEfectivo: 0,
                        totalTarjeta: 0,
                        totalTransferencia: 0,
                        efectivoEsperado: 0,
                        abiertaAt: null
                    };
                }
                setCajaUI();
            };

            return {
                openModal, closeModal,
                pinCancel, pinOk,
                addFromRow, setQty, removeItem, clearCart,
                openModalTransferencia,
                confirmarTransferencia,
                cargarCuentasMixto,
                openNuevaCuenta,
                guardarNuevaCuenta,
                openConfirmCobro, confirmarCobro,
                abrirCuenta, openCerrarCuenta, continuarCierre, volverCierre, cerrarCuenta,
                cerrarResumen, abrirPdfVenta,
                exportarTotales,
                submitResumenDate, changeResumenDate,
                resetSearch,
                toggleInsumos, addInsumo,
                init,
                showMessage
            };
        })();

        window.addEventListener('load', Fx.init);

        function mostrarModalPinIncorrecto() {
            const modal = document.getElementById('modalPinIncorrecto');
            if (modal) modal.classList.add('is-open');
        }

        function cerrarModalPinIncorrecto() {
            const modal = document.getElementById('modalPinIncorrecto');
            if (modal) modal.classList.remove('is-open');
        }
    