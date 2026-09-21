const mdConfig_gastos_medicos_habitaciones_resumen_1 = JSON.parse(document.getElementById('md-config-gastos-medicos-habitaciones-resumen-1').textContent);

        const GM_CSRF_HEADER = mdConfig_gastos_medicos_habitaciones_resumen_1.v0;
        const GM_CSRF_TOKEN  = mdConfig_gastos_medicos_habitaciones_resumen_1.v1;
        const GM_TOTAL_CUENTA = Number(mdConfig_gastos_medicos_habitaciones_resumen_1.v2);

        const gmCobroState = {
            cuentas: [],
            selectedCuentaId: null,
            cuentaModo: 'crear',
            cuentaEditId: null
        };

        function gmShowMessage(title, body){
            document.getElementById('gmMsgTitle').textContent = title || 'Mensaje';
            document.getElementById('gmMsgBody').textContent = body || '';
            document.getElementById('gmMsgModal').classList.add('is-open');
        }

        function gmCloseMsgModal(){
            document.getElementById('gmMsgModal').classList.remove('is-open');
        }

        function gmOpenCobroModal(){
            const modal = document.getElementById('gmCobroModal');
            if (!modal) return;
            modal.classList.add('is-open');
            gmSyncCobroUi();
            gmTryLoadCuentas();
        }

        function gmCloseCobroModal(){
            const modal = document.getElementById('gmCobroModal');
            if (!modal) return;
            modal.classList.remove('is-open');
            const err = document.getElementById('gmCobroError');
            if (err) err.classList.remove('is-show');
        }

        function gmOpenCuentaModal(modo){
            gmCobroState.cuentaModo = modo || 'crear';
            gmCobroState.cuentaEditId = null;

            const err = document.getElementById('gmCuentaError');
            if (err) err.classList.remove('is-show');

            document.getElementById('gmCuentaBanco').value = '';
            document.getElementById('gmCuentaTipo').value = '';
            document.getElementById('gmCuentaNombre').value = '';
            document.getElementById('gmCuentaNumero').value = '';
            document.getElementById('gmCuentaPin').value = '';

            if (modo === 'editar') {
                if (!gmCobroState.selectedCuentaId) {
                    gmShowMessage('Editar cuenta', 'Primero selecciona una cuenta bancaria.');
                    return;
                }

                const cuenta = gmCobroState.cuentas.find(c => Number(c.id) === Number(gmCobroState.selectedCuentaId));
                if (!cuenta) {
                    gmShowMessage('Editar cuenta', 'No se encontró la cuenta seleccionada.');
                    return;
                }

                gmCobroState.cuentaEditId = Number(cuenta.id);

                document.getElementById('gmCuentaModalTitle').textContent = 'Editar cuenta bancaria';
                document.getElementById('gmCuentaGuardarBtn').textContent = 'Guardar cambios';

                document.getElementById('gmCuentaBanco').value = cuenta.banco || '';
                document.getElementById('gmCuentaTipo').value = cuenta.tipo || '';
                document.getElementById('gmCuentaNombre').value = cuenta.nombre || '';
                document.getElementById('gmCuentaNumero').value = cuenta.numeroCuenta || '';
            } else {
                document.getElementById('gmCuentaModalTitle').textContent = 'Agregar cuenta bancaria';
                document.getElementById('gmCuentaGuardarBtn').textContent = 'Guardar';
            }

            document.getElementById('gmCuentaModal').classList.add('is-open');
        }

        function gmCloseCuentaModal(){
            document.getElementById('gmCuentaModal').classList.remove('is-open');
        }

        function gmMetodoSeleccionado(){
            return document.querySelector('input[name="metodoPago"]:checked')?.value || 'EFECTIVO';
        }

        function gmReadMonto(inputId){
            const raw = (document.getElementById(inputId)?.value || '').trim();
            if (!raw) return 0;
            const n = Number(raw);
            return Number.isFinite(n) ? n : NaN;
        }

        function gmBuildPagosMixtos(){
            const efectivo = gmReadMonto('gmMixtoEfectivo');
            const tarjeta = gmReadMonto('gmMixtoTarjeta');
            const transferencia = gmReadMonto('gmMixtoTransferencia');
            const cuenta = (document.getElementById('gmCuentaBancariaId')?.value || '').trim();
            const txTarjeta = (document.getElementById('gmMixtoTxTarjeta')?.value || '').trim();
            const txTransferencia = (document.getElementById('gmMixtoTxTransferencia')?.value || '').trim();

            if ([efectivo, tarjeta, transferencia].some(v => !Number.isFinite(v) || v < 0)) {
                return { ok: false, error: 'Debes ingresar montos mixtos validos (sin negativos).' };
            }

            const items = [];
            if (efectivo > 0) {
                items.push({ metodoPago: 'EFECTIVO', monto: Number(efectivo.toFixed(2)) });
            }
            if (tarjeta > 0) {
                if (!txTarjeta) {
                    return { ok: false, error: 'Debes ingresar la transaccion para el pago con tarjeta en mixto.' };
                }
                items.push({
                    metodoPago: 'TARJETA',
                    monto: Number(tarjeta.toFixed(2)),
                    numeroTransaccion: txTarjeta
                });
            }
            if (transferencia > 0) {
                if (!txTransferencia) {
                    return { ok: false, error: 'Debes ingresar la transaccion para la transferencia en mixto.' };
                }
                if (!cuenta) {
                    return { ok: false, error: 'Debes seleccionar una cuenta bancaria para la transferencia en mixto.' };
                }
                items.push({
                    metodoPago: 'TRANSFERENCIA',
                    monto: Number(transferencia.toFixed(2)),
                    numeroTransaccion: txTransferencia,
                    cuentaBancariaId: Number(cuenta)
                });
            }

            if (items.length < 2) {
                return { ok: false, error: 'El pago mixto requiere al menos dos metodos con monto mayor a 0.' };
            }

            const totalMixto = Number((efectivo + tarjeta + transferencia).toFixed(2));
            const totalCuenta = Number((GM_TOTAL_CUENTA || 0).toFixed(2));
            if (Math.abs(totalMixto - totalCuenta) > 0.009) {
                return { ok: false, error: 'La suma del pago mixto debe coincidir con el total de la cuenta.' };
            }

            return { ok: true, items };
        }

        function gmSyncCobroUi(){
            const metodo = gmMetodoSeleccionado();
            const txBox = document.getElementById('gmTxBox');
            const trBox = document.getElementById('gmTransferenciaBox');
            const mixtoBox = document.getElementById('gmMixtoBox');
            const numero = document.getElementById('gmNumeroTransaccion');

            if (txBox) {
                txBox.style.display = (metodo === 'TARJETA' || metodo === 'TRANSFERENCIA') ? '' : 'none';
            }

            if (trBox) {
                trBox.style.display = (metodo === 'TRANSFERENCIA' || metodo === 'MIXTO') ? '' : 'none';
            }

            if (mixtoBox) {
                mixtoBox.style.display = (metodo === 'MIXTO') ? '' : 'none';
            }

            if (numero) {
                numero.required = (metodo === 'TARJETA' || metodo === 'TRANSFERENCIA');
            }
        }

        function gmRenderCuentas(){
            const body = document.getElementById('gmCuentasBody');
            const hidden = document.getElementById('gmCuentaBancariaId');
            if (!body || !hidden) return;

            body.innerHTML = '';

            if (!gmCobroState.cuentas || gmCobroState.cuentas.length === 0) {
                body.innerHTML = '<tr><td colspan="6" class="gm-muted">No hay cuentas activas. Agrega una cuenta.</td></tr>';
                hidden.value = '';
                return;
            }

            gmCobroState.cuentas.forEach(c => {
                const selected = Number(gmCobroState.selectedCuentaId) === Number(c.id);

                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td>${c.id ?? ''}</td>
                    <td><b>${c.banco ?? '—'}</b></td>
                    <td>${c.tipo ?? '—'}</td>
                    <td>${c.nombre ?? '—'}</td>
                    <td><b>${c.numeroCuenta ?? '—'}</b></td>
                    <td class="gm-right">
                        <div class="gm-actions-row">
                            <button type="button" class="gm-select ${selected ? 'is-on' : ''}" title="Seleccionar">
                                <svg viewBox="0 0 20 20" aria-hidden="true">
                                    <path d="M7.6 14.2 3.7 10.3l1.4-1.4 2.5 2.5 7.2-7.2 1.4 1.4z"></path>
                                </svg>
                            </button>
                        </div>
                    </td>
                `;

                tr.querySelector('.gm-select').addEventListener('click', () => {
                    gmCobroState.selectedCuentaId = Number(c.id);
                    hidden.value = String(c.id);
                    gmRenderCuentas();
                });

                body.appendChild(tr);
            });

            hidden.value = gmCobroState.selectedCuentaId ? String(gmCobroState.selectedCuentaId) : '';
        }

        async function gmTryLoadCuentas(){
            try{
                const res = await fetch('/farmacia/transferencia/cuentas', {
                    method: 'GET',
                    headers: {
                        'Accept': 'application/json'
                    },
                    cache: 'no-store'
                });

                if (!res.ok) {
                    throw new Error('No se pudieron cargar las cuentas.');
                }

                const data = await res.json();
                gmCobroState.cuentas = Array.isArray(data) ? data : [];

                if (gmCobroState.selectedCuentaId) {
                    const exists = gmCobroState.cuentas.some(c => Number(c.id) === Number(gmCobroState.selectedCuentaId));
                    if (!exists) {
                        gmCobroState.selectedCuentaId = null;
                    }
                }

                gmRenderCuentas();
            } catch(e){
                gmCobroState.cuentas = [];
                gmRenderCuentas();
            }
        }

        async function gmGuardarCuenta(){
            const banco = (document.getElementById('gmCuentaBanco').value || '').trim();
            const tipo = (document.getElementById('gmCuentaTipo').value || '').trim();
            const nombre = (document.getElementById('gmCuentaNombre').value || '').trim();
            const numeroCuenta = (document.getElementById('gmCuentaNumero').value || '').trim();
            const pin = (document.getElementById('gmCuentaPin').value || '').trim();

            const err = document.getElementById('gmCuentaError');
            if (err) err.classList.remove('is-show');

            if (!banco || !tipo || !nombre || !numeroCuenta || !pin) {
                if (err) {
                    err.textContent = 'Completa todos los campos y la clave admin.';
                    err.classList.add('is-show');
                }
                return;
            }

            const payload = { banco, tipo, nombre, numeroCuenta, pin };

            try {
                let url = '/farmacia/transferencia/cuentas';
                let method = 'POST';

                if (gmCobroState.cuentaModo === 'editar' && gmCobroState.cuentaEditId) {
                    url = '/farmacia/transferencia/cuentas/' + gmCobroState.cuentaEditId;
                    method = 'PUT';
                }

                const res = await fetch(url, {
                    method,
                    headers: {
                        'Content-Type': 'application/json',
                        [GM_CSRF_HEADER]: GM_CSRF_TOKEN
                    },
                    body: JSON.stringify(payload)
                });

                const text = await res.text();
                let data = {};
                try { data = text ? JSON.parse(text) : {}; } catch (_) {}

                if (!res.ok) {
                    throw new Error(data.message || text || 'No se pudo guardar la cuenta.');
                }

                gmCloseCuentaModal();
                await gmTryLoadCuentas();

                if (gmCobroState.cuentaModo === 'editar' && gmCobroState.cuentaEditId) {
                    gmCobroState.selectedCuentaId = gmCobroState.cuentaEditId;
                    document.getElementById('gmCuentaBancariaId').value = String(gmCobroState.cuentaEditId);
                } else if (data.id) {
                    gmCobroState.selectedCuentaId = Number(data.id);
                    document.getElementById('gmCuentaBancariaId').value = String(data.id);
                }

                gmRenderCuentas();
                gmShowMessage('Cuenta bancaria', gmCobroState.cuentaModo === 'editar'
                    ? 'Cuenta actualizada correctamente.'
                    : 'Cuenta agregada correctamente.');
            } catch(e) {
                if (err) {
                    err.textContent = e?.message || 'No se pudo guardar la cuenta.';
                    err.classList.add('is-show');
                }
            }
        }

        document.addEventListener('DOMContentLoaded', function(){
            document.querySelectorAll('input[name="metodoPago"]').forEach(radio => {
                radio.addEventListener('change', gmSyncCobroUi);
            });

            const form = document.getElementById('gmCobroForm');
            if (form) {
                form.addEventListener('submit', function(e){
                    const metodo = gmMetodoSeleccionado();
                    const numero = (document.getElementById('gmNumeroTransaccion')?.value || '').trim();
                    const cuenta = (document.getElementById('gmCuentaBancariaId')?.value || '').trim();
                    const pagosMixtosInput = document.getElementById('gmPagosMixtosJson');
                    const err = document.getElementById('gmCobroError');

                    let mensaje = '';
                    if (pagosMixtosInput) pagosMixtosInput.value = '';

                    if ((metodo === 'TARJETA' || metodo === 'TRANSFERENCIA') && !numero) {
                        mensaje = 'Debes ingresar el número de transacción.';
                    } else if (metodo === 'TRANSFERENCIA' && !cuenta) {
                        mensaje = 'Debes seleccionar una cuenta bancaria.';
                    } else if (metodo === 'MIXTO') {
                        const mixto = gmBuildPagosMixtos();
                        if (!mixto.ok) {
                            mensaje = mixto.error;
                        } else if (pagosMixtosInput) {
                            pagosMixtosInput.value = JSON.stringify(mixto.items);
                        }
                    }

                    if (mensaje) {
                        e.preventDefault();
                        if (err) {
                            err.textContent = mensaje;
                            err.classList.add('is-show');
                        }
                    } else if (err) {
                        err.classList.remove('is-show');
                    }
                });
            }

            gmSyncCobroUi();
        });
    