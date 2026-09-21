
        const InvSO = (() => {
            const modal = () => document.getElementById('importModalSO');
            const dz = () => document.getElementById('dropzoneSO');
            const fi = () => document.getElementById('fileInputSO');
            const fn = () => document.getElementById('fileNameSO');

            const deleteModal = () => document.getElementById('deleteModalSO');
            const deleteForm = () => document.getElementById('deleteFormSO');
            const deleteName = () => document.getElementById('deleteNameSO');
            const duplicatesModal = () => document.getElementById('duplicatesModalSO');
            const deleteDuplicatesConfirmModal = () => document.getElementById('deleteDuplicatesConfirmModalSO');
            const deleteInventoryStep1 = () => document.getElementById('deleteInventoryStep1SO');
            const deleteInventoryStep2 = () => document.getElementById('deleteInventoryStep2SO');
            const errorModal = () => document.getElementById('inventoryErrorModalSO');
            const addItemsModal = () => document.getElementById('addItemsModalSO');
            const addItemsForm = () => document.getElementById('addItemsFormSO');
            const addItemsSub = () => document.getElementById('addItemsSubSO');
            const editStockModal = () => document.getElementById('editStockModalSO');
            const editStockForm = () => document.getElementById('editStockFormSO');
            const editStockSub = () => document.getElementById('editStockSubSO');
            const stockActualInput = () => document.getElementById('stockActualSO');
            const editAjustarUsoInterno = () => document.getElementById('editAjustarUsoInternoSO');
            const editConfirmModal = () => document.getElementById('editConfirmModalSO');
            const editConfirmMessage = () => document.getElementById('editConfirmMessageSO');
            const bulkMinForm = () => document.getElementById('bulkMinFormSO');
            const minEditScope = () => document.getElementById('minEditScopeSO');
            let minEditActive = false;

            const openImport = () => modal().classList.add('open');
            const closeImport = () => modal().classList.remove('open');

            const pickFile = () => fi().click();

            const setFileName = (file) => {
                if (!file) {
                    fn().textContent = "Debe llamarse: plantilla_sala_operaciones.xlsx";
                    return;
                }
                fn().textContent = file.name;
            };

            const openDelete = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Registro';

                deleteName().textContent = nombre;
                deleteForm().action = `/inventario/sala-operaciones/eliminar/${id}`;
                deleteModal().classList.add('open');
            };

            const closeDelete = () => deleteModal().classList.remove('open');
            const closeErrorModal = () => errorModal()?.classList.remove('open');
            const openDuplicates = () => duplicatesModal().classList.add('open');
            const closeDuplicates = () => duplicatesModal().classList.remove('open');
            const openDeleteDuplicatesConfirm = () => deleteDuplicatesConfirmModal().classList.add('open');
            const closeDeleteDuplicatesConfirm = () => deleteDuplicatesConfirmModal().classList.remove('open');
            const submitDeleteDuplicates = () => {
                const checked = document.querySelectorAll('.dup-item-so:checked').length;
                if (checked === 0) return;
                document.getElementById('duplicatesDeleteFormSO').submit();
            };
            const openDeleteInventoryStep1 = () => deleteInventoryStep1().classList.add('open');
            const closeDeleteInventoryStep1 = () => deleteInventoryStep1().classList.remove('open');
            const openDeleteInventoryStep2 = () => {
                closeDeleteInventoryStep1();
                deleteInventoryStep2().classList.add('open');
            };
            const closeDeleteInventoryStep2 = () => deleteInventoryStep2().classList.remove('open');

            const openAddItems = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Registro';
                addItemsSub().innerHTML = `Indica cuantos items deseas agregar al stock de: <strong>${nombre}</strong>`;
                addItemsForm().action = `/inventario/sala-operaciones/agregar-stock/${id}`;
                document.getElementById('cantidadAgregarSO').value = '';
                addItemsModal().classList.add('open');
            };

            const closeAddItems = () => addItemsModal().classList.remove('open');

            const openEditStock = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Registro';
                const stock = Number(btn.getAttribute('data-stock') || 0);
                editStockSub().innerHTML = `Actualiza la cantidad de Sala para: <strong>${nombre}</strong>`;
                editStockForm().action = `/inventario/sala-operaciones/actualizar-stock/${id}`;
                stockActualInput().value = stock;
                stockActualInput().setAttribute('data-original-stock', String(stock));
                editAjustarUsoInterno().value = 'false';
                editStockModal().classList.add('open');
            };

            const closeEditStock = () => editStockModal().classList.remove('open');
            const closeEditConfirm = () => editConfirmModal().classList.remove('open');
            let editConfirmBypass = false;
            const submitEdit = (ajustarUsoInterno) => {
                editAjustarUsoInterno().value = ajustarUsoInterno ? 'true' : 'false';
                closeEditConfirm();
                editConfirmBypass = true;
                editStockForm().requestSubmit();
            };
            const confirmEditWithParent = () => submitEdit(true);
            const confirmEditWithoutParent = () => submitEdit(false);
            const startMinimoBulkEdit = (ev) => {
                if (ev) ev.stopPropagation();
                minEditActive = true;
                minEditScope().classList.add('min-editing');
                const first = minEditScope().querySelector('.min-input-so');
                if (first) first.focus();
            };
            const finishMinimoBulkEdit = () => {
                if (!minEditActive) return;
                minEditActive = false;
                bulkMinForm().requestSubmit();
            };

            const bind = () => {
                editStockForm().addEventListener('submit', (e) => {
                    if (editConfirmBypass) {
                        editConfirmBypass = false;
                        return;
                    }
                    e.preventDefault();
                    const nuevo = Number(stockActualInput().value || 0);
                    const anterior = Number(stockActualInput().getAttribute('data-original-stock') || 0);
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

                const input = fi();
                input.addEventListener('change', () => setFileName(input.files?.[0]));

                const drop = dz();
                ['dragenter','dragover'].forEach(ev => drop.addEventListener(ev, (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    drop.classList.add('is-drag');
                }));

                ['dragleave','drop'].forEach(ev => drop.addEventListener(ev, (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    drop.classList.remove('is-drag');
                }));

                drop.addEventListener('drop', (e) => {
                    const file = e.dataTransfer.files?.[0];
                    if (!file) return;
                    input.files = e.dataTransfer.files;
                    setFileName(file);
                });

                const selectAll = document.getElementById('dupSelectAllSO');
                if (selectAll) {
                    selectAll.addEventListener('change', () => {
                        document.querySelectorAll('.dup-item-so').forEach((it) => {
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

            return { openImport, closeImport, pickFile, openDelete, closeDelete, closeErrorModal, openDuplicates, closeDuplicates, openDeleteDuplicatesConfirm, closeDeleteDuplicatesConfirm, submitDeleteDuplicates, openDeleteInventoryStep1, closeDeleteInventoryStep1, openDeleteInventoryStep2, closeDeleteInventoryStep2, openAddItems, closeAddItems, openEditStock, closeEditStock, closeEditConfirm, confirmEditWithParent, confirmEditWithoutParent, startMinimoBulkEdit };
        })();
    