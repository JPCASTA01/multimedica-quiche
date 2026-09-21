
        const Enf = (() => {
            const importModal = () => document.getElementById('importModal');
            const fileInput = () => document.getElementById('fileInput');
            const fileName = () => document.getElementById('fileName');
            const dropzone = () => document.getElementById('dropzone');

            const moreModal = () => document.getElementById('moreModal');
            const editModal = () => document.getElementById('editModal');
            const deleteModal = () => document.getElementById('deleteModal');
            const duplicatesModal = () => document.getElementById('duplicatesModal');
            const deleteDuplicatesConfirmModal = () => document.getElementById('deleteDuplicatesConfirmModalEnf');
            const deleteInventoryStep1 = () => document.getElementById('deleteInventoryStep1Enf');
            const deleteInventoryStep2 = () => document.getElementById('deleteInventoryStep2Enf');
            const errorModal = () => document.getElementById('inventoryErrorModal');

            const moreForm = () => document.getElementById('moreForm');
            const moreTitleSub = () => document.getElementById('moreTitleSub');
            const moreCantidad = () => document.getElementById('moreCantidad');

            const editForm = () => document.getElementById('editForm');
            const editTitleSub = () => document.getElementById('editTitleSub');
            const editStockEnfermeria = () => document.getElementById('editStockEnfermeria');
            const editAjustarUsoInterno = () => document.getElementById('editAjustarUsoInterno');
            const editConfirmModal = () => document.getElementById('editConfirmModal');
            const editConfirmMessage = () => document.getElementById('editConfirmMessage');

            const deleteForm = () => document.getElementById('deleteForm');
            const deleteName = () => document.getElementById('deleteName');
            const bulkMinForm = () => document.getElementById('bulkMinFormEnf');
            const minEditScope = () => document.getElementById('minEditScopeEnf');
            let minEditActive = false;

            const openImport = () => importModal().classList.add('open');
            const closeImport = () => importModal().classList.remove('open');
            const pickFile = () => fileInput().click();

            const setFileName = (file) => {
                if (!file) {
                    fileName().textContent = "Debe llamarse: import_enfermeria.xlsx";
                    return;
                }
                fileName().textContent = file.name;
            };


            const openMore = (btn) => {
                const id = btn.dataset.id;
                const nombre = btn.dataset.nombre || '';

                moreForm().action = `/medicamentos/enfermeria/${id}/sumar`;
                moreTitleSub().innerHTML = `Ajustar stock de enfermeria para: <strong>${nombre}</strong>`;
                moreCantidad().value = '';

                moreModal().classList.add('open');
            };

            const closeMore = () => moreModal().classList.remove('open');

            const openEdit = (btn) => {
                const id = btn.dataset.id;
                const nombre = btn.dataset.nombre || '';
                const stockEnfermeria = Number(btn.dataset.stockEnfermeria || 0);

                editForm().action = `/medicamentos/enfermeria/${id}/actualizar`;
                editTitleSub().textContent = `Actualizar cantidad de enfermeria: ${nombre}`;
                editStockEnfermeria().value = stockEnfermeria;
                editStockEnfermeria().setAttribute('data-original-stock', String(stockEnfermeria));
                editAjustarUsoInterno().value = 'false';

                editModal().classList.add('open');
            };

            const closeEdit = () => editModal().classList.remove('open');
            const closeEditConfirm = () => editConfirmModal().classList.remove('open');
            let editConfirmBypass = false;
            const submitEdit = (ajustarUsoInterno) => {
                editAjustarUsoInterno().value = ajustarUsoInterno ? 'true' : 'false';
                closeEditConfirm();
                editConfirmBypass = true;
                editForm().requestSubmit();
            };
            const confirmEditWithParent = () => submitEdit(true);
            const confirmEditWithoutParent = () => submitEdit(false);
            const openDuplicates = () => duplicatesModal().classList.add('open');
            const closeDuplicates = () => duplicatesModal().classList.remove('open');
            const openDeleteDuplicatesConfirm = () => deleteDuplicatesConfirmModal().classList.add('open');
            const closeDeleteDuplicatesConfirm = () => deleteDuplicatesConfirmModal().classList.remove('open');
            const submitDeleteDuplicates = () => {
                const checked = document.querySelectorAll('.dup-item-enf:checked').length;
                if (checked === 0) return;
                document.getElementById('duplicatesDeleteFormEnf').submit();
            };
            const openDeleteInventoryStep1 = () => deleteInventoryStep1().classList.add('open');
            const closeDeleteInventoryStep1 = () => deleteInventoryStep1().classList.remove('open');
            const openDeleteInventoryStep2 = () => {
                closeDeleteInventoryStep1();
                deleteInventoryStep2().classList.add('open');
            };
            const closeDeleteInventoryStep2 = () => deleteInventoryStep2().classList.remove('open');

            const openDelete = (btn) => {
                const id = btn.dataset.id;
                const nombre = btn.dataset.nombre || 'Medicamento';

                deleteName().textContent = nombre;
                deleteForm().action = `/medicamentos/enfermeria/${id}/eliminar`;
                deleteModal().classList.add('open');
            };

            const closeDelete = () => deleteModal().classList.remove('open');
            const closeErrorModal = () => errorModal()?.classList.remove('open');
            const startMinimoBulkEdit = (ev) => {
                if (ev) ev.stopPropagation();
                minEditActive = true;
                minEditScope().classList.add('min-editing');
                const first = minEditScope().querySelector('.min-input-enf');
                if (first) first.focus();
            };
            const finishMinimoBulkEdit = () => {
                if (!minEditActive) return;
                minEditActive = false;
                bulkMinForm().requestSubmit();
            };

            const renderResults = (items) => {
                const unique = [];
                const seen = new Set();

                (items || []).forEach(it => {
                    if (!it || it.id == null) return;
                    if (seen.has(it.id)) return;
                    seen.add(it.id);
                    unique.push(it);
                });

                if (!unique.length) {
                    resultsBox().innerHTML = `<div style="padding:14px; color:var(--muted);">No se encontraron resultados.</div>`;
                    return;
                }

                resultsBox().innerHTML = unique.map(it => `
                    <button type="button" class="result-item"
                            data-id="${it.id}"
                            data-nombre="${(it.nombre || '').replace(/"/g, '&quot;')}"
                            data-presentacion="${(it.presentacion || '').replace(/"/g, '&quot;')}"
                            data-stock="${it.stockActual ?? ''}">
                        <div class="result-name">${it.nombre || ''}</div>
                        <div class="result-sub">
                            ${(it.presentacion || 'Sin presentacion')} - Disponible en interna: ${it.stockActual ?? 0}
                        </div>
                    </button>
                `).join('');

                resultsBox().querySelectorAll('.result-item').forEach(btn => {
                    btn.addEventListener('click', () => {
                        addMedicamentoId().value = btn.dataset.id;
                        cantidadMover().max = btn.dataset.stock || '';

                        selectedBox().classList.add('open');
                        selectedBox().innerHTML = `
                            <div style="font-weight:900;">${btn.dataset.nombre}</div>
                            <div style="margin-top:4px; color:var(--muted);">
                                ${btn.dataset.presentacion || 'Sin presentacion'} - Disponible en interna: ${btn.dataset.stock || 0}
                            </div>
                        `;

                        searchInput().value = btn.dataset.nombre || '';
                        resultsBox().innerHTML = '';
                    });
                });
            };

            const buscar = async (q) => {
                if (!q || q.trim().length < 2) {
                    resultsBox().innerHTML = `<div style="padding:14px; color:var(--muted);">Escribe al menos 2 letras.</div>`;
                    return;
                }

                try {
                    const res = await fetch(`/medicamentos/enfermeria/suggest?q=${encodeURIComponent(q.trim())}`);
                    const data = await res.json();
                    renderResults(data);
                } catch (e) {
                    resultsBox().innerHTML = `<div style="padding:14px; color:#b91c1c;">No se pudo consultar el inventario interno.</div>`;
                }
            };

            const bind = () => {
                editForm().addEventListener('submit', (e) => {
                    if (editConfirmBypass) {
                        editConfirmBypass = false;
                        return;
                    }
                    e.preventDefault();
                    const nuevo = Number(editStockEnfermeria().value || 0);
                    const anterior = Number(editStockEnfermeria().getAttribute('data-original-stock') || 0);
                    const delta = nuevo - anterior;
                    if (delta === 0) {
                        submitEdit(false);
                        return;
                    }
                    if (delta > 0) {
                        editConfirmMessage().textContent = `Tienes +${delta} unidades. Quieres descontar esas unidades del Inventario de Uso Interno?`;
                    } else {
                        editConfirmMessage().textContent = `Tienes ${delta} unidades. Quieres devolver estas unidades al Inventario de Uso Interno?`;
                    }
                    editConfirmModal().classList.add('open');
                });

                fileInput().addEventListener('change', () => setFileName(fileInput().files?.[0]));

                ['dragenter','dragover'].forEach(ev => dropzone().addEventListener(ev, (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    dropzone().classList.add('is-drag');
                }));

                ['dragleave','drop'].forEach(ev => dropzone().addEventListener(ev, (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    dropzone().classList.remove('is-drag');
                }));

                dropzone().addEventListener('drop', (e) => {
                    const file = e.dataTransfer.files?.[0];
                    if (!file) return;
                    fileInput().files = e.dataTransfer.files;
                    setFileName(file);
                });

                const selectAll = document.getElementById('dupSelectAllEnf');
                if (selectAll) {
                    selectAll.addEventListener('change', () => {
                        document.querySelectorAll('.dup-item-enf').forEach((it) => {
                            it.checked = selectAll.checked;
                        });
                    });
                }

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

            return {
                openImport, closeImport, pickFile,
                openMore, closeMore,
                openEdit, closeEdit, closeEditConfirm, confirmEditWithParent, confirmEditWithoutParent,
                openDelete, closeDelete,
                closeErrorModal,
                startMinimoBulkEdit,
                openDuplicates, closeDuplicates,
                openDeleteDuplicatesConfirm, closeDeleteDuplicatesConfirm, submitDeleteDuplicates,
                openDeleteInventoryStep1, closeDeleteInventoryStep1, openDeleteInventoryStep2, closeDeleteInventoryStep2
            };
        })();
    