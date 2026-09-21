
        (function(){
            const switchEl = document.getElementById('asignarHabitacionSwitch');
            const selectEl = document.getElementById('habitacionSelect');
            const boxEl = document.getElementById('habitacionBox');
            const hint = document.getElementById('habitacionHint');

            const radios = Array.from(document.querySelectorAll('input[name="tipoPaciente"]'));
            const panelRegistrado = document.getElementById('panelPacienteRegistrado');

            const pacienteSearch = document.getElementById('pacienteSearch');
            const pacienteSuggestList = document.getElementById('pacienteSuggestList');
            const pacienteId = document.getElementById('pacienteId');
            const selectedPacienteBox = document.getElementById('selectedPacienteBox');
            const selectedPacienteText = document.getElementById('selectedPacienteText');

            const nombresManual = document.getElementById('pacienteNombresManual');
            const apellidosManual = document.getElementById('pacienteApellidosManual');
            const edadManual = document.getElementById('pacienteEdadManual');
            const telefonoManual = document.getElementById('pacienteTelefonoManual');
            const dpiManual = document.getElementById('pacienteDpiManual');
            const correoManual = document.getElementById('pacienteCorreoManual');
            const cirujanoEspecialidadFiltro = document.getElementById('cirujanoEspecialidadFiltro');
            const cirujanoDoctorSelect = document.getElementById('cirujanoDoctorId');
            const form = document.querySelector('.cardx form');

            const dataEl = document.getElementById('pacientesData');

            let pacientes = [];
            try {
                pacientes = JSON.parse((dataEl && dataEl.textContent) ? dataEl.textContent : "[]");
            } catch(e){
                pacientes = [];
            }

            function tipoPacienteActual(){
                const checked = radios.find(r => r.checked);
                return checked ? checked.value : 'NUEVO';
            }

            function renderRoomHint(){
                const enabled = !!switchEl.checked;
                const opt = selectEl.options[selectEl.selectedIndex];
                const estado = opt ? (opt.getAttribute('data-estado') || '') : '';
                const paciente = opt ? (opt.getAttribute('data-paciente') || '') : '';
                const disponible = opt ? (opt.getAttribute('data-disponible') || '') : '';

                const badge = hint.querySelector('.badge');
                const text = hint.querySelector('span:last-child');

                if(!enabled){
                    selectEl.disabled = true;
                    selectEl.required = false;
                    boxEl.classList.add('is-disabled');
                    boxEl.classList.remove('is-enabled');

                    badge.className = 'badge badge-off';
                    badge.textContent = 'Asignación opcional';
                    text.textContent = 'Enciende el switch para habilitar la habitación.';
                    return;
                }

                selectEl.disabled = false;
                selectEl.required = true;
                boxEl.classList.remove('is-disabled');
                boxEl.classList.add('is-enabled');

                if(!selectEl.value){
                    badge.className = 'badge badge-off';
                    badge.textContent = 'Selecciona una habitación';
                    text.textContent = 'La habitación es obligatoria mientras el switch esté encendido.';
                    return;
                }

                if(disponible === 'true' || estado === 'DISPONIBLE'){
                    badge.className = 'badge badge-ok';
                    badge.textContent = 'Sin Paciente';
                    text.textContent = 'Habitación libre en este momento';
                    return;
                }

                if(estado === 'OCUPADA'){
                    badge.className = 'badge badge-warn';
                    badge.textContent = 'Ocupada';
                    text.textContent = paciente ? ('Ocupada por: ' + paciente) : 'Habitación ocupada';
                    return;
                }

                badge.className = 'badge badge-off';
                badge.textContent = estado || 'Estado';
                text.textContent = paciente ? ('Paciente relacionado: ' + paciente) : 'Sin datos adicionales';
            }

            function renderTipoPaciente(){
                const tipo = tipoPacienteActual();
                const esRegistrado = tipo === 'REGISTRADO';

                if(panelRegistrado) panelRegistrado.hidden = !esRegistrado;

                if(nombresManual) nombresManual.required = true;
                if(apellidosManual) apellidosManual.required = true;

                if(!esRegistrado){
                    pacienteId.value = '';
                    if(selectedPacienteBox){
                        selectedPacienteBox.style.display = 'none';
                    }
                    closeSuggest();
                }
            }

            function closeSuggest(){
                if(pacienteSuggestList){
                    pacienteSuggestList.classList.remove('is-open');
                    pacienteSuggestList.innerHTML = '';
                }
            }

            function renderSelectedPaciente(p){
                if(!selectedPacienteBox || !selectedPacienteText) return;

                if(!p){
                    selectedPacienteBox.style.display = 'none';
                    selectedPacienteText.textContent = '';
                    return;
                }

                selectedPacienteBox.style.display = 'block';
                selectedPacienteText.innerHTML =
                    '<b>' + (p.nombre || 'Paciente') + '</b>' +
                    ' · Edad: ' + (p.edad ?? '-') +
                    ' · DPI: ' + (p.dpi || '-') +
                    ' · Tel: ' + (p.telefono || '-');
            }

            function selectPaciente(p){
                pacienteId.value = p.id || '';
                pacienteSearch.value = p.nombre || '';

                if(nombresManual) nombresManual.value = p.nombres || '';
                if(apellidosManual) apellidosManual.value = p.apellidos || '';
                if(edadManual) edadManual.value = (p.edad ?? '');
                if(telefonoManual) telefonoManual.value = p.telefono || '';
                if(dpiManual) dpiManual.value = p.dpi || '';
                if(correoManual) correoManual.value = p.correo || '';

                renderSelectedPaciente(p);
                closeSuggest();
            }

            function buscarPacientes(query){
                const q = normText(query);
                if(q.length < 2) return [];
                const terms = q.split(' ').filter(Boolean);

                return pacientes.filter(p => {
                    const searchable = normText([
                        p.nombres,
                        p.apellidos,
                        p.nombre,
                        p.dpi,
                        p.telefono,
                        p.correo
                    ].filter(Boolean).join(' '));
                    return terms.every(term => searchable.includes(term));
                }).slice(0, 50);
            }

            function renderSuggest(items){
                if(!pacienteSuggestList) return;

                if(!items.length){
                    closeSuggest();
                    return;
                }

                pacienteSuggestList.innerHTML = '';
                items.forEach(p => {
                    const row = document.createElement('div');
                    row.className = 'suggest-item';
                    row.innerHTML =
                        '<div class="suggest-name">' + (p.nombre || 'Paciente') + '</div>' +
                        '<div class="suggest-meta">Edad: ' + (p.edad ?? '-') +
                        ' · DPI: ' + (p.dpi || '-') +
                        ' · Tel: ' + (p.telefono || '-') + '</div>';

                    row.addEventListener('click', function(){
                        selectPaciente(p);
                    });

                    pacienteSuggestList.appendChild(row);
                });

                pacienteSuggestList.classList.add('is-open');
            }

            function normText(value){
                return String(value || '')
                    .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
                    .toLowerCase()
                    .trim()
                    .replace(/\s+/g, ' ');
            }

            function setupFiltroCirujano(){
                if (!cirujanoEspecialidadFiltro || !cirujanoDoctorSelect) return;

                const doctorOptions = Array.from(cirujanoDoctorSelect.options).filter(opt => {
                    return String(opt.value || '').trim() !== '';
                });

                const roles = new Map();
                doctorOptions.forEach((opt) => {
                    const rol = String(opt.dataset.rol || '').trim();
                    const key = normText(rol);
                    if (key && !roles.has(key)) {
                        roles.set(key, rol);
                    }
                });

                cirujanoEspecialidadFiltro.innerHTML = '<option value="">Todas</option>';
                Array.from(roles.values())
                    .sort((a, b) => a.localeCompare(b, 'es', { sensitivity: 'base' }))
                    .forEach((rol) => {
                        const opt = document.createElement('option');
                        opt.value = rol;
                        opt.textContent = rol;
                        cirujanoEspecialidadFiltro.appendChild(opt);
                    });

                function applyFilter(){
                    const filtro = normText(cirujanoEspecialidadFiltro.value || '');
                    let selectedVisible = false;

                    doctorOptions.forEach((opt) => {
                        const rol = normText(opt.dataset.rol || '');
                        const visible = !filtro || rol === filtro;
                        opt.hidden = !visible;
                        opt.disabled = !visible;

                        if (visible && String(opt.value) === String(cirujanoDoctorSelect.value || '')) {
                            selectedVisible = true;
                        }
                    });

                    if (!selectedVisible) {
                        cirujanoDoctorSelect.value = '';
                    }
                }

                cirujanoEspecialidadFiltro.addEventListener('change', applyFilter);
                applyFilter();
            }

            if(switchEl && selectEl && boxEl && hint){
                switchEl.addEventListener('change', renderRoomHint);
                selectEl.addEventListener('change', renderRoomHint);
                renderRoomHint();
            }

            radios.forEach(r => r.addEventListener('change', renderTipoPaciente));
            renderTipoPaciente();

            if(pacienteSearch){
                pacienteSearch.addEventListener('input', function(){
                    pacienteId.value = '';
                    renderSelectedPaciente(null);
                    renderSuggest(buscarPacientes(this.value));
                });

                pacienteSearch.addEventListener('focus', function(){
                    renderSuggest(buscarPacientes(this.value));
                });
            }

            document.addEventListener('click', function(e){
                if(!e.target.closest('.suggest-box')){
                    closeSuggest();
                }
            });

            if(pacienteId && pacienteId.value){
                renderSelectedPaciente({
                    id: pacienteId.value,
                    nombre: nombreManual ? nombreManual.value : '',
                    edad: edadManual && edadManual.value ? Number(edadManual.value) : null,
                    telefono: telefonoManual ? telefonoManual.value : '',
                    dpi: dpiManual ? dpiManual.value : '',
                    correo: correoManual ? correoManual.value : ''
                });
            }

            function activarModoRegistradoDesdeDuplicado(){
                const radioRegistrado = radios.find(r => r.value === 'REGISTRADO');
                if (!radioRegistrado) return;

                radioRegistrado.checked = true;
                renderTipoPaciente();

                setTimeout(() => {
                    if (pacienteSearch) {
                        pacienteSearch.focus();
                        pacienteSearch.select?.();
                    }
                }, 60);
            }

            function setupDialogDuplicado(){
                const dlg = document.getElementById('dlgErrorPaciente');
                const ok = document.getElementById('dlgErrorPacienteOk');

                if (!dlg || typeof dlg.showModal !== 'function') return;

                const closeAndSwitch = () => {
                    if (dlg.open) dlg.close();
                    activarModoRegistradoDesdeDuplicado();
                };

                if (!dlg.open) {
                    dlg.showModal();
                }

                if (ok) {
                    ok.addEventListener('click', closeAndSwitch);
                }

                dlg.addEventListener('cancel', function(ev){
                    ev.preventDefault();
                    closeAndSwitch();
                });

                dlg.addEventListener('click', function(ev){
                    if (ev.target === dlg) {
                        closeAndSwitch();
                    }
                });
            }

            function showPacienteInvalido(message, focusEl){
                const dlg = document.getElementById('dlgPacienteInvalido');
                const txt = document.getElementById('dlgPacienteInvalidoText');
                const ok = document.getElementById('dlgPacienteInvalidoOk');

                if (txt) txt.textContent = message || 'Completa los datos del paciente para continuar.';

                if (!dlg || typeof dlg.showModal !== 'function') {
                    alert(message || 'Completa los datos del paciente para continuar.');
                    if (focusEl) focusEl.focus();
                    return;
                }

                const close = () => {
                    if (dlg.open) dlg.close();
                    if (focusEl) focusEl.focus();
                };

                if (ok && !ok.dataset.bound) {
                    ok.addEventListener('click', close);
                    ok.dataset.bound = '1';
                }

                if (!dlg.open) dlg.showModal();
            }

            if (form) {
                form.addEventListener('submit', function(ev){
                    const tipo = tipoPacienteActual();

                    if (tipo === 'REGISTRADO' && !String(pacienteId?.value || '').trim()) {
                        ev.preventDefault();
                        showPacienteInvalido('Selecciona un paciente registrado antes de guardar.', pacienteSearch);
                        return;
                    }

                    if (tipo === 'NUEVO' && !String(nombresManual?.value || '').trim()) {
                        ev.preventDefault();
                        showPacienteInvalido('Debes ingresar los nombres del paciente.', nombresManual);
                        return;
                    }

                    if (tipo === 'NUEVO' && !String(apellidosManual?.value || '').trim()) {
                        ev.preventDefault();
                        showPacienteInvalido('Debes ingresar los apellidos del paciente.', apellidosManual);
                        return;
                    }

                    if (tipo === 'NUEVO' && !String(edadManual?.value || '').trim()) {
                        ev.preventDefault();
                        showPacienteInvalido('Debes ingresar la edad del paciente.', edadManual);
                    }
                });
            }

            setupFiltroCirujano();
            setupDialogDuplicado();
        })();
    