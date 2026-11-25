const mdConfig_medicamentos_publico_1 = JSON.parse(document.getElementById('md-config-medicamentos-publico-1').textContent);

        (function () {
            const TIPO = mdConfig_medicamentos_publico_1.v0;
            const SUGGEST_URL = mdConfig_medicamentos_publico_1.v1;

            const input = document.getElementById('buscarInputPublico');
            const dd = document.getElementById('ddPublico');
            const form = document.getElementById('formBuscarPublico');

            let timer = null;
            let lastQ = '';
            let abortCtrl = null;

            function closeDD() {
                dd.classList.remove('open');
                dd.innerHTML = '';
            }

            function openDD() { dd.classList.add('open'); }

            function render(items) {
                if (!items || items.length === 0) {
                    dd.innerHTML = `<div class="inv-dd-empty">Sin resultados</div>`;
                    openDD();
                    return;
                }

                dd.innerHTML = items.map(it => `
                    <button type="button" class="inv-dd-item" data-value="${escapeHtml(it.nombre)}">
                        <strong>${escapeHtml(it.nombre)}</strong>
                        <span>${escapeHtml(it.presentacion || '')}</span>
                    </button>
                `).join('');

                openDD();
            }

            function escapeHtml(str) {
                return (str ?? '').toString()
                    .replaceAll('&', '&amp;')
                    .replaceAll('<', '&lt;')
                    .replaceAll('>', '&gt;')
                    .replaceAll('"', '&quot;')
                    .replaceAll("'", '&#039;');
            }

            async function fetchSuggest(q) {
                if (abortCtrl) abortCtrl.abort();
                abortCtrl = new AbortController();

                const url = `${SUGGEST_URL}?tipoFarmacia=${encodeURIComponent(TIPO)}&q=${encodeURIComponent(q)}`;
                const res = await fetch(url, { signal: abortCtrl.signal, headers: { 'Accept': 'application/json' } });
                if (!res.ok) return [];
                return await res.json();
            }

            input.addEventListener('input', () => {
                const q = (input.value || '').trim();
                if (q.length < 2) { closeDD(); lastQ = q; return; }
                if (q === lastQ) return;
                lastQ = q;

                if (timer) clearTimeout(timer);
                timer = setTimeout(async () => {
                    try {
                        const items = await fetchSuggest(q);
                        render(items);
                    } catch (e) { }
                }, 500);
            });

            dd.addEventListener('click', (e) => {
                const btn = e.target.closest('.inv-dd-item');
                if (!btn) return;
                input.value = btn.getAttribute('data-value') || input.value;
                closeDD();
                form.submit();
            });

            document.addEventListener('click', (e) => {
                if (e.target === input || dd.contains(e.target)) return;
                closeDD();
            });

            input.addEventListener('keydown', (e) => {
                if (e.key === 'Escape') closeDD();
            });
        })();

        const Pub = (() => {
            const importModal = () => document.getElementById('importModalPublico');
            const dz = () => document.getElementById('dropzonePublico');
            const fi = () => document.getElementById('fileInputPublico');
            const fn = () => document.getElementById('fileNamePublico');

            const deleteModal = () => document.getElementById('deleteModalPublico');
            const deleteForm = () => document.getElementById('deleteFormPublico');
            const deleteName = () => document.getElementById('deleteNamePublico');
            const deleteTipo = () => document.getElementById('deleteTipoPublico');
            const addItemsModal = () => document.getElementById('addItemsModalPublico');
            const addItemsForm = () => document.getElementById('addItemsFormPublico');
            const addItemsSub = () => document.getElementById('addItemsSubPublico');
            const bulkMinForm = () => document.getElementById('bulkMinFormPub');
            const minEditScope = () => document.getElementById('minEditScopePub');
            let minEditActive = false;

            const openImport = () => importModal().classList.add('open');
            const closeImport = () => importModal().classList.remove('open');
            const pickFile = () => fi().click();

            const setFileName = (file) => {
                fn().textContent = file ? file.name : "Debe llamarse: plantilla_farmacia_externa.xlsx";
            };

            const openDelete = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Medicamento';
                const tipo = btn.getAttribute('data-tipo') || 'PUBLICO';

                deleteName().textContent = nombre;
                deleteTipo().value = tipo;
                deleteForm().action = `/medicamentos/${id}/eliminar`;
                deleteModal().classList.add('open');
            };

            const closeDelete = () => deleteModal().classList.remove('open');

            const openAddItems = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Medicamento';
                const tipo = btn.getAttribute('data-tipo') || 'PUBLICO';

                addItemsSub().innerHTML = `Indica cuántos items deseas agregar al stock de: <strong>${nombre}</strong>`;
                addItemsForm().action = `/medicamentos/${id}/agregar-stock`;
                addItemsForm().querySelector('[name="tipoFarmacia"]').value = tipo;
                document.getElementById('cantidadAgregarPublico').value = '';
                addItemsModal().classList.add('open');
            };

            const closeAddItems = () => addItemsModal().classList.remove('open');
            const startMinimoBulkEdit = (ev) => {
                if (ev) ev.stopPropagation();
                minEditActive = true;
                minEditScope().classList.add('min-editing');
                const first = minEditScope().querySelector('.min-input-pub');
                if (first) first.focus();
            };
            const finishMinimoBulkEdit = () => {
                if (!minEditActive) return;
                minEditActive = false;
                bulkMinForm().requestSubmit();
            };

            const bind = () => {
                const input = fi();
                input.addEventListener('change', () => setFileName(input.files?.[0]));

                const drop = dz();
                ['dragenter','dragover'].forEach(ev => drop.addEventListener(ev, (e) => {
                    e.preventDefault(); e.stopPropagation();
                    drop.classList.add('is-drag');
                }));
                ['dragleave','drop'].forEach(ev => drop.addEventListener(ev, (e) => {
                    e.preventDefault(); e.stopPropagation();
                    drop.classList.remove('is-drag');
                }));

                drop.addEventListener('drop', (e) => {
                    const file = e.dataTransfer.files?.[0];
                    if (!file) return;
                    input.files = e.dataTransfer.files;
                    setFileName(file);
                });
                minEditScope().addEventListener('keydown', (e) => {
                    if (!minEditActive) return;
                    if (e.key === 'Enter' || e.key === 'Escape') {
                        e.preventDefault();
                        finishMinimoBulkEdit();
                    }
                });
                document.addEventListener('click', (e) => {
                    if (!minEditActive) return;
                    if (!minEditScope().contains(e.target)) {
                        finishMinimoBulkEdit();
                    }
                });
            };

            window.addEventListener('load', bind);

            return { openImport, closeImport, pickFile, openDelete, closeDelete, openAddItems, closeAddItems, startMinimoBulkEdit };
        })();
    