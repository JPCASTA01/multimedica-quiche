
        let _pendingForm = null;
        let _previewOpen = false;

        function openConfirm(form, message){
            _pendingForm = form;
            document.getElementById('md-message').textContent = message || 'Seguro que deseas eliminar este registro?';
            document.getElementById('md-confirm').classList.add('show');
            document.getElementById('md-confirm').setAttribute('aria-hidden', 'false');
            return false;
        }
        function closeConfirm(){
            _pendingForm = null;
            document.getElementById('md-confirm').classList.remove('show');
            document.getElementById('md-confirm').setAttribute('aria-hidden', 'true');
        }
        function confirmSubmit(){ if(_pendingForm) _pendingForm.submit(); }
        function closeAdminOnly(){
            document.getElementById('md-admin-only').classList.remove('show');
            document.getElementById('md-admin-only').setAttribute('aria-hidden', 'true');
        }
        function closePreview(){
            _previewOpen = false;
            const m = document.getElementById('md-preview');
            m.classList.remove('show');
            m.setAttribute('aria-hidden', 'true');
        }
        function fmtDateTime(value){
            if(!value) return '-';
            const d = new Date(value);
            if(Number.isNaN(d.getTime())) return '-';
            return d.toLocaleString('es-GT', { day:'2-digit', month:'2-digit', year:'numeric', hour:'2-digit', minute:'2-digit' });
        }
        async function openPreview(id, fallbackName){
            try {
                const res = await fetch(`/pacientes/${id}/dashboard-resumen`, { headers: { 'Accept': 'application/json' }});
                if(!res.ok) throw new Error('No se pudo cargar resumen');
                const data = await res.json();

                document.getElementById('md-preview-title').textContent = data.nombreCompleto || fallbackName || 'Vista previa';
                document.getElementById('pvUltimaAtencion').textContent = fmtDateTime(data.ultimaAtencionFecha);
                document.getElementById('pvProximaCita').textContent = fmtDateTime(data.proximaCitaFecha);
                document.getElementById('pvAtenciones').textContent = String(data.totalAtenciones || 0);
                document.getElementById('pvRecetas').textContent = String(data.totalRecetas || 0);
                document.getElementById('pvAlergias').textContent = data.alergias || '-';
                document.getElementById('pvDiagnostico').textContent = data.impresionClinica || '-';
                document.getElementById('pvMotivo').textContent = data.motivoConsulta || '-';

                const ficha = document.getElementById('pvFicha');
                const edadTexto = data.edad == null ? '-' : `${data.edad} años`;
                ficha.innerHTML = `
                    <span>DPI: ${data.dpi || '-'}</span>
                    <span class="sep">|</span>
                    <span>Telefono: ${data.telefono || '-'}</span>
                    <span class="sep">|</span>
                    <span>Email: ${data.email || '-'}</span>
                    <span class="sep">|</span>
                    <span>Edad: ${edadTexto}</span>
                `;

                document.getElementById('pvBtnInfo').href = `/pacientes/${id}/info`;
                document.getElementById('pvBtnAtencion').href = `/pacientes/${id}/atencion`;
                document.getElementById('pvBtnHistorial').href = `/pacientes/${id}/historial`;
                document.getElementById('pvBtnReceta').href = `/pacientes/${id}/recetas/nueva`;

                const m = document.getElementById('md-preview');
                _previewOpen = true;
                m.classList.add('show');
                m.setAttribute('aria-hidden', 'false');
            } catch (err) {
                console.error(err);
            }
        }

        document.addEventListener('click', (e) => {
            const previewBtn = e.target.closest('.js-preview');
            if (previewBtn){
                const id = previewBtn.dataset.id;
                const name = previewBtn.dataset.name || '';
                openPreview(id, name);
                return;
            }
            if (e.target.matches('[data-close-preview="1"]')) closePreview();
        });

        document.querySelectorAll('.js-admin-only-delete').forEach((btn) => {
            btn.addEventListener('click', () => {
                const modal = document.getElementById('md-admin-only');
                modal.classList.add('show');
                modal.setAttribute('aria-hidden', 'false');
            });
        });

        document.addEventListener('keydown', (e) => {
            if (e.key !== 'Escape') return;
            if (_previewOpen) { closePreview(); return; }
            const c = document.getElementById('md-confirm');
            if (c && c.classList.contains('show')) closeConfirm();
            const a = document.getElementById('md-admin-only');
            if (a && a.classList.contains('show')) closeAdminOnly();
        });
    