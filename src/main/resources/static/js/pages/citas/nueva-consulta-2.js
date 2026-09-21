
        (function(){
          const form = document.getElementById('formConsulta');

          const radios = document.querySelectorAll('input[name="tipoPaciente"]');
          const wrapRegistrado = document.getElementById('wrapPacienteRegistrado');

          const q = document.getElementById('pacienteQuery');
          const hid = document.getElementById('pacienteId');
          const list = document.getElementById('pacienteList');
          const hint = document.getElementById('pacienteHint');

          const inNombres = document.getElementById('pacienteNombres');
          const inApellidos = document.getElementById('pacienteApellidos');
          const inEdad = document.getElementById('pacienteEdad');
          const inTelefono = document.getElementById('pacienteTelefono');
          const inDpi = document.getElementById('pacienteDpi');
          const inCorreo = document.getElementById('pacienteCorreo');
          const doctorSuplente = document.getElementById('doctorSuplente');
          const doctorEspecialidadFiltro = document.getElementById('doctorEspecialidadFiltro');
          const doctorAsignadoSelect = document.getElementById('doctorAsignadoId');

          const dataEl = document.getElementById('pacientesData');

          let pacientes = [];
          try {
            pacientes = JSON.parse((dataEl && dataEl.textContent) ? dataEl.textContent : "[]");
          } catch(e){
            pacientes = [];
          }

          function norm(s){
            return (s || '')
                    .toString()
                    .normalize('NFD').replace(/[\u0300-\u036f]/g,'')
                    .toLowerCase().trim()
                    .replace(/\s+/g, ' ');
          }

          function buscarPacientes(term){
            const normalized = norm(term);
            if (!normalized) return [];
            const terms = normalized.split(' ').filter(Boolean);

            return pacientes.filter(p => {
              const searchable = norm([
                p.nombres,
                p.apellidos,
                p.nombre,
                p.dpi,
                p.telefono,
                p.correo
              ].filter(Boolean).join(' '));
              return terms.every(token => searchable.includes(token));
            }).slice(0, 50);
          }

          function normRol(s){
            return norm(s).replace(/\s+/g, ' ');
          }

          function normalizarDoctor(value){
            let s = (value || '').toString().trim();
            if (!s) return '';

            s = s.replace(/^\s*(doctor|doctora|dr\.?|dra\.?)\s+/i, '');
            s = s.replace(/\s+/g, ' ').trim();
            if (!s) return '';

            s = s
                    .toLowerCase()
                    .split(' ')
                    .filter(Boolean)
                    .map(part => part.charAt(0).toUpperCase() + part.slice(1))
                    .join(' ');

            return 'Dr. ' + s;
          }

          function currentMode(){
            const selected = Array.from(radios).find(r => r.checked);
            return selected ? selected.value : 'NUEVO';
          }

          function hideList(){
            list.style.display = 'none';
          }

          function clearSelection(){
            hid.value = '';
            if (q) q.value = '';
            hint.textContent = 'Selecciona un paciente de la lista.';
          }

          function limpiarCamposPaciente(){
            inNombres.value = '';
            inApellidos.value = '';
            inEdad.value = '';
            inTelefono.value = '';
            inDpi.value = '';
            inCorreo.value = '';
          }

          function splitNombreCompleto(fullName){
            const raw = (fullName || '').trim();
            if (!raw) return { nombres: '', apellidos: '' };
            const parts = raw.split(/\s+/);
            if (parts.length === 1) return { nombres: parts[0], apellidos: '' };
            const cut = Math.max(1, Math.floor(parts.length / 2));
            return {
              nombres: parts.slice(0, cut).join(' '),
              apellidos: parts.slice(cut).join(' ')
            };
          }

          function llenarCamposPaciente(p){
            if (!p) return;

            const split = splitNombreCompleto(p.nombre || '');
            inNombres.value = p.nombres || split.nombres || '';
            inApellidos.value = p.apellidos || split.apellidos || '';
            inEdad.value = p.edad != null ? p.edad : '';
            inTelefono.value = p.telefono || '';
            inDpi.value = p.dpi || '';
            inCorreo.value = p.correo || '';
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

          function setMode(mode, preserveCurrentValues){
            const isRegistrado = mode === 'REGISTRADO';
            wrapRegistrado.classList.toggle('hidden', !isRegistrado);

            if (!preserveCurrentValues) {
              clearSelection();
              limpiarCamposPaciente();
              hideList();
            }

            if (isRegistrado) {
              hint.textContent = hid.value ? 'Paciente seleccionado.' : 'Selecciona un paciente de la lista.';
            }
          }

          function activarModoRegistradoDesdeDuplicado(){
            const radioRegistrado = Array.from(radios).find(r => r.value === 'REGISTRADO');
            if (!radioRegistrado) return;

            radioRegistrado.checked = true;
            setMode('REGISTRADO', true);

            setTimeout(() => {
              if (q) {
                q.focus();
                q.select?.();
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

          function setupFiltroDoctor(){
            if (!doctorEspecialidadFiltro || !doctorAsignadoSelect) return;

            const doctorOptions = Array.from(doctorAsignadoSelect.options).filter(opt => {
              return String(opt.value || '').trim() !== '';
            });

            const roles = new Map();
            doctorOptions.forEach(opt => {
              const rol = String(opt.dataset.rol || '').trim();
              const key = normRol(rol);
              if (key && !roles.has(key)) {
                roles.set(key, rol);
              }
            });

            doctorEspecialidadFiltro.innerHTML = '<option value="">Todas</option>';
            Array.from(roles.values())
                    .sort((a, b) => a.localeCompare(b, 'es', { sensitivity: 'base' }))
                    .forEach((rol) => {
                      const opt = document.createElement('option');
                      opt.value = rol;
                      opt.textContent = rol;
                      doctorEspecialidadFiltro.appendChild(opt);
                    });

            function applyDoctorFilter(){
              const filtro = normRol(doctorEspecialidadFiltro.value || '');
              let selectedVisible = false;

              doctorOptions.forEach((opt) => {
                const rol = normRol(opt.dataset.rol || '');
                const visible = !filtro || rol === filtro;
                opt.hidden = !visible;
                opt.disabled = !visible;

                if (visible && String(opt.value) === String(doctorAsignadoSelect.value || '')) {
                  selectedVisible = true;
                }
              });

              if (!selectedVisible) {
                doctorAsignadoSelect.value = '';
              }
            }

            doctorEspecialidadFiltro.addEventListener('change', applyDoctorFilter);
            applyDoctorFilter();
          }

          function selectItem(paciente){
            if (!paciente) return;

            hid.value = paciente.id || '';
            q.value = paciente.nombre || '';
            hint.textContent = 'Paciente seleccionado.';
            llenarCamposPaciente(paciente);
            hideList();
          }

          function renderItems(items){
            if (!items.length) {
              list.innerHTML = '<div class="ac-empty">Sin resultados</div>';
              list.style.display = 'block';
              return;
            }

            list.innerHTML = items.map(p => {
              const sub = [
                p.edad != null ? ('Edad: ' + p.edad) : null,
                p.dpi ? ('DPI: ' + p.dpi) : null,
                p.telefono ? ('Tel: ' + p.telefono) : null
              ].filter(Boolean).join(' · ');

              return `
                <div class="ac-item" data-id="${p.id}" data-label="${(p.nombre || '').replace(/"/g, '&quot;')}">
                  <div class="ac-top">${p.nombre || '-'}</div>
                  <div class="ac-sub">${sub || 'Sin datos adicionales'}</div>
                </div>
              `;
            }).join('');

            list.style.display = 'block';

            list.querySelectorAll('.ac-item').forEach(el => {
              el.addEventListener('click', function(){
                const id = String(this.dataset.id || '');
                const paciente = pacientes.find(p => String(p.id) === id);
                selectItem(paciente);
              });
            });
          }

          if (q) {
            q.addEventListener('input', function(){
              if (currentMode() !== 'REGISTRADO') return;

              hid.value = '';
              limpiarCamposPaciente();
              hint.textContent = 'Selecciona un paciente de la lista.';

              const term = norm(this.value);
              if (!term) {
                hideList();
                return;
              }

              renderItems(buscarPacientes(term));
            });

            q.addEventListener('focus', function(){
              if (currentMode() !== 'REGISTRADO') return;

              const term = norm(this.value);
              if (!term) return;

              renderItems(buscarPacientes(term));
            });
          }

          document.addEventListener('click', function(e){
            if (!list.contains(e.target) && e.target !== q) {
              hideList();
            }
          });

          radios.forEach(r => {
            r.addEventListener('change', function(){
              setMode(this.value, false);
            });
          });

          if (form) {
            form.addEventListener('submit', function(ev){
              const modo = currentMode();

              if (modo === 'REGISTRADO' && !hid.value) {
                ev.preventDefault();
                showPacienteInvalido('Selecciona un paciente registrado de la lista antes de guardar.', q);
                if (q) q.focus();
                return;
              }

              if (modo === 'NUEVO' && !inNombres.value.trim()) {
                ev.preventDefault();
                showPacienteInvalido('Debes ingresar los nombres del paciente.', inNombres);
                return;
              }

              if (modo === 'NUEVO' && !inApellidos.value.trim()) {
                ev.preventDefault();
                showPacienteInvalido('Debes ingresar los apellidos del paciente.', inApellidos);
                return;
              }

              if (modo === 'NUEVO' && !String(inEdad.value || '').trim()) {
                ev.preventDefault();
                showPacienteInvalido('Debes ingresar la edad del paciente.', inEdad);
                return;
              }

              if (doctorSuplente) {
                doctorSuplente.value = normalizarDoctor(doctorSuplente.value);
              }
            });
          }

          setMode(currentMode(), true);
          setupFiltroDoctor();
          setupDialogDuplicado();
        })();
      