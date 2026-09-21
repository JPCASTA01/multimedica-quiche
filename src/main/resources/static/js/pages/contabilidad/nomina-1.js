
        (() => {
            const radios = Array.from(document.querySelectorAll('input[name="periodo"]'));
            const wrap = document.getElementById('noDateWrap');
            const hastaWrap = document.getElementById('noHastaWrap');
            const desdeInput = document.getElementById('noDesde');
            const hastaInput = document.getElementById('noHasta');

            function syncPeriodo() {
                const selected = radios.find(r => r.checked);
                const periodo = selected ? selected.value : 'dia';
                const isDia = periodo === 'dia';

                if (wrap) {
                    if (isDia) wrap.classList.add('is-day');
                    else wrap.classList.remove('is-day');
                }
                if (hastaWrap) {
                    hastaWrap.style.display = isDia ? 'none' : '';
                }
                if (isDia && desdeInput && hastaInput) {
                    hastaInput.value = desdeInput.value || '';
                }
            }

            function toNum(value) {
                const n = parseFloat(value);
                return Number.isFinite(n) && n > 0 ? n : 0;
            }

            function updateRowTotal(row) {
                const salarioMensual = toNum(row.getAttribute('data-sueldo'));
                const montoTurno = toNum(row.getAttribute('data-turno'));
                const targetId = row.getAttribute('data-total-target');
                const target = targetId ? document.getElementById(targetId) : null;
                if (!target) return;

                const bonoInput = row.querySelector('input[name^="bono_"]');
                const hxInput = row.querySelector('input[name^="horasExtra_"]');
                const descInput = row.querySelector('input[name^="descuentos_"]');
                const turnosInput = row.querySelector('input[name^="turnos_"]');

                const bono = toNum(bonoInput ? bonoInput.value : 0);
                const horasExtra = toNum(hxInput ? hxInput.value : 0);
                const descuentos = toNum(descInput ? descInput.value : 0);
                const turnos = Math.max(0, parseInt(turnosInput ? turnosInput.value : '0', 10) || 0);

                const sueldoBase = salarioMensual + (montoTurno * turnos);
                let total = sueldoBase + bono + horasExtra - descuentos;
                if (total < 0) total = 0;

                target.textContent = total.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
            }

            function bindPreview() {
                const rows = Array.from(document.querySelectorAll('#nominaPreviewTable tbody tr[data-total-target]'));
                rows.forEach(row => {
                    const inputs = row.querySelectorAll('input');
                    inputs.forEach(inp => inp.addEventListener('input', () => updateRowTotal(row)));
                    updateRowTotal(row);
                });
            }

            radios.forEach(r => r.addEventListener('change', syncPeriodo));
            syncPeriodo();
            bindPreview();
        })();
    