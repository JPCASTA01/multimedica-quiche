
    (function(){
      function open(id){ const m = document.getElementById(id); if(m) m.style.display='flex'; }
      function close(id){ const m = document.getElementById(id); if(m) m.style.display='none'; }

      document.querySelectorAll('[data-close]').forEach(b=>{
        b.addEventListener('click', ()=> close(b.getAttribute('data-close')));
      });
      document.querySelectorAll('.modal').forEach(m=>{
        m.addEventListener('click', (ev)=>{
          if(ev.target && ev.target.classList && ev.target.classList.contains('backdrop')) m.style.display='none';
        });
      });

      // Crear
      const btnCir = document.getElementById('btnNuevaCirugia');
      const btnCon = document.getElementById('btnNuevaConsulta');
      const formTitle = document.getElementById('formTitle');

      function resetForm(tipo){
        document.getElementById('f_id').value = '';
        document.getElementById('f_tipo').value = tipo || 'CIRUGIA';
        document.getElementById('f_inicio').value = '';
        document.getElementById('f_paciente').value = '';
        document.getElementById('f_diagnostico').value = '';
        document.getElementById('f_quirofano').value = '';
        document.getElementById('f_habitacionId').value = '';
        document.getElementById('f_habitacionNombre').value = '';
        document.getElementById('f_cirujano').value = '';
        document.getElementById('f_a1').value = '';
        document.getElementById('f_a2').value = '';
        document.getElementById('f_an').value = '';
        document.getElementById('f_enf').value = '';
      }

      if(btnCir) btnCir.addEventListener('click', ()=>{
        formTitle.textContent = 'Nueva cirugía';
        resetForm('CIRUGIA');
        open('modalForm');
      });

      if(btnCon) btnCon.addEventListener('click', ()=>{
        formTitle.textContent = 'Nueva consulta';
        resetForm('CONSULTA');
        open('modalForm');
      });

      // Editar
      document.querySelectorAll('[data-edit]').forEach(btn=>{
        btn.addEventListener('click', ()=>{
          formTitle.textContent = 'Editar evento';
          document.getElementById('f_id').value = btn.dataset.id || '';
          document.getElementById('f_tipo').value = btn.dataset.tipo || 'CIRUGIA';
          document.getElementById('f_inicio').value = btn.dataset.inicio || '';
          document.getElementById('f_paciente').value = btn.dataset.paciente || '';
          document.getElementById('f_diagnostico').value = btn.dataset.diagnostico || '';
          document.getElementById('f_quirofano').value = btn.dataset.quirofano || '';

          const habId = btn.dataset.habid || '';
          const habNom = btn.dataset.habnom || '';
          document.getElementById('f_habitacionId').value = habId;
          document.getElementById('f_habitacionNombre').value = habNom;

          document.getElementById('f_cirujano').value = btn.dataset.cirujano || '';
          document.getElementById('f_a1').value = btn.dataset.a1 || '';
          document.getElementById('f_a2').value = btn.dataset.a2 || '';
          document.getElementById('f_an').value = btn.dataset.an || '';
          document.getElementById('f_enf').value = btn.dataset.enf || '';

          open('modalForm');
        });
      });

      // Mantener habitacionNombre en hidden
      const selHab = document.getElementById('f_habitacionId');
      const hidHabNom = document.getElementById('f_habitacionNombre');
      if(selHab && hidHabNom){
        selHab.addEventListener('change', ()=>{
          const opt = selHab.options[selHab.selectedIndex];
          hidHabNom.value = opt ? opt.textContent : '';
        });
      }

      // Eliminar
      const delForm = document.getElementById('delForm');
      document.querySelectorAll('[data-del]').forEach(btn=>{
        btn.addEventListener('click', ()=>{
          const id = btn.dataset.id;
          if(!id || !delForm) return;
          delForm.setAttribute('action', '/agenda-hospital/' + id + '/eliminar');
          open('modalDelete');
        });
      });

      // Detalle modal (click en item del día)
      const dSub = document.getElementById('d_sub');
      const dBody = document.getElementById('d_body');
      document.querySelectorAll('[data-detail]').forEach(card=>{
        card.addEventListener('click', ()=>{
          const tipo = card.dataset.tipo || '';
          const inicio = card.dataset.inicio || '';
          const paciente = card.dataset.paciente || '';
          const diag = card.dataset.diagnostico || '';
          const hab = card.dataset.habnom || '';
          const q = card.dataset.quirofano || '';
          const c = card.dataset.cirujano || '';
          const a1 = card.dataset.a1 || '';
          const a2 = card.dataset.a2 || '';
          const an = card.dataset.an || '';
          const enf = card.dataset.enf || '';

          if(dSub) dSub.textContent = tipo + ' | ' + inicio;
          if(dBody){
            dBody.innerHTML =
                    '<b>Paciente:</b> ' + esc(paciente) + '<br/>' +
                    '<b>Diagnóstico:</b> ' + esc(diag) + '<br/>' +
                    '<b>Habitación:</b> ' + esc(hab) + '<br/>' +
                    '<b>Quirófano:</b> ' + esc(q) + '<br/>' +
                    '<b>Cirujano:</b> ' + esc(c) + '<br/>' +
                    '<b>1er Ayudante:</b> ' + esc(a1) + '<br/>' +
                    '<b>2do Ayudante:</b> ' + esc(a2) + '<br/>' +
                    '<b>Anestesiólogo:</b> ' + esc(an) + '<br/>' +
                    '<b>Enfermería:</b> ' + esc(enf);
          }

          open('modalDetail');
        });
      });

      function esc(s){
        return String(s || '').replace(/[&<>"']/g, m => ({
          '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#039;'
        }[m]));
      }

      // Colores por proximidad (cirugía vs consulta)
      const now = new Date();
      document.querySelectorAll('.event').forEach(el=>{
        const tipo = (el.dataset.tipo || 'CIRUGIA').toUpperCase();
        const inicio = el.dataset.inicio || '';
        const dt = parseLocalDt(inicio);
        if(!dt) return;

        const diffMs = dt.getTime() - now.getTime();
        const diffH = diffMs / (1000*60*60);

        const isConsulta = (tipo === 'CONSULTA');

        // defaults
        let border = '';
        if(diffH >= 24){
          border = isConsulta ? 'rgba(22,163,74,.75)' : 'rgba(22,163,74,.45)'; // verde / verde oscuro
        }else if(diffH >= 12){
          border = isConsulta ? 'rgba(161,98,7,.75)' : 'rgba(234,179,8,.55)'; // mostaza / amarillo
        }else if(diffH >= 0 && diffH <= 3){
          border = isConsulta ? 'rgba(185,28,28,.75)' : 'rgba(239,68,68,.65)'; // rojo oscuro / rojo
        }else if(diffH >= 3 && diffH < 12){
          border = isConsulta ? 'rgba(161,98,7,.75)' : 'rgba(234,179,8,.55)';
        }

        if(border){
          el.style.borderColor = border;
        }
      });

      function parseLocalDt(s){
        // s: yyyy-MM-ddTHH:mm
        if(!s || s.length < 16) return null;
        const y = Number(s.slice(0,4));
        const m = Number(s.slice(5,7)) - 1;
        const d = Number(s.slice(8,10));
        const hh = Number(s.slice(11,13));
        const mm = Number(s.slice(14,16));
        if([y,m,d,hh,mm].some(n=>Number.isNaN(n))) return null;
        return new Date(y,m,d,hh,mm,0,0);
      }

      // Tabs active
      function setActiveTab(){
        const hash = window.location.hash || '#tabla';
        document.querySelectorAll('.ah-tabs a').forEach(a=>{
          a.classList.toggle('is-active', a.getAttribute('href') === hash);
        });
      }
      window.addEventListener('hashchange', setActiveTab);
      window.addEventListener('DOMContentLoaded', setActiveTab);

    })();
  