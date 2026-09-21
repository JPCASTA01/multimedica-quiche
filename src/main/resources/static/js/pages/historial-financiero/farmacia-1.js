
    (function(){
      const periodo = document.getElementById('fhPeriodo');
      const desde = document.getElementById('fhDesde');
      const hasta = document.getElementById('fhHasta');
      const form  = document.getElementById('fhFilterForm');

      const dayNav = document.getElementById('fhDayNav');
      const prev = document.getElementById('fhPrevDay');
      const next = document.getElementById('fhNextDay');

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
        // En modo DIA, hasta siempre igual a desde
        if (periodo && periodo.value === 'dia' && desde && hasta){
          hasta.value = desde.value;
        }
      }
      window.__fhSyncDia = syncDia;

      function toggleDates(){
        const p = (periodo && periodo.value) ? periodo.value : 'rango';

        if (p === 'rango') {
          // rango: habilita ambos y oculta flechas
          if (desde) desde.disabled = false;
          if (hasta) hasta.disabled = false;
          if (dayNav) dayNav.style.display = 'none';
        } else {
          // dia: habilita desde, fija hasta, muestra flechas
          if (desde) desde.disabled = false;
          if (hasta) hasta.disabled = true;
          syncDia();
          if (dayNav) dayNav.style.display = 'flex';
        }
      }

      if (periodo) periodo.addEventListener('change', () => {
        toggleDates();
      });

      if (desde) desde.addEventListener('change', () => {
        syncDia();
      });

      // Flechas día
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

      toggleDates();

      // Modal eliminar
      const backdrop = document.getElementById('pinBackdrop');
      const pinInput = document.getElementById('pinInput');
      const btnClose = document.getElementById('pinClose');
      const btnCancel = document.getElementById('pinCancel');
      const btnConfirm = document.getElementById('pinConfirm');
      const delForm = document.getElementById('delForm');
      const delPinValue = document.getElementById('delPinValue');

      let currentVentaId = null;

      function openModal(id){
        currentVentaId = id;
        if (pinInput) pinInput.value = '';
        if (backdrop) backdrop.style.display = 'flex';
        setTimeout(() => pinInput && pinInput.focus(), 50);
      }
      function closeModal(){
        currentVentaId = null;
        if (backdrop) backdrop.style.display = 'none';
      }

      document.querySelectorAll('.btn-delete').forEach(btn => {
        btn.addEventListener('click', () => {
          const id = btn.getAttribute('data-venta-id');
          openModal(id);
        });
      });

      [btnClose, btnCancel].forEach(b => b && b.addEventListener('click', closeModal));
      backdrop && backdrop.addEventListener('click', (e) => {
        if (e.target === backdrop) closeModal();
      });

      btnConfirm && btnConfirm.addEventListener('click', () => {
        const pin = (pinInput && pinInput.value) ? pinInput.value.trim() : '';
        if (!pin) { alert('Ingresa tu contraseña de administrador.'); pinInput && pinInput.focus(); return; }
        if (!currentVentaId) return;

        // set action /farmacia/venta/{id}/eliminar
        const action = '/farmacia/venta/' + currentVentaId + '/eliminar';
        delForm.setAttribute('action', action);
        delPinValue.value = pin;
        delForm.submit();
      });

      pinInput && pinInput.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closeModal();
        if (e.key === 'Enter') btnConfirm && btnConfirm.click();
      });
    })();
  