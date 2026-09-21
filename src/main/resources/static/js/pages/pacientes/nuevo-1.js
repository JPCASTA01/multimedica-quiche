
                (function () {
                    const form = document.getElementById('frmNuevoPaciente');
                    const btn = document.getElementById('btnGuardarPaciente');
                    const inputFoto = document.getElementById('fotoPerfil');
                    const img = document.getElementById('fotoPreviewImg');
                    const text = document.getElementById('fotoPreviewText');
                    const nombres = document.getElementById('nombres');
                    const apellidos = document.getElementById('apellidos');
                    const edad = document.getElementById('edad');
                    const confirmarDuplicado = document.getElementById('confirmarDuplicado');

                    const modal = document.getElementById('mdDuplicados');
                    const btnVerDuplicados = document.getElementById('btnVerDuplicados');
                    const btnCerrarDuplicados = document.getElementById('btnCerrarDuplicados');
                    const btnCancelarDuplicados = document.getElementById('btnCancelarDuplicados');
                    const btnConfirmarDuplicados = document.getElementById('btnConfirmarDuplicados');
                    const backdrop = modal ? modal.querySelector('.md-dup-backdrop') : null;
                    const modalCampos = document.getElementById('mdCamposRequeridos');
                    const modalCamposTexto = document.getElementById('mdCamposTexto');
                    const btnCerrarCamposRequeridos = document.getElementById('btnCerrarCamposRequeridos');
                    const btnAceptarCamposRequeridos = document.getElementById('btnAceptarCamposRequeridos');
                    const backdropCampos = modalCampos ? modalCampos.querySelector('.md-dup-backdrop') : null;
                    let focusPendiente = null;

                    function iniciales() {
                        const n = (nombres?.value || '').trim();
                        const a = (apellidos?.value || '').trim();
                        const i1 = n ? n.charAt(0).toUpperCase() : '';
                        const i2 = a ? a.charAt(0).toUpperCase() : '';
                        return (i1 + i2) || 'P';
                    }

                    function refreshFallback() {
                        if (!img || !text) return;
                        if (img.style.display === 'none') {
                            text.textContent = iniciales();
                        }
                    }

                    function abrirModalDuplicados() {
                        if (!modal) return;
                        modal.classList.add('show');
                        document.body.classList.add('modal-open');
                    }

                    function cerrarModalDuplicados() {
                        if (!modal) return;
                        modal.classList.remove('show');
                        document.body.classList.remove('modal-open');
                    }

                    function forzarGuardado() {
                        if (!confirmarDuplicado || !form) return;
                        confirmarDuplicado.value = 'true';
                        form.submit();
                    }

                    function abrirModalCampos(msg, focusEl) {
                        if (!modalCampos) return;
                        if (modalCamposTexto) {
                            modalCamposTexto.textContent = msg || 'Completa los campos obligatorios del paciente para continuar.';
                        }
                        focusPendiente = focusEl || null;
                        modalCampos.classList.add('show');
                        document.body.classList.add('modal-open');
                    }

                    function cerrarModalCampos() {
                        if (!modalCampos) return;
                        modalCampos.classList.remove('show');
                        document.body.classList.remove('modal-open');
                        if (focusPendiente) {
                            focusPendiente.focus();
                        }
                        focusPendiente = null;
                    }

                    if (btnVerDuplicados) {
                        btnVerDuplicados.addEventListener('click', abrirModalDuplicados);
                    }

                    if (btnCerrarDuplicados) {
                        btnCerrarDuplicados.addEventListener('click', cerrarModalDuplicados);
                    }

                    if (btnCancelarDuplicados) {
                        btnCancelarDuplicados.addEventListener('click', cerrarModalDuplicados);
                    }

                    if (backdrop) {
                        backdrop.addEventListener('click', cerrarModalDuplicados);
                    }

                    if (btnConfirmarDuplicados) {
                        btnConfirmarDuplicados.addEventListener('click', forzarGuardado);
                    }

                    if (btnCerrarCamposRequeridos) {
                        btnCerrarCamposRequeridos.addEventListener('click', cerrarModalCampos);
                    }
                    if (btnAceptarCamposRequeridos) {
                        btnAceptarCamposRequeridos.addEventListener('click', cerrarModalCampos);
                    }
                    if (backdropCampos) {
                        backdropCampos.addEventListener('click', cerrarModalCampos);
                    }

                    if (document.querySelector('.dup-alert')) {
                        abrirModalDuplicados();
                    }

                    document.addEventListener('keydown', function (e) {
                        if (e.key === 'Escape') {
                            cerrarModalDuplicados();
                        }
                    });

                    if (nombres) nombres.addEventListener('input', refreshFallback);
                    if (apellidos) apellidos.addEventListener('input', refreshFallback);

                    if (inputFoto) {
                        inputFoto.addEventListener('change', function () {
                            const file = this.files && this.files[0] ? this.files[0] : null;
                            if (!file) {
                                img.style.display = 'none';
                                img.removeAttribute('src');
                                text.style.display = 'block';
                                refreshFallback();
                                return;
                            }

                            const reader = new FileReader();
                            reader.onload = function (e) {
                                img.src = e.target.result;
                                img.style.display = 'block';
                                text.style.display = 'none';
                            };
                            reader.readAsDataURL(file);
                        });
                    }

                    if (form && btn) {
                        form.addEventListener('submit', function (ev) {
                            const n = (nombres?.value || '').trim();
                            const a = (apellidos?.value || '').trim();
                            const e = String(edad?.value || '').trim();

                            if (!n) {
                                ev.preventDefault();
                                abrirModalCampos('Debes ingresar los nombres del paciente.', nombres);
                                return;
                            }
                            if (!a) {
                                ev.preventDefault();
                                abrirModalCampos('Debes ingresar los apellidos del paciente.', apellidos);
                                return;
                            }
                            if (!e) {
                                ev.preventDefault();
                                abrirModalCampos('Debes ingresar la edad del paciente.', edad);
                                return;
                            }

                            btn.disabled = true;
                            btn.dataset.originalText = btn.textContent;
                            btn.textContent = 'Guardando...';
                        });
                    }

                    refreshFallback();
                })();
            