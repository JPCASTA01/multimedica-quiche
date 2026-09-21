
                (function () {
                    const exportButtons = Array.from(document.querySelectorAll('[data-export-format]'));
                    const modalBackdrop = document.getElementById('auditModalBackdrop');
                    const modalClose = document.getElementById('auditModalClose');
                    const changeBody = document.getElementById('auditChangeBody');
                    const noChanges = document.getElementById('auditNoChanges');

                    function currentQueryString() {
                        const params = new URLSearchParams(window.location.search);
                        return params.toString();
                    }

                    function buildExportUrl(format) {
                        const params = currentQueryString();
                        return '/general/auditoria/' + format + (params ? ('?' + params) : '');
                    }

                    exportButtons.forEach(button => {
                        button.addEventListener('click', function () {
                            const format = button.getAttribute('data-export-format');
                            window.location.href = buildExportUrl(format);
                        });
                    });

                    function setText(id, value) {
                        const el = document.getElementById(id);
                        if (el) el.textContent = value || '-';
                    }

                    function renderChanges(hiddenDetail) {
                        changeBody.innerHTML = '';
                        const rows = hiddenDetail ? hiddenDetail.querySelectorAll('tbody tr') : [];
                        if (!rows || rows.length === 0) {
                            noChanges.style.display = '';
                            return;
                        }

                        noChanges.style.display = 'none';
                        rows.forEach(function (row) {
                            const tr = document.createElement('tr');
                            tr.innerHTML = ''
                                + '<td>' + ((row.querySelector('[data-label="campo"]') || {}).textContent || '-') + '</td>'
                                + '<td>' + ((row.querySelector('[data-label="tipo"]') || {}).textContent || '-') + '</td>'
                                + '<td>' + ((row.querySelector('[data-label="anterior"]') || {}).textContent || '-') + '</td>'
                                + '<td>' + ((row.querySelector('[data-label="nuevo"]') || {}).textContent || '-') + '</td>';
                            changeBody.appendChild(tr);
                        });
                    }

                    function openModal(button) {
                        const row = button.closest('td');
                        const hiddenDetail = row ? row.querySelector('.audit-hidden-detail') : null;
                        if (!hiddenDetail) return;

                        setText('auditModalTitle', hiddenDetail.getAttribute('data-accion') || 'Detalle de auditoria');
                        setText('auditModalSubtitle', hiddenDetail.getAttribute('data-entidad') || 'Registro afectado');
                        setText('auditMetaFecha', hiddenDetail.getAttribute('data-fecha'));
                        setText('auditMetaUsuario', (hiddenDetail.getAttribute('data-usuario') || '-') + ' | ' + (hiddenDetail.getAttribute('data-rol') || '-'));
                        setText('auditMetaModulo', hiddenDetail.getAttribute('data-modulosubmodulo'));
                        setText('auditMetaAccion', hiddenDetail.getAttribute('data-accion'));
                        setText('auditMetaEntidad', hiddenDetail.getAttribute('data-entidad'));
                        setText('auditMetaRuta', hiddenDetail.getAttribute('data-ruta'));
                        setText('auditMetaEstado', hiddenDetail.getAttribute('data-resultado'));
                        setText('auditMetaResumen', hiddenDetail.getAttribute('data-resumen'));
                        renderChanges(hiddenDetail);
                        modalBackdrop.style.display = 'flex';
                    }

                    document.querySelectorAll('[data-audit-open]').forEach(button => {
                        button.addEventListener('click', function () {
                            openModal(button);
                        });
                    });

                    function closeModal() {
                        modalBackdrop.style.display = 'none';
                    }

                    modalClose && modalClose.addEventListener('click', closeModal);
                    modalBackdrop && modalBackdrop.addEventListener('click', function (event) {
                        if (event.target === modalBackdrop) closeModal();
                    });
                    document.addEventListener('keydown', function (event) {
                        if (event.key === 'Escape' && modalBackdrop.style.display === 'flex') closeModal();
                    });
                })();
            