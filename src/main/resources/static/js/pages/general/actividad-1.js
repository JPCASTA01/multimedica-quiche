
                (function () {
                    const rows = Array.from(document.querySelectorAll('.actividad-row'));
                    const emptyClient = document.getElementById('emptyClient');
                    const emptyServer = document.getElementById('rowEmptyServer');
                    const visibleCount = document.getElementById('visibleCount');
                    const exportButtons = Array.from(document.querySelectorAll('[data-export-format]'));
                    const clearColumnFiltersBtn = document.getElementById('clearColumnFilters');
                    const columnFilterIds = ['cf0', 'cf1', 'cf2', 'cf3', 'cf4', 'cf5', 'cf6'];
                    const columnInputs = columnFilterIds.map(id => document.getElementById(id));

                    function normalizeText(value) {
                        let s = (value || '').toString();
                        s = s.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
                        s = s.toLowerCase().trim();
                        s = s.replace(/\s+/g, ' ').trim();
                        return s;
                    }

                    function rowMatchesColumnFilters(tr) {
                        const values = [
                            (tr.getAttribute('data-fecha') || '').trim(),
                            tr.getAttribute('data-usuario') || '',
                            tr.getAttribute('data-rol') || '',
                            tr.getAttribute('data-modulo') || '',
                            tr.getAttribute('data-evento') || '',
                            tr.getAttribute('data-detalle') || '',
                            tr.getAttribute('data-ip') || ''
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

                    function buildQueryString() {
                        const params = new URLSearchParams();
                        columnInputs.forEach((inputEl, index) => {
                            const value = inputEl ? (inputEl.value || '').trim() : '';
                            if (value) {
                                params.set('cf' + index, value);
                            }
                        });
                        return params.toString();
                    }

                    function buildExportUrl(format) {
                        const params = buildQueryString();
                        return '/general/actividad/' + format + (params ? ('?' + params) : '');
                    }

                    function applyFilter() {
                        let visible = 0;

                        if (rows.length === 0) {
                            if (visibleCount) visibleCount.textContent = '0';
                            return;
                        }

                        rows.forEach(tr => {
                            const match = rowMatchesColumnFilters(tr);
                            tr.style.display = match ? '' : 'none';
                            if (match) visible++;
                        });

                        if (visibleCount) visibleCount.textContent = String(visible);
                        if (emptyServer) emptyServer.style.display = 'none';
                        if (emptyClient) emptyClient.style.display = visible === 0 ? '' : 'none';

                        const params = buildQueryString();
                        const url = '/general/actividad' + (params ? ('?' + params) : '');
                        window.history.replaceState({}, '', url);
                    }

                    window.__mdActividadApplyFilter = applyFilter;

                    columnInputs.forEach(inputEl => {
                        if (!inputEl) return;
                        inputEl.addEventListener('input', applyFilter);
                        inputEl.addEventListener('change', applyFilter);
                    });

                    clearColumnFiltersBtn && clearColumnFiltersBtn.addEventListener('click', function () {
                        columnInputs.forEach(inputEl => {
                            if (inputEl) inputEl.value = '';
                        });
                        const dateLabel = document.querySelector('[data-md-date-picker] [data-md-date-label]');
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
            