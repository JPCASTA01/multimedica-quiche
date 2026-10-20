
        const Inv = (() => {
            const modal = () => document.getElementById('importModal');
            const dz = () => document.getElementById('dropzone');
            const fi = () => document.getElementById('fileInput');
            const fn = () => document.getElementById('fileName');

            const deleteModal = () => document.getElementById('deleteModalInterna');
            const deleteForm = () => document.getElementById('deleteFormInterna');
            const deleteName = () => document.getElementById('deleteNameInterna');
            const deleteTipo = () => document.getElementById('deleteTipoInterna');
            const addItemsModal = () => document.getElementById('addItemsModalInterna');
            const addItemsForm = () => document.getElementById('addItemsFormInterna');
            const addItemsSub = () => document.getElementById('addItemsSubInterna');
            const sendModal = () => document.getElementById('sendModalInterna');
            const sendForm = () => document.getElementById('sendFormInterna');
            const sendSub = () => document.getElementById('sendSubInterna');
            const requestModal = () => document.getElementById('requestModalInterna');
            const requestForm = () => document.getElementById('requestFormInterna');
            const requestEdit = () => document.getElementById('requestEditInterna');
            const requestReview = () => document.getElementById('requestReviewInterna');
            const requestSearch = () => document.getElementById('requestSearchInterna');
            const requestSuggestions = () => document.getElementById('requestSuggestionsInterna');
            const requestItemsBody = () => document.getElementById('requestItemsBodyInterna');
            const requestItemsTable = () => document.getElementById('requestItemsTableInterna');
            const requestEmpty = () => document.getElementById('requestEmptyInterna');
            const requestError = () => document.getElementById('requestErrorInterna');
            const requestConfirm = () => document.getElementById('requestConfirmInterna');
            const bulkMinForm = () => document.getElementById('bulkMinFormInt');
            const minEditScope = () => document.getElementById('minEditScopeInt');
            let minEditActive = false;
            let requestSearchTimer = null;
            let requestSearchVersion = 0;
            const requestItems = new Map();

            const openImport = () => modal().classList.add('open');
            const closeImport = () => modal().classList.remove('open');

            const pickFile = () => fi().click();

            const setFileName = (file) => {
                if (!file) { fn().textContent = fn().getAttribute('data-default-name') || ''; return; }
                fn().textContent = file.name;
            };

            const openDelete = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Medicamento';
                const tipo = btn.getAttribute('data-tipo') || 'INTERNA';

                deleteName().textContent = nombre;
                deleteTipo().value = tipo;
                deleteForm().action = `/medicamentos/${id}/eliminar`;
                deleteModal().classList.add('open');
            };

            const closeDelete = () => deleteModal().classList.remove('open');

            const openAddItems = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Medicamento';
                const tipo = btn.getAttribute('data-tipo') || 'INTERNA';

                addItemsSub().innerHTML = `Indica cuántos items deseas agregar al stock de: <strong>${nombre}</strong>`;
                addItemsForm().action = `/medicamentos/${id}/agregar-stock`;
                addItemsForm().querySelector('[name="tipoFarmacia"]').value = tipo;
                document.getElementById('cantidadAgregarInterna').value = '';
                addItemsModal().classList.add('open');
            };

            const closeAddItems = () => addItemsModal().classList.remove('open');
            const openSend = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Medicamento';

                sendSub().innerHTML = `Confirma la salida para: <strong>${nombre}</strong>`;
                sendForm().action = `/medicamentos/${id}/enviar-inventario`;
                document.getElementById('cantidadEnviarInterna').value = '';
                document.getElementById('destinoEnviarInterna').value = '';
                document.getElementById('personaRecibeInterna').value = '';
                const sendError = document.getElementById('sendErrorInterna');
                if (sendError) sendError.hidden = true;
                sendModal().classList.add('open');
            };
            const closeSend = () => sendModal().classList.remove('open');
            const destinationLabel = (value) => ({
                ENFERMERIA: 'Enfermería',
                SALA_OPERACIONES: 'Sala de Operaciones',
                USO_PACIENTE_INTERNO: 'Uso de Paciente Interno',
                CARRITO_ROJO: 'Carrito Rojo'
            })[value] || value || '-';
            const createUuid = () => {
                if (window.crypto && typeof window.crypto.randomUUID === 'function') {
                    return window.crypto.randomUUID();
                }
                const bytes = new Uint8Array(16);
                if (window.crypto && typeof window.crypto.getRandomValues === 'function') {
                    window.crypto.getRandomValues(bytes);
                } else {
                    for (let i = 0; i < bytes.length; i++) {
                        bytes[i] = Math.floor(Math.random() * 256);
                    }
                }
                bytes[6] = (bytes[6] & 0x0f) | 0x40;
                bytes[8] = (bytes[8] & 0x3f) | 0x80;
                const hex = Array.from(bytes, value => value.toString(16).padStart(2, '0')).join('');
                return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
            };
            const setRequestError = (message) => {
                const box = requestError();
                box.textContent = message || '';
                box.classList.toggle('open', Boolean(message));
            };
            const closeRequestSuggestions = () => {
                requestSuggestions().classList.remove('open');
                requestSuggestions().replaceChildren();
            };
            const renderRequestItems = () => {
                const body = requestItemsBody();
                body.replaceChildren();
                requestItems.forEach(item => {
                    const row = document.createElement('tr');
                    row.dataset.id = String(item.id);

                    const nameCell = document.createElement('td');
                    const name = document.createElement('strong');
                    name.textContent = item.nombre;
                    nameCell.appendChild(name);
                    const hiddenId = document.createElement('input');
                    hiddenId.type = 'hidden';
                    hiddenId.name = 'medicamentoIds';
                    hiddenId.value = String(item.id);
                    nameCell.appendChild(hiddenId);

                    const presentationCell = document.createElement('td');
                    presentationCell.textContent = item.presentacion || '—';

                    const stockCell = document.createElement('td');
                    stockCell.textContent = String(item.stock);

                    const quantityCell = document.createElement('td');
                    const quantity = document.createElement('input');
                    quantity.type = 'number';
                    quantity.className = 'input request-qty';
                    quantity.name = 'cantidades';
                    quantity.min = '1';
                    quantity.max = String(item.stock);
                    quantity.required = true;
                    quantity.value = String(item.cantidad);
                    quantity.addEventListener('input', () => {
                        item.cantidad = Number.parseInt(quantity.value, 10) || 0;
                        setRequestError('');
                    });
                    quantityCell.appendChild(quantity);

                    const actionCell = document.createElement('td');
                    const remove = document.createElement('button');
                    remove.type = 'button';
                    remove.className = 'request-remove';
                    remove.textContent = 'Quitar';
                    remove.addEventListener('click', () => {
                        requestItems.delete(item.id);
                        renderRequestItems();
                    });
                    actionCell.appendChild(remove);

                    row.append(nameCell, presentationCell, stockCell, quantityCell, actionCell);
                    body.appendChild(row);
                });

                const empty = requestItems.size === 0;
                requestEmpty().hidden = !empty;
                requestItemsTable().hidden = empty;
            };
            const addRequestItem = (medicine) => {
                const id = Number(medicine.id);
                const stock = Number(medicine.stockActual) || 0;
                if (!Number.isInteger(id) || stock <= 0) {
                    setRequestError('El medicamento seleccionado no tiene stock disponible.');
                    return;
                }
                const existing = requestItems.get(id);
                if (existing) {
                    existing.cantidad = Math.min(existing.cantidad + 1, existing.stock);
                } else {
                    requestItems.set(id, {
                        id,
                        nombre: medicine.nombre || 'Medicamento',
                        presentacion: medicine.presentacion || '',
                        stock,
                        cantidad: 1
                    });
                }
                renderRequestItems();
                closeRequestSuggestions();
                requestSearch().value = '';
                setRequestError('');
                const quantity = requestItemsBody().querySelector(`tr[data-id="${id}"] .request-qty`);
                if (quantity) {
                    quantity.focus();
                    quantity.select();
                }
            };
            const renderRequestSuggestions = (medicines) => {
                const box = requestSuggestions();
                box.replaceChildren();
                if (!Array.isArray(medicines) || medicines.length === 0) {
                    const empty = document.createElement('div');
                    empty.className = 'request-empty';
                    empty.textContent = 'No se encontraron medicamentos.';
                    box.appendChild(empty);
                    box.classList.add('open');
                    return;
                }
                medicines.forEach(medicine => {
                    const button = document.createElement('button');
                    button.type = 'button';
                    button.className = 'request-suggestion';
                    const stock = Number(medicine.stockActual) || 0;
                    button.disabled = stock <= 0;
                    const title = document.createElement('b');
                    title.textContent = medicine.nombre || 'Medicamento';
                    const detail = document.createElement('small');
                    detail.textContent = `${medicine.presentacion || 'Sin presentación'} · Disponible: ${stock}`;
                    button.append(title, detail);
                    button.addEventListener('click', () => addRequestItem(medicine));
                    box.appendChild(button);
                });
                box.classList.add('open');
            };
            const searchRequestMedicines = async () => {
                const query = requestSearch().value.trim();
                const version = ++requestSearchVersion;
                if (query.length < 2) {
                    closeRequestSuggestions();
                    return;
                }
                try {
                    const response = await fetch(
                        `/medicamentos/suggest?tipoFarmacia=INTERNA&q=${encodeURIComponent(query)}`,
                        { headers: { Accept: 'application/json' } }
                    );
                    if (!response.ok) throw new Error('No se pudo buscar medicamentos.');
                    const medicines = await response.json();
                    if (version === requestSearchVersion) {
                        renderRequestSuggestions(medicines);
                    }
                } catch (error) {
                    if (version === requestSearchVersion) {
                        closeRequestSuggestions();
                        setRequestError('No se pudo completar la búsqueda. Intenta nuevamente.');
                    }
                }
            };
            const resetRequest = () => {
                requestItems.clear();
                renderRequestItems();
                requestForm().reset();
                document.getElementById('requestIdempotencyInterna').value = createUuid();
                requestEdit().hidden = false;
                requestReview().hidden = true;
                requestConfirm().disabled = false;
                requestConfirm().textContent = 'Confirmar';
                requestSearch().value = '';
                closeRequestSuggestions();
                setRequestError('');
            };
            const openRequest = () => {
                resetRequest();
                requestModal().classList.add('open');
                requestModal().setAttribute('aria-hidden', 'false');
                window.setTimeout(() => requestSearch().focus(), 0);
            };
            const closeRequest = () => {
                requestModal().classList.remove('open');
                requestModal().setAttribute('aria-hidden', 'true');
                resetRequest();
            };
            const reviewRequestData = () => {
                const destination = document.getElementById('requestDestinoInterna').value;
                const person = document.getElementById('requestPersonaInterna').value.trim();
                if (!destination) {
                    setRequestError('Selecciona el inventario destino.');
                    return null;
                }
                if (!person) {
                    setRequestError('Ingresa la persona encargada.');
                    return null;
                }
                if (requestItems.size === 0) {
                    setRequestError('Agrega al menos un medicamento al requerimiento.');
                    return null;
                }
                let total = 0;
                for (const item of requestItems.values()) {
                    const input = requestItemsBody().querySelector(`tr[data-id="${item.id}"] .request-qty`);
                    const quantity = Number.parseInt(input?.value || '', 10);
                    if (!Number.isInteger(quantity) || quantity <= 0) {
                        setRequestError(`La cantidad de ${item.nombre} debe ser mayor a 0.`);
                        input?.focus();
                        return null;
                    }
                    if (quantity > item.stock) {
                        setRequestError(
                            `La cantidad de ${item.nombre} supera el stock disponible (${item.stock}).`
                        );
                        input?.focus();
                        return null;
                    }
                    item.cantidad = quantity;
                    total += quantity;
                }
                return { destination, person, total };
            };
            const reviewRequestDataRows = () => {
                const body = document.getElementById('requestReviewBodyInterna');
                body.replaceChildren();
                requestItems.forEach(item => {
                    const row = document.createElement('tr');
                    const name = document.createElement('td');
                    name.textContent = item.nombre;
                    const presentation = document.createElement('td');
                    presentation.textContent = item.presentacion || '—';
                    const quantity = document.createElement('td');
                    quantity.textContent = String(item.cantidad);
                    row.append(name, presentation, quantity);
                    body.appendChild(row);
                });
            };
            const reviewRequestAction = () => {
                const data = reviewRequestData();
                if (!data) return;
                document.getElementById('requestReviewDestinoInterna').textContent =
                    destinationLabel(data.destination);
                document.getElementById('requestReviewPersonaInterna').textContent = data.person;
                document.getElementById('requestReviewTotalInterna').textContent = String(data.total);
                reviewRequestDataRows();
                setRequestError('');
                closeRequestSuggestions();
                requestEdit().hidden = true;
                requestReview().hidden = false;
            };
            const backToRequest = () => {
                requestReview().hidden = true;
                requestEdit().hidden = false;
                requestConfirm().disabled = false;
                requestConfirm().textContent = 'Confirmar';
                window.setTimeout(() => requestSearch().focus(), 0);
            };
            const startMinimoBulkEdit = (ev) => {
                if (ev) ev.stopPropagation();
                minEditActive = true;
                minEditScope().classList.add('min-editing');
                const first = minEditScope().querySelector('.min-input-int');
                if (first) first.focus();
            };
            const finishMinimoBulkEdit = () => {
                if (!minEditActive) return;
                minEditActive = false;
                bulkMinForm().requestSubmit();
            };

            const bind = () => {
                sendForm().addEventListener('invalid', (event) => {
                    const error = document.getElementById('sendErrorInterna');
                    if (!error) return;
                    event.preventDefault();
                    error.textContent = 'El envío todavía no se ha realizado. Indica una cantidad mayor a cero, el inventario destino y quién recibe.';
                    error.hidden = false;
                }, true);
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
                requestSearch().addEventListener('input', () => {
                    window.clearTimeout(requestSearchTimer);
                    requestSearchTimer = window.setTimeout(searchRequestMedicines, 220);
                });
                requestSearch().addEventListener('keydown', (e) => {
                    if (e.key === 'Enter') {
                        e.preventDefault();
                    }
                });
                requestForm().addEventListener('submit', (e) => {
                    if (requestReview().hidden) {
                        e.preventDefault();
                        reviewRequestAction();
                        return;
                    }
                    if (requestConfirm().disabled) {
                        e.preventDefault();
                        return;
                    }
                    requestConfirm().disabled = true;
                    requestConfirm().textContent = 'Enviando...';
                });
                document.addEventListener('click', (e) => {
                    if (!e.target.closest('.request-search-wrap')) {
                        closeRequestSuggestions();
                    }
                });
                document.addEventListener('keydown', (e) => {
                    if (e.key === 'Escape' && requestModal().classList.contains('open')) {
                        e.preventDefault();
                        closeRequest();
                    }
                });
            };

            window.addEventListener('load', bind);

            return {
                openImport,
                closeImport,
                pickFile,
                openDelete,
                closeDelete,
                openAddItems,
                closeAddItems,
                openSend,
                closeSend,
                openRequest,
                closeRequest,
                reviewRequest: reviewRequestAction,
                backToRequest,
                startMinimoBulkEdit
            };
        })();

