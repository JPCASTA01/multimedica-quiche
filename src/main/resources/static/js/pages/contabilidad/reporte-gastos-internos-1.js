
        (() => {
            const form = document.getElementById('rgiAutoForm');
            const mes = document.getElementById('rgiMesNumero');
            const anio = document.getElementById('rgiAnio');

            const tableFilters = Array.from(document.querySelectorAll('[data-col-filter]'));
            const dataRows = Array.from(document.querySelectorAll('.rgi-data-row'));
            const emptyRow = document.getElementById('rgiEmptyRow');
            const exportExcel = document.getElementById('rgiExportExcel');
            const exportPdf = document.getElementById('rgiExportPdf');
            const categoriaHeader = document.getElementById('rgiCategoriaHeader');
            const tableBody = document.querySelector('.rgi-table tbody');
            let subtotalByCategoriaEnabled = false;

            const modalBackdrop = document.getElementById('rgiModalBackdrop');
            const openModalBtn = document.getElementById('rgiOpenModal');
            const closeModalBtn = document.getElementById('rgiCloseModal');
            const cancelModalBtn = document.getElementById('rgiCancelModal');
            const categoriaSelect = document.getElementById('rgiCategoriaId');
            const editButtons = Array.from(document.querySelectorAll('.rgi-btn-mini.rgi-edit'));
            const deleteButtons = Array.from(document.querySelectorAll('.rgi-btn-mini.rgi-delete'));

            const editModalBackdrop = document.getElementById('rgiEditModalBackdrop');
            const editCloseModalBtn = document.getElementById('rgiEditCloseModal');
            const editCancelModalBtn = document.getElementById('rgiEditCancelModal');
            const editItemId = document.getElementById('rgiEditItemId');
            const editProveedor = document.getElementById('rgiEditProveedor');
            const editMetodo = document.getElementById('rgiEditMetodo');
            const editTipoComprobante = document.getElementById('rgiEditTipoComprobante');
            const editCategoriaId = document.getElementById('rgiEditCategoriaId');
            const editDescripcion = document.getElementById('rgiEditDescripcion');
            const editMonto = document.getElementById('rgiEditMonto');

            const deleteModalBackdrop = document.getElementById('rgiDeleteModalBackdrop');
            const deleteCloseModalBtn = document.getElementById('rgiDeleteCloseModal');
            const deleteCancelModalBtn = document.getElementById('rgiDeleteCancelModal');
            const deleteItemId = document.getElementById('rgiDeleteItemId');
            const deleteText = document.getElementById('rgiDeleteText');

            const categoriaModalBackdrop = document.getElementById('rgiCategoriaModalBackdrop');
            const categoriaCloseModalBtn = document.getElementById('rgiCategoriaCloseModal');
            const categoriaCancelModalBtn = document.getElementById('rgiCategoriaCancelModal');

            const importModalBackdrop = document.getElementById('rgiImportModalBackdrop');
            const openImportModalBtn = document.getElementById('rgiOpenImportModal');
            const importCloseModalBtn = document.getElementById('rgiImportCloseModal');
            const importCancelModalBtn = document.getElementById('rgiImportCancelModal');

            const FILTERS_STORAGE_KEY = 'contabilidad.reporteGastosInternos.tableFilters.v1';
            const normalize = (v) => (v || '').trim().toUpperCase();

            function submitAuto() {
                if (!form) return;
                form.submit();
            }

            function openModal() {
                if (!modalBackdrop) return;
                modalBackdrop.classList.add('open');
                modalBackdrop.setAttribute('aria-hidden', 'false');
            }

            function closeModal() {
                if (!modalBackdrop) return;
                modalBackdrop.classList.remove('open');
                modalBackdrop.setAttribute('aria-hidden', 'true');
            }

            function openEditModal(payload) {
                if (!editModalBackdrop) return;
                if (editItemId) editItemId.value = payload.itemId || '';
                if (editProveedor) editProveedor.value = payload.proveedor || '';
                if (editMetodo) editMetodo.value = payload.metodoKey || '';
                if (editTipoComprobante) editTipoComprobante.value = payload.comprobanteKey || '';
                if (editCategoriaId) editCategoriaId.value = payload.categoriaId || '';
                if (editDescripcion) editDescripcion.value = payload.descripcion || '';
                if (editMonto) editMonto.value = payload.monto || '';
                editModalBackdrop.classList.add('open');
                editModalBackdrop.setAttribute('aria-hidden', 'false');
            }

            function closeEditModal() {
                if (!editModalBackdrop) return;
                editModalBackdrop.classList.remove('open');
                editModalBackdrop.setAttribute('aria-hidden', 'true');
            }

            function openDeleteModal(payload) {
                if (!deleteModalBackdrop) return;
                if (deleteItemId) deleteItemId.value = payload.itemId || '';
                if (deleteText) {
                    const proveedor = payload.proveedor || 'sin proveedor';
                    const monto = payload.monto || '0.00';
                    deleteText.textContent = `Vas a eliminar el item de ${proveedor} por Q. ${monto}. Esta accion no se puede deshacer.`;
                }
                deleteModalBackdrop.classList.add('open');
                deleteModalBackdrop.setAttribute('aria-hidden', 'false');
            }

            function closeDeleteModal() {
                if (!deleteModalBackdrop) return;
                deleteModalBackdrop.classList.remove('open');
                deleteModalBackdrop.setAttribute('aria-hidden', 'true');
            }

            function openCategoriaModal() {
                if (!categoriaModalBackdrop) return;
                categoriaModalBackdrop.classList.add('open');
                categoriaModalBackdrop.setAttribute('aria-hidden', 'false');
            }

            function closeCategoriaModal() {
                if (!categoriaModalBackdrop) return;
                categoriaModalBackdrop.classList.remove('open');
                categoriaModalBackdrop.setAttribute('aria-hidden', 'true');
            }

            function openImportModal() {
                if (!importModalBackdrop) return;
                importModalBackdrop.classList.add('open');
                importModalBackdrop.setAttribute('aria-hidden', 'false');
            }

            function closeImportModal() {
                if (!importModalBackdrop) return;
                importModalBackdrop.classList.remove('open');
                importModalBackdrop.setAttribute('aria-hidden', 'true');
            }

            mes?.addEventListener('change', submitAuto);
            anio?.addEventListener('change', submitAuto);
            openModalBtn?.addEventListener('click', openModal);
            closeModalBtn?.addEventListener('click', closeModal);
            cancelModalBtn?.addEventListener('click', closeModal);
            modalBackdrop?.addEventListener('click', (evt) => {
                if (evt.target === modalBackdrop) closeModal();
            });
            editCloseModalBtn?.addEventListener('click', closeEditModal);
            editCancelModalBtn?.addEventListener('click', closeEditModal);
            editModalBackdrop?.addEventListener('click', (evt) => {
                if (evt.target === editModalBackdrop) closeEditModal();
            });
            deleteCloseModalBtn?.addEventListener('click', closeDeleteModal);
            deleteCancelModalBtn?.addEventListener('click', closeDeleteModal);
            deleteModalBackdrop?.addEventListener('click', (evt) => {
                if (evt.target === deleteModalBackdrop) closeDeleteModal();
            });
            categoriaCloseModalBtn?.addEventListener('click', closeCategoriaModal);
            categoriaCancelModalBtn?.addEventListener('click', closeCategoriaModal);
            categoriaModalBackdrop?.addEventListener('click', (evt) => {
                if (evt.target === categoriaModalBackdrop) closeCategoriaModal();
            });
            openImportModalBtn?.addEventListener('click', openImportModal);
            importCloseModalBtn?.addEventListener('click', closeImportModal);
            importCancelModalBtn?.addEventListener('click', closeImportModal);
            importModalBackdrop?.addEventListener('click', (evt) => {
                if (evt.target === importModalBackdrop) closeImportModal();
            });

            categoriaSelect?.addEventListener('change', () => {
                if ((categoriaSelect.value || '') === '__NUEVA__') {
                    categoriaSelect.value = '';
                    closeModal();
                    openCategoriaModal();
                }
            });

            editButtons.forEach((btn) => {
                btn.addEventListener('click', () => {
                    openEditModal({
                        itemId: btn.getAttribute('data-item-id'),
                        proveedor: btn.getAttribute('data-proveedor'),
                        metodoKey: btn.getAttribute('data-metodo-key'),
                        comprobanteKey: btn.getAttribute('data-comprobante-key'),
                        categoriaId: btn.getAttribute('data-categoria-id'),
                        descripcion: btn.getAttribute('data-descripcion'),
                        monto: btn.getAttribute('data-monto')
                    });
                });
            });

            deleteButtons.forEach((btn) => {
                btn.addEventListener('click', () => {
                    openDeleteModal({
                        itemId: btn.getAttribute('data-item-id'),
                        proveedor: btn.getAttribute('data-proveedor'),
                        monto: btn.getAttribute('data-monto')
                    });
                });
            });

            function applyTableFilters() {
                if (!dataRows.length) return;
                const filters = tableFilters.map((input) => normalize(input.value));
                let visibles = 0;
                const visiblesRows = [];

                tableBody?.querySelectorAll('.rgi-subtotal-row').forEach((row) => row.remove());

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
                        visiblesRows.push(row);
                    }
                });

                if (emptyRow) {
                    emptyRow.style.display = visibles === 0 ? '' : 'none';
                }

                if (!subtotalByCategoriaEnabled || visibles === 0 || !tableBody) {
                    return;
                }

                const grupos = new Map();
                visiblesRows.forEach((row) => {
                    const categoria = (row.cells[4]?.innerText || 'SIN CATEGORIA').trim() || 'SIN CATEGORIA';
                    if (!grupos.has(categoria)) grupos.set(categoria, []);
                    grupos.get(categoria).push(row);
                });

                grupos.forEach((rows, categoria) => {
                    let subtotal = 0;
                    rows.forEach((row) => {
                        const montoRaw = (row.cells[6]?.innerText || '0').replace(/,/g, '').replace(/[^\d.-]/g, '');
                        const monto = Number.parseFloat(montoRaw);
                        subtotal += Number.isFinite(monto) ? monto : 0;
                    });

                    const subtotalRow = document.createElement('tr');
                    subtotalRow.className = 'rgi-subtotal-row';
                    subtotalRow.innerHTML = `
                        <td class="rgi-subtotal-label" colspan="6">Subtotal categoria: ${categoria}</td>
                        <td class="rgi-right">${subtotal.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</td>
                        <td></td>
                    `;
                    const lastRow = rows[rows.length - 1];
                    lastRow.insertAdjacentElement('afterend', subtotalRow);
                });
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

            categoriaHeader?.addEventListener('click', () => {
                subtotalByCategoriaEnabled = !subtotalByCategoriaEnabled;
                categoriaHeader.textContent = subtotalByCategoriaEnabled
                    ? 'Categoria (Subtotal activo)'
                    : 'Categoria';
                applyTableFilters();
            });
        })();
    