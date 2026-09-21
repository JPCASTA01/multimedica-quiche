
        (() => {
            const radios = Array.from(document.querySelectorAll('input[name="periodo"]'));
            const m = document.getElementById('panelMensual');
            const r = document.getElementById('panelRangoMeses');

            function syncMode() {
                const selected = radios.find(x => x.checked);
                const mode = selected ? selected.value : 'mensual';
                m.classList.toggle('hidden', mode !== 'mensual');
                r.classList.toggle('hidden', mode !== 'rango_meses');
            }

            function toNum(v) { const n = parseFloat(v); return Number.isFinite(n) && n > 0 ? n : 0; }
            function updateRowTotal(row) {
                const salarioMensual = toNum(row.getAttribute('data-sueldo'));
                const montoTurno = toNum(row.getAttribute('data-turno'));
                const targetId = row.getAttribute('data-total-target');
                const target = targetId ? document.getElementById(targetId) : null;
                if (!target) return;
                const bono = toNum(row.querySelector('input[name^="bono_"]')?.value);
                const horasExtra = toNum(row.querySelector('input[name^="horasExtra_"]')?.value);
                const descuentos = toNum(row.querySelector('input[name^="descuentos_"]')?.value);
                const turnos = Math.max(0, parseInt(row.querySelector('input[name^="turnos_"]')?.value || '0', 10) || 0);
                let total = salarioMensual + (montoTurno * turnos) + bono + horasExtra - descuentos;
                if (total < 0) total = 0;
                target.textContent = total.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
            }
            function bindPreview() {
                const rows = Array.from(document.querySelectorAll('#nominaPreviewTable tbody tr[data-total-target]'));
                rows.forEach(row => {
                    row.querySelectorAll('input').forEach(inp => inp.addEventListener('input', () => updateRowTotal(row)));
                    updateRowTotal(row);
                });
            }

            radios.forEach(radio => radio.addEventListener('change', syncMode));
            syncMode();
            bindPreview();
        })();
    