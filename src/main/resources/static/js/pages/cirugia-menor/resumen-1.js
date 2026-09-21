const mdConfig_cirugia_menor_resumen_1 = JSON.parse(document.getElementById('md-config-cirugia-menor-resumen-1').textContent);

        const EM_CSRF_HEADER = mdConfig_cirugia_menor_resumen_1.v0;
        const EM_CSRF_TOKEN  = mdConfig_cirugia_menor_resumen_1.v1;
        const EM_TOTAL_CUENTA = Number(mdConfig_cirugia_menor_resumen_1.v2);

        const emCobroState = {
            cuentas: [],
            selectedCuentaId: null,
            cuentaModo: 'crear',
            cuentaEditId: null
        };

        function emShowMessage(title, body){
            document.getElementById('emMsgTitle').textContent = title || 'Mensaje';
            document.getElementById('emMsgBody').textContent = body || '';
            document.getElementById('emMsgModal').classList.add('is-open');
        }

        function emCloseMsgModal(){
            document.getElementById('emMsgModal').classList.remove('is-open');
        }

        function emOpenCobroModal(){
            const modal = document.getElementById('emCobroModal');
            if (!modal) return;
            modal.classList.add('is-open');
            emSyncCobroUi();
            emTryLoadCuentas();
        }

        function emCloseCobroModal(){
            const modal = document.getElementById('emCobroModal');
            if (!modal) return;
            modal.classList.remove('is-open');
            const err = document.getElementById('emCobroError');
            if (err) err.classList.remove('is-show');
        }

        function emOpenCuentaModal(modo){
            emCobroState.cuentaModo = modo || 'crear';
            emCobroState.cuentaEditId = null;

            const err = document.getElementById('emCuentaError');
            if (err) err.classList.remove('is-show');

            document.getElementById('emCuentaBanco').value = '';
            document.getElementById('emCuentaTipo').value = '';
            document.getElementById('emCuentaNombre').value = '';
            document.getElementById('emCuentaNumero').value = '';
            document.getElementById('emCuentaPin').value = '';

            if (modo === 'editar') {
                if (!emCobroState.selectedCuentaId) {
                    emShowMessage('Editar cuenta', 'Primero selecciona una cuenta bancaria.');
                    return;
                }

                const cuenta = emCobroState.cuentas.find(c => Number(c.id) === Number(emCobroState.selectedCuentaId));
                if (!cuenta) {
                    emShowMessage('Editar cuenta', 'No se encontró la cuenta seleccionada.');
                    return;
                }

                emCobroState.cuentaEditId = Number(cuenta.id);

                document.getElementById('emCuentaModalTitle').textContent = 'Editar cuenta bancaria';
                document.getElementById('emCuentaGuardarBtn').textContent = 'Guardar cambios';

                document.getElementById('emCuentaBanco').value = cuenta.banco || '';
                document.getElementById('emCuentaTipo').value = cuenta.tipo || '';
                document.getElementById('emCuentaNombre').value = cuenta.nombre || '';
                document.getElementById('emCuentaNumero').value = cuenta.numeroCuenta || '';
            } else {
                document.getElementById('emCuentaModalTitle').textContent = 'Agregar cuenta bancaria';
                document.getElementById('emCuentaGuardarBtn').textContent = 'Guardar';
            }

            document.getElementById('emCuentaModal').classList.add('is-open');
        }

        function emCloseCuentaModal(){
            document.getElementById('emCuentaModal').classList.remove('is-open');
        }

        function emMetodoSeleccionado(){
            return document.querySelector('input[name="metodoPago"]:checked')?.value || 'EFECTIVO';
        }

        function emReadMonto(inputId){
            const raw = (document.getElementById(inputId)?.value || '').trim();
            if (!raw) return 0;
            const n = Number(raw);
            return Number.isFinite(n) ? n : NaN;
        }

        function emBuildPagosMixtos(){
            const efectivo = emReadMonto('emMixtoEfectivo');
            const tarjeta = emReadMonto('emMixtoTarjeta');
            const transferencia = emReadMonto('emMixtoTransferencia');
            const cuenta = (document.getElementById('emCuentaBancariaId')?.value || '').trim();
            const txTarjeta = (document.getElementById('emMixtoTxTarjeta')?.value || '').trim();
            const txTransferencia = (document.getElementById('emMixtoTxTransferencia')?.value || '').trim();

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
            const totalCuenta = Number((EM_TOTAL_CUENTA || 0).toFixed(2));
            if (Math.abs(totalMixto - totalCuenta) > 0.009) {
                return { ok: false, error: 'La suma del pago mixto debe coincidir con el total de la cuenta.' };
            }

            return { ok: true, items };
        }

        function emSyncCobroUi(){
            const metodo = emMetodoSeleccionado();
            const txBox = document.getElementById('emTxBox');
            const trBox = document.getElementById('emTransferenciaBox');
            const mixtoBox = document.getElementById('emMixtoBox');
            const numero = document.getElementById('emNumeroTransaccion');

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

        function emRenderCuentas(){
            const body = document.getElementById('emCuentasBody');
            const hidden = document.getElementById('emCuentaBancariaId');
            if (!body || !hidden) return;

            body.innerHTML = '';

            if (!emCobroState.cuentas || emCobroState.cuentas.length === 0) {
                body.innerHTML = '<tr><td colspan="6" class="em-muted">No hay cuentas activas. Agrega una cuenta.</td></tr>';
                hidden.value = '';
                return;
            }

            emCobroState.cuentas.forEach(c => {
                const selected = Number(emCobroState.selectedCuentaId) === Number(c.id);

                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td>${c.id ?? ''}</td>
                    <td><b>${c.banco ?? '—'}</b></td>
                    <td>${c.tipo ?? '—'}</td>
                    <td>${c.nombre ?? '—'}</td>
                    <td><b>${c.numeroCuenta ?? '—'}</b></td>
                    <td class="em-right">
                        <div class="em-actions-row">
                            <button type="button" class="em-select ${selected ? 'is-on' : ''}" title="Seleccionar">
                                <svg viewBox="0 0 20 20" aria-hidden="true">
                                    <path d="M7.6 14.2 3.7 10.3l1.4-1.4 2.5 2.5 7.2-7.2 1.4 1.4z"></path>
                                </svg>
                            </button>
                        </div>
                    </td>
                `;

                tr.querySelector('.em-select').addEventListener('click', () => {
                    emCobroState.selectedCuentaId = Number(c.id);
                    hidden.value = String(c.id);
                    emRenderCuentas();
                });

                body.appendChild(tr);
            });

            hidden.value = emCobroState.selectedCuentaId ? String(emCobroState.selectedCuentaId) : '';
        }

        async function emTryLoadCuentas(){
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
                emCobroState.cuentas = Array.isArray(data) ? data : [];

                if (emCobroState.selectedCuentaId) {
                    const exists = emCobroState.cuentas.some(c => Number(c.id) === Number(emCobroState.selectedCuentaId));
                    if (!exists) {
                        emCobroState.selectedCuentaId = null;
                    }
                }

                emRenderCuentas();
            } catch(e){
                emCobroState.cuentas = [];
                emRenderCuentas();
            }
        }

        async function emGuardarCuenta(){
            const banco = (document.getElementById('emCuentaBanco').value || '').trim();
            const tipo = (document.getElementById('emCuentaTipo').value || '').trim();
            const nombre = (document.getElementById('emCuentaNombre').value || '').trim();
            const numeroCuenta = (document.getElementById('emCuentaNumero').value || '').trim();
            const pin = (document.getElementById('emCuentaPin').value || '').trim();

            const err = document.getElementById('emCuentaError');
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

                if (emCobroState.cuentaModo === 'editar' && emCobroState.cuentaEditId) {
                    url = '/farmacia/transferencia/cuentas/' + emCobroState.cuentaEditId;
                    method = 'PUT';
                }

                const res = await fetch(url, {
                    method,
                    headers: {
                        'Content-Type': 'application/json',
                        [EM_CSRF_HEADER]: EM_CSRF_TOKEN
                    },
                    body: JSON.stringify(payload)
                });

                const text = await res.text();
                let data = {};
                try { data = text ? JSON.parse(text) : {}; } catch (_) {}

                if (!res.ok) {
                    throw new Error(data.message || text || 'No se pudo guardar la cuenta.');
                }

                emCloseCuentaModal();
                await emTryLoadCuentas();

                if (emCobroState.cuentaModo === 'editar' && emCobroState.cuentaEditId) {
                    emCobroState.selectedCuentaId = emCobroState.cuentaEditId;
                    document.getElementById('emCuentaBancariaId').value = String(emCobroState.cuentaEditId);
                } else if (data.id) {
                    emCobroState.selectedCuentaId = Number(data.id);
                    document.getElementById('emCuentaBancariaId').value = String(data.id);
                }

                emRenderCuentas();
                emShowMessage('Cuenta bancaria', emCobroState.cuentaModo === 'editar'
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
                radio.addEventListener('change', emSyncCobroUi);
            });

            const form = document.getElementById('emCobroForm');
            if (form) {
                form.addEventListener('submit', function(e){
                    const metodo = emMetodoSeleccionado();
                    const numero = (document.getElementById('emNumeroTransaccion')?.value || '').trim();
                    const cuenta = (document.getElementById('emCuentaBancariaId')?.value || '').trim();
                    const pagosMixtosInput = document.getElementById('emPagosMixtosJson');
                    const err = document.getElementById('emCobroError');

                    let mensaje = '';
                    if (pagosMixtosInput) pagosMixtosInput.value = '';

                    if ((metodo === 'TARJETA' || metodo === 'TRANSFERENCIA') && !numero) {
                        mensaje = 'Debes ingresar el número de transacción.';
                    } else if (metodo === 'TRANSFERENCIA' && !cuenta) {
                        mensaje = 'Debes seleccionar una cuenta bancaria.';
                    } else if (metodo === 'MIXTO') {
                        const mixto = emBuildPagosMixtos();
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

            emSyncCobroUi();
        });
    