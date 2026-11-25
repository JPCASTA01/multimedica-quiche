
        const HistorialInv = (() => {
            const modal = () => document.getElementById('historyRequestModal');
            const summary = () => document.getElementById('historyRequestSummary');
            const itemsWrap = () => document.getElementById('historyRequestItemsWrap');
            const errorBox = () => document.getElementById('historyRequestError');
            const editModal = () => document.getElementById('historyEditModal');
            const editForm = () => document.getElementById('historyEditForm');
            const editItemsBody = () => document.getElementById('historyEditItems');
            const editSuggestions = () => document.getElementById('historyEditSuggestions');
            const editError = () => document.getElementById('historyEditError');
            const deleteModal = () => document.getElementById('historyDeleteModal');
            const deleteForm = () => document.getElementById('historyDeleteForm');
            const deleteError = () => document.getElementById('historyDeleteError');
            let lastTrigger = null;
            let requestVersion = 0;
            let editVersion = 0;
            let deleteVersion = 0;
            let editSearchVersion = 0;
            let editSearchTimer = null;
            let editData = null;
            const editItems = new Map();

            const destinationLabel = (value) => ({
                ENFERMERIA: 'Enfermería',
                SALA_OPERACIONES: 'Sala de Operaciones',
                USO_PACIENTE_INTERNO: 'Uso de Paciente Interno',
                CARRITO_ROJO: 'Carrito Rojo'
            })[value] || value || '-';

            const formatDate = (value) => {
                if (!value) return '-';
                const date = new Date(value);
                if (Number.isNaN(date.getTime())) return value;
                return new Intl.DateTimeFormat('es-GT', {
                    day: '2-digit',
                    month: '2-digit',
                    year: 'numeric',
                    hour: '2-digit',
                    minute: '2-digit'
                }).format(date);
            };

            const setError = (message) => {
                errorBox().textContent = message || '';
                errorBox().classList.toggle('open', Boolean(message));
            };

            const setBoxError = (box, message) => {
                box.textContent = message || '';
                box.classList.toggle('open', Boolean(message));
            };

            const fetchRequest = async (numero) => {
                const response = await fetch(
                    `/medicamentos/interna/requerimientos/${encodeURIComponent(numero)}`,
                    { headers: { Accept: 'application/json' } }
                );
                if (!response.ok) {
                    throw new Error('No se encontró el requerimiento solicitado.');
                }
                return response.json();
            };

            const renderItems = (items) => {
                const body = document.getElementById('historyRequestItems');
                body.replaceChildren();
                (items || []).forEach(item => {
                    const row = document.createElement('tr');
                    const name = document.createElement('td');
                    name.textContent = item.nombre || 'Medicamento';
                    const presentation = document.createElement('td');
                    presentation.textContent = item.presentacion || '—';
                    const quantity = document.createElement('td');
                    quantity.textContent = String(item.cantidad ?? 0);
                    row.append(name, presentation, quantity);
                    body.appendChild(row);
                });
            };

            const renderRequest = (data) => {
                document.getElementById('historyRequestTitle').textContent =
                    `Resumen del Requerimiento #${data.numero}`;
                document.getElementById('historyRequestSubtitle').textContent =
                    'Salida registrada desde Farmacia General.';
                document.getElementById('historyRequestDestination').textContent =
                    destinationLabel(data.destino);
                document.getElementById('historyRequestPerson').textContent = data.personaRecibe || '-';
                document.getElementById('historyRequestTotal').textContent = String(data.cantidadTotal ?? 0);
                document.getElementById('historyRequestDate').textContent = formatDate(data.fechaEnvio);
                document.getElementById('historyRequestUser').textContent = data.usernameEnvio || '-';
                renderItems(data.items);
                summary().hidden = false;
                itemsWrap().hidden = false;
                setError('');
            };

            const openRequest = async (event, trigger) => {
                event?.preventDefault();
                const numero = trigger?.getAttribute('data-numero');
                if (!numero) return;
                lastTrigger = trigger;
                const version = ++requestVersion;
                document.getElementById('historyRequestTitle').textContent =
                    `Resumen del Requerimiento #${numero}`;
                document.getElementById('historyRequestSubtitle').textContent = 'Cargando información...';
                summary().hidden = true;
                itemsWrap().hidden = true;
                setError('');
                modal().classList.add('open');
                modal().setAttribute('aria-hidden', 'false');
                try {
                    const data = await fetchRequest(numero);
                    if (version === requestVersion) {
                        renderRequest(data);
                    }
                } catch (error) {
                    if (version === requestVersion) {
                        document.getElementById('historyRequestSubtitle').textContent =
                            'No fue posible cargar el resumen.';
                        setError(error.message || 'No se pudo cargar el requerimiento.');
                    }
                }
            };

            const closeEditSuggestions = () => {
                editSuggestions().classList.remove('open');
                editSuggestions().replaceChildren();
            };

            const renderEditItems = () => {
                const body = editItemsBody();
                body.replaceChildren();
                editItems.forEach(item => {
                    const row = document.createElement('tr');
                    row.dataset.id = String(item.id);

                    const nameCell = document.createElement('td');
                    const name = document.createElement('strong');
                    name.textContent = item.nombre || 'Medicamento';
                    const hiddenId = document.createElement('input');
                    hiddenId.type = 'hidden';
                    hiddenId.name = 'medicamentoIds';
                    hiddenId.value = String(item.id);
                    nameCell.append(name, hiddenId);

                    const presentation = document.createElement('td');
                    presentation.textContent = item.presentacion || '—';

                    const stock = document.createElement('td');
                    stock.textContent = String(item.stockFarmaciaGeneral);

                    const quantityCell = document.createElement('td');
                    const quantity = document.createElement('input');
                    quantity.type = 'number';
                    quantity.className = 'input history-edit-qty';
                    quantity.name = 'cantidades';
                    quantity.min = '1';
                    quantity.max = String(item.cantidadMaximaEditable);
                    quantity.required = true;
                    quantity.value = String(item.cantidad);
                    quantity.setAttribute('aria-label', `Cantidad de ${item.nombre}`);
                    quantity.addEventListener('input', () => {
                        item.cantidad = Number.parseInt(quantity.value || '', 10) || 0;
                        setBoxError(editError(), '');
                    });
                    quantityCell.appendChild(quantity);

                    const actionCell = document.createElement('td');
                    const remove = document.createElement('button');
                    remove.type = 'button';
                    remove.className = 'history-edit-remove';
                    remove.textContent = 'Quitar';
                    remove.addEventListener('click', () => {
                        editItems.delete(item.id);
                        renderEditItems();
                    });
                    actionCell.appendChild(remove);

                    row.append(nameCell, presentation, stock, quantityCell, actionCell);
                    body.appendChild(row);
                });

                const empty = editItems.size === 0;
                document.getElementById('historyEditEmpty').hidden = !empty;
                document.getElementById('historyEditItemsTable').hidden = empty;
                setBoxError(editError(), '');
            };

            const renderEdit = (data) => {
                editData = data;
                editItems.clear();
                (data.items || []).forEach(item => {
                    editItems.set(Number(item.medicamentoId), {
                        id: Number(item.medicamentoId),
                        nombre: item.nombre || 'Medicamento',
                        presentacion: item.presentacion || '',
                        cantidad: Number(item.cantidad) || 0,
                        cantidadOriginal: Number(item.cantidad) || 0,
                        stockFarmaciaGeneral: Number(item.stockFarmaciaGeneral) || 0,
                        cantidadMaximaEditable: Number(item.cantidadMaximaEditable) || Number(item.cantidad) || 0
                    });
                });
                document.getElementById('historyEditTitle').textContent =
                    `Editar Requerimiento #${data.numero}`;
                document.getElementById('historyEditSubtitle').textContent =
                    'Agrega, ajusta o quita medicamentos. El destino y la persona se conservan.';
                document.getElementById('historyEditDestination').textContent = destinationLabel(data.destino);
                document.getElementById('historyEditPerson').textContent = data.personaRecibe || '-';
                document.getElementById('historyEditMeta').hidden = false;
                document.getElementById('historyEditSearchWrap').hidden = false;
                document.getElementById('historyEditItemsWrap').hidden = false;
                editForm().action = `/medicamentos/interna/requerimientos/${encodeURIComponent(data.numero)}/editar`;
                document.getElementById('historyEditAccept').disabled = false;
                renderEditItems();
                window.setTimeout(() => document.getElementById('historyEditSearch').focus(), 0);
            };

            const addEditItem = (medicine) => {
                const id = Number(medicine.id);
                const stockGeneral = Number(medicine.stockActual) || 0;
                if (!Number.isInteger(id)) return;
                const existing = editItems.get(id);
                if (existing) {
                    if (existing.cantidad >= existing.cantidadMaximaEditable) {
                        setBoxError(editError(), `No hay más stock disponible para ${existing.nombre}.`);
                        return;
                    }
                    existing.cantidad += 1;
                } else {
                    if (stockGeneral <= 0) {
                        setBoxError(editError(), 'El medicamento seleccionado no tiene stock disponible.');
                        return;
                    }
                    editItems.set(id, {
                        id,
                        nombre: medicine.nombre || 'Medicamento',
                        presentacion: medicine.presentacion || '',
                        cantidad: 1,
                        cantidadOriginal: 0,
                        stockFarmaciaGeneral: stockGeneral,
                        cantidadMaximaEditable: stockGeneral
                    });
                }
                renderEditItems();
                closeEditSuggestions();
                document.getElementById('historyEditSearch').value = '';
                const input = editItemsBody().querySelector(`tr[data-id="${id}"] .history-edit-qty`);
                input?.focus();
                input?.select();
            };

            const renderEditSuggestions = (medicines) => {
                const box = editSuggestions();
                box.replaceChildren();
                if (!Array.isArray(medicines) || medicines.length === 0) {
                    const empty = document.createElement('div');
                    empty.className = 'history-edit-empty';
                    empty.textContent = 'No se encontraron medicamentos.';
                    box.appendChild(empty);
                    box.classList.add('open');
                    return;
                }
                medicines.forEach(medicine => {
                    const id = Number(medicine.id);
                    const generalStock = Number(medicine.stockActual) || 0;
                    const existing = editItems.get(id);
                    const additional = existing
                        ? Math.max(existing.cantidadMaximaEditable - existing.cantidad, 0)
                        : generalStock;
                    const button = document.createElement('button');
                    button.type = 'button';
                    button.className = 'history-edit-suggestion';
                    button.disabled = additional <= 0;
                    const title = document.createElement('b');
                    title.textContent = medicine.nombre || 'Medicamento';
                    const detail = document.createElement('small');
                    detail.textContent = `${medicine.presentacion || 'Sin presentación'} · Disponible adicional: ${additional}`;
                    button.append(title, detail);
                    button.addEventListener('click', () => addEditItem(medicine));
                    box.appendChild(button);
                });
                box.classList.add('open');
            };

            const searchEditMedicines = async () => {
                const query = document.getElementById('historyEditSearch').value.trim();
                const version = ++editSearchVersion;
                if (query.length < 2) {
                    closeEditSuggestions();
                    return;
                }
                try {
                    const response = await fetch(
                        `/medicamentos/suggest?tipoFarmacia=INTERNA&q=${encodeURIComponent(query)}`,
                        { headers: { Accept: 'application/json' } }
                    );
                    if (!response.ok) throw new Error('No se pudo buscar medicamentos.');
                    const medicines = await response.json();
                    if (version === editSearchVersion) renderEditSuggestions(medicines);
                } catch (error) {
                    if (version === editSearchVersion) {
                        closeEditSuggestions();
                        setBoxError(editError(), error.message || 'No se pudo completar la búsqueda.');
                    }
                }
            };

            const openEdit = async (event, trigger) => {
                event?.preventDefault();
                const numero = trigger?.getAttribute('data-numero');
                if (!numero) return;
                lastTrigger = trigger;
                const version = ++editVersion;
                editData = null;
                editItems.clear();
                closeEditSuggestions();
                document.getElementById('historyEditTitle').textContent = `Editar Requerimiento #${numero}`;
                document.getElementById('historyEditSubtitle').textContent = 'Cargando información...';
                document.getElementById('historyEditMeta').hidden = true;
                document.getElementById('historyEditSearchWrap').hidden = true;
                document.getElementById('historyEditItemsWrap').hidden = true;
                document.getElementById('historyEditAccept').disabled = true;
                setBoxError(editError(), '');
                editModal().classList.add('open');
                editModal().setAttribute('aria-hidden', 'false');
                try {
                    const data = await fetchRequest(numero);
                    if (version === editVersion) renderEdit(data);
                } catch (error) {
                    if (version === editVersion) {
                        document.getElementById('historyEditSubtitle').textContent =
                            'No fue posible cargar el requerimiento.';
                        setBoxError(editError(), error.message || 'No se pudo cargar el requerimiento.');
                    }
                }
            };

            const closeEdit = () => {
                editVersion++;
                editSearchVersion++;
                window.clearTimeout(editSearchTimer);
                editModal().classList.remove('open');
                editModal().setAttribute('aria-hidden', 'true');
                closeEditSuggestions();
                editItems.clear();
                editData = null;
                if (lastTrigger) lastTrigger.focus();
            };

            const renderDelete = (data) => {
                document.getElementById('historyDeleteSubtitle').textContent =
                    'Los artículos volverán a Farmacia General si el destino conserva stock suficiente.';
                document.getElementById('historyDeleteName').textContent = `Requerimiento #${data.numero}`;
                document.getElementById('historyDeleteDescription').textContent =
                    `${data.cantidadTotal ?? 0} unidades · ${destinationLabel(data.destino)} · ${data.personaRecibe || '-'}`;
                document.getElementById('historyDeleteDetail').hidden = false;
                deleteForm().action = `/medicamentos/interna/requerimientos/${encodeURIComponent(data.numero)}/eliminar`;
                document.getElementById('historyDeleteAccept').disabled = false;
                setBoxError(deleteError(), '');
            };

            const openDeleteWithData = (data, trigger) => {
                if (trigger) lastTrigger = trigger;
                deleteVersion++;
                document.getElementById('historyDeleteTitle').textContent = 'Eliminar Requerimiento';
                document.getElementById('historyDeleteDetail').hidden = true;
                document.getElementById('historyDeleteAccept').disabled = true;
                setBoxError(deleteError(), '');
                deleteModal().classList.add('open');
                deleteModal().setAttribute('aria-hidden', 'false');
                renderDelete(data);
            };

            const openDelete = async (event, trigger) => {
                event?.preventDefault();
                const numero = trigger?.getAttribute('data-numero');
                if (!numero) return;
                lastTrigger = trigger;
                const version = ++deleteVersion;
                document.getElementById('historyDeleteTitle').textContent = `Eliminar Requerimiento #${numero}`;
                document.getElementById('historyDeleteSubtitle').textContent = 'Cargando información...';
                document.getElementById('historyDeleteDetail').hidden = true;
                document.getElementById('historyDeleteAccept').disabled = true;
                setBoxError(deleteError(), '');
                deleteModal().classList.add('open');
                deleteModal().setAttribute('aria-hidden', 'false');
                try {
                    const data = await fetchRequest(numero);
                    if (version === deleteVersion) renderDelete(data);
                } catch (error) {
                    if (version === deleteVersion) {
                        document.getElementById('historyDeleteSubtitle').textContent =
                            'No fue posible cargar el requerimiento.';
                        setBoxError(deleteError(), error.message || 'No se pudo cargar el requerimiento.');
                    }
                }
            };

            const closeDelete = () => {
                deleteVersion++;
                deleteModal().classList.remove('open');
                deleteModal().setAttribute('aria-hidden', 'true');
                if (lastTrigger) lastTrigger.focus();
            };

            const closeRequest = () => {
                requestVersion++;
                modal().classList.remove('open');
                modal().setAttribute('aria-hidden', 'true');
                if (lastTrigger) {
                    lastTrigger.focus();
                }
            };

            document.getElementById('historyEditSearch').addEventListener('input', () => {
                window.clearTimeout(editSearchTimer);
                editSearchTimer = window.setTimeout(searchEditMedicines, 500);
            });

            editForm().addEventListener('submit', event => {
                if (!editData) {
                    event.preventDefault();
                    return;
                }
                if (editItems.size === 0) {
                    event.preventDefault();
                    const data = editData;
                    const trigger = lastTrigger;
                    closeEdit();
                    openDeleteWithData(data, trigger);
                    return;
                }
                for (const item of editItems.values()) {
                    const input = editItemsBody().querySelector(
                        `tr[data-id="${item.id}"] .history-edit-qty`
                    );
                    const quantity = Number.parseInt(input?.value || '', 10);
                    if (!Number.isInteger(quantity) || quantity <= 0) {
                        event.preventDefault();
                        setBoxError(editError(), `La cantidad de ${item.nombre} debe ser mayor a 0.`);
                        input?.focus();
                        return;
                    }
                    if (quantity > item.cantidadMaximaEditable) {
                        event.preventDefault();
                        setBoxError(
                            editError(),
                            `La cantidad de ${item.nombre} supera el máximo editable (${item.cantidadMaximaEditable}).`
                        );
                        input?.focus();
                        return;
                    }
                    item.cantidad = quantity;
                }
                const accept = document.getElementById('historyEditAccept');
                accept.disabled = true;
                accept.textContent = 'Guardando...';
            });

            deleteForm().addEventListener('submit', () => {
                const accept = document.getElementById('historyDeleteAccept');
                accept.disabled = true;
                accept.textContent = 'Eliminando...';
            });

            document.addEventListener('keydown', event => {
                if (event.key !== 'Escape') return;
                if (deleteModal().classList.contains('open')) {
                    event.preventDefault();
                    closeDelete();
                } else if (editModal().classList.contains('open')) {
                    event.preventDefault();
                    closeEdit();
                } else if (modal().classList.contains('open')) {
                    event.preventDefault();
                    closeRequest();
                }
            });

            return {
                openRequest,
                closeRequest,
                openEdit,
                closeEdit,
                openDelete,
                closeDelete
            };
        })();
    