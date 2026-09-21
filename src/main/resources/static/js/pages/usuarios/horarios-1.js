
    (function(){
      const usarSoloTurnos = document.getElementById('usarSoloTurnos');
      const diasCard = document.getElementById('diasCard');
      const horarioBaseCard = document.getElementById('horarioBaseCard');
      const daysTiles = document.getElementById('daysTiles');
      const calendarGrid = document.getElementById('calendarGrid');
      const calendarTitle = document.getElementById('calendarTitle');
      const btnPrevMes = document.getElementById('btnPrevMes');
      const btnNextMes = document.getElementById('btnNextMes');

      const accesoDesde = document.getElementById('accesoDesde');
      const accesoHasta = document.getElementById('accesoHasta');

      const turnoHoraInicio = document.getElementById('turnoHoraInicio');
      const turnoHoraFin = document.getElementById('turnoHoraFin');
      const turnoFinModo = document.getElementById('turnoFinModo');
      const btnAplicarTurno = document.getElementById('btnAplicarTurno');

      const selectedDatesList = document.getElementById('selectedDatesList');
      const turnosList = document.getElementById('turnosList');

      const monthNames = [
        'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
        'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'
      ];

      const selectedDates = new Set();

      const today = new Date();
      let currentYear = today.getFullYear();
      let currentMonth = today.getMonth();

      function pad(n){
        return String(n).padStart(2, '0');
      }

      function syncDayTiles(){
        if(!daysTiles) return;
        daysTiles.querySelectorAll('[data-day-tile="true"]').forEach(tile => {
          const cb = tile.querySelector('.h-day-check');
          if(!cb) return;
          tile.classList.toggle('is-checked', cb.checked);
        });
      }

      function syncModoAccesoUI(){
        const soloTurnos = !!(usarSoloTurnos && usarSoloTurnos.checked);

        if (diasCard) {
          diasCard.classList.toggle('h-mode-disabled', soloTurnos);
        }

        if (horarioBaseCard) {
          horarioBaseCard.classList.toggle('h-mode-disabled', soloTurnos);
        }

        if (daysTiles) {
          daysTiles.querySelectorAll('.h-day-check').forEach(cb => {
            cb.disabled = soloTurnos;
          });
        }

        if (accesoDesde) {
          accesoDesde.disabled = soloTurnos;
        }

        if (accesoHasta) {
          accesoHasta.disabled = soloTurnos;
        }
      }

      function toIsoDate(year, monthIndex, day){
        return `${year}-${pad(monthIndex + 1)}-${pad(day)}`;
      }

      function formatDateEs(isoDate){
        const [y, m, d] = isoDate.split('-');
        return `${d}/${m}/${y}`;
      }

      function formatDateTimeEs(isoDateTime){
        if (!isoDateTime) return '—';
        const [datePart, timePart] = isoDateTime.split('T');
        if (!datePart || !timePart) return isoDateTime;
        return `${formatDateEs(datePart)} ${timePart}`;
      }

      function addDaysToIsoDate(isoDate, days){
        const [y, m, d] = isoDate.split('-').map(Number);
        const date = new Date(y, m - 1, d);
        date.setDate(date.getDate() + days);
        return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
      }

      function clearSelectedDatesView(){
        selectedDatesList.innerHTML = '';
      }

      function renderSelectedDates(){
        clearSelectedDatesView();

        Array.from(selectedDates)
                .sort()
                .forEach(isoDate => {
                  const chip = document.createElement('div');
                  chip.className = 'h-special-chip';
                  chip.setAttribute('data-fecha', isoDate);

                  const text = document.createElement('span');
                  text.textContent = formatDateEs(isoDate);

                  const btn = document.createElement('button');
                  btn.type = 'button';
                  btn.className = 'h-special-remove';
                  btn.title = 'Quitar fecha';
                  btn.textContent = '×';
                  btn.addEventListener('click', () => {
                    selectedDates.delete(isoDate);
                    renderSelectedDates();
                    renderCalendar();
                  });

                  chip.appendChild(text);
                  chip.appendChild(btn);
                  selectedDatesList.appendChild(chip);
                });
      }

      function turnosExistentesPorFecha(){
        const fechas = new Set();
        turnosList.querySelectorAll('.h-turno-item[data-fecha]').forEach(item => {
          const fecha = item.getAttribute('data-fecha');
          if (fecha) fechas.add(fecha);
        });
        return fechas;
      }

      function renderCalendar(){
        if(!calendarGrid || !calendarTitle) return;

        calendarGrid.innerHTML = '';
        calendarTitle.textContent = `${monthNames[currentMonth]} ${currentYear}`;

        const firstDay = new Date(currentYear, currentMonth, 1);
        const lastDay = new Date(currentYear, currentMonth + 1, 0);
        const totalDays = lastDay.getDate();

        let startDay = firstDay.getDay();
        startDay = startDay === 0 ? 7 : startDay;

        const fechasConTurno = turnosExistentesPorFecha();

        for (let i = 1; i < startDay; i++) {
          const empty = document.createElement('div');
          empty.className = 'h-day is-empty';
          calendarGrid.appendChild(empty);
        }

        for (let day = 1; day <= totalDays; day++) {
          const isoDate = toIsoDate(currentYear, currentMonth, day);
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.className = 'h-day';
          btn.textContent = day;

          const isToday =
                  currentYear === today.getFullYear() &&
                  currentMonth === today.getMonth() &&
                  day === today.getDate();

          if (isToday) {
            btn.classList.add('is-today');
          }

          if (selectedDates.has(isoDate) || fechasConTurno.has(isoDate)) {
            btn.classList.add('is-selected');
          }

          btn.addEventListener('click', () => {
            if (selectedDates.has(isoDate)) {
              selectedDates.delete(isoDate);
            } else {
              selectedDates.add(isoDate);
            }
            renderSelectedDates();
            renderCalendar();
          });

          calendarGrid.appendChild(btn);
        }
      }

      function buildHidden(name, value){
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        return input;
      }

      function removeExistingTurnoByFecha(isoDate){
        turnosList.querySelectorAll(`.h-turno-item[data-fecha="${isoDate}"]`).forEach(item => item.remove());
      }

      function buildTurnoItem(fechaBase, inicioIso, finIso){
        const item = document.createElement('div');
        item.className = 'h-turno-item';
        item.setAttribute('data-fecha', fechaBase);

        item.appendChild(buildHidden('turnosInicio', inicioIso));
        item.appendChild(buildHidden('turnosFin', finIso));

        const main = document.createElement('div');
        main.className = 'h-turno-main';

        const title = document.createElement('div');
        title.className = 'h-turno-title';
        title.textContent = formatDateEs(fechaBase);

        const range = document.createElement('div');
        range.className = 'h-turno-range';

        const from = document.createElement('span');
        from.textContent = formatDateTimeEs(inicioIso);

        const sep = document.createElement('span');
        sep.className = 'h-turno-sep';
        sep.textContent = '→';

        const to = document.createElement('span');
        to.textContent = formatDateTimeEs(finIso);

        range.appendChild(from);
        range.appendChild(sep);
        range.appendChild(to);

        main.appendChild(title);
        main.appendChild(range);

        const remove = document.createElement('button');
        remove.type = 'button';
        remove.className = 'h-turno-remove';
        remove.title = 'Quitar turno';
        remove.textContent = '×';
        remove.addEventListener('click', () => {
          item.remove();
          renderCalendar();
        });

        item.appendChild(main);
        item.appendChild(remove);

        return item;
      }

      function aplicarTurnoSeleccionado(){
        const fechas = Array.from(selectedDates).sort();
        const horaInicio = turnoHoraInicio.value;
        const horaFin = turnoHoraFin.value;
        const finModo = turnoFinModo.value;

        if (!fechas.length) {
          alert('Debes seleccionar al menos una fecha en el calendario.');
          return;
        }

        if (!horaInicio || !horaFin) {
          alert('Debes indicar la hora de inicio y la hora de fin del turno.');
          return;
        }

        for (const fecha of fechas) {
          const fechaFin = finModo === 'DIA_SIGUIENTE' ? addDaysToIsoDate(fecha, 1) : fecha;
          const inicioIso = `${fecha}T${horaInicio}`;
          const finIso = `${fechaFin}T${horaFin}`;

          if (finIso <= inicioIso) {
            alert(`El turno de la fecha ${formatDateEs(fecha)} no es válido. Revisa las horas o usa "al día siguiente".`);
            return;
          }

          removeExistingTurnoByFecha(fecha);
          turnosList.appendChild(buildTurnoItem(fecha, inicioIso, finIso));
        }

        selectedDates.clear();
        renderSelectedDates();
        renderCalendar();
      }

      if (daysTiles) {
        daysTiles.querySelectorAll('[data-day-tile="true"]').forEach(tile => {
          const cb = tile.querySelector('.h-day-check');
          if(!cb) return;

          tile.classList.toggle('is-checked', cb.checked);

          cb.addEventListener('change', () => {
            tile.classList.toggle('is-checked', cb.checked);
          });

          tile.addEventListener('click', (e) => {
            if (cb.disabled) return;
            if (e.target.tagName === 'INPUT') return;
            e.preventDefault();
            cb.checked = !cb.checked;
            cb.dispatchEvent(new Event('change', { bubbles: true }));
          });
        });
      }

      if (turnosList) {
        turnosList.querySelectorAll('.h-turno-remove').forEach(btn => {
          btn.addEventListener('click', function () {
            const item = btn.closest('.h-turno-item');
            if (item) item.remove();
            renderCalendar();
          });
        });
      }

      if (btnPrevMes) {
        btnPrevMes.addEventListener('click', function(){
          currentMonth--;
          if (currentMonth < 0) {
            currentMonth = 11;
            currentYear--;
          }
          renderCalendar();
        });
      }

      if (btnNextMes) {
        btnNextMes.addEventListener('click', function(){
          currentMonth++;
          if (currentMonth > 11) {
            currentMonth = 0;
            currentYear++;
          }
          renderCalendar();
        });
      }

      if (btnAplicarTurno) {
        btnAplicarTurno.addEventListener('click', aplicarTurnoSeleccionado);
      }

      if (usarSoloTurnos) {
        usarSoloTurnos.addEventListener('change', syncModoAccesoUI);
      }

      syncDayTiles();
      syncModoAccesoUI();
      renderSelectedDates();
      renderCalendar();
    })();
  