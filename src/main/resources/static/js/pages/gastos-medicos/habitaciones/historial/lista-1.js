
        (function(){
            const periodo = document.getElementById('gmhPeriodo');
            const desde = document.getElementById('gmhDesde');
            const hasta = document.getElementById('gmhHasta');
            const form  = document.getElementById('gmhForm');
            const prev = document.getElementById('gmhPrevDay');
            const next = document.getElementById('gmhNextDay');

            function addDaysToISO(iso, delta){
                try{
                    const d = new Date(iso + "T00:00:00");
                    d.setDate(d.getDate() + delta);
                    const y = d.getFullYear();
                    const m = String(d.getMonth()+1).padStart(2,'0');
                    const da = String(d.getDate()).padStart(2,'0');
                    return `${y}-${m}-${da}`;
                }catch(e){
                    return iso;
                }
            }

            function syncDia(){
                if (periodo && periodo.value === 'dia' && desde && hasta){
                    hasta.value = desde.value;
                }
            }
            window.__gmhSyncDia = syncDia;

            if (periodo) periodo.addEventListener('change', () => syncDia());
            if (desde) desde.addEventListener('change', () => syncDia());

            if (prev && desde && form){
                prev.addEventListener('click', () => {
                    if (!desde.value) return;
                    desde.value = addDaysToISO(desde.value, -1);
                    syncDia();
                    form.submit();
                });
            }

            if (next && desde && form){
                next.addEventListener('click', () => {
                    if (!desde.value) return;
                    desde.value = addDaysToISO(desde.value, +1);
                    syncDia();
                    form.submit();
                });
            }

            syncDia();
        })();

        (function(){
            const btnDetalles = document.getElementById('gmhBtnDetalles');
            const btnPagos = document.getElementById('gmhBtnPagos');

            const sectionDetalles = document.getElementById('gmhDetalleSection');
            const sectionPagos = document.getElementById('gmhPagoSection');

            const summaryDetalles = document.getElementById('gmhSummaryDetalles');
            const summaryPagos = document.getElementById('gmhSummaryPagos');

            function openDetalles() {
                if (sectionDetalles) sectionDetalles.classList.remove('gmh-hidden');
                if (sectionPagos) sectionPagos.classList.add('gmh-hidden');

                if (summaryDetalles) summaryDetalles.classList.remove('gmh-hidden');
                if (summaryPagos) summaryPagos.classList.add('gmh-hidden');

                if (btnDetalles) btnDetalles.classList.add('is-active');
                if (btnPagos) btnPagos.classList.remove('is-active');
            }

            function openPagos() {
                if (sectionDetalles) sectionDetalles.classList.add('gmh-hidden');
                if (sectionPagos) sectionPagos.classList.remove('gmh-hidden');

                if (summaryDetalles) summaryDetalles.classList.add('gmh-hidden');
                if (summaryPagos) summaryPagos.classList.remove('gmh-hidden');

                if (btnDetalles) btnDetalles.classList.remove('is-active');
                if (btnPagos) btnPagos.classList.add('is-active');
            }

            if (btnDetalles) {
                btnDetalles.addEventListener('click', openDetalles);
            }

            if (btnPagos) {
                btnPagos.addEventListener('click', openPagos);
            }

            document.querySelectorAll('.js-gmh-open-detalles').forEach(btn => {
                btn.addEventListener('click', openDetalles);
            });

            document.querySelectorAll('.js-gmh-open-pagos').forEach(btn => {
                btn.addEventListener('click', openPagos);
            });

            openDetalles();
        })();

        (function(){
            const modalDelete = document.getElementById('gmhModalDeleteCuenta');
            const modalRestore = document.getElementById('gmhModalRestoreCuenta');
            const modalAdmin = document.getElementById('gmhModalSoloAdmin');
            const deleteText = document.getElementById('gmhDeleteCuentaText');
            const restoreText = document.getElementById('gmhRestoreCuentaText');
            const deleteOk = document.getElementById('gmhDeleteCuentaOk');
            const deleteCancel = document.getElementById('gmhDeleteCuentaCancel');
            const restoreOk = document.getElementById('gmhRestoreCuentaOk');
            const restoreCancel = document.getElementById('gmhRestoreCuentaCancel');
            const adminClose = document.getElementById('gmhSoloAdminClose');

            let pendingFormId = null;

            function openModal(modal){
                if (!modal) return;
                modal.classList.add('show');
                modal.setAttribute('aria-hidden', 'false');
            }

            function closeModal(modal){
                if (!modal) return;
                modal.classList.remove('show');
                modal.setAttribute('aria-hidden', 'true');
            }

            document.querySelectorAll('.js-gmh-delete-account').forEach(btn => {
                btn.addEventListener('click', () => {
                    pendingFormId = btn.getAttribute('data-form-id');
                    const paciente = btn.getAttribute('data-paciente') || 'esta cuenta';
                    if (deleteText) {
                        deleteText.textContent =
                                `Se eliminara la cuenta finalizada de ${paciente}. Tambien se eliminaran resumen, movimientos y cobro relacionados.`;
                    }
                    openModal(modalDelete);
                });
            });

            document.querySelectorAll('.js-gmh-restore-account').forEach(btn => {
                btn.addEventListener('click', () => {
                    pendingFormId = btn.getAttribute('data-form-id');
                    const paciente = btn.getAttribute('data-paciente') || 'esta cuenta';
                    const habitacion = btn.getAttribute('data-habitacion') || 'la habitacion correspondiente';
                    if (restoreText) {
                        restoreText.textContent =
                                `Se restaurara la cuenta finalizada de ${paciente}. Todo el inventario volvera a ${habitacion} y la cuenta quedara nuevamente activa como antes de finalizar. Esta accion solo procedera si la habitacion esta disponible.`;
                    }
                    openModal(modalRestore);
                });
            });

            document.querySelectorAll('.js-gmh-admin-only').forEach(btn => {
                btn.addEventListener('click', () => openModal(modalAdmin));
            });

            if (deleteCancel) {
                deleteCancel.addEventListener('click', () => {
                    pendingFormId = null;
                    closeModal(modalDelete);
                });
            }

            if (restoreCancel) {
                restoreCancel.addEventListener('click', () => {
                    pendingFormId = null;
                    closeModal(modalRestore);
                });
            }

            if (deleteOk) {
                deleteOk.addEventListener('click', () => {
                    if (!pendingFormId) {
                        closeModal(modalDelete);
                        return;
                    }
                    const form = document.getElementById(pendingFormId);
                    closeModal(modalDelete);
                    pendingFormId = null;
                    if (form) form.submit();
                });
            }

            if (restoreOk) {
                restoreOk.addEventListener('click', () => {
                    if (!pendingFormId) {
                        closeModal(modalRestore);
                        return;
                    }
                    const form = document.getElementById(pendingFormId);
                    closeModal(modalRestore);
                    pendingFormId = null;
                    if (form) form.submit();
                });
            }

            if (adminClose) {
                adminClose.addEventListener('click', () => closeModal(modalAdmin));
            }

            [modalDelete, modalRestore, modalAdmin].forEach(modal => {
                if (!modal) return;
                const backdrop = modal.querySelector('.gmh-modal-backdrop');
                if (backdrop) {
                    backdrop.addEventListener('click', () => closeModal(modal));
                }
            });

            document.addEventListener('keydown', (e) => {
                if (e.key !== 'Escape') return;
                closeModal(modalDelete);
                closeModal(modalRestore);
                closeModal(modalAdmin);
            });
        })();
    