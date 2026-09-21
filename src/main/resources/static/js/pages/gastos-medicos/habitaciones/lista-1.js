
    (function(){
      const modalSelect = document.getElementById('gmModalTransferSelect');
      const modalConfirm = document.getElementById('gmModalTransferConfirm');
      const sourceRoom = document.getElementById('gmTransferSourceRoom');
      const destination = document.getElementById('gmTransferDestination');
      const destinationId = document.getElementById('gmTransferDestinationId');
      const continueButton = document.getElementById('gmTransferSelectContinue');
      const selectCancel = document.getElementById('gmTransferSelectCancel');
      const confirmCancel = document.getElementById('gmTransferConfirmCancel');
      const confirmText = document.getElementById('gmTransferConfirmText');
      const form = document.getElementById('gmTransferForm');
      let pendingSource = null;

      function openModal(modal) {
        if (!modal) return;
        modal.classList.add('show');
        modal.setAttribute('aria-hidden', 'false');
      }

      function closeModal(modal) {
        if (!modal) return;
        modal.classList.remove('show');
        modal.setAttribute('aria-hidden', 'true');
      }

      function closeTransferModals() {
        closeModal(modalSelect);
        closeModal(modalConfirm);
      }

      document.querySelectorAll('.js-gm-transfer').forEach(button => {
        button.addEventListener('click', event => {
          event.preventDefault();
          event.stopPropagation();
          pendingSource = {
            id: button.getAttribute('data-room-id'),
            room: button.getAttribute('data-room') || 'Habitacion',
            patient: button.getAttribute('data-patient') || 'Paciente sin nombre'
          };
          if (sourceRoom) sourceRoom.textContent = pendingSource.room + ' - ' + pendingSource.patient;
          if (destination) destination.value = '';
          if (continueButton) continueButton.disabled = !destination || destination.options.length <= 1;
          openModal(modalSelect);
        });
      });

      if (destination && continueButton) {
        destination.addEventListener('change', () => {
          continueButton.disabled = !destination.value;
        });
      }

      if (continueButton) {
        continueButton.addEventListener('click', () => {
          if (!pendingSource || !destination || !destination.value) return;
          const selected = destination.options[destination.selectedIndex];
          const destinationName = selected ? selected.textContent.trim() : 'la habitacion seleccionada';
          if (destinationId) destinationId.value = destination.value;
          if (form) form.action = '/gastos-medicos/habitaciones/' + pendingSource.id + '/trasladar';
          if (confirmText) {
            confirmText.textContent =
              'Se trasladara la cuenta completa de ' + pendingSource.patient +
              ', desde ' + pendingSource.room + ' hacia ' + destinationName +
              '. La habitacion anterior quedara libre y disponible. ¿Deseas continuar?';
          }
          closeModal(modalSelect);
          openModal(modalConfirm);
        });
      }

      if (selectCancel) selectCancel.addEventListener('click', closeTransferModals);
      if (confirmCancel) confirmCancel.addEventListener('click', closeTransferModals);

      [modalSelect, modalConfirm].forEach(modal => {
        if (!modal) return;
        const backdrop = modal.querySelector('.gm-modal-backdrop');
        if (backdrop) backdrop.addEventListener('click', closeTransferModals);
      });

      document.addEventListener('keydown', event => {
        if (event.key === 'Escape') closeTransferModals();
      });
    })();

    (function(){
      const cards = Array.from(document.querySelectorAll('.js-room-card'));
      function clearSelection() {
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
      const modalDelete = document.getElementById('gmModalDeleteRoom');
      const modalAdmin = document.getElementById('gmModalSoloAdmin');
      const modalNota = document.getElementById('gmModalNotaImportante');
      const modalDeleteNota = document.getElementById('gmModalDeleteNota');
      const deleteText = document.getElementById('gmDeleteRoomText');
      const deleteOk = document.getElementById('gmDeleteRoomOk');
      const deleteCancel = document.getElementById('gmDeleteRoomCancel');
      const adminClose = document.getElementById('gmSoloAdminClose');
      const notaForm = document.getElementById('gmNotaForm');
      const notaInput = document.getElementById('gmNotaInput');
      const notaRoomName = document.getElementById('gmNotaRoomName');
      const notaCancel = document.getElementById('gmNotaCancel');
      const notaDeleteAction = document.getElementById('gmNotaDeleteAction');
      const deleteNotaText = document.getElementById('gmDeleteNotaText');
      const deleteNotaCancel = document.getElementById('gmDeleteNotaCancel');
      const deleteNotaForm = document.getElementById('gmDeleteNotaForm');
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
        if (notaForm && roomId) notaForm.action = '/gastos-medicos/habitaciones/' + roomId + '/nota-importante';
        if (notaInput) notaInput.value = note;
        if (notaRoomName) notaRoomName.textContent = roomName;
        if (notaDeleteAction) {
          notaDeleteAction.hidden = !hasNote;
          notaDeleteAction.setAttribute('data-room-id', roomId || '');
          notaDeleteAction.setAttribute('data-room', roomName);
        }
        openModal(modalNota);
      }

      document.querySelectorAll('.js-gm-room-delete').forEach(btn => {
        btn.addEventListener('click', () => {
          pendingFormId = btn.getAttribute('data-form-id');
          const room = btn.getAttribute('data-room') || 'esta habitación';
          if (deleteText) {
            deleteText.textContent = `¿Eliminar ${room}? Solo se permite si no tiene cuenta activa.`;
          }
          openModal(modalDelete);
        });
      });

      document.querySelectorAll('.js-gm-admin-only').forEach(btn => {
        btn.addEventListener('click', () => openModal(modalAdmin));
      });

      document.querySelectorAll('.js-gm-note-edit').forEach(btn => {
        btn.addEventListener('click', (e) => {
          e.stopPropagation();
          openNoteModal(btn);
        });
      });

      document.querySelectorAll('.js-gm-note-open').forEach(note => {
        note.addEventListener('click', (e) => {
          if (e.target.closest('.js-gm-note-delete')) return;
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

      document.querySelectorAll('.js-gm-note-delete').forEach(btn => {
        btn.addEventListener('click', (e) => {
          e.preventDefault();
          e.stopPropagation();
          if (deleteNotaForm) deleteNotaForm.action = '/gastos-medicos/habitaciones/' + btn.getAttribute('data-room-id') + '/nota-importante/eliminar';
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
          if (deleteNotaForm && roomId) deleteNotaForm.action = '/gastos-medicos/habitaciones/' + roomId + '/nota-importante/eliminar';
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
  