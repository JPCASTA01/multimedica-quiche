
        (() => {
            const selectEspecialidad = document.getElementById('especialidad');
            const customToggle = document.getElementById('usarEspecialidadCustom');
            const customWrap = document.getElementById('especialidadCustomWrap');
            const customInput = document.getElementById('especialidadCustom');

            if (!selectEspecialidad || !customToggle || !customWrap || !customInput) return;

            const syncEspecialidadMode = () => {
                const customEnabled = customToggle.checked;
                customWrap.style.display = customEnabled ? '' : 'none';
                selectEspecialidad.disabled = customEnabled;
                if (!customEnabled) {
                    customInput.value = customInput.value.trim();
                }
            };

            customToggle.addEventListener('change', syncEspecialidadMode);
            syncEspecialidadMode();
        })();
    