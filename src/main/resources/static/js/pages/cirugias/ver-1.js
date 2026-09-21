const mdConfig_cirugias_ver_1 = JSON.parse(document.getElementById('md-config-cirugias-ver-1').textContent);

                (function(){
                    const cirugiaId = mdConfig_cirugias_ver_1.v0;
                    const status = document.getElementById("saveStatus");

                    const csrfHeader = document.getElementById("csrfHeader")?.value || "X-CSRF-TOKEN";
                    const csrfToken  = document.getElementById("csrfToken")?.value || "";

                    let timer = null;
                    let lastPayload = null;

                    const fields = document.querySelectorAll(
                        ".nota, #dxPreOp, #dxPostOp, #posicionPaciente, #incisionCirugia, .team-member-input"
                    );

                    function queueAutosave() {
                        clearTimeout(timer);
                        timer = setTimeout(autosave, 900);
                    }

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
                            initial.forEach(value => addTeamMemberRow(list, value));
                        }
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
                            notaEvolucion: document.getElementById("notaEvolucion")?.value || "",
                            equipoCirujano: serializeTeamMembers("teamCirujanoList"),
                            equipoAyudante: serializeTeamMembers("teamAyudanteList"),
                            equipoAnestesiologo: serializeTeamMembers("teamAnestesiologoList"),
                            equipoInstrumentista: serializeTeamMembers("teamInstrumentistaList"),
                            equipoCirculante: serializeTeamMembers("teamCirculanteList"),

                            entryProId: document.getElementById("entryProId")?.value || null,
                            entryHalId: document.getElementById("entryHalId")?.value || null,
                            entryCieId: document.getElementById("entryCieId")?.value || null,
                            entryComId: document.getElementById("entryComId")?.value || null,
                            entryEvoId: document.getElementById("entryEvoId")?.value || null
                        };
                    }

                    function same(a, b){
                        return JSON.stringify(a) === JSON.stringify(b);
                    }

                    function setStatus(text, ok){
                        if (!status) return;
                        status.textContent = text || "";
                        if (!text) return;
                        status.style.color = ok === true ? "#065f46" : (ok === false ? "#b91c1c" : "#0f172a");
                    }

                    async function autosave(){
                        const payload = payloadNow();
                        if (lastPayload && same(lastPayload, payload)) return;

                        setStatus("Guardando...", null);

                        try {
                            const headers = { "Content-Type": "application/json" };
                            if (csrfToken) headers[csrfHeader] = csrfToken;

                            const res = await fetch(`/cirugias/${cirugiaId}/notas/autosave`, {
                                method: "POST",
                                headers,
                                body: JSON.stringify(payload)
                            });

                            if (!res.ok) throw new Error("HTTP " + res.status);

                            await res.json().catch(() => ({}));
                            lastPayload = payload;

                            setStatus("Guardado ✓", true);
                            setTimeout(() => setStatus("", null), 1200);
                        } catch (e){
                            console.error(e);
                            setStatus("Error al guardar", false);
                        }
                    }

                    fields.forEach(f => {
                        f.addEventListener("input", () => {
                            setStatus("Editando...", null);
                            queueAutosave();
                        });
                    });

                    bindTeamField("teamCirujanoList", "equipoCirujanoData");
                    bindTeamField("teamAyudanteList", "equipoAyudanteData");
                    bindTeamField("teamAnestesiologoList", "equipoAnestesiologoData");
                    bindTeamField("teamInstrumentistaList", "equipoInstrumentistaData");
                    bindTeamField("teamCirculanteList", "equipoCirculanteData");

                    document.addEventListener("input", (ev) => {
                        if (!ev.target.classList?.contains("team-member-input")) return;
                        setStatus("Editando...", null);
                        queueAutosave();
                    });

                    lastPayload = payloadNow();

                    async function fetchJSON(url, opts){
                        const res = await fetch(url, opts);
                        if (!res.ok) throw new Error("HTTP " + res.status);
                        return await res.json();
                    }

                    function optionExists(selectEl, value){
                        return Array.from(selectEl.options).some(o => String(o.value) === String(value));
                    }

                    function clearSelection(selectEl, hiddenEl, delBtn){
                        selectEl.value = "";
                        hiddenEl.value = "";
                        if (delBtn) delBtn.disabled = true;
                    }

                    function removeOption(selectEl, value){
                        const opts = Array.from(selectEl.options);
                        const opt = opts.find(o => String(o.value) === String(value));
                        if (opt) opt.remove();
                    }

                    const dlgEntry = document.getElementById("dlgEntryDelete");
                    const dlgEntryName = document.getElementById("dlgEntryName");
                    const dlgEntryConfirm = document.getElementById("dlgEntryConfirm");

                    let pendingEntryDelete = null;

                    function openEntryDeleteDialog(data){
                        pendingEntryDelete = data;
                        dlgEntryName.textContent = '"' + (data.entryTitle || "seleccionada") + '"';
                        dlgEntry.showModal();
                    }

                    dlgEntryConfirm?.addEventListener("click", async (ev) => {
                        if (!pendingEntryDelete) return;
                        ev.preventDefault();

                        const { entryId, onDeleted } = pendingEntryDelete;

                        try {
                            const headers = {};
                            if (csrfToken) headers[csrfHeader] = csrfToken;

                            const res = await fetch(`/cirugias/notas/entry/${entryId}/delete`, {
                                method: "POST",
                                headers
                            });

                            if (!res.ok) throw new Error("HTTP " + res.status);

                            await res.json().catch(() => ({}));

                            dlgEntry.close();
                            pendingEntryDelete = null;

                            if (typeof onDeleted === "function") onDeleted();

                        } catch (e){
                            console.error(e);
                            alert("No se pudo eliminar la entrada.");
                        }
                    });

                    dlgEntry?.addEventListener("close", () => {
                        pendingEntryDelete = null;
                    });

                    function setupEntry(campo, selId, ttlId, btnId, delBtnId, hiddenId, textareaId){
                        const sel = document.getElementById(selId);
                        const ttl = document.getElementById(ttlId);
                        const btn = document.getElementById(btnId);
                        const delBtn = document.getElementById(delBtnId);
                        const hid = document.getElementById(hiddenId);
                        const ta  = document.getElementById(textareaId);

                        if (!sel || !ttl || !btn || !hid || !ta || !delBtn) return;

                        function refreshDelEnabled(){
                            delBtn.disabled = !(hid.value && String(hid.value).trim() !== "");
                        }

                        sel.addEventListener("change", async () => {
                            const id = sel.value;
                            hid.value = id || "";
                            refreshDelEnabled();
                            if (!id) return;

                            try {
                                const data = await fetchJSON(`/cirugias/notas/entry/${id}`);
                                ta.value = data.contenido || "";
                                setTimeout(() => ta.dispatchEvent(new Event("input", { bubbles:true })), 0);
                            } catch (e){
                                console.error(e);
                                alert("No se pudo cargar la entrada.");
                            }
                        });

                        btn.addEventListener("click", async () => {
                            const titulo = (ttl.value || "").trim();
                            const contenido = ta.value || "";

                            if (!contenido.trim()) {
                                alert("Escribe contenido antes de guardar la entrada.");
                                return;
                            }

                            try {
                                const headers = { "Content-Type":"application/json" };
                                if (csrfToken) headers[csrfHeader] = csrfToken;

                                const data = await fetchJSON(`/cirugias/${cirugiaId}/notas/entry/create`, {
                                    method: "POST",
                                    headers,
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
                                setTimeout(() => ta.dispatchEvent(new Event("input", { bubbles:true })), 0);

                            } catch (e){
                                console.error(e);
                                alert("No se pudo guardar la entrada.");
                            }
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
                                    setTimeout(() => ta.dispatchEvent(new Event("input", { bubbles:true })), 0);
                                }
                            });
                        });

                        refreshDelEnabled();
                    }

                    setupEntry("PROCEDIMIENTO",  "selPro", "ttlPro", "btnSavePro", "btnDelPro", "entryProId", "notaProcedimiento");
                    setupEntry("HALLAZGOS",      "selHal", "ttlHal", "btnSaveHal", "btnDelHal", "entryHalId", "notaHallazgos");
                    setupEntry("CIERRE",         "selCie", "ttlCie", "btnSaveCie", "btnDelCie", "entryCieId", "notaCierre");
                    setupEntry("COMPLICACIONES", "selCom", "ttlCom", "btnSaveCom", "btnDelCom", "entryComId", "notaComplicaciones");
                    setupEntry("EVOLUCION",      "selEvo", "ttlEvo", "btnSaveEvo", "btnDelEvo", "entryEvoId", "notaEvolucion");

                    const dlg = document.getElementById("dlgDocDelete");
                    const dlgName = document.getElementById("dlgDocName");
                    const dlgConfirm = document.getElementById("dlgDocConfirm");

                    let currentDocFormId = null;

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

                    dlg?.addEventListener("close", function(){
                        currentDocFormId = null;
                    });
                })();
            