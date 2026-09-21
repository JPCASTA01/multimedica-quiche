
        (function () {
            const deleteModal = document.getElementById('deleteModal');
            const deleteForm = document.getElementById('deleteForm');
            const deleteNameEl = document.getElementById('deleteUserName');

            const closeSessionsModal = document.getElementById('closeSessionsModal');
            const closeSessionsForm = document.getElementById('closeSessionsForm');
            const closeSessionsNameEl = document.getElementById('closeSessionsUserName');

            function openDeleteModal(userId, userName) {
                deleteNameEl.textContent = userName || '---';
                deleteForm.action = '/usuarios/' + userId + '/eliminar';
                deleteModal.classList.add('is-open');
                deleteModal.setAttribute('aria-hidden', 'false');
            }

            function closeDeleteModal() {
                deleteModal.classList.remove('is-open');
                deleteModal.setAttribute('aria-hidden', 'true');
            }

            function openCloseSessionsModal(userId, userName) {
                closeSessionsNameEl.textContent = userName || '---';
                closeSessionsForm.action = '/usuarios/' + userId + '/cerrar-sesiones';
                closeSessionsModal.classList.add('is-open');
                closeSessionsModal.setAttribute('aria-hidden', 'false');
            }

            function closeCloseSessionsModal() {
                closeSessionsModal.classList.remove('is-open');
                closeSessionsModal.setAttribute('aria-hidden', 'true');
            }

            function closeAllModals() {
                closeDeleteModal();
                closeCloseSessionsModal();
            }

            document.addEventListener('click', function (e) {
                const deleteBtn = e.target.closest('.btn-delete-icon');
                if (deleteBtn) {
                    openDeleteModal(deleteBtn.getAttribute('data-id'), deleteBtn.getAttribute('data-name'));
                    return;
                }

                const closeSessionsBtn = e.target.closest('.btn-close-sessions');
                if (closeSessionsBtn) {
                    openCloseSessionsModal(
                        closeSessionsBtn.getAttribute('data-id'),
                        closeSessionsBtn.getAttribute('data-name')
                    );
                    return;
                }

                if (e.target && e.target.getAttribute('data-close') === 'true') {
                    closeAllModals();
                }
            });

            document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape') {
                    closeAllModals();
                }
            });
        })();
    