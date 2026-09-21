
                (function () {
                    const dlg = document.getElementById('dlgDelete');
                    const dlgAdmin = document.getElementById('dlgAdminOnly');
                    const dlgPaciente = document.getElementById('dlgPaciente');
                    const btnConfirm = document.getElementById('dlgConfirm');
                    let currentFormId = null;

                    document.addEventListener('click', function (ev) {
                        const btn = ev.target.closest('button[data-form-id]');
                        if (!btn) return;

                        ev.preventDefault();
                        currentFormId = btn.getAttribute('data-form-id');

                        const paciente = btn.getAttribute('data-paciente') || 'este paciente';
                        dlgPaciente.textContent = paciente;

                        dlg.showModal();
                    });

                    document.querySelectorAll('.js-admin-only-delete').forEach(btn => {
                        btn.addEventListener('click', function(ev){
                            ev.preventDefault();
                            if (dlgAdmin) dlgAdmin.showModal();
                        });
                    });

                    btnConfirm.addEventListener('click', function (ev) {
                        if (!currentFormId) return;

                        ev.preventDefault();
                        dlg.close();

                        const form = document.getElementById(currentFormId);
                        if (form) form.submit();

                        currentFormId = null;
                    });

                    dlg.addEventListener('close', function () {
                        currentFormId = null;
                    });

                    const input = document.getElementById('qInput');
                    const fechaInput = document.getElementById('fechaInput');
                    const rows = Array.from(document.querySelectorAll('.consulta-row'));
                    const emptyClient = document.getElementById('emptyClient');
                    const emptyServer = document.getElementById('rowEmptyServer');
                    const exportButtons = Array.from(document.querySelectorAll('[data-export-format]'));
                    const clearColumnFiltersBtn = document.getElementById('clearColumnFilters');
                    const columnFilterIds = ['cf0', 'cf1', 'cf2', 'cf3', 'cf4', 'cf5', 'cf6', 'cf7'];
                    const columnInputs = columnFilterIds.map(id => document.getElementById(id));
                    const hiddenInputs = columnFilterIds.map(id => document.getElementById(id + 'Hidden'));

                    function normalizeText(value) {
                        let s = (value || '').toString();

                        s = s.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
                        s = s.toLowerCase().trim();
                        s = s.replace(/^(dr|dra|doctor|doctora)\.?\s+/i, '');
                        s = s.replace(/\s+/g, ' ').trim();

                        return s;
                    }

                    function syncHiddenColumnFilters() {
                        columnInputs.forEach((inputEl, index) => {
                            if (hiddenInputs[index]) {
                                hiddenInputs[index].value = inputEl ? (inputEl.value || '') : '';
                            }
                        });
                    }

                    function rowMatchesColumnFilters(tr) {
                        const values = [
                            (tr.getAttribute('data-fecha') || '').trim(),
                            tr.getAttribute('data-nombre') || '',
                            tr.getAttribute('data-edad') || '',
                            tr.getAttribute('data-telefono') || '',
                            tr.getAttribute('data-motivo') || '',
                            tr.getAttribute('data-tipo') || '',
                            tr.getAttribute('data-doctor-asignado') || '',
                            tr.getAttribute('data-doctor-suplente') || ''
                        ];

                        for (let i = 0; i < columnInputs.length; i++) {
                            const current = columnInputs[i];
                            if (!current) continue;

                            const rawFilter = (current.value || '').trim();
                            if (!rawFilter) continue;

                            if (i === 0) {
                                if ((values[i] || '').trim() !== rawFilter) {
                                    return false;
                                }
                                continue;
                            }

                            const haystack = normalizeText(values[i]);
                            const needle = normalizeText(rawFilter);
                            if (!haystack.includes(needle)) {
                                return false;
                            }
                        }

                        return true;
                    }

                    function buildExportUrl(format) {
                        const params = new URLSearchParams();
                        const qValue = input ? (input.value || '').trim() : '';
                        const fechaValue = fechaInput ? (fechaInput.value || '').trim() : '';

                        if (qValue) params.set('q', qValue);
                        if (fechaValue) params.set('fecha', fechaValue);

                        columnInputs.forEach((inputEl, index) => {
                            const value = inputEl ? (inputEl.value || '').trim() : '';
                            if (value) {
                                params.set('cf' + index, value);
                            }
                        });

                        return '/citas/consultas/' + format + (params.toString() ? ('?' + params.toString()) : '');
                    }

                    function applyFilter() {
                        const q = normalizeText(input ? input.value : '');
                        const fecha = (fechaInput ? fechaInput.value : '').trim();
                        let visible = 0;

                        if (rows.length === 0) return;

                        rows.forEach(tr => {
                            const raw = tr.getAttribute('data-search') || '';
                            const hay = normalizeText(raw);
                            const rowFecha = (tr.getAttribute('data-fecha') || '').trim();

                            const matchText = q === '' || hay.includes(q);
                            const matchFecha = fecha === '' || rowFecha === fecha;
                            const matchColumn = rowMatchesColumnFilters(tr);
                            const match = matchText && matchFecha && matchColumn;

                            tr.style.display = match ? '' : 'none';
                            if (match) visible++;
                        });

                        syncHiddenColumnFilters();
                        if (emptyServer) emptyServer.style.display = 'none';
                        emptyClient.style.display = (visible === 0) ? '' : 'none';
                    }
                    window.__consultasApplyFilter = applyFilter;

                    input && input.addEventListener('input', applyFilter);
                    fechaInput && fechaInput.addEventListener('input', applyFilter);
                    columnInputs.forEach(inputEl => {
                        if (!inputEl) return;
                        inputEl.addEventListener('input', applyFilter);
                        inputEl.addEventListener('change', applyFilter);
                    });
                    clearColumnFiltersBtn && clearColumnFiltersBtn.addEventListener('click', function () {
                        columnInputs.forEach(inputEl => {
                            if (inputEl) inputEl.value = '';
                        });
                        const dateLabel = document.querySelector('.consultas-filter-row [data-md-date-picker] [data-md-date-label]');
                        if (dateLabel) dateLabel.textContent = 'Seleccionar fecha';
                        applyFilter();
                    });
                    exportButtons.forEach(button => {
                        button.addEventListener('click', function () {
                            const format = button.getAttribute('data-export-format');
                            window.location.href = buildExportUrl(format);
                        });
                    });
                    applyFilter();
                })();
            