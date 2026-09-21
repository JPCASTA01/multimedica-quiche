
        (function () {
            function nuevaLlaveIdempotencia() {
                if (window.crypto && typeof window.crypto.randomUUID === 'function') {
                    return window.crypto.randomUUID();
                }
                return 'gm-' + Date.now() + '-' + Math.random().toString(36).slice(2, 10);
            }

            const idempotentForms = document.querySelectorAll(
                '#gmFarmaciaForm, #gmFarmaciaPublicoForm, #gmInsumosAgregarForm'
            );

            idempotentForms.forEach((form) => {
                form.addEventListener('submit', () => {
                    const input = form.querySelector('.js-idempotency-key');
                    if (input && !input.value) {
                        input.value = nuevaLlaveIdempotencia();
                    }
                });
            });

            const singleSubmitForms = document.querySelectorAll(
                '#gmFarmaciaForm, #gmInsumosAgregarForm'
            );

            singleSubmitForms.forEach((form) => {
                form.addEventListener('submit', (event) => {
                    if (form.dataset.singleSubmitting === 'true') {
                        event.preventDefault();
                        return;
                    }

                    const lockAfterValidation = () => {
                        if (event.defaultPrevented || form.dataset.singleSubmitting === 'true') return;

                        form.dataset.singleSubmitting = 'true';
                        const submitButton = event.submitter || form.querySelector('button[type="submit"]');
                        if (!submitButton) return;

                        submitButton.disabled = true;
                        submitButton.setAttribute('aria-busy', 'true');
                        submitButton.dataset.originalText = submitButton.textContent || '';
                        submitButton.textContent = 'Agregando...';
                    };

                    if (typeof window.queueMicrotask === 'function') {
                        window.queueMicrotask(lockAfterValidation);
                    } else {
                        Promise.resolve().then(lockAfterValidation);
                    }
                });
            });

            window.addEventListener('pageshow', (event) => {
                if (!event.persisted) return;
                idempotentForms.forEach((form) => {
                    const idempotencyInput = form.querySelector('.js-idempotency-key');
                    if (idempotencyInput) idempotencyInput.value = '';
                });
                singleSubmitForms.forEach((form) => {
                    form.dataset.singleSubmitting = 'false';
                    form.querySelectorAll('button[type="submit"][aria-busy="true"]').forEach((button) => {
                        button.disabled = false;
                        button.removeAttribute('aria-busy');
                        if (button.dataset.originalText) button.textContent = button.dataset.originalText;
                    });
                });
            });

            let activeQtyEditor = null;

            document.querySelectorAll('[data-qty-stepper]').forEach((stepper) => {
                const form = stepper.querySelector('.gm-qty-form');
                const deltaInput = stepper.querySelector('[data-qty-delta]');
                const absoluteInput = stepper.querySelector('[data-qty-absolute]');
                const valueEl = stepper.querySelector('[data-qty-value]');
                const inlineInput = stepper.querySelector('[data-qty-inline-input]');
                const editBtn = stepper.closest('tr')?.querySelector('[data-qty-edit-trigger]');
                const buttons = Array.from(stepper.querySelectorAll('[data-qty-step]'));
                if (!form || !deltaInput || !valueEl || buttons.length === 0) return;

                let base = parseInt(valueEl.textContent || '0', 10) || 0;
                let pending = 0;
                let timer = null;
                let isEditing = false;
                let isSubmitting = false;

                const syncUi = () => {
                    const preview = base + pending;
                    valueEl.textContent = String(preview);
                    buttons.forEach((btn) => {
                        const step = parseInt(btn.getAttribute('data-qty-step') || '0', 10) || 0;
                        btn.disabled = isEditing || isSubmitting || (preview + step < 1);
                    });
                };

                const cancelPendingStep = () => {
                    pending = 0;
                    window.clearTimeout(timer);
                    deltaInput.value = '0';
                };

                const cancelEdit = () => {
                    if (!inlineInput) return;
                    isEditing = false;
                    isSubmitting = false;
                    stepper.classList.remove('is-editing');
                    inlineInput.value = String(base);
                    if (absoluteInput) absoluteInput.value = '';
                    activeQtyEditor = (activeQtyEditor === stepper) ? null : activeQtyEditor;
                    syncUi();
                };

                const submitAbsolute = () => {
                    if (!inlineInput || !absoluteInput) return;
                    const raw = String(inlineInput.value || '').trim();
                    const parsed = Number(raw);
                    const isValid = raw !== '' && Number.isInteger(parsed) && parsed >= 1;
                    if (!isValid) {
                        cancelEdit();
                        return;
                    }
                    if (parsed === base) {
                        cancelEdit();
                        return;
                    }
                    isEditing = false;
                    isSubmitting = true;
                    stepper.classList.remove('is-editing');
                    absoluteInput.value = String(parsed);
                    deltaInput.value = '0';
                    syncUi();
                    if (typeof form.requestSubmit === 'function') {
                        form.requestSubmit();
                    } else {
                        form.submit();
                    }
                };

                const startEdit = () => {
                    if (!inlineInput || !absoluteInput || !editBtn) return;
                    if (activeQtyEditor && activeQtyEditor !== stepper && typeof activeQtyEditor.__cancelQtyEdit === 'function') {
                        activeQtyEditor.__cancelQtyEdit();
                    }
                    cancelPendingStep();
                    isEditing = true;
                    isSubmitting = false;
                    stepper.classList.add('is-editing');
                    inlineInput.value = String(base);
                    absoluteInput.value = '';
                    activeQtyEditor = stepper;
                    syncUi();
                    window.setTimeout(() => {
                        inlineInput.focus();
                        inlineInput.select();
                    }, 0);
                };

                stepper.__cancelQtyEdit = cancelEdit;

                buttons.forEach((btn) => {
                    btn.addEventListener('click', () => {
                        if (isEditing || isSubmitting) return;
                        const step = parseInt(btn.getAttribute('data-qty-step') || '0', 10) || 0;
                        if ((base + pending + step) < 1) return;
                        pending += step;
                        syncUi();
                        window.clearTimeout(timer);
                        timer = window.setTimeout(() => {
                            if (pending === 0) return;
                            if (absoluteInput) absoluteInput.value = '';
                            deltaInput.value = String(pending);
                            isSubmitting = true;
                            buttons.forEach((item) => item.disabled = true);
                            if (typeof form.requestSubmit === 'function') {
                                form.requestSubmit();
                            } else {
                                form.submit();
                            }
                        }, 700);
                    });
                });

                if (editBtn && inlineInput && absoluteInput) {
                    editBtn.addEventListener('mousedown', () => {
                        if (activeQtyEditor && activeQtyEditor !== stepper && typeof activeQtyEditor.__cancelQtyEdit === 'function') {
                            activeQtyEditor.__cancelQtyEdit();
                        }
                    });

                    editBtn.addEventListener('click', () => {
                        if (isSubmitting) return;
                        if (isEditing) {
                            inlineInput.focus();
                            inlineInput.select();
                            return;
                        }
                        startEdit();
                    });

                    inlineInput.addEventListener('keydown', (ev) => {
                        if (ev.key === 'Enter') {
                            ev.preventDefault();
                            submitAbsolute();
                            return;
                        }
                        if (ev.key === 'Escape') {
                            ev.preventDefault();
                            cancelEdit();
                        }
                    });

                    inlineInput.addEventListener('blur', () => {
                        if (!isEditing || isSubmitting) return;
                        submitAbsolute();
                    });
                }
            });

            let activeLabQtyEditor = null;

            document.querySelectorAll('[data-lab-qty-editor]').forEach((editor) => {
                const form = editor.querySelector('.gm-lab-qty-form');
                const input = editor.querySelector('[data-lab-qty-input]');
                const valueEl = editor.querySelector('[data-lab-qty-value]');
                const absoluteInput = editor.querySelector('[data-lab-qty-absolute]');
                const deltaInput = editor.querySelector('[data-lab-qty-delta]');
                const editBtn = editor.querySelector('[data-lab-qty-edit-trigger]');
                if (!form || !input || !valueEl || !absoluteInput || !deltaInput || !editBtn) return;

                let base = parseInt(valueEl.textContent || '0', 10) || 0;
                let isEditing = false;
                let isSubmitting = false;

                const cancelEdit = () => {
                    isEditing = false;
                    isSubmitting = false;
                    editor.classList.remove('is-editing');
                    input.value = String(base);
                    absoluteInput.value = '';
                    deltaInput.value = '0';
                    if (activeLabQtyEditor === editor) activeLabQtyEditor = null;
                };

                const submitEdit = () => {
                    const raw = String(input.value || '').trim();
                    const parsed = Number(raw);
                    const isValid = raw !== '' && Number.isInteger(parsed) && parsed >= 1;
                    if (!isValid || parsed === base) {
                        cancelEdit();
                        return;
                    }
                    isEditing = false;
                    isSubmitting = true;
                    editor.classList.remove('is-editing');
                    absoluteInput.value = String(parsed);
                    deltaInput.value = '0';
                    if (typeof form.requestSubmit === 'function') {
                        form.requestSubmit();
                    } else {
                        form.submit();
                    }
                };

                editor.__cancelLabQtyEdit = cancelEdit;

                editBtn.addEventListener('mousedown', () => {
                    if (activeLabQtyEditor && activeLabQtyEditor !== editor && typeof activeLabQtyEditor.__cancelLabQtyEdit === 'function') {
                        activeLabQtyEditor.__cancelLabQtyEdit();
                    }
                });

                editBtn.addEventListener('click', () => {
                    if (isSubmitting) return;
                    if (isEditing) {
                        input.focus();
                        input.select();
                        return;
                    }
                    isEditing = true;
                    editor.classList.add('is-editing');
                    input.value = String(base);
                    absoluteInput.value = '';
                    activeLabQtyEditor = editor;
                    window.setTimeout(() => {
                        input.focus();
                        input.select();
                    }, 0);
                });

                input.addEventListener('keydown', (ev) => {
                    if (ev.key === 'Enter') {
                        ev.preventDefault();
                        submitEdit();
                        return;
                    }
                    if (ev.key === 'Escape') {
                        ev.preventDefault();
                        cancelEdit();
                    }
                });

                input.addEventListener('blur', () => {
                    if (!isEditing || isSubmitting) return;
                    submitEdit();
                });
            });

            const deleteQtyModal = document.getElementById('gmModalEliminarCantidad');
            const deleteQtyForm = document.getElementById('gmDeleteCantidadForm');
            const deleteQtyInput = document.getElementById('gmDeleteCantidadInput');
            const deleteQtyText = document.getElementById('gmDeleteCantidadTexto');
            const deleteQtyTodo = document.getElementById('gmDeleteCantidadTodo');
            const deleteQtyTodoBtn = document.getElementById('gmDeleteCantidadTodoBtn');

            if (deleteQtyModal && deleteQtyForm && deleteQtyInput && deleteQtyText && deleteQtyTodo && deleteQtyTodoBtn) {
                const closeDeleteQtyModal = () => deleteQtyModal.classList.remove('is-open');

                deleteQtyModal.querySelectorAll('[data-delete-qty-close]').forEach((el) => {
                    el.addEventListener('click', closeDeleteQtyModal);
                });

                document.querySelectorAll('[data-delete-item]').forEach((btn) => {
                    btn.addEventListener('click', () => {
                        const form = btn.closest('form');
                        if (!form) return;

                        const qty = parseInt(form.getAttribute('data-item-qty') || '0', 10) || 0;
                        if (qty <= 1) {
                            if (typeof form.requestSubmit === 'function') {
                                form.requestSubmit();
                            } else {
                                form.submit();
                            }
                            return;
                        }

                        const itemName = form.getAttribute('data-item-name') || 'este item';
                        deleteQtyForm.action = form.getAttribute('action') || '';
                        deleteQtyForm.setAttribute('data-keep-hash', form.getAttribute('data-keep-hash') || '');
                        deleteQtyInput.max = String(qty);
                        deleteQtyInput.value = '1';
                        deleteQtyTodo.value = 'false';
                        deleteQtyText.textContent = 'Indica cuantas unidades deseas eliminar de ' + itemName + '. Actualmente hay ' + qty + '.';
                        deleteQtyModal.classList.add('is-open');
                    });
                });

                deleteQtyForm.addEventListener('submit', (ev) => {
                    const qty = parseInt(deleteQtyInput.value || '0', 10) || 0;
                    const max = parseInt(deleteQtyInput.max || '0', 10) || 0;
                    if (deleteQtyTodo.value !== 'true' && (qty <= 0 || qty > max)) {
                        ev.preventDefault();
                    }
                });

                deleteQtyTodoBtn.addEventListener('click', () => {
                    deleteQtyTodo.value = 'true';
                    deleteQtyInput.value = deleteQtyInput.max || deleteQtyInput.value;
                    if (typeof deleteQtyForm.requestSubmit === 'function') {
                        deleteQtyForm.requestSubmit();
                    } else {
                        deleteQtyForm.submit();
                    }
                });
            }

            const modal = document.getElementById('gmModalItemDuplicado');
            if (!modal) return;

            const closeModal = () => modal.classList.remove('is-open');
            modal.querySelectorAll('[data-item-duplicate-close]').forEach((el) => {
                el.addEventListener('click', closeModal);
            });
            document.addEventListener('keydown', (ev) => {
                if (ev.key === 'Escape' && modal.classList.contains('is-open')) {
                    closeModal();
                }
            });
        })();
    