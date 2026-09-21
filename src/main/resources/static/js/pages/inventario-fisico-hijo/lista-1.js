const mdConfig_inventario_fisico_hijo_lista_1 = JSON.parse(document.getElementById('md-config-inventario-fisico-hijo-lista-1').textContent);

        (() => {
            const base = mdConfig_inventario_fisico_hijo_lista_1.v0;
            const byId = (id) => document.getElementById(id);
            const openModal = (id) => {
                const modal = byId(id);
                if (!modal) return;
                modal.classList.add('is-open');
                modal.setAttribute('aria-hidden', 'false');
            };
            const closeModal = (modal) => {
                if (!modal) return;
                modal.classList.remove('is-open');
                modal.setAttribute('aria-hidden', 'true');
            };

            document.querySelectorAll('[data-open]').forEach((button) => {
                button.addEventListener('click', () => openModal(button.dataset.open));
            });
            document.querySelectorAll('[data-close]').forEach((button) => {
                button.addEventListener('click', () => closeModal(button.closest('.ifh-modal')));
            });
            document.querySelectorAll('.ifh-modal').forEach((modal) => {
                modal.addEventListener('click', (event) => {
                    if (event.target === modal) closeModal(modal);
                });
            });
            document.addEventListener('keydown', (event) => {
                if (event.key !== 'Escape') return;
                document.querySelectorAll('.ifh-modal.is-open').forEach(closeModal);
            });

            document.querySelectorAll('.js-add').forEach((button) => {
                button.addEventListener('click', () => {
                    byId('addName').textContent = button.dataset.name || 'Medicamento';
                    byId('addForm').action = `${base}/${button.dataset.id}/agregar-stock`;
                    byId('addQuantity').value = '';
                    openModal('addModal');
                    window.setTimeout(() => byId('addQuantity').focus(), 0);
                });
            });

            let editConfirmBypass = false;
            document.querySelectorAll('.js-edit').forEach((button) => {
                button.addEventListener('click', () => {
                    byId('editName').textContent = `Actualizar cantidad de: ${button.dataset.name || 'Medicamento'}`;
                    byId('editStock').value = Number(button.dataset.stock || 0);
                    byId('editAdjustParent').value = 'false';
                    byId('editForm').action = `${base}/${button.dataset.id}/actualizar-stock`;
                    openModal('editModal');
                    window.setTimeout(() => byId('editStock').focus(), 0);
                });
            });

            byId('editForm')?.addEventListener('submit', (event) => {
                if (editConfirmBypass) {
                    editConfirmBypass = false;
                    return;
                }
                event.preventDefault();
                if (!event.currentTarget.reportValidity()) return;
                openModal('editConfirmModal');
            });

            const submitEdit = (adjustParent) => {
                byId('editAdjustParent').value = adjustParent ? 'true' : 'false';
                closeModal(byId('editConfirmModal'));
                editConfirmBypass = true;
                byId('editForm').requestSubmit();
            };
            byId('editConfirmYes')?.addEventListener('click', () => submitEdit(true));
            byId('editConfirmNo')?.addEventListener('click', () => submitEdit(false));

            const minScope = byId('ifhMinEditScope');
            const minForm = byId('ifhMinForm');
            const minInputs = Array.from(document.querySelectorAll('.ifh-min-input'));
            let minEditing = false;

            const startMinEdit = (event) => {
                event.stopPropagation();
                if (!minInputs.length) return;
                minEditing = true;
                minScope.classList.add('ifh-min-editing');
                minInputs[0].focus();
                minInputs[0].select();
            };
            const saveMinEdit = () => {
                if (!minEditing) return;
                minEditing = false;
                minForm.requestSubmit();
            };
            const cancelMinEdit = () => {
                minInputs.forEach((input) => {
                    input.value = input.dataset.original || '0';
                });
                minEditing = false;
                minScope.classList.remove('ifh-min-editing');
            };

            byId('ifhMinTrigger')?.addEventListener('click', startMinEdit);
            minInputs.forEach((input) => {
                input.addEventListener('keydown', (event) => {
                    if (event.key === 'Enter') {
                        event.preventDefault();
                        saveMinEdit();
                    } else if (event.key === 'Escape') {
                        event.preventDefault();
                        event.stopPropagation();
                        cancelMinEdit();
                    }
                });
            });
            document.addEventListener('click', (event) => {
                if (minEditing && !minScope.contains(event.target)) saveMinEdit();
            });

            const fileInput = byId('importFile');
            const dropzone = byId('importDropzone');
            const fileName = byId('importFileName');
            const updateFileName = () => {
                fileName.textContent = fileInput.files?.[0]?.name || 'Archivo Excel .xlsx';
            };
            dropzone?.addEventListener('click', () => fileInput.click());
            dropzone?.addEventListener('keydown', (event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault();
                    fileInput.click();
                }
            });
            fileInput?.addEventListener('change', updateFileName);
            ['dragenter', 'dragover'].forEach((eventName) => {
                dropzone?.addEventListener(eventName, (event) => {
                    event.preventDefault();
                    dropzone.classList.add('is-dragging');
                });
            });
            ['dragleave', 'drop'].forEach((eventName) => {
                dropzone?.addEventListener(eventName, (event) => {
                    event.preventDefault();
                    dropzone.classList.remove('is-dragging');
                });
            });
            dropzone?.addEventListener('drop', (event) => {
                if (!event.dataTransfer?.files?.length) return;
                fileInput.files = event.dataTransfer.files;
                updateFileName();
            });
        })();
    