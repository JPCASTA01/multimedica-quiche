
        (function () {
            const modal = document.getElementById('confirmModal');
            const nameEl = document.getElementById('modalClinicName');
            const btnCancel = document.getElementById('btnCancel');
            const btnConfirm = document.getElementById('btnConfirm');

            let pendingForm = null;

            function openModal(form) {
                pendingForm = form;
                const clinicName = form.getAttribute('data-name') || 'esta clinica';
                nameEl.textContent = clinicName;

                modal.classList.add('is-open');
                modal.setAttribute('aria-hidden', 'false');
                document.body.classList.add('modal-open');

                // Enfocar el boton peligroso (buena UX)
                setTimeout(() => btnConfirm.focus(), 0);
            }

            function closeModal() {
                modal.classList.remove('is-open');
                modal.setAttribute('aria-hidden', 'true');
                document.body.classList.remove('modal-open');
                pendingForm = null;
            }

            // Interceptar submit de cualquier form de eliminar
            document.addEventListener('submit', function (e) {
                const form = e.target;
                if (form && form.classList.contains('js-delete-form')) {
                    e.preventDefault();
                    openModal(form);
                }
            });

            // Confirmar
            btnConfirm.addEventListener('click', function () {
                if (pendingForm) pendingForm.submit();
            });

            // Cancelar
            btnCancel.addEventListener('click', closeModal);

            // Cerrar al click en backdrop
            modal.addEventListener('click', function (e) {
                if (e.target && e.target.getAttribute('data-close') === 'true') {
                    closeModal();
                }
            });

            // Esc para cerrar
            document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape' && modal.classList.contains('is-open')) {
                    closeModal();
                }
            });
        })();
    