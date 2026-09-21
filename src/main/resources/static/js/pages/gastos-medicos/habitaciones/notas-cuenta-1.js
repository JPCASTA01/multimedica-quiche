const mdConfig_gastos_medicos_habitaciones_notas_cuenta_1 = JSON.parse(document.getElementById('md-config-gastos-medicos-habitaciones-notas-cuenta-1').textContent);

                (function(){
                    const cuentaId = mdConfig_gastos_medicos_habitaciones_notas_cuenta_1.v0;
                    const status = document.getElementById("saveStatus");
                    const csrfHeader = document.getElementById("csrfHeader")?.value || "X-CSRF-TOKEN";
                    const csrfToken = document.getElementById("csrfToken")?.value || "";
                    const evolucionList = document.getElementById("evolucionDiasList");
                    const tplEvoDay = document.getElementById("tplEvoDay");
                    const btnExportPdf = document.getElementById("btnExportPdf");
                    const hasAttachedDocs = document.querySelectorAll(".doc-card").length > 0;
                    const dlgPdfImages = document.getElementById("dlgPdfImages");
                    const dlgPdfWithImages = document.getElementById("dlgPdfWithImages");
                    const dlgPdfWithoutImages = document.getElementById("dlgPdfWithoutImages");
                    let pendingPdfBase = "";
                    let autosaveTimer = null;
                    let lastPayload = null;
                    let pendingEntryDelete = null;
                    let currentDocFormId = null;

                    const fields = document.querySelectorAll(".nota, #dxPreOp, #dxPostOp, #posicionPaciente, #incisionCirugia, .team-member-input");

                    function setStatus(text, ok){
                        if (!status) return;
                        status.textContent = text || "";
                        if (!text) return;
                        status.style.color = ok === true ? "#065f46" : (ok === false ? "#b91c1c" : "#0f172a");
                    }

                    function headersJson(){
                        const headers = { "Content-Type":"application/json" };
                        if (csrfToken) headers[csrfHeader] = csrfToken;
                        return headers;
                    }

                    function headersBasic(){
                        const headers = {};
                        if (csrfToken) headers[csrfHeader] = csrfToken;
                        return headers;
                    }

                    function openPdf(base, includeImages){
                        if (!base) return;
                        const sep = base.includes("?") ? "&" : "?";
                        const url = base + sep + "includeImages=" + (includeImages ? "true" : "false");
                        window.open(url, "_blank", "noopener");
                    }

                    async function fetchJSON(url, opts){
                        const res = await fetch(url, opts);
                        if (!res.ok) throw new Error("HTTP " + res.status);
                        return await res.json();
                    }

                    function getEvoCards(){ return Array.from(evolucionList?.querySelectorAll(".evo-day-card") || []); }
                    function splitTeamMembers(raw){
                        return String(raw || "")
                            .split(/\r?\n/)
                            .map(v => v.trim())
                            .filter(Boolean);
                    }
                    function serializeTeamMembers(listId){
                        const list = document.getElementById(listId);
                        if (!list) return "";
                        return Array.from(list.querySelectorAll(".team-member-input"))
                            .map(input => (input.value || "").trim())
                            .filter(Boolean)
                            .join("\n");
                    }
                    function addTeamMemberRow(listEl, value, afterRow){
                        if (!listEl) return;
                        const row = document.createElement("div");
                        row.style.display = "flex";
                        row.style.gap = "6px";
                        row.style.alignItems = "stretch";

                        const input = document.createElement("input");
                        input.type = "text";
                        input.className = "input team-member-input";
                        input.style.width = "100%";
                        input.value = value || "";

                        const btnStack = document.createElement("div");
                        btnStack.style.display = "flex";
                        btnStack.style.flexDirection = "column";
                        btnStack.style.gap = "3px";
                        btnStack.style.justifyContent = "center";

                        const addBtn = document.createElement("button");
                        addBtn.type = "button";
                        addBtn.textContent = "+";
                        addBtn.style.width = "22px";
                        addBtn.style.height = "20px";
                        addBtn.style.padding = "0";
                        addBtn.style.borderRadius = "6px";
                        addBtn.style.border = "1px solid #14532d";
                        addBtn.style.background = "#166534";
                        addBtn.style.color = "#ffffff";
                        addBtn.style.fontWeight = "800";
                        addBtn.style.fontSize = "12px";
                        addBtn.style.lineHeight = "1";

                        const removeBtn = document.createElement("button");
                        removeBtn.type = "button";
                        removeBtn.textContent = "x";
                        removeBtn.style.width = "22px";
                        removeBtn.style.height = "20px";
                        removeBtn.style.padding = "0";
                        removeBtn.style.borderRadius = "6px";
                        removeBtn.style.border = "1px solid #991b1b";
                        removeBtn.style.background = "#b91c1c";
                        removeBtn.style.color = "#ffffff";
                        removeBtn.style.fontWeight = "800";
                        removeBtn.style.fontSize = "12px";
                        removeBtn.style.lineHeight = "1";

                        addBtn.addEventListener("click", () => {
                            const newInput = addTeamMemberRow(listEl, "", row);
                            newInput?.focus();
                            setStatus("Editando...", null);
                            queueAutosave();
                        });

                        removeBtn.addEventListener("click", () => {
                            row.remove();
                            if (!listEl.querySelector(".team-member-input")) {
                                addTeamMemberRow(listEl, "");
                            }
                            setStatus("Editando...", null);
                            queueAutosave();
                        });

                        btnStack.appendChild(addBtn);
                        btnStack.appendChild(removeBtn);
                        row.appendChild(input);
                        row.appendChild(btnStack);
                        if (afterRow && afterRow.parentNode === listEl) {
                            listEl.insertBefore(row, afterRow.nextSibling);
                        } else {
                            listEl.appendChild(row);
                        }
                        return input;
                    }
                    function bindTeamField(listId, hiddenId){
                        const list = document.getElementById(listId);
                        const hidden = document.getElementById(hiddenId);
                        if (!list) return;

                        const initial = splitTeamMembers(hidden?.value || "");
                        if (initial.length === 0) {
                            addTeamMemberRow(list, "");
                        } else {
                            initial.forEach(v => addTeamMemberRow(list, v));
                        }
                    }
                    function buildEvolucionResumen(){
                        return getEvoCards().map((card, index) => {
                            const t = card.querySelector(".evo-day-title")?.value?.trim() || ("Día " + (index + 1));
                            const c = card.querySelector(".evo-day-content")?.value?.trim() || "";
                            if (!t && !c) return null;
                            return (t + "\n" + c).trim();
                        }).filter(Boolean).join("\n\n");
                    }

                    function payloadNow(){
                        return {
                            dxPreOp: document.getElementById("dxPreOp")?.value || "",
                            dxPostOp: document.getElementById("dxPostOp")?.value || "",
                            posicionPaciente: document.getElementById("posicionPaciente")?.value || "",
                            incisionCirugia: document.getElementById("incisionCirugia")?.value || "",
                            notaProcedimiento: document.getElementById("notaProcedimiento")?.value || "",
                            notaHallazgos: document.getElementById("notaHallazgos")?.value || "",
                            notaCierre: document.getElementById("notaCierre")?.value || "",
                            notaComplicaciones: document.getElementById("notaComplicaciones")?.value || "",
                            notaEvolucion: (document.getElementById("notaEvolucionSnapshot")?.value || ""),
                            equipoCirujano: serializeTeamMembers("teamCirujanoList"),
                            equipoAyudante: serializeTeamMembers("teamAyudanteList"),
                            equipoAnestesiologo: serializeTeamMembers("teamAnestesiologoList"),
                            equipoInstrumentista: serializeTeamMembers("teamInstrumentistaList"),
                            equipoCirculante: serializeTeamMembers("teamCirculanteList"),
                            entryProId: document.getElementById("entryProId")?.value || null,
                            entryHalId: document.getElementById("entryHalId")?.value || null,
                            entryCieId: document.getElementById("entryCieId")?.value || null,
                            entryComId: document.getElementById("entryComId")?.value || null
                        };
                    }

                    function same(a, b){ return JSON.stringify(a) === JSON.stringify(b); }
                    async function autosave(){
                        const payload = payloadNow();
                        if (lastPayload && same(lastPayload, payload)) return;
                        setStatus("Guardando...", null);
                        try {
                            await fetchJSON(`/gastos-medicos/habitaciones/notas-cuenta/${cuentaId}/autosave`, {
                                method: "POST",
                                headers: headersJson(),
                                body: JSON.stringify(payload)
                            });
                            lastPayload = payload;
                            setStatus("Guardado", true);
                            setTimeout(() => setStatus("", null), 1200);
                        } catch (e){
                            console.error(e);
                            setStatus("Error al guardar", false);
                        }
                    }

                    function queueAutosave(){
                        clearTimeout(autosaveTimer);
                        autosaveTimer = setTimeout(autosave, 900);
                    }

                    async function persistEvoDay(card){
                        const title = (card.querySelector(".evo-day-title")?.value || "").trim();
                        const content = card.querySelector(".evo-day-content")?.value || "";
                        const entryId = card.getAttribute("data-entry-id");
                        if (!entryId && !title && !content.trim()) { queueAutosave(); return; }
                        try {
                            setStatus("Guardando...", null);
                            if (entryId) {
                                await fetchJSON(`/gastos-medicos/habitaciones/notas-cuenta/entry/${entryId}/update`, {
                                    method: "POST",
                                    headers: headersJson(),
                                    body: JSON.stringify({ titulo: title || "Sin título", contenido: content })
                                });
                            } else {
                                const data = await fetchJSON(`/gastos-medicos/habitaciones/notas-cuenta/${cuentaId}/entry/create`, {
                                    method: "POST",
                                    headers: headersJson(),
                                    body: JSON.stringify({ campo: "EVOLUCION", titulo: title || "Sin título", contenido: content })
                                });
                                if (data?.id) card.setAttribute("data-entry-id", String(data.id));
                            }
                            queueAutosave();
                        } catch (e){
                            console.error(e);
                            setStatus("Error al guardar", false);
                        }
                    }

                    function schedulePersistEvoDay(card){
                        if (card._persistTimer) clearTimeout(card._persistTimer);
                        card._persistTimer = setTimeout(() => persistEvoDay(card), 700);
                    }

                    function removeEvoEmptyState(){
                        const empty = evolucionList?.querySelector(".empty-state");
                        if (empty) empty.remove();
                    }

                    function ensureEvoEmptyState(){
                        if (!evolucionList) return;
                        if (getEvoCards().length > 0) return;
                        if (evolucionList.querySelector(".empty-state")) return;
                        const empty = document.createElement("div");
                        empty.className = "empty-state";
                        empty.textContent = "No hay días registrados todavía.";
                        evolucionList.appendChild(empty);
                    }

                    function addEvoDay(){
                        if (!tplEvoDay || !evolucionList) return;
                        removeEvoEmptyState();
                        const node = tplEvoDay.content.firstElementChild.cloneNode(true);
                        node.querySelector(".evo-day-title").value = `Día ${getEvoCards().length + 1}`;
                        evolucionList.appendChild(node);
                        node.querySelector(".evo-day-title").focus();
                        schedulePersistEvoDay(node);
                        queueAutosave();
                    }

                    function optionExists(selectEl, value){ return Array.from(selectEl.options).some(o => String(o.value) === String(value)); }
                    function clearSelection(selectEl, hiddenEl, delBtn){ selectEl.value = ""; hiddenEl.value = ""; if (delBtn) delBtn.disabled = true; }
                    function removeOption(selectEl, value){ const opt = Array.from(selectEl.options).find(o => String(o.value) === String(value)); if (opt) opt.remove(); }

                    const dlgEntry = document.getElementById("dlgEntryDelete");
                    const dlgEntryName = document.getElementById("dlgEntryName");
                    const dlgEntryConfirm = document.getElementById("dlgEntryConfirm");
                    function openEntryDeleteDialog(data){
                        pendingEntryDelete = data;
                        dlgEntryName.textContent = '"' + (data.entryTitle || "seleccionada") + '"';
                        dlgEntry?.showModal();
                    }

                    dlgEntryConfirm?.addEventListener("click", async (ev) => {
                        if (!pendingEntryDelete) return;
                        ev.preventDefault();
                        const { entryId, onDeleted } = pendingEntryDelete;
                        try {
                            await fetchJSON(`/gastos-medicos/habitaciones/notas-cuenta/entry/${entryId}/delete`, { method: "POST", headers: headersBasic() });
                            dlgEntry?.close();
                            pendingEntryDelete = null;
                            if (typeof onDeleted === "function") onDeleted();
                        } catch (e){ console.error(e); alert("No se pudo eliminar la entrada."); }
                    });
                    dlgEntry?.addEventListener("close", () => { pendingEntryDelete = null; });

                    function setupEntry(campo, selId, ttlId, btnId, delBtnId, hiddenId, textareaId){
                        const sel = document.getElementById(selId);
                        const ttl = document.getElementById(ttlId);
                        const btn = document.getElementById(btnId);
                        const delBtn = document.getElementById(delBtnId);
                        const hid = document.getElementById(hiddenId);
                        const ta = document.getElementById(textareaId);
                        if (!sel || !ttl || !btn || !hid || !ta || !delBtn) return;

                        function refreshDelEnabled(){ delBtn.disabled = !(hid.value && String(hid.value).trim() !== ""); }

                        sel.addEventListener("change", async () => {
                            const id = sel.value;
                            hid.value = id || "";
                            refreshDelEnabled();
                            if (!id) return;
                            try {
                                const data = await fetchJSON(`/gastos-medicos/habitaciones/notas-cuenta/entry/${id}`);
                                ta.value = data.contenido || "";
                                queueAutosave();
                            } catch (e){ console.error(e); alert("No se pudo cargar la entrada."); }
                        });

                        btn.addEventListener("click", async () => {
                            const titulo = (ttl.value || "").trim();
                            const contenido = ta.value || "";
                            if (!contenido.trim()) { alert("Escribe contenido antes de guardar la entrada."); return; }
                            try {
                                const data = await fetchJSON(`/gastos-medicos/habitaciones/notas-cuenta/${cuentaId}/entry/create`, {
                                    method: "POST",
                                    headers: headersJson(),
                                    body: JSON.stringify({ campo, titulo, contenido })
                                });
                                const newId = data.id;
                                const niceTitle = titulo || "Sin título";
                                if (!optionExists(sel, newId)) {
                                    const opt = document.createElement("option");
                                    opt.value = newId;
                                    opt.textContent = niceTitle;
                                    sel.appendChild(opt);
                                }
                                clearSelection(sel, hid, delBtn);
                                ttl.value = "";
                                ta.value = "";
                                queueAutosave();
                            } catch (e){ console.error(e); alert("No se pudo guardar la entrada."); }
                        });

                        delBtn.addEventListener("click", () => {
                            const entryId = hid.value;
                            if (!entryId) return;
                            const selectedText = sel.options[sel.selectedIndex]?.textContent || "seleccionada";
                            openEntryDeleteDialog({
                                entryId,
                                entryTitle: selectedText,
                                onDeleted: () => {
                                    removeOption(sel, entryId);
                                    clearSelection(sel, hid, delBtn);
                                    ta.value = "";
                                    queueAutosave();
                                }
                            });
                        });

                        refreshDelEnabled();
                    }

                    setupEntry("PROCEDIMIENTO", "selPro", "ttlPro", "btnSavePro", "btnDelPro", "entryProId", "notaProcedimiento");
                    setupEntry("HALLAZGOS", "selHal", "ttlHal", "btnSaveHal", "btnDelHal", "entryHalId", "notaHallazgos");
                    setupEntry("CIERRE", "selCie", "ttlCie", "btnSaveCie", "btnDelCie", "entryCieId", "notaCierre");
                    setupEntry("COMPLICACIONES", "selCom", "ttlCom", "btnSaveCom", "btnDelCom", "entryComId", "notaComplicaciones");
                    bindTeamField("teamCirujanoList", "equipoCirujanoData");
                    bindTeamField("teamAyudanteList", "equipoAyudanteData");
                    bindTeamField("teamAnestesiologoList", "equipoAnestesiologoData");
                    bindTeamField("teamInstrumentistaList", "equipoInstrumentistaData");
                    bindTeamField("teamCirculanteList", "equipoCirculanteData");

                    fields.forEach(f => f.addEventListener("input", () => {
                        setStatus("Editando...", null);
                        queueAutosave();
                    }));

                    btnExportPdf?.addEventListener("click", function(ev){
                        ev.preventDefault();
                        const base = btnExportPdf.getAttribute("data-pdf-base") || "";
                        if (!base) return;
                        if (!hasAttachedDocs) {
                            openPdf(base, false);
                            return;
                        }
                        pendingPdfBase = base;
                        dlgPdfImages?.showModal();
                    });

                    dlgPdfWithoutImages?.addEventListener("click", function(ev){
                        ev.preventDefault();
                        dlgPdfImages?.close();
                        openPdf(pendingPdfBase, false);
                        pendingPdfBase = "";
                    });

                    dlgPdfWithImages?.addEventListener("click", function(ev){
                        ev.preventDefault();
                        dlgPdfImages?.close();
                        openPdf(pendingPdfBase, true);
                        pendingPdfBase = "";
                    });

                    dlgPdfImages?.addEventListener("close", function(){
                        pendingPdfBase = "";
                    });

                    document.addEventListener("input", (ev) => {
                        if (!ev.target.classList?.contains("team-member-input")) return;
                        setStatus("Editando...", null);
                        queueAutosave();
                    });

                    document.getElementById("btnAgregarDiaEvolucion")?.addEventListener("click", addEvoDay);

                    evolucionList?.addEventListener("input", (ev) => {
                        const card = ev.target.closest(".evo-day-card");
                        if (!card) return;
                        setStatus("Editando...", null);
                        schedulePersistEvoDay(card);
                    });

                    evolucionList?.addEventListener("click", (ev) => {
                        const btn = ev.target.closest(".evo-day-remove");
                        if (!btn) return;
                        const card = btn.closest(".evo-day-card");
                        if (!card) return;
                        const entryId = card.getAttribute("data-entry-id");
                        const title = card.querySelector(".evo-day-title")?.value?.trim() || "día de evolución";

                        if (!entryId) {
                            card.remove();
                            ensureEvoEmptyState();
                            queueAutosave();
                            return;
                        }

                        openEntryDeleteDialog({
                            entryId,
                            entryTitle: title,
                            onDeleted: () => {
                                card.remove();
                                ensureEvoEmptyState();
                                queueAutosave();
                            }
                        });
                    });

                    const dlg = document.getElementById("dlgDocDelete");
                    const dlgName = document.getElementById("dlgDocName");
                    const dlgConfirm = document.getElementById("dlgDocConfirm");

                    document.addEventListener("click", function(ev){
                        const btn = ev.target.closest("button[data-doc-del-form]");
                        if (!btn) return;
                        ev.preventDefault();
                        currentDocFormId = btn.getAttribute("data-doc-del-form");
                        const name = btn.getAttribute("data-doc-name") || "este documento";
                        if (dlgName) dlgName.textContent = '"' + name + '"';
                        dlg?.showModal();
                    });

                    dlgConfirm?.addEventListener("click", function(){
                        if (!currentDocFormId) return;
                        const form = document.getElementById(currentDocFormId);
                        if (form) form.submit();
                    });

                    dlg?.addEventListener("close", function(){ currentDocFormId = null; });

                    lastPayload = payloadNow();
                })();
            