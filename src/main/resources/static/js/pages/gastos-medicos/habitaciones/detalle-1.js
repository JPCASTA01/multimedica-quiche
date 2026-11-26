const mdConfig_gastos_medicos_habitaciones_detalle_1 = JSON.parse(document.getElementById('md-config-gastos-medicos-habitaciones-detalle-1').textContent);

        (function () {
            function cuandoVisible(element, cargar) {
                if (!element) return;
                if (!('IntersectionObserver' in window)) { cargar(); return; }
                const observer = new IntersectionObserver(entries => {
                    if (entries.some(entry => entry.isIntersecting)) {
                        observer.disconnect();
                        cargar();
                    }
                });
                observer.observe(element);
            }

            document.querySelectorAll('form[data-keep-hash]').forEach(f => {
                f.addEventListener('submit', () => {
                    try { sessionStorage.setItem('gm_last_hash', f.getAttribute('data-keep-hash')); } catch (e) {}
                });
            });

            function restoreHash() {
                try {
                    const last = sessionStorage.getItem('gm_last_hash');
                    if (last) {
                        sessionStorage.removeItem('gm_last_hash');
                        if (window.location.hash !== last) window.location.hash = last;
                    }
                } catch (e) {}
            }

            function setActiveTab(hashValue) {
                const hash = (typeof hashValue === 'string' && hashValue.startsWith('#'))
                    ? hashValue
                    : (window.location.hash || '#paciente');
                document.querySelectorAll('.gm-tabs a').forEach(a => {
                    if (a.getAttribute('href') === hash) a.classList.add('gm-active');
                    else a.classList.remove('gm-active');
                });
            }

            function setupStickyMetrics() {
                const topbar = document.querySelector('.topbar');
                const topbarBottom = topbar ? topbar.getBoundingClientRect().bottom : 90;
                const scrollMargin = Math.max(110, Math.ceil(topbarBottom + 18));
                document.documentElement.style.setProperty('--gm-scroll-margin', scrollMargin + 'px');
            }

            function setupStickyHeadBehavior() {
                const sticky = document.querySelector('.gm-sticky-head');
                if (sticky) sticky.classList.remove('is-fixed');
                const placeholder = document.querySelector('.gm-sticky-placeholder');
                if (placeholder) placeholder.remove();
            }

            function syncActiveTabByScroll() {
                const links = Array.from(document.querySelectorAll('.gm-tabs a'));
                if (!links.length) return;
                const hashes = links.map(a => a.getAttribute('href')).filter(h => h && h.startsWith('#'));
                const sections = hashes.map(h => document.querySelector(h)).filter(Boolean);
                if (!sections.length) return;

                const topbar = document.querySelector('.topbar');
                const topbarBottom = topbar ? topbar.getBoundingClientRect().bottom : 90;
                const marker = window.scrollY + Math.ceil(topbarBottom + 24);
                let activeHash = hashes[0];
                sections.forEach((section, idx) => {
                    if (section.offsetTop <= marker) {
                        activeHash = hashes[idx];
                    }
                });

                setActiveTab(activeHash);
            }

            function setupQuickNav() {
                const anchors = document.querySelectorAll('.gm-tabs a');
                anchors.forEach((a) => {
                    a.addEventListener('click', (ev) => {
                        const hash = a.getAttribute('href');
                        if (!hash || !hash.startsWith('#')) return;
                        const target = document.querySelector(hash);
                        if (!target) return;
                        setActiveTab(hash);
                        window.requestAnimationFrame(() => {
                            syncActiveTabByScroll();
                        });
                    });
                });
                window.addEventListener('scroll', syncActiveTabByScroll, { passive: true });
                window.addEventListener('hashchange', syncActiveTabByScroll);
                window.addEventListener('resize', () => {
                    setupStickyMetrics();
                    syncActiveTabByScroll();
                });
                syncActiveTabByScroll();
            }

            function parseMoneyText(s) {
                try {
                    const x = String(s || '0').replace(/,/g, '');
                    const n = Number(x);
                    return isNaN(n) ? 0 : n;
                } catch (e) {
                    return 0;
                }
            }

            function calcTotales() {
                const totalIntTxt = document.getElementById('gmTotalIntervencionTxt');
                const totalIntTxt2 = document.getElementById('gmTotalIntervencionTxt2');

                const farmaciaGlobalVal = parseMoneyText(String(mdConfig_gastos_medicos_habitaciones_detalle_1.v0 ?? ''));
                const farmaciaPublicoVal = parseMoneyText(String(mdConfig_gastos_medicos_habitaciones_detalle_1.v1 ?? ''));
                const honorariosVal = parseMoneyText(String(mdConfig_gastos_medicos_habitaciones_detalle_1.v2 ?? ''));
                const insumosVal = parseMoneyText(String(mdConfig_gastos_medicos_habitaciones_detalle_1.v3 ?? ''));
                const laboratoriosVal = parseMoneyText(String(mdConfig_gastos_medicos_habitaciones_detalle_1.v4 ?? ''));
                const pagadoVal = parseMoneyText(String(mdConfig_gastos_medicos_habitaciones_detalle_1.v5 ?? ''));

                const totalInterv = farmaciaGlobalVal + farmaciaPublicoVal + insumosVal + laboratoriosVal + honorariosVal;

                if (totalIntTxt) totalIntTxt.textContent = 'Q. ' + fmt2(totalInterv);
                if (totalIntTxt2) totalIntTxt2.textContent = 'Q. ' + fmt2(totalInterv);

                const pagadoTxt = document.getElementById('gmTotalPagadoTxt');
                const balLabel = document.getElementById('gmBalanceLabel');
                const balTxt = document.getElementById('gmBalanceTxt');

                if (pagadoTxt) pagadoTxt.textContent = 'Q. ' + fmt2(pagadoVal);

                const diff = totalInterv - pagadoVal;
                if (diff >= 0) {
                    if (balLabel) balLabel.textContent = 'Pendiente:';
                    if (balTxt) {
                        balTxt.textContent = 'Q. ' + fmt2(diff);
                        balTxt.style.color = '#b91c1c';
                        balTxt.style.fontWeight = '900';
                    }
                } else {
                    if (balLabel) balLabel.textContent = 'A favor:';
                    if (balTxt) {
                        balTxt.textContent = 'Q. ' + fmt2(Math.abs(diff));
                        balTxt.style.color = '#064e3b';
                        balTxt.style.fontWeight = '900';
                    }
                }

                window.__gmTotalInterv = totalInterv;
                window.__gmPagado = pagadoVal;
            }


                function fmt2(v) {
                const n = Number(v || 0);
                return n.toLocaleString('es-GT', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
            }

                const INSUMOS_VISIBLE_LIMIT = 15;
                const FARMACIA_VISIBLE_LIMIT = 15;

                function renderSelectableList(scrollEl, items, fieldName, emptyText, maxItems = 5) {
                if (!scrollEl) return;
                scrollEl.innerHTML = '';

                if (!items || items.length === 0) {
                scrollEl.innerHTML = '<div class="gm-muted" style="padding:12px;">' + emptyText + '</div>';
                return;
            }

                items.slice(0, maxItems).forEach(it => {
                const row = document.createElement('div');
                row.className = 'gm-insumo-row';

                row.innerHTML = `
                <div class="gm-insumo-check">
                    <input type="checkbox" name="${fieldName}" value="${it.id}"/>
                </div>
                <div class="gm-insumo-main">
                    <div class="gm-insumo-name">${it.nombre || ''}</div>
                    <div class="gm-insumo-meta">${it.presentacion || it.descripcion || ''}</div>
                </div>
                <div class="gm-insumo-price">Q. ${fmt2(it.precio)}</div>
            `;

                scrollEl.appendChild(row);
            });
            }

                async function fetchJsonSafe(url, signal) {
                const resp = await fetch(url, { headers: { 'Accept': 'application/json' }, signal });
                if (!resp.ok) throw new Error("HTTP " + resp.status);
                const ct = (resp.headers.get('content-type') || '').toLowerCase();
                if (!ct.includes('application/json')) throw new Error('Respuesta inesperada');
                const data = await resp.json();
                return Array.isArray(data) ? data : [];
            }

                function normalizeInsumos(data) {
                return (data || []).map(it => ({
                id: it.id,
                nombre: it.titulo || it.nombre || '',
                presentacion: it.descripcion || '',
                descripcion: it.descripcion || '',
                precio: Number(it.costo || it.precioVenta || 0)
            }));
            }

                function normalizeLaboratorios(data) {
                return (data || []).map(it => ({
                id: it.id,
                nombre: it.nombre || '',
                presentacion: it.descripcion || '',
                descripcion: it.descripcion || '',
                precio: Number(it.precioVenta || it.costo || 0)
            }));
            }

            async function preloadTop(fetcher, normalizer, limit = 10, signal) {
                const raw = await fetcher('', signal);
                return normalizer(raw).slice(0, limit);
            }

                // ==============================
                // INSUMOS
                // ==============================
                const insumoInput = document.getElementById('gmInsumoBuscar');
                const insumoScroll = document.getElementById('gmInsumosScroll');
                let insumoTimer = null;
                let insumoAbortController = null;
                let insumoLastQuery = null;

                async function fetchInsumosRaw(q, signal) {
                return await fetchJsonSafe('/api/insumos?q=' + encodeURIComponent(q || '') + '&limit=15', signal);
            }

                async function loadInsumos(q) {
                if (!insumoScroll) return;
                const query = String(q || '').trim();
                if (query === insumoLastQuery) return;
                insumoLastQuery = query;
                if (insumoAbortController) insumoAbortController.abort();
                insumoAbortController = new AbortController();
                const signal = insumoAbortController.signal;
                insumoScroll.innerHTML = '<div class="gm-muted" style="padding:12px;">Cargando insumos...</div>';

                try {
                let items;

                if (!query) {
                items = await preloadTop(fetchInsumosRaw, normalizeInsumos, INSUMOS_VISIBLE_LIMIT, signal);
            } else {
                items = normalizeInsumos(await fetchInsumosRaw(query, signal));
            }

                if (signal.aborted) return;
                renderSelectableList(insumoScroll, items, 'insumoIds', 'No se encontraron insumos.', INSUMOS_VISIBLE_LIMIT);
            } catch (e) {
                if (signal.aborted || (e && e.name === 'AbortError')) return;
                insumoLastQuery = null;
                insumoScroll.innerHTML = '<div class="gm-muted" style="padding:12px;">Error consultando insumos.</div>';
            }
            }

                if (insumoInput && insumoScroll) {
                insumoInput.addEventListener('input', () => {
                if (insumoTimer) clearTimeout(insumoTimer);
                insumoTimer = setTimeout(() => loadInsumos((insumoInput.value || '').trim()), 500);
            });

                insumoInput.addEventListener('focus', () => {
                if (!(insumoInput.value || '').trim()) {
                loadInsumos('');
            }
            });
            }

                // ==============================
                // LABORATORIOS
                // ==============================
                const labInput = document.getElementById('gmLaboratorioBuscar');
                const labScroll = document.getElementById('gmLaboratoriosScroll');
                let labTimer = null;
                let labAbortController = null;
                let labLastQuery = null;

                async function fetchLaboratoriosRaw(q, signal) {
                return await fetchJsonSafe('/api/laboratorios?q=' + encodeURIComponent(q || '') + '&limit=10', signal);
            }

                async function loadLaboratorios(q) {
                if (!labScroll) return;
                const query = String(q || '').trim();
                if (query === labLastQuery) return;
                labLastQuery = query;
                if (labAbortController) labAbortController.abort();
                labAbortController = new AbortController();
                const signal = labAbortController.signal;
                labScroll.innerHTML = '<div class="gm-muted" style="padding:12px;">Cargando laboratorios...</div>';

                try {
                let items;

                if (!query) {
                items = await preloadTop(fetchLaboratoriosRaw, normalizeLaboratorios, 10, signal);
            } else {
                items = normalizeLaboratorios(await fetchLaboratoriosRaw(query, signal));
            }

                if (signal.aborted) return;
                renderSelectableList(labScroll, items, 'laboratorioIds', 'No se encontraron laboratorios.', 10);
            } catch (e) {
                if (signal.aborted || (e && e.name === 'AbortError')) return;
                labLastQuery = null;
                labScroll.innerHTML = '<div class="gm-muted" style="padding:12px;">Error consultando laboratorios.</div>';
            }
            }

                if (labInput && labScroll) {
                labInput.addEventListener('input', () => {
                if (labTimer) clearTimeout(labTimer);
                labTimer = setTimeout(() => loadLaboratorios((labInput.value || '').trim()), 500);
            });

                labInput.addEventListener('focus', () => {
                if (!(labInput.value || '').trim()) {
                loadLaboratorios('');
            }
            });
            }

            // ==============================
            // FARMACIA GLOBAL / FARMACIA AL PUBLICO
            // ==============================
            const INVENTARIO_CONFIG = {
                INTERNA: {
                    label: 'Farmacia General',
                    fetcher: async (q, signal) => {
                        const resp = await fetch('/api/farmacia-interna/medicamentos?q=' + encodeURIComponent(q || '') + '&limit=15', {
                            headers: { 'Accept': 'application/json' }, signal
                        });
                        if (!resp.ok) return [];
                        const data = await resp.json();
                        return (Array.isArray(data) ? data : []).map(it => ({
                            id: it.id,
                            nombre: it.nombre || '',
                            presentacion: it.presentacion || '',
                            stockActual: Number(it.stockActual || 0),
                            precioVenta: Number(it.precioVenta || 0),
                            origen: 'INTERNA'
                        }));
                    }
                },
                ENFERMERIA: {
                    label: 'Enfermería',
                    fetcher: async (q, signal) => {
                        const resp = await fetch('/api/enfermeria/inventario?q=' + encodeURIComponent(q || '') + '&limit=15', {
                            headers: { 'Accept': 'application/json' }, signal
                        });
                        if (!resp.ok) return [];
                        const data = await resp.json();
                        const qq = String(q || '').trim().toLowerCase();

                        return (Array.isArray(data) ? data : [])
                            .map(it => ({
                                id: it.medicamentoId,
                                nombre: it.nombre || '',
                                presentacion: it.presentacion || '',
                                stockActual: Number(it.stockActual || 0),
                                precioVenta: Number(it.precioVenta || 0),
                                origen: 'ENFERMERIA'
                            }))
                            .filter(it => {
                                if (it.stockActual <= 0) return false;
                                if (!qq) return true;
                                return it.nombre.toLowerCase().includes(qq) || it.presentacion.toLowerCase().includes(qq);
                            });
                    }
                },
                EXTERNA: {
                    label: 'Farmacia al público',
                    fetcher: async (q, signal) => {
                        const resp = await fetch('/api/emergencia/farmacia-externa/buscar?q=' + encodeURIComponent(q || '') + '&limit=15', {
                            headers: { 'Accept': 'application/json' }, signal
                        });
                        if (!resp.ok) return [];
                        const data = await resp.json();
                        return (Array.isArray(data) ? data : []).map(it => ({
                            id: it.id,
                            nombre: it.nombre || '',
                            presentacion: it.presentacion || '',
                            stockActual: Number(it.stockActual || 0),
                            precioVenta: Number(it.precioVenta || 0),
                            origen: 'EXTERNA'
                        }));
                    }
                },
                SALA_OPERACIONES: {
                    label: 'Sala de operaciones',
                    fetcher: async (q, signal) => {
                        const resp = await fetch('/api/inventario-sala-operaciones?q=' + encodeURIComponent(q || '') + '&limit=15', {
                            headers: { 'Accept': 'application/json' }, signal
                        });
                        if (!resp.ok) return [];
                        const data = await resp.json();
                        return (Array.isArray(data) ? data : []).map(it => ({
                            id: it.id,
                            nombre: it.nombre || '',
                            presentacion: it.presentacion || '',
                            stockActual: Number(it.stockActual || 0),
                            precioVenta: Number(it.precioVenta || it.costo || 0),
                            origen: 'SALA_OPERACIONES'
                        }));
                    }
                },
                USO_PACIENTE_INTERNO: {
                    label: 'Uso de Paciente Interno',
                    fetcher: async (q, signal) => fetchInventarioFisicoHijo('/api/inventario-uso-paciente-interno', 'USO_PACIENTE_INTERNO', q, signal)
                },
                CARRITO_ROJO: {
                    label: 'Carrito Rojo',
                    fetcher: async (q, signal) => fetchInventarioFisicoHijo('/api/inventario-carrito-rojo', 'CARRITO_ROJO', q, signal)
                }
            };

            async function fetchInventarioFisicoHijo(endpoint, origen, q, signal) {
                const resp = await fetch(endpoint + '?q=' + encodeURIComponent(q || '') + '&limit=15', {
                    headers: { 'Accept': 'application/json' }, signal
                });
                if (!resp.ok) return [];
                const data = await resp.json();
                return (Array.isArray(data) ? data : []).map(it => ({
                    id: it.id,
                    nombre: it.nombre || '',
                    presentacion: it.presentacion || '',
                    stockActual: Number(it.stockActual || 0),
                    precioVenta: Number(it.precioVenta || 0),
                    origen
                }));
            }

            function setupFarmaciaPicker(opts) {
                const input = document.getElementById(opts.inputId);
                const scroll = document.getElementById(opts.scrollId);
                const select = opts.selectId ? document.getElementById(opts.selectId) : null;
                const hiddenId = document.getElementById(opts.hiddenIdId);
                const hiddenOrigen = document.getElementById(opts.hiddenOrigenId);
                const txtDisp = document.getElementById(opts.disponibleId);
                const qtyInput = document.getElementById(opts.cantidadId);
                const form = document.getElementById(opts.formId);
                if (!input || !scroll || !hiddenId || !hiddenOrigen || !txtDisp || !qtyInput || !form) return;

                let timer = null;
                let selectedId = null;
                let cacheItems = [];
                let activeSearchController = null;
                const searchCache = new Map();

                const empty = (msg) => {
                    scroll.innerHTML = '<div class="gm-muted" style="padding:12px;">' + msg + '</div>';
                };

                const currentOrigen = () => {
                    if (select) return (select.value || opts.defaultOrigen || 'INTERNA').toUpperCase();
                    return (opts.fixedOrigen || 'EXTERNA').toUpperCase();
                };

                const clearSelection = (resetQty = false) => {
                    selectedId = null;
                    hiddenId.value = '';
                    hiddenOrigen.value = currentOrigen();
                    txtDisp.value = '0';
                    if (resetQty) qtyInput.value = '1';
                };

                const render = (items, isTop = false) => {
                    scroll.innerHTML = '';
                    if (!items || items.length === 0) {
                        empty('No se encontraron resultados.');
                        return;
                    }

                    const visible = items.slice(0, FARMACIA_VISIBLE_LIMIT);
                    visible.forEach((it) => {
                        const btn = document.createElement('button');
                        btn.type = 'button';
                        btn.className = 'gm-farma-row' + ((selectedId && String(selectedId) === String(it.id)) ? ' is-selected' : '');

                        const nombre = it.nombre || 'Item';
                        const pres = it.presentacion || '';
                        const stock = it.stockActual == null ? 0 : it.stockActual;
                        const precio = it.precioVenta == null ? 0 : it.precioVenta;
                        const origenLabel = INVENTARIO_CONFIG[it.origen]?.label || it.origen || '';

                        const info = document.createElement('div');
                        const nombreEl = document.createElement('div');
                        nombreEl.className = 'gm-farma-name';
                        nombreEl.textContent = nombre;
                        const presEl = document.createElement('div');
                        presEl.className = 'gm-farma-sub';
                        presEl.textContent = pres;
                        info.append(nombreEl, presEl);

                        const metaEl = document.createElement('div');
                        metaEl.className = 'gm-farma-meta';
                        metaEl.textContent = `${origenLabel} · Stock: ${stock} · Q. ${Number(precio || 0).toFixed(2)}`;
                        btn.replaceChildren(info, metaEl);

                        btn.addEventListener('click', () => {
                            selectedId = (it.id != null ? String(it.id) : null);
                            hiddenId.value = selectedId || '';
                            hiddenOrigen.value = it.origen || currentOrigen();
                            txtDisp.value = String(it.stockActual == null ? 0 : it.stockActual);
                            render(items, isTop);
                        });

                        scroll.appendChild(btn);
                    });
                };

                const search = async (query, isTop) => {
                    const origen = currentOrigen();
                    const config = INVENTARIO_CONFIG[origen];
                    if (!config) {
                        empty('Inventario no configurado.');
                        return;
                    }

                    const normalizedQuery = String(query || '').trim().toLowerCase();
                    const cacheKey = origen + '|' + normalizedQuery;
                    if (searchCache.has(cacheKey)) {
                        cacheItems = searchCache.get(cacheKey);
                        render(cacheItems, isTop);
                        return;
                    }

                    if (activeSearchController) activeSearchController.abort();
                    activeSearchController = new AbortController();
                    const controller = activeSearchController;
                    empty(isTop ? 'Cargando items...' : 'Buscando...');
                    const timeoutId = window.setTimeout(() => controller.abort(), 10000);
                    try {
                        const items = await config.fetcher(normalizedQuery, controller.signal);
                        cacheItems = (items || []).filter(it => Number(it.stockActual || 0) > 0);
                        searchCache.set(cacheKey, cacheItems);
                        render(cacheItems, isTop);
                    } catch (error) {
                        if (error && error.name === 'AbortError') return;
                        console.error('Error cargando items de farmacia GM:', origen, error);
                        cacheItems = [];
                        empty('No se pudieron cargar los items.');
                    } finally {
                        window.clearTimeout(timeoutId);
                        if (activeSearchController === controller) activeSearchController = null;
                    }
                };

                if (select) {
                    try {
                        const saved = sessionStorage.getItem(opts.storageKey);
                        if (saved && opts.allowedOrigens.includes(saved)) {
                            select.value = saved;
                        }
                    } catch (e) {}
                }

                clearSelection(true);
                cuandoVisible(input, () => {
                    search('', true).catch(() => empty('No se pudieron cargar los items.'));
                });

                if (select) {
                    select.addEventListener('change', () => {
                        const origen = currentOrigen();
                        if (!opts.allowedOrigens.includes(origen)) {
                            select.value = opts.defaultOrigen;
                        }
                        try { sessionStorage.setItem(opts.storageKey, currentOrigen()); } catch (e) {}
                        input.value = '';
                        clearSelection(true);
                        search('', true).catch(() => empty('No se pudieron cargar los items.'));
                    });
                }

                input.addEventListener('focus', () => {
                    const q = (input.value || '').trim();
                    if (!q) search('', true).catch(() => empty('No se pudieron cargar los items.'));
                });

                input.addEventListener('input', () => {
                    const q = (input.value || '').trim();
                    clearSelection(false);
                    if (timer) clearTimeout(timer);
                    if (activeSearchController) activeSearchController.abort();
                    timer = setTimeout(() => {
                        if (!q) {
                            search('', true).catch(() => empty('No se pudieron cargar los items.'));
                            return;
                        }
                        search(q, false).catch(() => empty('Error consultando farmacia.'));
                    }, 500);
                });

                form.addEventListener('submit', (e) => {
                    const disp = parseInt((txtDisp.value || '0'), 10) || 0;
                    const qty = parseInt((qtyInput.value || '0'), 10) || 0;

                    if (!hiddenId.value) {
                        e.preventDefault();
                        alert('Selecciona un item antes de agregar.');
                        return;
                    }
                    if (qty <= 0) {
                        e.preventDefault();
                        alert('La cantidad debe ser mayor a 0.');
                        return;
                    }
                    if (qty > disp) {
                        e.preventDefault();
                        alert('La cantidad excede el stock disponible.');
                        return;
                    }

                    try {
                        if (select) sessionStorage.setItem(opts.storageKey, currentOrigen());
                    } catch (e) {}
                });
            }

            function setupFarmaciaSearch() {
                setupFarmaciaPicker({
                    inputId: 'gmBuscarInput',
                    scrollId: 'gmFarmaScroll',
                    selectId: 'gmInventarioSelect',
                    hiddenIdId: 'gmMedicamentoId',
                    hiddenOrigenId: 'gmInventarioOrigen',
                    disponibleId: 'gmDisponible',
                    cantidadId: 'gmCantidad',
                    formId: 'gmFarmaciaForm',
                    storageKey: 'gm_farmacia_origen_gm',
                    defaultOrigen: document.getElementById('gmInventarioSelect')?.value || 'ENFERMERIA',
                    allowedOrigens: Array.from(document.getElementById('gmInventarioSelect')?.options || []).map(option => option.value)
                });

                setupFarmaciaPicker({
                    inputId: 'gmBuscarInputPublico',
                    scrollId: 'gmFarmaScrollPublico',
                    hiddenIdId: 'gmMedicamentoIdPublico',
                    hiddenOrigenId: 'gmInventarioOrigenPublico',
                    disponibleId: 'gmDisponiblePublico',
                    cantidadId: 'gmCantidadPublico',
                    formId: 'gmFarmaciaPublicoForm',
                    fixedOrigen: 'EXTERNA',
                    storageKey: 'gm_farmacia_publico_gm',
                    allowedOrigens: ['EXTERNA']
                });
            }

            // ==============================
            // Modales
            // ==============================
            function openModal(m) { if (m) m.classList.add('is-open'); }
            function closeModal(m) { if (m) m.classList.remove('is-open'); }

            function setupModals() {
                const modalDel = document.getElementById('gmModalEliminarHabitacion');
                const modalSoloAdmin = document.getElementById('gmModalSoloAdmin');
                const btnDel = document.getElementById('btnEliminarHabitacion');
                const btnDelOk = document.getElementById('gmConfirmEliminarHabitacion');
                const submitDel = document.getElementById('submitEliminarHabitacion');

                if (btnDel) {
                    btnDel.addEventListener('click', () => {
                        const canClean = String(btnDel.getAttribute('data-can-clean') || '0') === '1';
                        if (!canClean) {
                            openModal(modalSoloAdmin);
                            return;
                        }
                        openModal(modalDel);
                    });
                }
                if (btnDelOk && submitDel) {
                    btnDelOk.addEventListener('click', () => {
                        const form = submitDel.form;
                        if (form && typeof form.requestSubmit === 'function') {
                            form.requestSubmit(submitDel);
                            return;
                        }
                        if (form) {
                            form.submit();
                        }
                    });
                }

                const modalFin = document.getElementById('gmModalFinalizar');
                const modalEgresoRequerido = document.getElementById('gmModalEgresoRequerido');
                const btnFin = document.getElementById('btnFinalizar');
                const btnFinOk = document.getElementById('gmConfirmFinalizar');
                const submitFin = document.getElementById('submitFinalizar');
                const egresoCanonico = document.getElementById('gmFechaHoraEgreso');
                const fechaEgreso = document.getElementById('gmFechaEgresoSolo');
                const horaEgreso = document.getElementById('gmHoraEgresoSolo');

                const hasEgresoCompleto = () => {
                    const canonico = String(egresoCanonico?.value || '').trim();
                    if (canonico) return true;
                    const fecha = String(fechaEgreso?.value || '').trim();
                    const hora = String(horaEgreso?.value || '').trim();
                    return !!fecha && !!hora;
                };

                if (btnFin && modalFin) {
                    btnFin.addEventListener('click', () => {
                        if (!hasEgresoCompleto()) {
                            openModal(modalEgresoRequerido);
                            return;
                        }
                        openModal(modalFin);
                    });
                }
                if (btnFinOk && submitFin) {
                    btnFinOk.addEventListener('click', () => {
                        if (!hasEgresoCompleto()) {
                            openModal(modalEgresoRequerido);
                            return;
                        }
                        submitFin.click();
                    });
                }
                if (submitFin && submitFin.form) {
                    submitFin.form.addEventListener('submit', (ev) => {
                        if (hasEgresoCompleto()) return;
                        ev.preventDefault();
                        ev.stopImmediatePropagation();
                        openModal(modalEgresoRequerido);
                    }, true);
                }

                const modalPago = document.getElementById('gmModalPagoParcial');
                const btnPago = document.getElementById('btnPagoParcial');
                const btnPagoOk = document.getElementById('gmConfirmPagoParcial');
                const submitPago = document.getElementById('submitPagoParcial');
                const montoInput = document.getElementById('gmPagoMontoInput');
                const montoHidden = document.getElementById('gmPagoParcialMonto');

                function paintPagoPreview() {
                    const total = Number(window.__gmTotalInterv || 0);
                    const pagadoAntes = Number(window.__gmPagado || 0);
                    const monto = Number((montoInput && montoInput.value) ? montoInput.value : 0) || 0;
                    const pagadoDespues = pagadoAntes + Math.max(0, monto);
                    const diff = total - pagadoDespues;

                    const t1 = document.getElementById('gmPagoTotalTxt');
                    const t2 = document.getElementById('gmPagoPagadoAntesTxt');
                    const t3 = document.getElementById('gmPagoPagadoDespuesTxt');
                    const lab = document.getElementById('gmPagoBalanceLabel');
                    const val = document.getElementById('gmPagoBalanceTxt');

                    if (t1) t1.textContent = 'Q. ' + fmt2(total);
                    if (t2) t2.textContent = 'Q. ' + fmt2(pagadoAntes);
                    if (t3) t3.textContent = 'Q. ' + fmt2(pagadoDespues);

                    if (diff >= 0) {
                        if (lab) lab.textContent = 'Pendiente:';
                        if (val) { val.textContent = 'Q. ' + fmt2(diff); val.style.color = '#b91c1c'; val.style.fontWeight = '900'; }
                    } else {
                        if (lab) lab.textContent = 'A favor:';
                        if (val) { val.textContent = 'Q. ' + fmt2(Math.abs(diff)); val.style.color = '#064e3b'; val.style.fontWeight = '900'; }
                    }
                }

                if (btnPago && modalPago) {
                    btnPago.addEventListener('click', () => {
                        if (montoInput) montoInput.value = '0.00';
                        paintPagoPreview();
                        openModal(modalPago);
                        setTimeout(() => { try { montoInput && montoInput.focus(); } catch(e){} }, 50);
                    });
                }

                if (montoInput) montoInput.addEventListener('input', paintPagoPreview);

                if (btnPagoOk && submitPago) {
                    btnPagoOk.addEventListener('click', () => {
                        const monto = Number((montoInput && montoInput.value) ? montoInput.value : 0) || 0;
                        if (monto <= 0) {
                            alert('El monto debe ser mayor a 0.');
                            montoInput && montoInput.focus();
                            return;
                        }
                        if (montoHidden) montoHidden.value = monto.toFixed(2);
                        submitPago.click();
                    });
                }

                document.querySelectorAll('[data-close]').forEach(el => {
                    el.addEventListener('click', () => {
                        const id = el.getAttribute('data-close');
                        closeModal(document.getElementById(id));
                    });
                });

                document.querySelectorAll('.gm-modal').forEach(m => {
                    m.addEventListener('click', (ev) => {
                        if (ev.target && ev.target.classList && ev.target.classList.contains('gm-backdrop')) closeModal(m);
                    });
                });

                document.addEventListener('keydown', (ev) => {
                    if (ev.key === 'Escape') {
                        closeModal(modalDel);
                        closeModal(modalSoloAdmin);
                        closeModal(modalFin);
                        closeModal(modalEgresoRequerido);
                        closeModal(document.getElementById('gmModalPagoParcial'));
                    }
                });
            }

            // ==============================
            // PACIENTE: Nuevo / Registrado + Suggest
            // ==============================
            function setupBloqueoCuentaSinPaciente() {
                const pacienteForm = document.getElementById('gmPacienteForm');
                const modal = document.getElementById('gmModalPacienteRequerido');
                const modalIngresoRequerido = document.getElementById('gmModalIngresoRequerido');
                const ingresoCanonico = document.getElementById('gmFechaHoraIngreso');
                const fechaIngreso = document.getElementById('gmFechaIngresoSolo');
                const horaIngreso = document.getElementById('gmHoraIngresoSolo');
                if (!pacienteForm || !modal || !modalIngresoRequerido) return;

                const hasPacienteAsignado = () => {
                    const byDataset = (pacienteForm.dataset.hasPaciente === '1');
                    const byLock = String(pacienteForm.getAttribute('data-locked') || 'false') === 'true';
                    return byDataset || byLock;
                };
                const hasIngresoCompleto = () => {
                    const canonico = String(ingresoCanonico?.value || '').trim();
                    if (canonico) return true;
                    const fecha = String(fechaIngreso?.value || '').trim();
                    const hora = String(horaIngreso?.value || '').trim();
                    return !!fecha && !!hora;
                };

                const formsToBlock = [
                    'gmFarmaciaForm',
                    'gmFarmaciaPublicoForm',
                    'gmInsumosAgregarForm',
                    'gmLaboratoriosAgregarForm',
                    'gmHonorarioForm'
                ];

                formsToBlock.forEach((id) => {
                    const form = document.getElementById(id);
                    if (!form) return;
                    form.addEventListener('submit', (ev) => {
                        if (!hasPacienteAsignado()) {
                            ev.preventDefault();
                            ev.stopImmediatePropagation();
                            openModal(modal);
                            return;
                        }
                        if (hasIngresoCompleto()) return;
                        ev.preventDefault();
                        ev.stopImmediatePropagation();
                        openModal(modalIngresoRequerido);
                    }, true);
                });
            }

            function setupPacienteNuevoRegistrado() {
                const radios = document.querySelectorAll('input[name="gmTipoPaciente"]');
                const buscadorWrap = document.getElementById('gmPacienteBuscadorWrap');
                const inputBuscar = document.getElementById('gmPacienteBuscar');
                const panel = document.getElementById('gmPacienteSug');
                const hidIdSel = document.getElementById('gmPacienteIdSel');
                const accionPaciente = document.getElementById('gmAccionPaciente');
                const btnGuardar = document.getElementById('gmBtnGuardarPaciente');
                const modalActualizar = document.getElementById('gmModalActualizarPaciente');
                const btnConfirmEditar = document.getElementById('gmConfirmEditarPacienteCuenta');

                const inNombres = document.getElementById('gmPacienteNombres');
                const inApellidos = document.getElementById('gmPacienteApellidos');
                const inEdad = document.getElementById('gmPacienteEdad');
                const inEdadUnidad = document.getElementById('gmPacienteEdadUnidad');
                const inEdadMeses = document.getElementById('gmPacienteEdadMeses');
                const inTel = document.getElementById('gmPacienteTelefono');
                const inDpi = document.getElementById('gmPacienteDpi');
                const inCorreo = document.getElementById('gmPacienteCorreo');

                const form = document.getElementById('gmPacienteForm');

                if (!radios.length || !buscadorWrap || !inputBuscar || !panel || !inNombres || !form || !btnGuardar || !accionPaciente) return;

                const hasPaciente = String(form.getAttribute('data-has-paciente') || '0') === '1';
                let editEnabled = false;

                const closePanel = () => { panel.style.display = 'none'; panel.innerHTML = ''; };
                const openPanel = () => { panel.style.display = 'block'; };

                const getMode = () => {
                    const checked = Array.from(radios).find(r => r.checked);
                    return checked ? String(checked.value || '').toUpperCase() : 'NUEVO';
                };

                const camposPersonales = [inNombres, inApellidos, inEdad, inEdadUnidad, inTel, inDpi, inCorreo];

                function setPersonalReadonly(locked) {
                    camposPersonales.forEach((el) => {
                        if (!el) return;
                        if (el.tagName === 'SELECT') {
                            el.disabled = !!locked;
                        } else {
                            el.readOnly = !!locked;
                        }
                    });
                }

                function syncBtnState() {
                    const modo = getMode();

                    if (hasPaciente) {
                        if (editEnabled) {
                            btnGuardar.textContent = 'Guardar actualizacion';
                            btnGuardar.title = 'Guarda cambios de datos del paciente solo en esta cuenta.';
                        } else {
                            btnGuardar.textContent = 'Actualizar paciente';
                            btnGuardar.title = 'Habilita edicion de datos personales para esta cuenta.';
                        }
                        accionPaciente.value = 'ACTUALIZAR_CUENTA';
                        return;
                    }

                    if (modo === 'REGISTRADO') {
                        btnGuardar.textContent = 'Confirmar paciente';
                        btnGuardar.title = 'Asigna el paciente registrado seleccionado a esta cuenta.';
                        accionPaciente.value = 'CONFIRMAR_REGISTRADO';
                    } else {
                        btnGuardar.textContent = 'Guardar paciente';
                        btnGuardar.title = 'Guarda un paciente nuevo y lo registra en Pacientes.';
                        accionPaciente.value = 'GUARDAR_NUEVO';
                    }
                }

                const enforceNonNegativeInteger = (inputEl) => {
                    if (!inputEl) return;
                    const fix = () => {
                        const raw = String(inputEl.value || '').trim();
                        if (raw === '') return;
                        const n = Number(raw);
                        if (!Number.isFinite(n) || n < 0) {
                            inputEl.value = '';
                            return;
                        }
                        inputEl.value = String(Math.trunc(n));
                    };
                    inputEl.addEventListener('input', fix);
                    inputEl.addEventListener('change', fix);
                };
                enforceNonNegativeInteger(inEdad);

                const syncEdadUnidad = () => {
                    if (!inEdadMeses) return;
                    const unidad = String(inEdadUnidad?.value || 'ANIOS').toUpperCase();
                    inEdadMeses.value = unidad === 'MESES' ? String(inEdad?.value || '').trim() : '';
                };
                if (inEdad) inEdad.addEventListener('input', syncEdadUnidad);
                if (inEdadUnidad) inEdadUnidad.addEventListener('change', syncEdadUnidad);
                syncEdadUnidad();

                const setMode = (mode) => {
                    const isReg = (mode === 'REGISTRADO');
                    buscadorWrap.style.display = (!hasPaciente && isReg) ? '' : 'none';

                    if (!isReg) {
                        if (hidIdSel) hidIdSel.value = '';
                        if (inputBuscar) inputBuscar.value = '';
                        closePanel();
                    }
                    syncBtnState();
                };

                radios.forEach(r => {
                    r.addEventListener('change', () => setMode(r.value));
                    if (r.checked) setMode(r.value);
                });

                if (hasPaciente) {
                    radios.forEach((r) => { r.disabled = true; });
                    if (inputBuscar) inputBuscar.readOnly = true;
                    setPersonalReadonly(true);
                    setMode('NUEVO');
                } else {
                    setPersonalReadonly(false);
                    syncBtnState();
                }

                if (btnConfirmEditar && modalActualizar) {
                    btnConfirmEditar.addEventListener('click', () => {
                        editEnabled = true;
                        setPersonalReadonly(false);
                        closeModal(modalActualizar);
                        syncBtnState();
                        inNombres?.focus();
                    });
                }

                const debounce = (fn, ms) => {
                    let t = null;
                    return (...args) => {
                        clearTimeout(t);
                        t = setTimeout(() => fn(...args), ms);
                    };
                };

                async function fetchSuggest(q) {
                    const res = await fetch('/pacientes/suggest?q=' + encodeURIComponent(q), { headers: { 'Accept': 'application/json' } });
                    if (!res.ok) return [];
                    const ct = (res.headers.get('content-type') || '').toLowerCase();
                    if (!ct.includes('application/json')) return [];
                    const data = await res.json();
                    return Array.isArray(data) ? data : [];
                }

                async function fetchPacienteJson(id) {
                    const res = await fetch('/pacientes/' + encodeURIComponent(id) + '/json', { headers: { 'Accept': 'application/json' } });
                    if (!res.ok) return null;
                    const ct = (res.headers.get('content-type') || '').toLowerCase();
                    if (!ct.includes('application/json')) return null;
                    return await res.json();
                }

                function renderSug(items) {
                    if (!items || items.length === 0) { closePanel(); return; }

                    openPanel();
                    panel.innerHTML = items.map(it => `
                        <button type="button" class="gm-ac-item" data-id="${it.id}">
                            <div>
                                <div class="gm-ac-name">${it.label || ''}</div>
                                <div class="gm-ac-sub">Tel: ${it.telefono || '—'} · DPI: ${it.dpi || '—'}</div>
                            </div>
                            <div class="gm-ac-meta">Seleccionar</div>
                        </button>
                    `).join('');

                    panel.querySelectorAll('button[data-id]').forEach(btn => {
                        btn.addEventListener('click', async () => {
                            if (hasPaciente) {
                                closePanel();
                                return;
                            }

                            const id = btn.getAttribute('data-id');
                            if (hidIdSel) hidIdSel.value = id || '';
                            const regRadio = document.querySelector('input[name="gmTipoPaciente"][value="REGISTRADO"]');
                            if (regRadio) regRadio.checked = true;
                            if (accionPaciente) accionPaciente.value = 'CONFIRMAR_REGISTRADO';
                            closePanel();

                            try {
                                const p = await fetchPacienteJson(id);
                                if (!p) return;

                                if (inNombres) inNombres.value = (p.nombres || '');
                                if (inApellidos) inApellidos.value = (p.apellidos || '');
                                if (inEdad) inEdad.value = (p.edad != null ? p.edad : '');
                                if (inEdadUnidad) inEdadUnidad.value = 'ANIOS';
                                syncEdadUnidad();
                                if (inTel) inTel.value = (p.telefono || '');
                                if (inDpi) inDpi.value = (p.dpi || '');
                                if (inCorreo) inCorreo.value = (p.email || '');
                                syncBtnState();
                            } catch (e) {}
                        });
                    });
                }

                const onType = debounce(async () => {
                    const q = (inputBuscar.value || '').trim();
                    if (q.length < 2) { closePanel(); return; }
                    renderSug(await fetchSuggest(q));
                }, 500);

                inputBuscar.addEventListener('input', onType);
                inputBuscar.addEventListener('focus', () => {
                    const q = (inputBuscar.value || '').trim();
                    if (q.length >= 2) onType();
                });

                document.addEventListener('click', (ev) => {
                    if (!panel.contains(ev.target) && ev.target !== inputBuscar) closePanel();
                });

                document.addEventListener('keydown', (ev) => {
                    if (ev.key === 'Escape') closePanel();
                });

                const modalPacienteInvalido = document.getElementById('gmModalPacienteInvalido');
                const modalPacienteInvalidoTexto = document.getElementById('gmPacienteInvalidoTexto');
                const openPacienteInvalido = (msg, focusEl) => {
                    if (modalPacienteInvalidoTexto) modalPacienteInvalidoTexto.textContent = msg || 'Completa los datos obligatorios del paciente para continuar.';
                    if (modalPacienteInvalido) openModal(modalPacienteInvalido);
                    if (focusEl) {
                        setTimeout(() => focusEl.focus(), 50);
                    }
                };

                form.addEventListener('submit', (ev) => {
                    if (hasPaciente && !editEnabled) {
                        ev.preventDefault();
                        if (modalActualizar) {
                            openModal(modalActualizar);
                        }
                        return;
                    }

                    const modo = getMode();
                    if (!hasPaciente && modo === 'REGISTRADO' && !(hidIdSel && String(hidIdSel.value || '').trim())) {
                        ev.preventDefault();
                        openPacienteInvalido('Selecciona un paciente registrado de la lista antes de confirmar.', inputBuscar);
                        return;
                    }

                    if (!hasPaciente && modo === 'NUEVO' && !String(inNombres?.value || '').trim()) {
                        ev.preventDefault();
                        openPacienteInvalido('Debes ingresar los nombres del paciente.', inNombres);
                        return;
                    }

                    if (!hasPaciente && modo === 'NUEVO' && !String(inApellidos?.value || '').trim()) {
                        ev.preventDefault();
                        openPacienteInvalido('Debes ingresar los apellidos del paciente.', inApellidos);
                        return;
                    }

                    const hasEdad = String(inEdad?.value || '').trim();
                    syncEdadUnidad();
                    if (!hasPaciente && modo === 'NUEVO' && !hasEdad) {
                        ev.preventDefault();
                        openPacienteInvalido('Debes ingresar la edad del paciente.', inEdad);
                        return;
                    }

                    syncBtnState();
                });
            }

            function setupAutoSaveDiagnosticoPlanGm() {
                const diag = document.getElementById('gmDiagnostico');
                const doctor = document.getElementById('gmDoctorAsignado');
                const plan = document.getElementById('gmPlanTratamiento');
                const status = document.getElementById('gmAutoSaveStatus');
                const form = document.getElementById('gmPacienteForm');

                if (!diag || !doctor || !plan || !form) return;

                const action = form.getAttribute('action') || '';
                const autoUrl = action.replace(/\/paciente$/, '/paciente/autoguardar');

                const csrfInput = form.querySelector('input[name="_csrf"]');
                const csrfToken = csrfInput ? csrfInput.value : '';

                let timer = null;
                let lastPayload = null;
                let saving = false;

                function setStatus(text, color) {
                    if (!status) return;
                    status.textContent = text || '';
                    status.style.color = color || '#64748b';
                }

                async function send() {
                    const payload = new URLSearchParams();
                    payload.set('tituloProcedimiento', diag.value || '');
                    payload.set('doctorAsignado', doctor.value || '');
                    payload.set('planTratamiento', plan.value || '');

                    const payloadStr = payload.toString();
                    if (payloadStr === lastPayload || saving) return;

                    saving = true;
                    setStatus('Guardando cambios...', '#1d4ed8');

                    try {
                        const headers = {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        };

                        if (csrfToken) {
                            headers['X-CSRF-TOKEN'] = csrfToken;
                        }

                        const resp = await fetch(autoUrl, {
                            method: 'POST',
                            headers,
                            body: payloadStr
                        });

                        if (!resp.ok) {
                            throw new Error('HTTP ' + resp.status);
                        }

                        const data = await resp.json();

                        if (data && data.ok) {
                            lastPayload = payloadStr;
                            setStatus('Cambios guardados.', '#065f46');
                        } else {
                            setStatus((data && data.message) ? data.message : 'No se pudieron guardar los cambios.', '#b91c1c');
                        }
                    } catch (e) {
                        console.error('Autoguardado GM error:', e);
                        setStatus('Error al guardar en tiempo real.', '#b91c1c');
                    } finally {
                        saving = false;
                    }
                }

                function queueSave() {
                    if (timer) clearTimeout(timer);
                    setStatus('Escribiendo...', '#64748b');
                    timer = setTimeout(send, 700);
                }

                diag.addEventListener('input', queueSave);
                doctor.addEventListener('input', queueSave);
                plan.addEventListener('input', queueSave);
                diag.addEventListener('blur', send);
                plan.addEventListener('blur', send);
            }

            function setupCanonicoFechaHora() {
                const pairs = [
                    {
                        hiddenId: 'gmFechaHoraIngreso',
                        dateId: 'gmFechaIngresoSolo',
                        timeId: 'gmHoraIngresoSolo',
                        paramName: 'fechaHoraIngreso'
                    },
                    {
                        hiddenId: 'gmFechaHoraEgreso',
                        dateId: 'gmFechaEgresoSolo',
                        timeId: 'gmHoraEgresoSolo',
                        paramName: 'fechaHoraEgreso'
                    }
                ];
                const form = document.getElementById('gmPacienteForm');
                const status = document.getElementById('gmAutoSaveStatus');
                const action = form ? (form.getAttribute('action') || '') : '';
                const autoUrl = action ? action.replace(/\/paciente$/, '/paciente/autoguardar') : '';
                const csrfInput = form ? form.querySelector('input[name="_csrf"]') : null;
                const csrfToken = csrfInput ? csrfInput.value : '';
                const timers = {};
                const saving = {};
                const lastSaved = {};

                function formatDisplayDate(iso) {
                    if (!iso) return '-';
                    const [y, m, d] = iso.split('-');
                    if (!y || !m || !d) return iso;
                    return `${d}-${m}-${y}`;
                }

                function setStatus(text, color) {
                    if (!status) return;
                    status.textContent = text || '';
                    status.style.color = color || '#64748b';
                }

                function paintLabel(dateInput) {
                    const picker = dateInput.closest('[data-md-date-picker]');
                    if (!picker) return;

                    const label = picker.querySelector('[data-md-date-label]');
                    if (!label) return;

                    label.textContent = formatDisplayDate(dateInput.value || '') || '-';
                }

                function syncPair(pair) {
                    const hidden = document.getElementById(pair.hiddenId);
                    const date = document.getElementById(pair.dateId);
                    const time = document.getElementById(pair.timeId);

                    if (!hidden || !date || !time) return;

                    const d = (date.value || '').trim();
                    const t = (time.value || '').trim();

                    if (!d || !t) {
                        hidden.value = '';
                        paintLabel(date);
                        return;
                    }

                    hidden.value = d + 'T' + t;
                    paintLabel(date);
                }

                async function persistPair(pair) {
                    if (!autoUrl) return;
                    const hidden = document.getElementById(pair.hiddenId);
                    if (!hidden) return;

                    const value = String(hidden.value || '').trim();
                    if (!value || value === lastSaved[pair.paramName] || saving[pair.paramName]) return;

                    saving[pair.paramName] = true;
                    setStatus('Guardando fecha/hora...', '#1d4ed8');

                    try {
                        const payload = new URLSearchParams();
                        payload.set(pair.paramName, value);

                        const headers = {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        };
                        if (csrfToken) {
                            headers['X-CSRF-TOKEN'] = csrfToken;
                        }

                        const resp = await fetch(autoUrl, {
                            method: 'POST',
                            headers,
                            body: payload.toString()
                        });

                        if (!resp.ok) {
                            throw new Error('HTTP ' + resp.status);
                        }

                        const data = await resp.json();
                        if (data && data.ok) {
                            lastSaved[pair.paramName] = value;
                            setStatus('Cambios guardados.', '#065f46');
                        } else {
                            setStatus((data && data.message) ? data.message : 'No se pudo guardar fecha/hora.', '#b91c1c');
                        }
                    } catch (e) {
                        console.error('Autoguardado fecha/hora GM error:', e);
                        setStatus('Error al guardar fecha/hora.', '#b91c1c');
                    } finally {
                        saving[pair.paramName] = false;
                    }
                }

                function queuePersist(pair) {
                    syncPair(pair);
                    if (!autoUrl) return;
                    if (timers[pair.paramName]) clearTimeout(timers[pair.paramName]);
                    timers[pair.paramName] = setTimeout(() => {
                        persistPair(pair);
                    }, 250);
                }

                pairs.forEach((pair) => {
                    const hidden = document.getElementById(pair.hiddenId);
                    const date = document.getElementById(pair.dateId);
                    const time = document.getElementById(pair.timeId);

                    if (!hidden || !date || !time) return;

                    date.addEventListener('change', () => queuePersist(pair));
                    time.addEventListener('input', () => queuePersist(pair));
                    time.addEventListener('change', () => queuePersist(pair));

                    syncPair(pair);
                    lastSaved[pair.paramName] = String(hidden.value || '').trim();
                });

                if (form) {
                    form.addEventListener('submit', () => {
                        pairs.forEach((pair) => syncPair(pair));
                    });
                }
            }

            function setupHonorarioDualMode() {
                const form = document.getElementById('gmHonorarioForm');
                if (!form) return;

                const radios = Array.from(form.querySelectorAll('input[name="modoHonorario"]'));
                const manualWrap = document.getElementById('gmHonorarioManualFields');
                const bdWrap = document.getElementById('gmHonorarioBdFields');
                const inputDoctorManual = document.getElementById('gmHonorarioDoctorManual');
                const inputRolManual = document.getElementById('gmHonorarioRolManual');
                const inputDoctorBuscar = document.getElementById('gmHonorarioDoctorBuscar');
                const panelDoctorSug = document.getElementById('gmHonorarioDoctorSug');
                const hiddenDoctorId = document.getElementById('gmHonorarioDoctorId');
                const hiddenConfirmarExterno = document.getElementById('gmHonorarioConfirmarExterno');
                const modalMatch = document.getElementById('gmModalHonorarioDoctorCoincidente');
                const modalMatchTitle = document.getElementById('gmHonorarioMatchTitle');
                const modalMatchText = document.getElementById('gmHonorarioMatchText');
                const modalMatchList = document.getElementById('gmHonorarioMatchList');
                const modalMatchPrimary = document.getElementById('gmHonorarioMatchPrimary');
                const modalMatchSecondary = document.getElementById('gmHonorarioMatchSecondary');

                if (!manualWrap || !bdWrap || !hiddenDoctorId || !hiddenConfirmarExterno) return;

                const apiDoctores = '/gastos-medicos/habitaciones/api/doctores';
                const apiCoincidenciaHonorario = '/gastos-medicos/habitaciones/api/honorarios/coincidencia-doctor';
                let pendingHonorarioMatch = null;
                let allowHonorarioSubmit = false;
                let honorarioSubmitting = false;

                function lockHonorarioSubmit() {
                    if (honorarioSubmitting) return false;
                    honorarioSubmitting = true;

                    const submitButton = form.querySelector('button[type="submit"]');
                    if (submitButton) {
                        submitButton.disabled = true;
                        submitButton.setAttribute('aria-busy', 'true');
                        submitButton.dataset.originalText = submitButton.textContent || '';
                        submitButton.textContent = 'Agregando...';
                    }
                    return true;
                }

                window.addEventListener('pageshow', (event) => {
                    if (!event.persisted) return;
                    honorarioSubmitting = false;
                    const submitButton = form.querySelector('button[type="submit"][aria-busy="true"]');
                    if (!submitButton) return;
                    submitButton.disabled = false;
                    submitButton.removeAttribute('aria-busy');
                    if (submitButton.dataset.originalText) submitButton.textContent = submitButton.dataset.originalText;
                });

                const closeDoctorPanel = () => {
                    if (!panelDoctorSug) return;
                    panelDoctorSug.style.display = 'none';
                    panelDoctorSug.innerHTML = '';
                };

                const getMode = () => {
                    const selected = radios.find((r) => r.checked);
                    return String(selected ? selected.value : 'BD').toUpperCase();
                };

                function formatDoctorLabel(doc) {
                    const rolTxt = (doc && doc.rol ? String(doc.rol).trim() : '');
                    const nombreTxt = (doc && doc.nombre ? String(doc.nombre).trim() : '');
                    return rolTxt ? `${nombreTxt || 'Doctor'} | ${rolTxt}` : (nombreTxt || 'Doctor');
                }

                function escapeHtml(value) {
                    return String(value || '')
                        .replace(/&/g, '&amp;')
                        .replace(/</g, '&lt;')
                        .replace(/>/g, '&gt;')
                        .replace(/"/g, '&quot;')
                        .replace(/'/g, '&#39;');
                }

                function setConfirmarExterno(value) {
                    hiddenConfirmarExterno.value = value ? 'true' : 'false';
                }

                async function fetchDoctores(query) {
                    const params = new URLSearchParams();
                    if (query) params.set('q', query);

                    const resp = await fetch(apiDoctores + '?' + params.toString(), { headers: { 'X-Requested-With': 'XMLHttpRequest' } });
                    if (!resp.ok) return [];
                    const doctores = await resp.json();
                    return Array.isArray(doctores) ? doctores : [];
                }

                async function fetchHonorarioCoincidencia(nombre) {
                    const params = new URLSearchParams();
                    if (nombre) params.set('doctorNombre', nombre);

                    const resp = await fetch(apiCoincidenciaHonorario + '?' + params.toString(), {
                        headers: { 'X-Requested-With': 'XMLHttpRequest' }
                    });
                    if (!resp.ok) throw new Error('No se pudo validar coincidencia de doctor.');
                    return await resp.json();
                }

                function selectDoctor(doc) {
                    const id = doc && doc.id != null ? String(doc.id).trim() : '';
                    hiddenDoctorId.value = id;
                    if (inputDoctorBuscar) {
                        inputDoctorBuscar.value = id ? formatDoctorLabel(doc) : '';
                    }
                }

                function renderDoctorSuggestions(doctores) {
                    if (!panelDoctorSug) return;

                    const items = (Array.isArray(doctores) ? doctores : []).filter((doc) => doc && doc.id);
                    if (!items.length) {
                        panelDoctorSug.innerHTML = '<div class="gm-muted" style="padding:10px 12px;">No se encontraron doctores.</div>';
                        panelDoctorSug.style.display = 'block';
                        return;
                    }

                    panelDoctorSug.style.display = 'block';
                    panelDoctorSug.innerHTML = items.slice(0, 12).map((doc) => {
                        const id = escapeHtml(doc.id);
                        const nombre = escapeHtml(doc.nombre);
                        const rol = escapeHtml(doc.rol);
                        const label = escapeHtml(formatDoctorLabel(doc));
                        return `
                            <button type="button" class="gm-ac-item" data-id="${id}" data-nombre="${nombre}" data-rol="${rol}">
                                <div>
                                    <div class="gm-ac-name">${label}</div>
                                    <div class="gm-ac-sub">Seleccionar doctor</div>
                                </div>
                                <div class="gm-ac-meta">Usar</div>
                            </button>
                        `;
                    }).join('');

                    panelDoctorSug.querySelectorAll('button.gm-ac-item[data-id]').forEach((btn) => {
                        btn.addEventListener('click', () => {
                            const id = (btn.getAttribute('data-id') || '').trim();
                            const nombre = (btn.getAttribute('data-nombre') || '').trim();
                            const rol = (btn.getAttribute('data-rol') || '').trim();
                            selectDoctor({ id, nombre, rol });
                            closeDoctorPanel();
                        });
                    });
                }

                function renderCoincidenciasList(items) {
                    if (!modalMatchList) return;
                    const doctores = Array.isArray(items) ? items.filter((item) => item && item.id != null) : [];
                    if (!doctores.length) {
                        modalMatchList.innerHTML = '';
                        return;
                    }

                    modalMatchList.innerHTML = doctores.slice(0, 6).map((doc) => {
                        const nombre = escapeHtml(doc.nombre || 'Doctor');
                        const rol = escapeHtml(doc.rol || 'Sin especialidad');
                        return `<div style="padding:10px 12px; border-radius:12px; background:#f8fafc; border:1px solid rgba(148,163,184,.28);"><strong>${nombre}</strong><div class="gm-muted" style="margin-top:4px;">${rol}</div></div>`;
                    }).join('');
                }

                function closeHonorarioMatchModal() {
                    pendingHonorarioMatch = null;
                    closeModal(modalMatch);
                }

                function syncModeUI() {
                    const mode = getMode();
                    const isBd = mode === 'BD';

                    manualWrap.style.display = isBd ? 'none' : '';
                    bdWrap.style.display = isBd ? '' : 'none';

                    if (inputDoctorManual) inputDoctorManual.required = !isBd;
                    if (inputRolManual) inputRolManual.required = false;
                    if (inputDoctorBuscar) inputDoctorBuscar.required = isBd;

                    if (isBd) {
                        setConfirmarExterno(false);
                        if (inputDoctorManual) inputDoctorManual.value = '';
                        if (inputRolManual) inputRolManual.value = '';
                    } else {
                        setConfirmarExterno(false);
                        hiddenDoctorId.value = '';
                        if (inputDoctorBuscar) inputDoctorBuscar.value = '';
                        closeDoctorPanel();
                    }
                }

                function switchToBdMode(doc, searchText) {
                    const radioBd = radios.find((r) => String(r.value || '').toUpperCase() === 'BD');
                    if (radioBd) radioBd.checked = true;
                    setConfirmarExterno(false);
                    syncModeUI();

                    if (doc && doc.id != null) {
                        selectDoctor(doc);
                    } else if (inputDoctorBuscar) {
                        hiddenDoctorId.value = '';
                        inputDoctorBuscar.value = String(searchText || '').trim();
                    }

                    if (inputDoctorBuscar) {
                        inputDoctorBuscar.focus();
                        inputDoctorBuscar.select?.();
                    }
                }

                function requestManualSubmitConfirmed() {
                    setConfirmarExterno(true);
                    closeModal(modalMatch);
                    submitHonorarioForm();
                }

                function submitHonorarioForm() {
                    allowHonorarioSubmit = true;
                    if (typeof form.requestSubmit === 'function') {
                        form.requestSubmit();
                        return;
                    }
                    allowHonorarioSubmit = false;
                    lockHonorarioSubmit();
                    form.submit();
                }

                function openHonorarioMatchModal(match, manualName) {
                    if (!modalMatch || !modalMatchPrimary || !modalMatchSecondary) return false;

                    const tipo = String(match && match.tipo ? match.tipo : 'NONE').toUpperCase();
                    pendingHonorarioMatch = { tipo, match, manualName: String(manualName || '').trim() };

                    if (tipo === 'UNIQUE' && match.doctor) {
                        const doctor = match.doctor;
                        if (modalMatchTitle) modalMatchTitle.textContent = 'Doctor encontrado en la base de datos';
                        if (modalMatchText) {
                            modalMatchText.textContent = `Encontramos esta coincidencia: ${doctor.nombre || 'Doctor'}${doctor.rol ? ' | ' + doctor.rol : ''}. ¿Es el doctor que quieres agregar?`;
                        }
                        renderCoincidenciasList([doctor]);
                        modalMatchPrimary.textContent = 'Si, usar este doctor';
                        modalMatchSecondary.textContent = 'No, guardar como externo';
                    } else if (tipo === 'MULTIPLE') {
                        if (modalMatchTitle) modalMatchTitle.textContent = 'Hay varias coincidencias';
                        if (modalMatchText) {
                            modalMatchText.textContent = 'El nombre ingresado coincide con varios doctores registrados. Selecciona el doctor correcto o confirma que no corresponde a ninguno.';
                        }
                        renderCoincidenciasList(match && Array.isArray(match.coincidencias) ? match.coincidencias : []);
                        modalMatchPrimary.textContent = 'Seleccionar doctor';
                        modalMatchSecondary.textContent = 'No corresponde a ninguno';
                    } else {
                        return false;
                    }

                    openModal(modalMatch);
                    return true;
                }

                radios.forEach((radio) => radio.addEventListener('change', syncModeUI));

                const debounce = (fn, ms) => {
                    let t = null;
                    return (...args) => {
                        if (t) window.clearTimeout(t);
                        t = window.setTimeout(() => fn(...args), ms);
                    };
                };

                const onDoctorSearchInput = debounce(async () => {
                    if (!inputDoctorBuscar || !panelDoctorSug) return;
                    if (getMode() !== 'BD') return;
                    const q = (inputDoctorBuscar.value || '').trim();
                    hiddenDoctorId.value = '';
                    if (q.length < 2) {
                        closeDoctorPanel();
                        return;
                    }

                    try {
                        const doctores = await fetchDoctores(q);
                        renderDoctorSuggestions(doctores);
                    } catch (e) {
                        console.error('No se pudieron buscar doctores (GM).', e);
                        closeDoctorPanel();
                    }
                }, 500);

                if (inputDoctorBuscar) {
                    inputDoctorBuscar.addEventListener('input', onDoctorSearchInput);
                    inputDoctorBuscar.addEventListener('focus', () => {
                        const q = (inputDoctorBuscar.value || '').trim();
                        if (q.length >= 2) onDoctorSearchInput();
                    });
                }

                if (inputDoctorManual) {
                    inputDoctorManual.addEventListener('input', () => setConfirmarExterno(false));
                }

                if (modalMatchPrimary) {
                    modalMatchPrimary.addEventListener('click', () => {
                        if (!pendingHonorarioMatch) return;

                        if (pendingHonorarioMatch.tipo === 'UNIQUE' && pendingHonorarioMatch.match && pendingHonorarioMatch.match.doctor) {
                            const doctor = pendingHonorarioMatch.match.doctor;
                            closeHonorarioMatchModal();
                            switchToBdMode(doctor, doctor.nombre || pendingHonorarioMatch.manualName);
                            form.requestSubmit();
                            return;
                        }

                        const manualName = pendingHonorarioMatch.manualName;
                        closeHonorarioMatchModal();
                        switchToBdMode(null, manualName);
                        onDoctorSearchInput();
                    });
                }

                if (modalMatchSecondary) {
                    modalMatchSecondary.addEventListener('click', () => {
                        if (!pendingHonorarioMatch) return;
                        requestManualSubmitConfirmed();
                    });
                }

                if (modalMatch) {
                    modalMatch.querySelectorAll('[data-honorario-match-close]').forEach((el) => {
                        el.addEventListener('click', closeHonorarioMatchModal);
                    });
                }

                document.addEventListener('click', (ev) => {
                    if (!panelDoctorSug || !inputDoctorBuscar) return;
                    if (!panelDoctorSug.contains(ev.target) && ev.target !== inputDoctorBuscar) {
                        closeDoctorPanel();
                    }
                });
                document.addEventListener('keydown', (ev) => {
                    if (ev.key === 'Escape') closeDoctorPanel();
                    if (ev.key === 'Escape' && modalMatch && modalMatch.classList.contains('is-open')) {
                        closeHonorarioMatchModal();
                    }
                });

                form.addEventListener('submit', async (ev) => {
                    if (honorarioSubmitting) {
                        ev.preventDefault();
                        return;
                    }

                    if (allowHonorarioSubmit) {
                        allowHonorarioSubmit = false;
                        lockHonorarioSubmit();
                        return;
                    }

                    if (getMode() === 'BD') {
                        const doctorId = String(hiddenDoctorId.value || '').trim();
                        if (doctorId) {
                            lockHonorarioSubmit();
                            return;
                        }

                        ev.preventDefault();
                        alert('Selecciona un doctor de la lista antes de agregar el honorario.');
                        if (inputDoctorBuscar) {
                            inputDoctorBuscar.focus();
                            inputDoctorBuscar.select?.();
                        }
                        return;
                    }

                    if (String(hiddenConfirmarExterno.value || '').trim().toLowerCase() === 'true') {
                        lockHonorarioSubmit();
                        return;
                    }

                    const nombreManual = String(inputDoctorManual && inputDoctorManual.value ? inputDoctorManual.value : '').trim();
                    if (!nombreManual) return;

                    ev.preventDefault();
                    try {
                        const match = await fetchHonorarioCoincidencia(nombreManual);
                        if (openHonorarioMatchModal(match, nombreManual)) {
                            return;
                        }
                        submitHonorarioForm();
                    } catch (e) {
                        console.error('No se pudo validar coincidencia de honorario (GM).', e);
                        submitHonorarioForm();
                    }
                });

                syncModeUI();
            }

            window.addEventListener('hashchange', setActiveTab);

                function isDuplicatePacienteMessage(message) {
                const txt = String(message || '').toLowerCase();
                return txt.includes('paciente registrado')
                || txt.includes('evitar duplicados')
                || txt.includes('ya existe un paciente')
                || txt.includes('ya existe un paciente registrado');
            }

                function activarModoPacienteRegistradoGm() {
                const radio = document.querySelector('input[name="gmTipoPaciente"][value="REGISTRADO"]');
                const buscador = document.getElementById('gmPacienteBuscar');
                const hiddenId = document.getElementById('gmPacienteIdSel');

                if (hiddenId) hiddenId.value = '';

                if (radio) {
                radio.checked = true;
                radio.dispatchEvent(new Event('change', { bubbles: true }));
            }

                window.setTimeout(() => {
                if (buscador) {
                buscador.focus();
                buscador.select?.();
            }
            }, 60);
            }

            function setupPacienteDuplicadoModalGm() {
                const state = document.getElementById('gmPacienteDuplicadoState');
                const modal = document.getElementById('gmModalPacienteDuplicado');
                const text = document.getElementById('gmPacienteDuplicadoTexto');
                const confirmBtn = document.getElementById('gmConfirmPacienteDuplicado');

                if (!state || !modal) return;

                const message = state.dataset.message || '';
                if (!isDuplicatePacienteMessage(message)) return;

                if (text && message) {
                text.textContent = message;
            }

                const closeAndSwitch = () => {
                closeModal(modal);
                activarModoPacienteRegistradoGm();
            };

                openModal(modal);

                if (confirmBtn) {
                confirmBtn.addEventListener('click', closeAndSwitch);
            }

                modal.querySelectorAll('[data-duplicate-close]').forEach(el => {
                el.addEventListener('click', closeAndSwitch);
            });

                modal.addEventListener('click', (ev) => {
                if (ev.target && ev.target.classList && ev.target.classList.contains('gm-backdrop')) {
                closeAndSwitch();
            }
            });

                document.addEventListener('keydown', (ev) => {
                if (ev.key === 'Escape' && modal.classList.contains('is-open')) {
                closeAndSwitch();
            }
            });
            }

            function openRequiredModalsFromServer() {
                const showIngreso = document.getElementById('gmShowIngresoRequeridoModal')?.value === '1';
                const showEgreso = document.getElementById('gmShowEgresoRequeridoModal')?.value === '1';
                if (showIngreso) {
                    openModal(document.getElementById('gmModalIngresoRequerido'));
                }
                if (showEgreso) {
                    openModal(document.getElementById('gmModalEgresoRequerido'));
                }
            }

            let gmInitialized = false;
            function initGmPage() {
                if (gmInitialized) return;
                gmInitialized = true;

                const safeInit = (name, fn) => {
                    try {
                        fn();
                    } catch (error) {
                        console.error('Init GM fallo [' + name + ']:', error);
                    }
                };

                // Primero modales para asegurar cierre de overlays aunque falle otro modulo.
                safeInit('modales', setupModals);
                safeInit('requiredModalsFromServer', openRequiredModalsFromServer);

                safeInit('restoreHash', restoreHash);
                safeInit('stickyMetrics', setupStickyMetrics);
                safeInit('stickyHeadBehavior', setupStickyHeadBehavior);
                safeInit('setActiveTab', setActiveTab);
                safeInit('quickNav', setupQuickNav);
                safeInit('calcTotales', calcTotales);
                safeInit('farmacia', setupFarmaciaSearch);
                function cargarAlMostrar(lista, input, cargar) {
                    if (!lista) return;
                    const iniciar = () => cargar(input?.value || '');
                    if (!('IntersectionObserver' in window)) {
                        iniciar();
                        return;
                    }
                    const observer = new IntersectionObserver(entries => {
                        if (entries.some(entry => entry.isIntersecting)) {
                            observer.disconnect();
                            iniciar();
                        }
                    });
                    observer.observe(lista);
                }
                safeInit('insumosInicial', () => cargarAlMostrar(insumoScroll, insumoInput, loadInsumos));
                safeInit('laboratoriosInicial', () => cargarAlMostrar(labScroll, labInput, loadLaboratorios));
                safeInit('canonicoFechaHora', setupCanonicoFechaHora);
                safeInit('honorarioDualMode', setupHonorarioDualMode);
                safeInit('bloqueoCuentaSinPaciente', setupBloqueoCuentaSinPaciente);
                safeInit('pacienteNuevoRegistrado', setupPacienteNuevoRegistrado);
                safeInit('autoSaveDiagnosticoPlanGm', setupAutoSaveDiagnosticoPlanGm);
                safeInit('pacienteDuplicadoModalGm', setupPacienteDuplicadoModalGm);
            }

            if (document.readyState === 'loading') {
                window.addEventListener('DOMContentLoaded', initGmPage);
            } else {
                initGmPage();
            }
        })();
    