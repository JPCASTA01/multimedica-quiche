
                (function () {
                    const dlg = document.getElementById('dlgDelete');
                    const dlgAdmin = document.getElementById('dlgAdminOnly');
                    const dlgPaciente = document.getElementById('dlgPaciente');
                    const btnConfirm = document.getElementById('dlgConfirm');
                    let currentFormId = null;

                    document.addEventListener('click', function (ev) {
                        const btn = ev.target.closest('button[data-form-id]');
                        if (!btn) return;

                        ev.preventDefault();
                        currentFormId = btn.getAttribute('data-form-id');
                        dlgPaciente.textContent = btn.getAttribute('data-paciente') || 'este paciente';
                        dlg.showModal();
                    });

                    document.querySelectorAll('.js-admin-only-delete').forEach(btn => {
                        btn.addEventListener('click', function(ev){
                            ev.preventDefault();
                            if (dlgAdmin) dlgAdmin.showModal();
                        });
                    });

                    btnConfirm.addEventListener('click', function (ev) {
                        if (!currentFormId) return;
                        ev.preventDefault();
                        dlg.close();
                        const form = document.getElementById(currentFormId);
                        if (form) form.submit();
                        currentFormId = null;
                    });

                    dlg.addEventListener('close', function () { currentFormId = null; });

                    const inputPaciente = document.getElementById('qPaciente');
                    const inputDx = document.getElementById('qDx');
                    const btnBuscar = document.getElementById('btnBuscar');
                    const btnLimpiar = document.getElementById('btnLimpiar');

                    const rows = Array.from(document.querySelectorAll('.cir-row'));
                    const emptyClient = document.getElementById('emptyClient');
                    const emptyServer = document.getElementById('rowEmptyServer');

                    const filters = {
                        cirugia: new Set(),
                        cirujano: new Set(),
                        primer: new Set(),
                        segundo: new Set(),
                        anestesia: new Set(),
                        enfermeria: new Set()
                    };

                    function normalize(v){
                        return (v || '').toString().trim();
                    }

                    function getRowVal(tr, key){
                        switch (key) {
                            case 'cirugia': return normalize(tr.getAttribute('data-cirugia'));
                            case 'cirujano': return normalize(tr.getAttribute('data-cirujano'));
                            case 'primer': return normalize(tr.getAttribute('data-primer'));
                            case 'segundo': return normalize(tr.getAttribute('data-segundo'));
                            case 'anestesia': return normalize(tr.getAttribute('data-anestesia'));
                            case 'enfermeria': return normalize(tr.getAttribute('data-enfermeria'));
                            default: return '';
                        }
                    }

                    function rowMatchesFilters(tr){
                        for (const key of Object.keys(filters)) {
                            const set = filters[key];
                            if (!set || set.size === 0) continue;
                            const v = getRowVal(tr, key);
                            if (v === '' || v === '-') return false;
                            if (!set.has(v)) return false;
                        }
                        return true;
                    }

                    function applyFilter(){
                        const qP = (inputPaciente.value || '').trim().toLowerCase();
                        const qDx = (inputDx.value || '').trim().toLowerCase();

                        let visible = 0;
                        if (rows.length === 0) return;

                        rows.forEach(tr => {
                            const hayPaciente = (tr.getAttribute('data-paciente') || '');
                            const hayDx = (tr.getAttribute('data-dx') || '');

                            const okPaciente = (qP === '' || hayPaciente.includes(qP));
                            const okDx = (qDx === '' || hayDx.includes(qDx));
                            const okCols = rowMatchesFilters(tr);

                            const match = okPaciente && okDx && okCols;
                            tr.style.display = match ? '' : 'none';
                            if (match) visible++;
                        });

                        if (emptyServer) emptyServer.style.display = 'none';
                        emptyClient.style.display = (visible === 0) ? '' : 'none';
                    }

                    inputPaciente && inputPaciente.addEventListener('input', applyFilter);
                    inputDx && inputDx.addEventListener('input', applyFilter);
                    btnBuscar && btnBuscar.addEventListener('click', applyFilter);

                    btnLimpiar && btnLimpiar.addEventListener('click', function(){
                        inputPaciente.value = '';
                        inputDx.value = '';
                        Object.keys(filters).forEach(k => filters[k].clear());
                        applyFilter();
                    });

                    const btnExport = document.getElementById('btnExportExcel');
                    btnExport && btnExport.addEventListener('click', function(ev){
                        ev.preventDefault();
                        const p = encodeURIComponent((inputPaciente.value || '').trim());
                        const dx = encodeURIComponent((inputDx.value || '').trim());
                        const url = '/cirugias/export.xlsx?paciente=' + p + '&dx=' + dx;
                        window.location.href = url;
                    });

                    const cf = document.getElementById('colFilter');
                    const cfTitle = document.getElementById('cfTitle');
                    const cfClose = document.getElementById('cfClose');
                    const cfSearch = document.getElementById('cfSearch');
                    const cfList = document.getElementById('cfList');
                    const cfClear = document.getElementById('cfClear');
                    const cfOk = document.getElementById('cfOk');

                    let activeKey = null;

                    function titleForKey(key){
                        switch (key) {
                            case 'cirugia': return 'Filtrar Cirugía';
                            case 'cirujano': return 'Filtrar Cirujano';
                            case 'primer': return 'Filtrar 1er';
                            case 'segundo': return 'Filtrar 2do';
                            case 'anestesia': return 'Filtrar Anestesia';
                            case 'enfermeria': return 'Filtrar Enfermería';
                            default: return 'Filtro';
                        }
                    }

                    function uniqueValuesForKey(key){
                        const set = new Set();
                        rows.forEach(tr => {
                            const v = getRowVal(tr, key);
                            if (!v || v === '-') return;
                            set.add(v);
                        });
                        return Array.from(set).sort((a,b) => a.localeCompare(b, 'es', { sensitivity: 'base' }));
                    }

                    function renderList(key){
                        const all = uniqueValuesForKey(key);
                        const q = (cfSearch.value || '').trim().toLowerCase();

                        cfList.innerHTML = '';
                        const selected = filters[key];
                        const filtered = all.filter(v => q === '' || v.toLowerCase().includes(q));

                        filtered.forEach(v => {
                            const id = 'cf_' + key + '_' + btoa(unescape(encodeURIComponent(v))).replace(/=+$/,'');
                            const checked = selected.has(v);

                            const row = document.createElement('label');
                            row.className = 'col-filter-item';
                            row.setAttribute('for', id);

                            const cb = document.createElement('input');
                            cb.type = 'checkbox';
                            cb.id = id;
                            cb.checked = checked;

                            const txt = document.createElement('span');
                            txt.textContent = v;

                            cb.addEventListener('change', (e) => {
                                if (e.target.checked) selected.add(v);
                                else selected.delete(v);
                                applyFilter();
                            });

                            row.appendChild(cb);
                            row.appendChild(txt);
                            cfList.appendChild(row);
                        });

                        if (cfList.children.length === 0) {
                            const empty = document.createElement('div');
                            empty.style.padding = '10px';
                            empty.style.opacity = '.7';
                            empty.textContent = 'Sin resultados';
                            cfList.appendChild(empty);
                        }
                    }

                    function openFilterAt(thEl, key){
                        activeKey = key;
                        cfTitle.textContent = titleForKey(key);
                        cfSearch.value = '';
                        renderList(key);

                        const thRect = thEl.getBoundingClientRect();
                        let left = thRect.left;
                        let top = thRect.bottom + 8;

                        cf.style.display = 'block';

                        const vw = window.innerWidth;
                        const vh = window.innerHeight;
                        const cfRect = cf.getBoundingClientRect();

                        if (left + cfRect.width > vw - 10) {
                            left = Math.max(10, vw - cfRect.width - 10);
                        }
                        if (left < 10) left = 10;

                        const spaceBelow = vh - top - 10;
                        if (spaceBelow < cfRect.height) {
                            top = thRect.top - cfRect.height - 8;
                            if (top < 10) top = 10;
                        }

                        cf.style.left = left + 'px';
                        cf.style.top = top + 'px';

                        setTimeout(() => cfSearch.focus(), 0);
                    }

                    function closeFilter(){
                        cf.style.display = 'none';
                        activeKey = null;
                    }

                    document.querySelectorAll('.th-filter').forEach(th => {
                        th.addEventListener('click', function(){
                            const key = th.getAttribute('data-filter-key');
                            if (!key) return;

                            if (cf.style.display === 'block' && activeKey === key) {
                                closeFilter();
                                return;
                            }
                            openFilterAt(th, key);
                        });
                    });

                    cfClose.addEventListener('click', closeFilter);

                    cfSearch.addEventListener('input', function(){
                        if (!activeKey) return;
                        renderList(activeKey);
                    });

                    cfClear.addEventListener('click', function(){
                        if (!activeKey) return;
                        filters[activeKey].clear();
                        renderList(activeKey);
                        applyFilter();
                    });

                    cfOk.addEventListener('click', closeFilter);

                    document.addEventListener('mousedown', function(ev){
                        if (cf.style.display !== 'block') return;
                        if (cf.contains(ev.target)) return;
                        const th = ev.target.closest('.th-filter');
                        if (th) return;
                        closeFilter();
                    });

                    applyFilter();
                })();
                window.addEventListener('scroll', function(){
                    const cf = document.getElementById('colFilter');
                    if (cf && cf.style.display === 'block') cf.style.display = 'none';
                }, true);
            