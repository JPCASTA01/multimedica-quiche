
        (() => {
            const form = document.getElementById('rmAutoForm');
            const mes = document.getElementById('rmMesNumero');
            const anio = document.getElementById('rmAnio');
            const moduloRadios = Array.from(document.querySelectorAll('input[name="modulo"]'));

            const tableFilters = Array.from(document.querySelectorAll('[data-col-filter]'));
            const dataRows = Array.from(document.querySelectorAll('.rm-data-row'));
            const emptyRow = document.getElementById('rmEmptyRow');
            const exportExcel = document.getElementById('rmExportExcel');
            const exportPdf = document.getElementById('rmExportPdf');
            const FILTERS_STORAGE_KEY = 'contabilidad.reporteMensual.tableFilters.v3';
            const normalize = (v) => (v || '').trim().toUpperCase();

            function submitAuto() {
                if (!form) return;
                form.submit();
            }

            mes?.addEventListener('change', submitAuto);
            anio?.addEventListener('change', submitAuto);
            moduloRadios.forEach((r) => r.addEventListener('change', submitAuto));

            function applyTableFilters() {
                if (!dataRows.length) return;
                const filters = tableFilters.map((input) => normalize(input.value));
                let visibles = 0;

                dataRows.forEach((row) => {
                    const cells = Array.from(row.cells);
                    const show = filters.every((f, idx) => {
                        if (!f) return true;
                        const cellText = normalize(cells[idx] ? cells[idx].innerText : '');
                        return cellText.includes(f);
                    });
                    row.style.display = show ? '' : 'none';
                    if (show) visibles++;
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

            function syncExportLinks() {
                [exportExcel, exportPdf].forEach((link) => {
                    if (!link || !link.href) return;
                    const url = new URL(link.href, window.location.origin);
                    tableFilters.forEach((input) => {
                        const idx = input.getAttribute('data-col-filter');
                        const key = `tf${idx}`;
                        const value = (input.value || '').trim();
                        if (value) url.searchParams.set(key, value);
                        else url.searchParams.delete(key);
                    });
                    link.href = url.toString();
                });
            }

            function saveTableFilters() {
                const payload = {};
                tableFilters.forEach((input) => {
                    payload[input.getAttribute('data-col-filter')] = input.value || '';
                });
                try { localStorage.setItem(FILTERS_STORAGE_KEY, JSON.stringify(payload)); } catch (e) {}
            }

            function loadTableFilters() {
                const url = new URL(window.location.href);
                let hasUrlFilters = false;
                tableFilters.forEach((input) => {
                    const idx = input.getAttribute('data-col-filter');
                    const key = `tf${idx}`;
                    const value = url.searchParams.get(key);
                    if (value !== null) {
                        input.value = value;
                        hasUrlFilters = true;
                    }
                });
                if (hasUrlFilters) return;
                try {
                    const raw = localStorage.getItem(FILTERS_STORAGE_KEY);
                    if (!raw) return;
                    const payload = JSON.parse(raw);
                    tableFilters.forEach((input) => {
                        const idx = input.getAttribute('data-col-filter');
                        if (typeof payload[idx] === 'string') input.value = payload[idx];
                    });
                } catch (e) {}
            }

            loadTableFilters();
            applyTableFilters();
            syncExportLinks();

            tableFilters.forEach((input) => {
                input.addEventListener('input', () => {
                    applyTableFilters();
                    syncUrlFromTableFilters();
                    syncExportLinks();
                    saveTableFilters();
                });
            });
        })();
    