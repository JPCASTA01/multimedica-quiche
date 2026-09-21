
        (() => {
            const form = document.getElementById('rifAutoForm');
            const desde = document.getElementById('rifDesde');
            const hasta = document.getElementById('rifHasta');
            const filters = Array.from(document.querySelectorAll('[data-col-filter]'));
            const FILTERS_STORAGE_KEY = 'contabilidad.reporteInsumosFarmacia.tableFilters.v1';
            const normalize = (v) => (v || '').trim().toUpperCase();

            function readStoredFilters() {
                try {
                    const parsed = JSON.parse(localStorage.getItem(FILTERS_STORAGE_KEY) || '{}');
                    return parsed && typeof parsed === 'object' ? parsed : {};
                } catch (e) {
                    return {};
                }
            }

            function writeStoredFilters(payload) {
                try {
                    localStorage.setItem(FILTERS_STORAGE_KEY, JSON.stringify(payload || {}));
                } catch (e) {
                }
            }

            function hydrateFromUrl() {
                const params = new URLSearchParams(window.location.search);
                filters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    input.value = params.get(`tf${idx}`) || '';
                });
            }

            function hydrateFromStorageIfNeeded() {
                const params = new URLSearchParams(window.location.search);
                const hasAnyTf = filters.some((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    return params.has(`tf${idx}`);
                });
                if (hasAnyTf) return;
                const stored = readStoredFilters();
                filters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    input.value = stored[idx] || '';
                });
            }

            function submitFiltersToServer() {
                const url = new URL(window.location.href);
                filters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    const key = `tf${idx}`;
                    const value = (input.value || '').trim();
                    if (value) url.searchParams.set(key, value);
                    else url.searchParams.delete(key);
                });
                url.searchParams.set('desde', desde?.value || '');
                url.searchParams.set('hasta', hasta?.value || '');
                window.location.href = url.toString();
            }

            let filterTimeout;
            filters.forEach((input) => {
                input.addEventListener('input', () => {
                    const payload = {};
                    filters.forEach((f) => {
                        payload[f.getAttribute('data-col-filter')] = f.value || '';
                    });
                    writeStoredFilters(payload);
                    clearTimeout(filterTimeout);
                    filterTimeout = setTimeout(submitFiltersToServer, 260);
                });
                input.addEventListener('keydown', (event) => {
                    if (event.key === 'Enter') {
                        event.preventDefault();
                        submitFiltersToServer();
                    }
                });
            });

            hydrateFromUrl();
            hydrateFromStorageIfNeeded();
        })();
    