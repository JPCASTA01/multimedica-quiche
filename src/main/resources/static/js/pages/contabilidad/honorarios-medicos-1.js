
        (() => {
            const radios = Array.from(document.querySelectorAll('input[name="periodo"]'));
            const wrap = document.getElementById('chDateWrap');
            const hastaWrap = document.getElementById('chHastaWrap');
            const desdeInput = document.getElementById('chDesde');
            const hastaInput = document.getElementById('chHasta');
            const rolSelect = document.getElementById('chRolSelect');
            const doctorSelect = document.getElementById('chDoctorSelect');
            const prevDayBtn = document.getElementById('chPrevDay');
            const nextDayBtn = document.getElementById('chNextDay');
            const exportExcel = document.getElementById('chExportExcel');
            const exportPdf = document.getElementById('chExportPdf');
            const normalize = (v) => (v || '').trim().toUpperCase();
            const tableFilters = Array.from(document.querySelectorAll('[data-col-filter]'));
            const dataRows = Array.from(document.querySelectorAll('.ch-data-row'));
            const groupRows = Array.from(document.querySelectorAll('.ch-group-row'));
            const subtotalRows = Array.from(document.querySelectorAll('.ch-subtotal-row'));
            const emptyRow = document.getElementById('chEmptyRow');
            const FILTERS_STORAGE_KEY = 'contabilidad.honorarios.tableFilters.v1';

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

            function syncDoctorByRol() {
                if (!rolSelect || !doctorSelect) return;

                const rol = normalize(rolSelect.value);
                const options = Array.from(doctorSelect.options);
                let selectedStillVisible = false;

                options.forEach((opt, idx) => {
                    if (idx === 0) {
                        opt.hidden = false;
                        opt.disabled = false;
                        return;
                    }
                    const doctorRol = normalize(opt.getAttribute('data-rol'));
                    const visible = !rol || doctorRol === rol;
                    opt.hidden = !visible;
                    opt.disabled = !visible;
                    if (visible && opt.selected) {
                        selectedStillVisible = true;
                    }
                });

                if (!selectedStillVisible) {
                    doctorSelect.value = '';
                }
            }

            function applyTableFilters() {
                if (!dataRows.length) return;

                const filters = tableFilters.map((input) => normalize(input.value));
                let visibles = 0;
                const visiblesPorGrupo = {};

                dataRows.forEach((row) => {
                    const cells = Array.from(row.cells);
                    const show = filters.every((f, idx) => {
                        if (!f) return true;
                        const cellText = normalize(cells[idx] ? cells[idx].innerText : '');
                        return cellText.includes(f);
                    });
                    row.style.display = show ? '' : 'none';
                    if (show) {
                        visibles++;
                        const groupId = row.getAttribute('data-group');
                        if (groupId != null) {
                            visiblesPorGrupo[groupId] = (visiblesPorGrupo[groupId] || 0) + 1;
                        }
                    }
                });

                groupRows.forEach((row) => {
                    const groupId = row.getAttribute('data-group');
                    row.style.display = (groupId != null && visiblesPorGrupo[groupId] > 0) ? '' : 'none';
                });

                subtotalRows.forEach((row) => {
                    const groupId = row.getAttribute('data-group');
                    row.style.display = (groupId != null && visiblesPorGrupo[groupId] > 0) ? '' : 'none';
                });

                if (emptyRow) {
                    emptyRow.style.display = visibles === 0 ? '' : 'none';
                }
            }

            function syncUrlFromTableFilters() {
                const url = new URL(window.location.href);
                tableFilters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    const key = `tf${idx}`;
                    const value = (input.value || '').trim();
                    if (value) url.searchParams.set(key, value);
                    else url.searchParams.delete(key);
                });
                window.history.replaceState({}, '', url.toString());
            }

            function syncExportLinksFromTableFilters() {
                const syncLink = (el) => {
                    if (!el || !el.getAttribute('href')) return;
                    const targetUrl = new URL(el.getAttribute('href'), window.location.origin);
                    tableFilters.forEach((input) => {
                        const idx = input.getAttribute('data-col-filter');
                        const key = `tf${idx}`;
                        const value = (input.value || '').trim();
                        if (value) targetUrl.searchParams.set(key, value);
                        else targetUrl.searchParams.delete(key);
                    });
                    el.setAttribute('href', `${targetUrl.pathname}${targetUrl.search}`);
                };
                syncLink(exportExcel);
                syncLink(exportPdf);
            }

            function parseIsoDate(iso) {
                if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return null;
                const parts = iso.split('-').map(Number);
                return new Date(parts[0], parts[1] - 1, parts[2], 12, 0, 0);
            }

            function toIsoDate(dateObj) {
                const y = dateObj.getFullYear();
                const m = String(dateObj.getMonth() + 1).padStart(2, '0');
                const d = String(dateObj.getDate()).padStart(2, '0');
                return `${y}-${m}-${d}`;
            }

            function shiftFromDesde(days) {
                if (!desdeInput) return;
                const current = parseIsoDate(desdeInput.value);
                if (!current) return;
                current.setDate(current.getDate() + days);
                const nextIso = toIsoDate(current);
                desdeInput.value = nextIso;
                if (hastaInput && (radios.find(r => r.checked)?.value || 'dia') === 'dia') {
                    hastaInput.value = nextIso;
                }
                const form = desdeInput.closest('form');
                if (form) form.submit();
            }

            function saveFiltersToLocalStorage() {
                const payload = {};
                tableFilters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    payload[`tf${idx}`] = input.value || '';
                });
                try {
                    window.localStorage.setItem(FILTERS_STORAGE_KEY, JSON.stringify(payload));
                } catch (e) {}
            }

            function loadFiltersFromUrlOrStorage() {
                const url = new URL(window.location.href);
                let fromStorage = {};
                try {
                    fromStorage = JSON.parse(window.localStorage.getItem(FILTERS_STORAGE_KEY) || '{}') || {};
                } catch (e) {
                    fromStorage = {};
                }

                tableFilters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    const key = `tf${idx}`;
                    const fromUrl = url.searchParams.get(key);
                    if (fromUrl != null) {
                        input.value = fromUrl;
                        return;
                    }
                    if (fromStorage[key] != null) {
                        input.value = fromStorage[key];
                    }
                });
            }

            radios.forEach(r => r.addEventListener('change', syncPeriodo));
            if (rolSelect) rolSelect.addEventListener('change', syncDoctorByRol);
            tableFilters.forEach((input) => input.addEventListener('input', () => {
                applyTableFilters();
                saveFiltersToLocalStorage();
                syncUrlFromTableFilters();
                syncExportLinksFromTableFilters();
            }));
            if (prevDayBtn) prevDayBtn.addEventListener('click', () => shiftFromDesde(-1));
            if (nextDayBtn) nextDayBtn.addEventListener('click', () => shiftFromDesde(1));
            syncPeriodo();
            syncDoctorByRol();
            loadFiltersFromUrlOrStorage();
            applyTableFilters();
            syncUrlFromTableFilters();
            syncExportLinksFromTableFilters();
        })();
    