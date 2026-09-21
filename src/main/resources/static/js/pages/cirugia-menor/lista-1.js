
        (function(){
            const cards = Array.from(document.querySelectorAll('.js-room-card'));
            function clearSelection(){
                cards.forEach(c => c.classList.remove('is-selected'));
            }
            clearSelection();
            window.addEventListener('pageshow', clearSelection);
            cards.forEach(card => {
                card.addEventListener('click', (e) => {
                    if (e.target.closest('a, button, form')) return;
                    clearSelection();
                    card.classList.add('is-selected');
                    const url = card.getAttribute('data-open-url');
                    if (url) window.location.href = url;
                });
            });
        })();

        (function(){
            const modalDelete = document.getElementById('emModalDeleteRoom');
            const modalAdmin = document.getElementById('emModalSoloAdmin');
            const modalNota = document.getElementById('emModalNotaImportante');
            const modalDeleteNota = document.getElementById('emModalDeleteNota');
            const deleteText = document.getElementById('emDeleteRoomText');
            const deleteOk = document.getElementById('emDeleteRoomOk');
            const deleteCancel = document.getElementById('emDeleteRoomCancel');
            const adminClose = document.getElementById('emSoloAdminClose');
            const notaForm = document.getElementById('emNotaForm');
            const notaInput = document.getElementById('emNotaInput');
            const notaRoomName = document.getElementById('emNotaRoomName');
            const notaCancel = document.getElementById('emNotaCancel');
            const notaDeleteAction = document.getElementById('emNotaDeleteAction');
            const deleteNotaText = document.getElementById('emDeleteNotaText');
            const deleteNotaCancel = document.getElementById('emDeleteNotaCancel');
            const deleteNotaForm = document.getElementById('emDeleteNotaForm');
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

            function openNoteModal(trigger){
                if (!trigger) return;
                const roomId = trigger.getAttribute('data-room-id');
                const roomName = trigger.getAttribute('data-room') || 'Habitacion';
                const note = trigger.getAttribute('data-note') || '';
                const hasNote = trigger.getAttribute('data-has-note') === '1' || note.trim().length > 0;
                if (notaForm && roomId) notaForm.action = '/cirugia-menor/' + roomId + '/nota-importante';
                if (notaInput) notaInput.value = note;
                if (notaRoomName) notaRoomName.textContent = roomName;
                if (notaDeleteAction) {
                    notaDeleteAction.hidden = !hasNote;
                    notaDeleteAction.setAttribute('data-room-id', roomId || '');
                    notaDeleteAction.setAttribute('data-room', roomName);
                }
                openModal(modalNota);
            }

            document.querySelectorAll('.js-em-room-delete').forEach(btn => {
                btn.addEventListener('click', () => {
                    pendingFormId = btn.getAttribute('data-form-id');
                    const room = btn.getAttribute('data-room') || 'esta habitación';
                    if (deleteText) {
                        deleteText.textContent = `¿Eliminar ${room}? Solo se permite si está disponible.`;
                    }
                    openModal(modalDelete);
                });
            });

            document.querySelectorAll('.js-em-admin-only').forEach(btn => {
                btn.addEventListener('click', () => openModal(modalAdmin));
            });

            document.querySelectorAll('.js-em-note-edit').forEach(btn => {
                btn.addEventListener('click', (e) => {
                    e.stopPropagation();
                    openNoteModal(btn);
                });
            });

            document.querySelectorAll('.js-em-note-open').forEach(note => {
                note.addEventListener('click', (e) => {
                    if (e.target.closest('.js-em-note-delete')) return;
                    e.preventDefault();
                    e.stopPropagation();
                    openNoteModal(note);
                });
                note.addEventListener('keydown', (e) => {
                    if (e.key !== 'Enter' && e.key !== ' ') return;
                    e.preventDefault();
                    openNoteModal(note);
                });
            });

            document.querySelectorAll('.js-em-note-delete').forEach(btn => {
                btn.addEventListener('click', (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    if (deleteNotaForm) deleteNotaForm.action = '/cirugia-menor/' + btn.getAttribute('data-room-id') + '/nota-importante/eliminar';
                    if (deleteNotaText) deleteNotaText.textContent = 'Se eliminara la nota importante de ' + (btn.getAttribute('data-room') || 'esta habitacion') + '.';
                    closeModal(modalNota);
                    openModal(modalDeleteNota);
                });
            });

            if (deleteCancel) {
                deleteCancel.addEventListener('click', () => {
                    pendingFormId = null;
                    closeModal(modalDelete);
                });
            }

            if (deleteOk) {
                deleteOk.addEventListener('click', () => {
                    const form = pendingFormId ? document.getElementById(pendingFormId) : null;
                    pendingFormId = null;
                    closeModal(modalDelete);
                    if (form) form.submit();
                });
            }

            if (adminClose) {
                adminClose.addEventListener('click', () => closeModal(modalAdmin));
            }
            if (notaCancel) {
                notaCancel.addEventListener('click', () => closeModal(modalNota));
            }
            if (notaDeleteAction) {
                notaDeleteAction.addEventListener('click', () => {
                    const roomId = notaDeleteAction.getAttribute('data-room-id');
                    const roomName = notaDeleteAction.getAttribute('data-room') || 'esta habitacion';
                    if (deleteNotaForm && roomId) deleteNotaForm.action = '/cirugia-menor/' + roomId + '/nota-importante/eliminar';
                    if (deleteNotaText) deleteNotaText.textContent = 'Se eliminara la nota importante de ' + roomName + '.';
                    closeModal(modalNota);
                    openModal(modalDeleteNota);
                });
            }
            if (deleteNotaCancel) {
                deleteNotaCancel.addEventListener('click', () => closeModal(modalDeleteNota));
            }

            [modalDelete, modalAdmin, modalNota, modalDeleteNota].forEach(modal => {
                if (!modal) return;
                const backdrop = modal.querySelector('.gm-modal-backdrop');
                if (backdrop) {
                    backdrop.addEventListener('click', () => closeModal(modal));
                }
            });

            document.addEventListener('keydown', (e) => {
                if (e.key !== 'Escape') return;
                closeModal(modalDelete);
                closeModal(modalAdmin);
                closeModal(modalNota);
                closeModal(modalDeleteNota);
            });
        })();
    