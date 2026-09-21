
                (() => {
                    const dialog = document.getElementById('atencionFinalizarDialog');
                    const doctorSelect = document.getElementById('atencionDoctorSelect');
                    const btnOk = document.getElementById('atencionFinalizarOk');
                    const btnCancel = document.getElementById('atencionFinalizarCancel');
                    const finalizeButtons = document.querySelectorAll('.js-finalizar-atencion');
                    const autosaveBadge = document.getElementById('autosaveStatusBadge');

                    if (!dialog || !doctorSelect || !btnOk || !btnCancel || !finalizeButtons.length) return;

                    let pendingForm = null;

                    const closeDialog = () => {
                        pendingForm = null;
                        if (typeof dialog.close === 'function') dialog.close();
                    };

                    finalizeButtons.forEach((btn) => {
                        btn.addEventListener('click', (ev) => {
                            ev.preventDefault();
                            pendingForm = btn.closest('form');
                            if (!pendingForm) return;
                            if (typeof dialog.showModal === 'function') {
                                dialog.showModal();
                                doctorSelect.focus();
                            } else {
                                const selected = window.prompt('Ingresa el ID del doctor de la atención:');
                                if (selected == null || selected.trim() === '') return;
                                pendingForm.querySelectorAll('.js-doctor-atencion-id').forEach((input) => {
                                    input.value = selected.trim();
                                });
                                pendingForm.submit();
                            }
                        });
                    });

                    btnCancel.addEventListener('click', closeDialog);
                    dialog.addEventListener('cancel', (ev) => {
                        ev.preventDefault();
                        closeDialog();
                    });

                    btnOk.addEventListener('click', () => {
                        const selectedDoctorId = (doctorSelect.value || '').trim();
                        if (!selectedDoctorId) doctorSelect.value = '0';
                        if (!pendingForm) return;
                        pendingForm.querySelectorAll('.js-doctor-atencion-id').forEach((input) => {
                            input.value = doctorSelect.value;
                        });
                        pendingForm.submit();
                    });

                    const autosaveForms = document.querySelectorAll('.js-autosave-form');
                    const debounces = new WeakMap();
                    autosaveForms.forEach((form) => {
                        const csrfInput = form.querySelector('input[name="_csrf"]');
                        const fields = form.querySelectorAll('input:not([type="file"]):not([type="hidden"]), textarea, select');
                        const queueSave = () => {
                            if (debounces.has(form)) clearTimeout(debounces.get(form));
                            debounces.set(form, setTimeout(async () => {
                                const fd = new FormData(form);
                                const body = new URLSearchParams();
                                fd.forEach((value, key) => {
                                    if (key === 'accion') return;
                                    if (value instanceof File) return;
                                    body.append(key, value == null ? '' : String(value));
                                });
                                try {
                                    if (autosaveBadge){
                                        autosaveBadge.textContent = 'Autoguardado: guardando...';
                                        autosaveBadge.style.color = '#a16207';
                                    }
                                    await fetch(form.action, {
                                        method: 'POST',
                                        headers: {
                                            'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                                            ...(csrfInput ? { 'X-CSRF-TOKEN': csrfInput.value } : {})
                                        },
                                        body: body.toString(),
                                        credentials: 'same-origin'
                                    });
                                    if (autosaveBadge){
                                        autosaveBadge.textContent = 'Autoguardado: guardado';
                                        autosaveBadge.style.color = '#166534';
                                    }
                                } catch (err) {
                                    if (autosaveBadge){
                                        autosaveBadge.textContent = 'Autoguardado: error';
                                        autosaveBadge.style.color = '#b91c1c';
                                    }
                                    console.warn('Autosave fallo', err);
                                }
                            }, 700));
                        };
                        fields.forEach((field) => {
                            field.addEventListener('input', queueSave);
                            field.addEventListener('change', queueSave);
                        });
                    });
                })();
            