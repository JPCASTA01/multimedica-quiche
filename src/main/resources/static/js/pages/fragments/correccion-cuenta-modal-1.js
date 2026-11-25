
  (() => {
    const modal=document.getElementById('ccModal'); if(!modal || modal.dataset.ready==='1') return; modal.dataset.ready='1';
    const loading=document.getElementById('ccLoading'), body=document.getElementById('ccBody'), linesEl=document.getElementById('ccLines'), errorEl=document.getElementById('ccError'), totalEl=document.getElementById('ccTotal'), paymentsEl=document.getElementById('ccPayments'), payGrid=document.getElementById('ccPayGrid'), save=document.getElementById('ccSave');
    const picker = document.getElementById('ccMedicationPicker');
    const query = document.getElementById('ccMedicationQuery');
    const results = document.getElementById('ccMedicationResults');
    const status = document.getElementById('ccMedicationStatus');
    let state=null, endpoint=null, openVersion=0;
    let searchTimer, searchRequest;
    const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
    const money=v=>(Number(v||0)).toFixed(2);
    function showError(message){errorEl.textContent=message||'No se pudo completar la operación.';errorEl.style.display='block'}
    function hideError(){errorEl.textContent='';errorEl.style.display='none'}
    function close(){openVersion++;resetMedicationSearch();modal.classList.remove('is-open');modal.setAttribute('aria-hidden','true');state=null;document.body.style.overflow=''}
    function recalc(){if(!state)return;let total=0;state.lineas.forEach(l=>{total+=Number(l.precioUnitario||0)*Number(l.cantidad||0)});state.calculatedTotal=Number(total.toFixed(2));totalEl.textContent=money(state.calculatedTotal);document.querySelectorAll('.cc-line').forEach(row=>row.classList.toggle('is-deleted',Number(row.querySelector('input').value)===0))}
    function renderLines(){
      const groups={};state.lineas.forEach(l=>(groups[l.seccion]??=[]).push(l));linesEl.innerHTML='';
      Object.entries(groups).forEach(([section,items])=>{const wrap=document.createElement('div');wrap.className='cc-section';wrap.innerHTML='<h4>'+esc(section.replaceAll('_',' '))+'</h4>'+items.map(l=>`<div class="cc-line" data-key="${esc(l.clave)}"><div><div class="cc-line-name">${esc(l.nombre||'Sin nombre')}</div><div class="cc-line-meta">${esc(l.presentacion||'')} ${l.origen?' | '+esc(l.origen):''} | Q. ${money(l.precioUnitario)}</div></div><div class="cc-qty"><button type="button" data-step="-1" aria-label="Reducir">−</button><input type="number" min="0" max="9999" step="1" value="${l.cantidad}" ${l.soloEliminar?'readonly':''}><button type="button" data-step="1" aria-label="Aumentar" ${l.soloEliminar?'disabled':''}>+</button><button type="button" class="cc-remove" data-remove aria-label="Eliminar línea">×</button></div><div class="cc-subtotal">Q. <span>${money(Number(l.precioUnitario)*l.cantidad)}</span></div></div>`).join('');linesEl.appendChild(wrap)});
      linesEl.querySelectorAll('.cc-line').forEach(row=>{const input=row.querySelector('input'), key=row.dataset.key, item=state.lineas.find(l=>l.clave===key);const sync=()=>{let q=Math.max(0,Math.min(9999,parseInt(input.value||'0',10)||0));if(item.soloEliminar)q=Math.min(1,q);input.value=q;item.cantidad=q;row.querySelector('.cc-subtotal span').textContent=money(Number(item.precioUnitario)*q);recalc()};input.addEventListener('change',sync);row.querySelectorAll('[data-step]').forEach(b=>b.addEventListener('click',()=>{input.value=Number(input.value||0)+Number(b.dataset.step);sync()}));row.querySelector('[data-remove]').addEventListener('click',()=>{input.value=0;sync()})});
      recalc();
    }
    function renderPayments(){
      paymentsEl.hidden=!state.pagoMixto;payGrid.innerHTML='';if(state.pagoMixto)state.pagos.forEach((p,i)=>{const f=document.createElement('div');f.className='cc-field';f.innerHTML=`<label>${esc(p.metodo)}</label><input type="number" min="0" step="0.01" value="${money(p.monto)}" data-pay="${i}">`;payGrid.appendChild(f)});
    }
    function cancelMedicationSearch() {
      clearTimeout(searchTimer);
      searchRequest?.abort();
      results.replaceChildren();
      results.hidden = true;
    }
    function resetMedicationSearch() {
      cancelMedicationSearch();
      query.value = '';
      status.textContent = '';
    }
    function addMedication(medication) {
      const line = state.lineas.find(item => item.medicamentoId === medication.id);
      const priceChanged = line?.cantidad > 0 && line.precioUnitario !== medication.precioUnitario;
      if (line && !priceChanged && line.cantidad >= Math.min(medication.stock, 9999)) {
        status.textContent = 'Ya agregaste la cantidad disponible para este medicamento.';
        return;
      }
      if (line) {
        if (!priceChanged) line.cantidad += 1;
        line.precioUnitario = medication.precioUnitario;
      } else {
        state.lineas.push({
          clave: 'nuevo:' + medication.id,
          medicamentoId: medication.id,
          seccion: 'MEDICAMENTOS',
          nombre: medication.nombre,
          presentacion: medication.presentacion,
          precioUnitario: medication.precioUnitario,
          cantidad: 1,
          origen: 'FARMACIA_PUBLICO'
        });
      }
      renderLines();
      resetMedicationSearch();
      hideError();
      status.textContent = priceChanged ? 'Precio actualizado para ' + medication.nombre + '.' : medication.nombre + ' agregado.';
      query.focus();
    }
    async function searchMedications(text) {
      const request = new AbortController();
      searchRequest = request;
      try {
        const response = await fetch(endpoint + '/medicamentos?' + new URLSearchParams({q: text}), {
          headers: {'Accept': 'application/json'},
          signal: request.signal
        });
        if (!response.ok) throw new Error('No se pudo buscar en el inventario.');
        const medications = await response.json();
        if (request.signal.aborted) return;
        status.textContent = medications.length ? '' : 'No hay medicamentos disponibles para esta búsqueda.';
        for (const medication of medications) {
          const item = document.createElement('li');
          const button = document.createElement('button');
          button.type = 'button';
          button.textContent = ['+ ' + medication.nombre, medication.presentacion, 'Q. ' + money(medication.precioUnitario),
            'Stock: ' + medication.stock].filter(Boolean).join(' · ');
          button.addEventListener('click', () => addMedication(medication));
          item.appendChild(button);
          results.appendChild(item);
        }
        results.hidden = !medications.length;
      } catch (error) {
        if (!request.signal.aborted) status.textContent = 'No se pudo buscar en el inventario.';
      }
    }
    query.addEventListener('input', () => {
      cancelMedicationSearch();
      const text = query.value.trim();
      status.textContent = text.length < 2 ? '' : 'Buscando…';
      if (text.length >= 2) searchTimer = setTimeout(() => searchMedications(text), 500);
    });
    query.addEventListener('keydown', event => {
      if (event.key === 'Enter') event.preventDefault();
    });
    function prepareCorrection(data) {
      state = data;
      state.lineas = (state.lineas || []).map(l => ({...l, cantidad: Number(l.cantidad || 0)}));
      document.getElementById('ccSubtitle').textContent = state.titulo || '';
      picker.hidden = state.tipo !== 'FARMACIA';
      renderLines();
      renderPayments();
      loading.hidden = true;
      body.hidden = false;
    }
    async function open(btn){
      const version = ++openVersion;
      resetMedicationSearch();
      hideError();state=null;loading.hidden=false;body.hidden=true;modal.classList.add('is-open');modal.setAttribute('aria-hidden','false');document.body.style.overflow='hidden';
      endpoint='/api/cuentas-cerradas/'+(btn.dataset.type==='FARMACIA'?'farmacia/':'hospitalaria/')+encodeURIComponent(btn.dataset.key);document.getElementById('ccTitle').textContent='Editar cuenta cerrada';document.getElementById('ccSubtitle').textContent=btn.dataset.title||'';document.getElementById('ccAdminUser').value='';document.getElementById('ccAdminPass').value='';
      try{const res=await fetch(endpoint,{headers:{'Accept':'application/json'}});const data=await res.json().catch(()=>({}));if(version!==openVersion)return;if(!res.ok)throw new Error(data.error||'No se pudo cargar la cuenta.');prepareCorrection(data)}catch(e){if(version===openVersion){loading.hidden=true;showError(e.message)}}
    }
    async function submit(){
      hideError();if(!state)return;
      if (state.lineas.every(l => l.cantidad === 0)) {showError('La cuenta debe conservar al menos una línea.');return}
      const lineas = state.lineas.filter(l => !l.medicamentoId).map(l => ({clave:l.clave,cantidad:l.cantidad}));
      const medicamentosAgregados = state.lineas.filter(l => l.medicamentoId && l.cantidad > 0)
        .map(({medicamentoId, cantidad, precioUnitario}) => ({medicamentoId, cantidad, precioUnitario}));
      const pagos=state.pagoMixto?state.pagos.map((p,i)=>({metodo:p.metodo,monto:Number(payGrid.querySelector(`[data-pay="${i}"]`).value||0)})):state.pagos;
      const payload={version:state.version,lineas,pagos,adminUsername:document.getElementById('ccAdminUser').value.trim(),adminPassword:document.getElementById('ccAdminPass').value};save.disabled=true;
      if (medicamentosAgregados.length) payload.medicamentosAgregados = medicamentosAgregados;
      try{const headers={'Content-Type':'application/json','Accept':'application/json'};if(modal.dataset.csrfToken)headers[modal.dataset.csrfHeader]=modal.dataset.csrfToken;const res=await fetch(endpoint,{method:'POST',headers,body:JSON.stringify(payload)});const data=await res.json().catch(()=>({}));if(!res.ok)throw new Error(data.error||'No se pudo guardar la corrección.');save.textContent='Corrección guardada';setTimeout(()=>window.location.reload(),650)}catch(e){showError(e.message);save.disabled=false;save.textContent='Confirmar corrección'}
    }
    document.addEventListener('click',e=>{const b=e.target.closest('.js-edit-closed-account');if(b){e.preventDefault();open(b)}});modal.querySelectorAll('[data-cc-close]').forEach(b=>b.addEventListener('click',close));save.addEventListener('click',submit);document.addEventListener('keydown',e=>{if(e.key==='Escape'&&modal.classList.contains('is-open'))close()});
  })();
