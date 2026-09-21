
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
            radios.forEach(radio => radio.addEventListener('change', syncMode));
            syncMode();
        })();
    