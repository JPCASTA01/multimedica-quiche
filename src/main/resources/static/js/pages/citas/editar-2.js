
        (function(){
          const form = document.getElementById('formEdit');

          const radios = document.querySelectorAll('input[name="tipoPaciente"]');
          const wrapRegistrado = document.getElementById('wrapPacienteRegistrado');

          const q = document.getElementById('pacienteQuery');
          const hid = document.getElementById('pacienteId');
          const list = document.getElementById('pacienteList');
          const hint = document.getElementById('pacienteHint');

          const inNombre = document.getElementById('pacienteNombre');
          const inEdad = document.getElementById('pacienteEdad');
          const inTelefono = document.getElementById('pacienteTelefono');
          const inDpi = document.getElementById('pacienteDpi');
          const inCorreo = document.getElementById('pacienteCorreo');
          const inDoctorSuplente = document.getElementById('doctorSuplente');

          const initialId = hid.value || '';
          const initialLabel = q.value || '';
          const initialNombre = inNombre.value || '';
          const initialEdad = inEdad.value || '';
          const initialTelefono = inTelefono.value || '';
          const initialDpi = inDpi.value || '';
          const initialCorreo = inCorreo.value || '';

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
                    .toLowerCase().trim();
          }

          function normalizarDoctor(value){
            let s = (value || '').toString().trim();
            if (!s) return '';

            s = s.replace(/^(doctor|doctora|dr\.?|dra\.?)\s+/i, '');
            s = s.replace(/\s+/g, ' ').trim();

            if (!s) return '';

            s = s
                    .toLowerCase()
                    .split(' ')
                    .filter(Boolean)
                    .map(p => p.charAt(0).toUpperCase() + p.slice(1))
                    .join(' ');

            return 'Dr. ' + s;
          }

          function currentMode(){
            const selected = Array.from(radios).find(r => r.checked);
            return selected ? selected.value : 'REGISTRADO';
          }

          function hideList(){
            list.style.display = 'none';
          }

          function clearSelection(){
            hid.value = '';
            q.value = '';
            hint.textContent = 'Selecciona un paciente de la lista.';
          }

          function limpiarCamposPaciente(){
            inNombre.value = '';
            inEdad.value = '';
            inTelefono.value = '';
            inDpi.value = '';
            inCorreo.value = '';
          }

          function restaurarInicialRegistrado(){
            hid.value = initialId;
            q.value = initialLabel;
            inNombre.value = initialNombre;
            inEdad.value = initialEdad;
            inTelefono.value = initialTelefono;
            inDpi.value = initialDpi;
            inCorreo.value = initialCorreo;
            hint.textContent = hid.value ? 'Paciente seleccionado.' : 'Selecciona un paciente de la lista.';
          }

          function setMode(mode){
            const isRegistrado = mode === 'REGISTRADO';
            wrapRegistrado.classList.toggle('hidden', !isRegistrado);
            hideList();

            if (isRegistrado) {
              if (!hid.value && initialId) {
                restaurarInicialRegistrado();
              } else if (hid.value) {
                hint.textContent = 'Paciente seleccionado.';
              } else {
                hint.textContent = 'Selecciona un paciente de la lista.';
              }
            } else {
              clearSelection();
            }
          }

          function selectItem(id, label){
            hid.value = id;
            q.value = label;
            hint.textContent = 'Paciente seleccionado.';
            hideList();
          }

          function showList(items){
            if(!items || items.length === 0){
              list.innerHTML = '<div class="ac-empty">No hay resultados.</div>';
              list.style.display = 'block';
              return;
            }

            list.innerHTML = items.map(it => {
              const sub = `Edad: ${it.edad ?? '-'} · DPI: ${it.dpi ?? '-'} · Tel: ${it.telefono ?? '-'}`;
              const safeLabel = (it.nombre || '').replaceAll('"','&quot;');
              return `
                <div class="ac-item" data-id="${it.id}" data-label="${safeLabel}">
                  <div class="ac-top">${it.nombre || ''}</div>
                  <div class="ac-sub">${sub}</div>
                </div>
              `;
            }).join('');

            list.style.display = 'block';
          }

          async function fetchPacienteJson(id){
            const res = await fetch('/pacientes/' + encodeURIComponent(id) + '/json', {
              headers: { 'Accept': 'application/json' }
            });

            if (!res.ok) return null;

            const ct = (res.headers.get('content-type') || '').toLowerCase();
            if (!ct.includes('application/json')) return null;

            return await res.json();
          }

          list.addEventListener('click', async function(ev){
            const item = ev.target.closest('.ac-item');
            if(!item) return;

            const id = item.getAttribute('data-id');
            const label = item.getAttribute('data-label');

            selectItem(id, label);

            try {
              const p = await fetchPacienteJson(id);
              if (!p) return;

              const fullName = ((p.nombres || '') + ' ' + (p.apellidos || '')).trim();
              inNombre.value = fullName;
              inEdad.value = (p.edad != null ? p.edad : '');
              inTelefono.value = (p.telefono || '');
              inDpi.value = (p.dpi || '');
              inCorreo.value = (p.email || '');
            } catch (e) {}
          });

          q.addEventListener('input', function(){
            const term = norm(q.value);

            hid.value = '';
            hint.textContent = 'Selecciona un paciente de la lista.';

            if(term.length < 2){
              hideList();
              return;
            }

            const filtered = pacientes
                    .filter(p => norm(p.nombre).includes(term) || norm(p.dpi).includes(term))
                    .slice(0, 12);

            showList(filtered);
          });

          document.addEventListener('click', function(ev){
            if(!ev.target.closest('.ac-wrap')) hideList();
          });

          q.addEventListener('keydown', function(ev){
            if(ev.key === 'Escape') hideList();
          });

          radios.forEach(r => {
            r.addEventListener('change', function(){
              if (r.value === 'NUEVO') {
                limpiarCamposPaciente();
              }
              setMode(r.value);
            });
          });

          setMode(currentMode());

          form.addEventListener('submit', function(ev){
            const mode = currentMode();

            if (mode === 'REGISTRADO') {
              if (!hid.value) {
                ev.preventDefault();
                alert('Selecciona un paciente registrado de la lista antes de guardar.');
                q.focus();
                return;
              }
            } else {
              if (!inNombre.value.trim()) {
                ev.preventDefault();
                alert('Debes ingresar al menos el nombre del paciente.');
                inNombre.focus();
                return;
              }
            }
            const doctorSuplenteNormalizado = normalizarDoctor(inDoctorSuplente.value);
            inDoctorSuplente.value = doctorSuplenteNormalizado || '';
          });

          const dlg = document.getElementById('dlgErrorPaciente');
          if (dlg) {
            try { dlg.showModal(); } catch(e) {}
          }
        })();
      