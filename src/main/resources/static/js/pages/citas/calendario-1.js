const mdConfig_citas_calendario_1 = JSON.parse(document.getElementById('md-config-citas-calendario-1').textContent);

        document.addEventListener('DOMContentLoaded', () => {
          const inp = document.getElementById('fecha');
          window.__mdCalendarNavigateByDate = function () {
            if (!inp) return;
            const v = inp.value;
            if (!v) return;
            const view = String(mdConfig_citas_calendario_1.v0 ?? '');
            window.location.href = '/citas/calendario?view=' + encodeURIComponent(view) + '&fecha=' + v;
          };

          hydrateCards();
          initDayFilters();
          initDayHalfToggle();
          layoutDayOverlaps();

          document.addEventListener('keydown', (e) => { if(e.key === 'Escape') closeDetail(); });
        });

        function firstNWords(text, n){
          const s = (text || '').trim();
          if(!s) return '';
          const parts = s.split(/\s+/).filter(Boolean);
          return parts.slice(0, n).join(' ');
        }

        function parsePaciente(raw){
          // formatos típicos que tenemos:
          // "Jose Castaneda · 29a"
          // "Bianca Gabriela Castañeda · 29a"
          const s = (raw || '').trim();
          if(!s) return { nombre:'-', edad:null };

          const byDot = s.split('·');
          if(byDot.length >= 2){
            const nombre = byDot[0].trim();
            const edadRaw = byDot[1].trim(); // "29a"
            const m = edadRaw.match(/(\d+)/);
            return { nombre, edad: m ? m[1] : null };
          }
          return { nombre:s, edad:null };
        }

        function parseConsultaTipo(diagnostico){
          // "PRIMERA_CONSULTA - Dolor de Cabeza"
          // "RECONSULTA - ..."
          const s = (diagnostico || '').trim();
          const up = s.toUpperCase();
          if(up.startsWith('PRIMERA_CONSULTA')) return 'Primera Consulta';
          if(up.startsWith('RECONSULTA')) return 'Re-consulta';
          return 'Consulta';
        }

        function parseResumen(diagnostico){
          // toma texto después de "-" y limita 3 palabras
          const s = (diagnostico || '').trim();
          const parts = s.split('-');
          const tail = (parts.length >= 2 ? parts.slice(1).join('-') : s).trim();
          return firstNWords(tail, 3);
        }

        function normalizeQuirofano(raw){
          const s = (raw || '').trim();
          if(!s) return '-';
          return s.replace(/^QF\s*/i,'').replace(/^QUIR[OÓ]FANO:\s*/i,'').trim() || '-';
        }

        function normalizeIdentity(raw){
          return (raw || '')
                  .normalize('NFD')
                  .replace(/[\u0300-\u036f]/g, '')
                  .toLowerCase()
                  .trim();
        }

        function isSamePerson(a, b){
          const aa = normalizeIdentity(a);
          const bb = normalizeIdentity(b);
          return !!aa && aa === bb;
        }

        function buildProcedureSupportSummary(ayudante1, ayudante2, anestesia, enfermeria){
          const support = [];
          const ay1 = (ayudante1 || '').trim();
          const ay2 = (ayudante2 || '').trim();
          const anes = (anestesia || '').trim();
          const enf = (enfermeria || '').trim();

          if(ay1) support.push('Ay1: ' + ay1);
          if(ay2) support.push('Ay2: ' + ay2);
          if(anes) support.push('Anestesia: ' + anes);
          if(enf) support.push('Enfermería: ' + enf);

          return support.join(' | ');
        }

        function buildProcedureSupportSummaryCompact(ayudante1, ayudante2, anestesia, enfermeria){
          const support = [];
          const ay1 = (ayudante1 || '').trim();
          const ay2 = (ayudante2 || '').trim();
          const anes = (anestesia || '').trim();
          const enf = (enfermeria || '').trim();

          if(ay1) support.push('Ay1: ' + ay1);
          if(ay2) support.push('Ay2: ' + ay2);
          if(anes) support.push('Anes: ' + anes);
          if(enf) support.push('Enf: ' + enf);

          return support.join(' | ');
        }

        function buildInvolvedPeople(tipo, doctor, cirujano, ayudante1, ayudante2, anestesia, enfermeria){
          const involved = [];
          const proc = (tipo === 'procedimiento');
          const doctorValue = (doctor || '').trim();
          const cirujanoValue = (cirujano || '').trim();
          const supportSummary = buildProcedureSupportSummary(ayudante1, ayudante2, anestesia, enfermeria);

          if(proc){
            if(cirujanoValue){
              involved.push('Cirujano: ' + cirujanoValue);
            }
            if(doctorValue && !isSamePerson(doctorValue, cirujanoValue)){
              involved.push('Doctor: ' + doctorValue);
            }
            if(supportSummary){
              involved.push(supportSummary);
            }
            if(!involved.length){
              involved.push('Sin profesional asignado');
            }
          }else{
            involved.push('Doctor: ' + (doctorValue || 'Sin doctor'));
          }

          return involved.join(' | ');
        }

        function hydrateCards(){
          // Día
          document.querySelectorAll('.ev[data-tipo]').forEach(el => {
            const tipo = (el.getAttribute('data-tipo') || '').trim();
            const hora = (el.getAttribute('data-hora') || '').trim();
            const pacienteRaw = el.getAttribute('data-paciente') || '';
            const diag = el.getAttribute('data-diagnostico') || '';
            const qfRaw = el.getAttribute('data-quirofano') || '';
            const cirujano = (el.getAttribute('data-cirujano') || '').trim();
            const ayudante1 = (el.getAttribute('data-ayudante1') || '').trim();
            const ayudante2 = (el.getAttribute('data-ayudante2') || '').trim();
            const anestesia = (el.getAttribute('data-anestesia') || '').trim();
            const enfermeria = (el.getAttribute('data-enfermeria') || '').trim();
            const doctor = (el.getAttribute('data-doctor') || '').trim();
            const doctorRole = (el.getAttribute('data-doctor-role') || '').trim();
            const doctorStyle = (el.getAttribute('data-doctor-style') || '').trim();

            const p = parsePaciente(pacienteRaw);
            const resumen = parseResumen(diag);

            const titleEl = el.querySelector('.pt-title');
            const ageEl = el.querySelector('.pt-age');
            const pillEl = el.querySelector('.pill');
            const sumEl = el.querySelector('.sum');
            const qfEl = el.querySelector('.qf-pill');
            const providerLabelEl = el.querySelector('.provider-label');
            const providerNameEl = el.querySelector('.provider-badge');
            const providerRoleEl = el.querySelector('.provider-role');

            if(pillEl) pillEl.textContent = formatTimeValue(hora || '00:00');

            if(tipo === 'procedimiento'){
              if(titleEl) titleEl.textContent = p.nombre || 'Paciente';
              if(ageEl){
                ageEl.textContent = p.edad ? ('Edad: ' + p.edad + ' años') : '';
                ageEl.style.display = p.edad ? '' : 'none';
              }
              if(sumEl) sumEl.textContent = resumen || 'Cirugía programada';
              if(qfEl) qfEl.textContent = 'Quirófano: ' + normalizeQuirofano(qfRaw);
              if(providerLabelEl) providerLabelEl.textContent = cirujano ? 'Cirujano:' : 'Dr.:';
              if(providerNameEl){
                providerNameEl.textContent = cirujano || doctor || 'Sin cirujano';
                providerNameEl.style.cssText = doctorStyle || '';
              }
              if(providerRoleEl){
                const extraDoctor = (doctor && !isSamePerson(doctor, cirujano)) ? ('Dr.: ' + doctor) : '';
                const supportSummary = buildProcedureSupportSummary(ayudante1, ayudante2, anestesia, enfermeria);
                providerRoleEl.textContent = [extraDoctor, supportSummary].filter(Boolean).join(' | ');
                providerRoleEl.style.display = providerRoleEl.textContent ? '' : 'none';
              }
            }else{
              const tipoConsulta = parseConsultaTipo(diag);
              if(titleEl) titleEl.textContent = p.nombre || 'Paciente';
              if(ageEl){
                ageEl.textContent = p.edad ? ('Edad: ' + p.edad + ' años') : '';
                ageEl.style.display = p.edad ? '' : 'none';
              }
              if(sumEl) sumEl.textContent = resumen ? (tipoConsulta + ' · ' + resumen) : tipoConsulta;
              if(qfEl) qfEl.textContent = '';
              if(providerLabelEl) providerLabelEl.textContent = 'Dr.:';
              if(providerNameEl){
                providerNameEl.textContent = doctor || 'Sin doctor';
                providerNameEl.style.cssText = doctorStyle || '';
              }
              if(providerRoleEl){
                providerRoleEl.textContent = doctorRole || '';
                providerRoleEl.style.display = doctorRole ? '' : 'none';
              }
            }

            if(!el.dataset.baseDuration){
              el.dataset.baseDuration = String(parseInt(el.style.height || '60', 10) || 60);
            }
          });

          // Semana
          document.querySelectorAll('.wk-item[data-tipo]').forEach(el => {
            const tipo = (el.getAttribute('data-tipo') || '').trim();
            const hora = el.getAttribute('data-hora') || '';
            const pacienteRaw = el.getAttribute('data-paciente') || '';
            const diag = el.getAttribute('data-diagnostico') || '';
            const cirujano = (el.getAttribute('data-cirujano') || '').trim();
            const ayudante1 = (el.getAttribute('data-ayudante1') || '').trim();
            const ayudante2 = (el.getAttribute('data-ayudante2') || '').trim();
            const anestesia = (el.getAttribute('data-anestesia') || '').trim();
            const enfermeria = (el.getAttribute('data-enfermeria') || '').trim();
            const doctor = (el.getAttribute('data-doctor') || '').trim();
            const doctorRole = (el.getAttribute('data-doctor-role') || '').trim();
            const doctorStyle = (el.getAttribute('data-doctor-style') || '').trim();

            const p = parsePaciente(pacienteRaw);
            const resumen = parseResumen(diag);
            const tipoConsulta = parseConsultaTipo(diag);

            const timeEl = el.querySelector('.wk-time');
            const titleEl = el.querySelector('.wk-title');
            const ageEl = el.querySelector('.wk-age');
            const subEl = el.querySelector('.wk-sub');
            const doctorBadgeEl = el.querySelector('.wk-doctor-badge');
            const doctorRoleEl = el.querySelector('.wk-doctor-role');

            if(timeEl) timeEl.textContent = hora || '--:--';
            if(titleEl) titleEl.textContent = p.nombre || 'Paciente';
            if(ageEl){
              ageEl.textContent = p.edad ? ('Edad: ' + p.edad + ' años') : '';
              ageEl.style.display = p.edad ? '' : 'none';
            }

            if(subEl){
              if(tipo === 'procedimiento'){
                subEl.textContent = resumen || 'Cirugía programada';
              }else{
                subEl.textContent = resumen ? (tipoConsulta + ' · ' + resumen) : tipoConsulta;
              }
            }

            if(doctorBadgeEl){
              doctorBadgeEl.textContent = (tipo === 'procedimiento' ? (cirujano || doctor) : doctor) || 'Sin doctor';
              doctorBadgeEl.style.cssText = doctorStyle || '';
            }
            if(doctorRoleEl){
              if(tipo === 'procedimiento'){
                const extraDoctor = (doctor && !isSamePerson(doctor, cirujano)) ? ('Dr.: ' + doctor) : '';
                const supportSummary = buildProcedureSupportSummary(ayudante1, ayudante2, anestesia, enfermeria);
                doctorRoleEl.textContent = [extraDoctor, supportSummary].filter(Boolean).join(' | ');
                doctorRoleEl.style.display = doctorRoleEl.textContent ? '' : 'none';
              }else{
                doctorRoleEl.textContent = doctorRole || '';
                doctorRoleEl.style.display = doctorRole ? '' : 'none';
              }
            }
          });

          // Mes
          document.querySelectorAll('.md-pill[data-tipo]').forEach(el => {
            const tipo = (el.getAttribute('data-tipo') || '').trim();
            const hora = el.getAttribute('data-hora') || '';
            const pacienteRaw = el.getAttribute('data-paciente') || '';
            const diag = el.getAttribute('data-diagnostico') || '';
            const cirujano = (el.getAttribute('data-cirujano') || '').trim();
            const ayudante1 = (el.getAttribute('data-ayudante1') || '').trim();
            const ayudante2 = (el.getAttribute('data-ayudante2') || '').trim();
            const anestesia = (el.getAttribute('data-anestesia') || '').trim();
            const enfermeria = (el.getAttribute('data-enfermeria') || '').trim();
            const doctor = (el.getAttribute('data-doctor') || '').trim();
            const doctorRole = (el.getAttribute('data-doctor-role') || '').trim();
            const doctorStyle = (el.getAttribute('data-doctor-style') || '').trim();

            const p = parsePaciente(pacienteRaw);
            const resumen = parseResumen(diag);
            const tipoConsulta = parseConsultaTipo(diag);

            const timeEl = el.querySelector('.md-time');
            const titleEl = el.querySelector('.md-title');
            const ageEl = el.querySelector('.md-age');
            const subEl = el.querySelector('.md-sub');
            const doctorBadgeEl = el.querySelector('.md-doctor-badge');
            const doctorRoleEl = el.querySelector('.md-doctor-role');

            if(timeEl) timeEl.textContent = hora || '--:--';
            if(titleEl) titleEl.textContent = p.nombre || 'Paciente';
            if(ageEl){
              ageEl.textContent = p.edad ? ('Edad: ' + p.edad + ' años') : '';
              ageEl.style.display = p.edad ? '' : 'none';
            }

            if(subEl){
              if(tipo === 'procedimiento'){
                subEl.textContent = resumen || 'Cirugía';
              }else{
                subEl.textContent = resumen ? (tipoConsulta + ' · ' + resumen) : tipoConsulta;
              }
            }

            if(doctorBadgeEl){
              doctorBadgeEl.textContent = (tipo === 'procedimiento' ? (cirujano || doctor) : doctor) || 'Sin doctor';
              doctorBadgeEl.style.cssText = doctorStyle || '';
            }
            if(doctorRoleEl){
              if(tipo === 'procedimiento'){
                const extraDoctor = (doctor && !isSamePerson(doctor, cirujano)) ? ('Dr.: ' + doctor) : '';
                const supportSummary = buildProcedureSupportSummaryCompact(ayudante1, ayudante2, anestesia, enfermeria);
                doctorRoleEl.textContent = [extraDoctor, supportSummary].filter(Boolean).join(' | ');
                doctorRoleEl.style.display = doctorRoleEl.textContent ? '' : 'none';
              }else{
                doctorRoleEl.textContent = doctorRole || '';
                doctorRoleEl.style.display = doctorRole ? '' : 'none';
              }
            }
          });
        }

        // =========================================================
        // Overlaps: detecta items que chocan en el eje Y y
        // los divide en columnas (en vez de encimarlos)
        // =========================================================
        function layoutDayOverlaps(){
          const container = document.getElementById('day-items');
          const grid = document.getElementById('dayGrid');
          if(!container || !grid) return;

          const events = Array.from(container.querySelectorAll('.ev'))
                  .filter(el => !el.classList.contains('is-half-hidden') && !el.classList.contains('is-filter-hidden'));

          if(!events.length){
            container.style.minWidth = '100%';
            return;
          }

          const boxes = events.map((el, idx) => {
            const top = parseInt(el.style.top || '0', 10) || 0;
            const height = parseInt(el.style.height || '0', 10) || 0;
            return {
              el,
              idx,
              top,
              bottom: top + height,
              col: 0
            };
          });

          boxes.sort((a,b) => (a.top - b.top) || (a.bottom - b.bottom));

          const groups = [];
          let current = [];
          let currentMaxBottom = -1;

          for(const b of boxes){
            if(current.length === 0){
              current = [b];
              currentMaxBottom = b.bottom;
              continue;
            }

            if(b.top < currentMaxBottom){
              current.push(b);
              currentMaxBottom = Math.max(currentMaxBottom, b.bottom);
            }else{
              groups.push(current);
              current = [b];
              currentMaxBottom = b.bottom;
            }
          }

          if(current.length) groups.push(current);

          const padding = 12;
          const gap = 12;
          const viewportW = Math.max(320, grid.clientWidth);
          const targetThreeColWidth = Math.max(280, Math.floor((viewportW - (padding * 2) - (gap * 2)) / 3));

          let requiredWidth = viewportW;

          groups.forEach(group => {
            const columnsEnd = [];

            group.forEach(item => {
              let placed = false;
              for(let c = 0; c < columnsEnd.length; c++){
                if(item.top >= columnsEnd[c]){
                  item.col = c;
                  columnsEnd[c] = item.bottom;
                  placed = true;
                  break;
                }
              }
              if(!placed){
                item.col = columnsEnd.length;
                columnsEnd.push(item.bottom);
              }
            });

            const cols = Math.max(1, columnsEnd.length);

            let colWidth;
            if(cols === 1){
              colWidth = viewportW - (padding * 2);
            }else if(cols === 2){
              colWidth = Math.floor((viewportW - (padding * 2) - gap) / 2);
            }else{
              colWidth = targetThreeColWidth;
            }

            if(cols > 3){
              const groupRequired = (padding * 2) + (cols * targetThreeColWidth) + ((cols - 1) * gap);
              requiredWidth = Math.max(requiredWidth, groupRequired);
              colWidth = targetThreeColWidth;
            }

            group.forEach(item => {
              const left = padding + (item.col * (colWidth + gap));
              item.el.style.left = left + 'px';
              item.el.style.right = 'auto';
              item.el.style.width = colWidth + 'px';
              item.el.style.zIndex = String(20 + item.col);
            });
          });

          container.style.minWidth = requiredWidth + 'px';
        }

        // =========================================================
        // Modal
        // =========================================================
        function formatHour12(hour24){
          const h = ((hour24 % 24) + 24) % 24;
          const suffix = h >= 12 ? 'p.m.' : 'a.m.';
          const hour12 = (h % 12 === 0) ? 12 : (h % 12);
          return hour12 + ':00 ' + suffix;
        }

        function formatTimeValue(hhmm){
          const raw = (hhmm || '').trim();
          const m = raw.match(/^(\d{1,2}):(\d{2})$/);
          if(!m) return raw || '--';
          const h = parseInt(m[1], 10);
          const min = m[2];
          const suffix = h >= 12 ? 'p.m.' : 'a.m.';
          const h12 = (h % 12 === 0) ? 12 : (h % 12);
          return h12 + ':' + min + ' ' + suffix;
        }

        let currentDayHalf = 'am';

        function renderDayHalfView(){
          const itemsWrap = document.getElementById('day-items');
          const amBtn = document.getElementById('dayHalfAm');
          const pmBtn = document.getElementById('dayHalfPm');

          if(!itemsWrap || !amBtn || !pmBtn){
            return;
          }

          const startHour = currentDayHalf === 'pm' ? 12 : 0;
          const halfStartMin = startHour * 60;
          const halfEndMin = halfStartMin + (12 * 60);

          amBtn.classList.toggle('active', currentDayHalf === 'am');
          pmBtn.classList.toggle('active', currentDayHalf === 'pm');

          document.querySelectorAll('#dayTimes .time[data-slot]').forEach(el => {
            const slot = parseInt(el.getAttribute('data-slot') || '0', 10);
            el.textContent = formatHour12(startHour + slot);
          });

          const events = Array.from(itemsWrap.querySelectorAll('.ev'));

          events.forEach(el => {
            const hora = (el.getAttribute('data-hora') || '00:00').trim();
            const parts = hora.split(':');
            const startMin = ((parseInt(parts[0] || '0', 10) * 60) + parseInt(parts[1] || '0', 10));
            const durationMin = parseInt(el.dataset.baseDuration || el.style.height || '60', 10) || 60;
            const endMin = startMin + durationMin;

            const overlapStart = Math.max(startMin, halfStartMin);
            const overlapEnd = Math.min(endMin, halfEndMin);
            const visible = overlapEnd > overlapStart;

            el.classList.toggle('is-half-hidden', !visible);

            if(!visible){
              return;
            }

            const newTop = (overlapStart - halfStartMin) * 2;
            const newHeight = Math.max(110, (overlapEnd - overlapStart) * 2);

            el.style.top = newTop + 'px';
            el.style.height = newHeight + 'px';
          });

          layoutDayOverlaps();
        }

        function initDayHalfToggle(){
          const amBtn = document.getElementById('dayHalfAm');
          const pmBtn = document.getElementById('dayHalfPm');
          const itemsWrap = document.getElementById('day-items');

          if(!amBtn || !pmBtn || !itemsWrap){
            return;
          }

          const visibleEvents = Array.from(itemsWrap.querySelectorAll('.ev'));
          if(visibleEvents.length){
            const firstHour = Math.min(...visibleEvents.map(el => {
              const hora = (el.getAttribute('data-hora') || '00:00').trim();
              return parseInt(hora.split(':')[0] || '0', 10);
            }));
            currentDayHalf = firstHour >= 12 ? 'pm' : 'am';
          }else{
            currentDayHalf = 'am';
          }

          amBtn.addEventListener('click', () => {
            currentDayHalf = 'am';
            renderDayHalfView();
          });

          pmBtn.addEventListener('click', () => {
            currentDayHalf = 'pm';
            renderDayHalfView();
          });

          renderDayHalfView();
        }

        function normalizeFilterText(value){
          return (value || '')
                  .normalize('NFD')
                  .replace(/[\u0300-\u036f]/g, '')
                  .toLowerCase()
                  .trim();
        }

        function getAgendaDoctor(el){
          const doctor = (el.getAttribute('data-doctor') || '').trim();
          const cirujano = (el.getAttribute('data-cirujano') || '').trim();
          return doctor || cirujano || '';
        }

        function getAgendaSearchBlob(el){
          return [
            el.getAttribute('data-paciente') || '',
            el.getAttribute('data-diagnostico') || '',
            el.getAttribute('data-habitacion') || '',
            el.getAttribute('data-quirofano') || '',
            getAgendaDoctor(el)
          ].join(' ');
        }

        function initDayFilters(){
          const itemsWrap = document.getElementById('day-items');
          const doctorSelect = document.getElementById('dayDoctorSelect');
          const searchInput = document.getElementById('daySearchInput');
          const resetBtn = document.getElementById('dayFilterReset');
          const typeChipsWrap = document.getElementById('dayTypeChips');

          if(!itemsWrap || !doctorSelect || !searchInput || !resetBtn || !typeChipsWrap){
            return;
          }

          const events = Array.from(itemsWrap.querySelectorAll('.ev'));
          const doctorNames = Array.from(new Set(
                  events
                          .map(getAgendaDoctor)
                          .map(v => v.trim())
                          .filter(Boolean)
          )).sort((a, b) => a.localeCompare(b, 'es', { sensitivity: 'base' }));

          doctorNames.forEach(name => {
            const opt = document.createElement('option');
            opt.value = name;
            opt.textContent = name;
            doctorSelect.appendChild(opt);
          });

          const chips = Array.from(typeChipsWrap.querySelectorAll('.filter-chip'));

          function currentType(){
            const active = chips.find(btn => btn.classList.contains('active'));
            return active ? (active.getAttribute('data-type') || '').trim() : '';
          }

          function applyDayFilters(){
            const textNeedle = normalizeFilterText(searchInput.value);
            const doctorNeedle = normalizeFilterText(doctorSelect.value);
            const tipoNeedle = normalizeFilterText(currentType());

            let totalVisible = 0;
            let consultasVisible = 0;
            let procedimientosVisible = 0;

            const doctorCounter = new Map();

            events.forEach(el => {
              const tipo = normalizeFilterText(el.getAttribute('data-tipo') || '');
              const doctor = normalizeFilterText(getAgendaDoctor(el));
              const blob = normalizeFilterText(getAgendaSearchBlob(el));

              const matchText = !textNeedle || blob.includes(textNeedle);
              const matchDoctor = !doctorNeedle || doctor === doctorNeedle;
              const matchTipo = !tipoNeedle || tipo === tipoNeedle;

              const visible = matchText && matchDoctor && matchTipo;

              el.classList.toggle('is-filter-hidden', !visible);

              if(visible){
                totalVisible++;
                if(tipo === 'consulta') consultasVisible++;
                if(tipo === 'procedimiento') procedimientosVisible++;

                const doctorLabel = getAgendaDoctor(el).trim() || 'Sin doctor';
                doctorCounter.set(doctorLabel, (doctorCounter.get(doctorLabel) || 0) + 1);
              }
            });

            const totalEl = document.getElementById('dayVisibleTotal');
            const consultasEl = document.getElementById('dayVisibleConsultas');
            const procedimientosEl = document.getElementById('dayVisibleProcedimientos');
            const summaryWrap = document.getElementById('dayDoctorSummary');

            if(totalEl) totalEl.textContent = String(totalVisible);
            if(consultasEl) consultasEl.textContent = String(consultasVisible);
            if(procedimientosEl) procedimientosEl.textContent = String(procedimientosVisible);

            if(summaryWrap){
              summaryWrap.innerHTML = '';

              const rows = Array.from(doctorCounter.entries())
                      .sort((a, b) => {
                        if (b[1] !== a[1]) return b[1] - a[1];
                        return a[0].localeCompare(b[0], 'es', { sensitivity: 'base' });
                      });

              if(!rows.length){
                const empty = document.createElement('div');
                empty.className = 'summary-empty';
                empty.textContent = 'Sin registros visibles.';
                summaryWrap.appendChild(empty);
              } else {
                rows.forEach(([name, count]) => {
                  const row = document.createElement('div');
                  row.className = 'summary-doctor';
                  row.innerHTML =
                          '<div class="summary-doctor-name"></div>' +
                          '<div class="summary-doctor-count"></div>';

                  row.querySelector('.summary-doctor-name').textContent = name;
                  row.querySelector('.summary-doctor-count').textContent = String(count);
                  summaryWrap.appendChild(row);
                });
              }
            }

            renderDayHalfView();
          }

          chips.forEach(btn => {
            btn.addEventListener('click', () => {
              chips.forEach(x => x.classList.remove('active'));
              btn.classList.add('active');
              applyDayFilters();
            });
          });

          doctorSelect.addEventListener('change', applyDayFilters);
          searchInput.addEventListener('input', applyDayFilters);

          resetBtn.addEventListener('click', () => {
            searchInput.value = '';
            doctorSelect.value = '';
            chips.forEach(x => x.classList.remove('active'));
            const allBtn = chips.find(btn => (btn.getAttribute('data-type') || '') === '');
            if(allBtn) allBtn.classList.add('active');
            applyDayFilters();
          });

          applyDayFilters();
        }

        function openItem(el){
          const tipo = (el.getAttribute('data-tipo') || '').trim();
          const paciente = el.getAttribute('data-paciente') || '-';
          const fecha = el.getAttribute('data-fecha') || '-';
          const hora = el.getAttribute('data-hora') || '-';
          const diagnostico = el.getAttribute('data-diagnostico') || '-';
          const habitacion = el.getAttribute('data-habitacion') || '-';
          const quirofano = el.getAttribute('data-quirofano') || '-';
          const cirujano = (el.getAttribute('data-cirujano') || '').trim();
          const ayudante1 = (el.getAttribute('data-ayudante1') || '').trim();
          const ayudante2 = (el.getAttribute('data-ayudante2') || '').trim();
          const anestesia = (el.getAttribute('data-anestesia') || '').trim();
          const enfermeria = (el.getAttribute('data-enfermeria') || '').trim();
          const doctor = (el.getAttribute('data-doctor') || '').trim();

          const pacienteId = el.getAttribute('data-pacienteid') || '';
          const habitacionId = el.getAttribute('data-habitacionid') || '';
          const id = el.getAttribute('data-id') || '';

          const isProc = (tipo === 'procedimiento');
          const involvedPeople = buildInvolvedPeople(tipo, doctor, cirujano, ayudante1, ayudante2, anestesia, enfermeria);

          document.getElementById('d-tipo').textContent = isProc ? 'Cirugía' : 'Consulta';
          document.getElementById('d-fechaHora').textContent = fecha + ' ' + formatTimeValue(hora);
          document.getElementById('d-paciente').textContent = paciente;
          document.getElementById('d-diagnostico').textContent = diagnostico;
          document.getElementById('d-doctor').textContent = doctor || '-';
          document.getElementById('d-cirujano').textContent = cirujano || '-';
          document.getElementById('d-habitacion').textContent = habitacion;
          document.getElementById('d-quirofano').textContent = normalizeQuirofano(quirofano);

          const kvDoctor = document.getElementById('kv-doctor');
          const kvCirujano = document.getElementById('kv-cirujano');
          const sameMain = isSamePerson(doctor, cirujano);
          if(isProc){
            if(kvDoctor) kvDoctor.style.display = sameMain ? 'none' : '';
            if(kvCirujano) kvCirujano.style.display = '';
          }else{
            if(kvDoctor) kvDoctor.style.display = '';
            if(kvCirujano) kvCirujano.style.display = 'none';
          }

          const involvedWrap = document.getElementById('d-involucrados');
          if(involvedWrap){
            involvedWrap.innerHTML = '';
            involvedPeople.split('|').map(v => v.trim()).filter(Boolean).forEach(item => {
              const chip = document.createElement('span');
              chip.className = 'people-chip';
              chip.textContent = item;
              involvedWrap.appendChild(chip);
            });
            if(!involvedWrap.children.length){
              involvedWrap.textContent = '-';
            }
          }

          const view = String(mdConfig_citas_calendario_1.v0 ?? '');
          const base = String(mdConfig_citas_calendario_1.v1 ?? '');
          const returnTo = '/citas/calendario?view=' + encodeURIComponent(view) + '&fecha=' + encodeURIComponent(base);

          const aConsulta = document.getElementById('actions-consulta');
          const aProc = document.getElementById('actions-proc');

          if (isProc) {
            aConsulta.classList.add('hidden');
            aProc.classList.remove('hidden');

            document.getElementById('btn-ver-habitacion').href =
                    habitacionId ? ('/gastos-medicos/habitaciones/' + habitacionId) : '#';

            document.getElementById('btn-editar-proc').href =
                    id ? ('/citas/procedimiento/' + id + '/editar?returnTo=' + encodeURIComponent(returnTo)) : '#';

            document.getElementById('delete-form').action =
                    id ? ('/citas/procedimiento/' + id + '/eliminar') : '#';
          } else {
            aProc.classList.add('hidden');
            aConsulta.classList.remove('hidden');

            document.getElementById('btn-ver-paciente').href =
                    pacienteId ? ('/pacientes/' + pacienteId + '/info') : '#';

            document.getElementById('btn-editar-consulta').href =
                    id ? ('/citas/' + id + '/editar?returnTo=' + encodeURIComponent(returnTo)) : '#';

            document.getElementById('delete-form').action =
                    id ? ('/citas/' + id + '/eliminar') : '#';
          }

          document.getElementById('delete-returnTo').value = returnTo;
          closeConfirmDelete();

          const m = document.getElementById('md-detail');
          m.classList.add('show');
          m.setAttribute('aria-hidden', 'false');
        }

        function closeDetail(){
          const m = document.getElementById('md-detail');
          if(!m) return;
          m.classList.remove('show');
          m.setAttribute('aria-hidden', 'true');
          closeConfirmDelete();
        }

        function openConfirmDelete(){
          const c = document.getElementById('confirm-wrap');
          if(c) c.style.display = 'block';
        }
        function closeConfirmDelete(){
          const c = document.getElementById('confirm-wrap');
          if(c) c.style.display = 'none';
        }
      