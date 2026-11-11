
        (function(){
            const dlg = document.getElementById('dlgEvento');

            const dlgTitle = document.getElementById('dlgTitle');
            const dlgSub = document.getElementById('dlgSub');
            const dlgPaciente = document.getElementById('dlgPaciente');
            const dlgTipo = document.getElementById('dlgTipo');
            const dlgFecha = document.getElementById('dlgFecha');
            const dlgHora = document.getElementById('dlgHora');
            const dlgExtraField = document.getElementById('dlgExtraField');
            const dlgExtraLabel = document.getElementById('dlgExtraLabel');
            const dlgExtraValue = document.getElementById('dlgExtraValue');
            const dlgDetalle = document.getElementById('dlgDetalle');
            const dlgGo = document.getElementById('dlgGo');

            const btnClose = document.getElementById('dlgClose');
            const btnCancel = document.getElementById('dlgCancel');

            function safe(v){
                if (v === null || v === undefined) return '';
                const s = String(v).trim();
                return (s === 'null' || s === 'undefined') ? '' : s;
            }

            function escapeHtml(value){
                return safe(value)
                    .replace(/&/g, '&amp;')
                    .replace(/</g, '&lt;')
                    .replace(/>/g, '&gt;')
                    .replace(/"/g, '&quot;')
                    .replace(/'/g, '&#39;');
            }

            function normalizeLine(value){
                return safe(value)
                    .normalize('NFD')
                    .replace(/[\u0300-\u036f]/g, '')
                    .toLowerCase();
            }

            function isDuplicateDetailLine(line, titulo, paciente, isProcedimiento){
                const normalized = normalizeLine(line);
                if (!normalized) return true;

                if (normalized === normalizeLine(titulo)) return true;
                if (normalized === normalizeLine(paciente)) return true;
                if (normalized.startsWith('paciente:')) return true;
                if (normalized.startsWith('ubicacion:')) return true;
                if (normalized.startsWith('programacion:')) return true;
                if (normalized.startsWith('quirofano:')) return true;
                if (isProcedimiento && normalized.startsWith('tipo:')) return true;

                return false;
            }

            function buildSummaryRows(detalle, titulo, paciente, fecha, hora, qf, isProcedimiento){
                const rows = [];
                const detailLines = safe(detalle)
                    .split(/\r?\n+/)
                    .map(function(line){ return safe(line); })
                    .filter(function(line){
                        return line && !isDuplicateDetailLine(line, titulo, paciente, isProcedimiento);
                    });

                detailLines.forEach(function(line){
                    const parts = line.split(':');
                    if (parts.length > 1){
                        const key = safe(parts.shift());
                        const value = safe(parts.join(':'));
                        if (key && value){
                            rows.push({ key: key, value: value });
                            return;
                        }
                    }
                    rows.push({ key: 'Detalle', value: line });
                });

                if (!rows.length && isProcedimiento && qf){
                    rows.push({ key: 'Quirófano', value: qf });
                }

                if (!rows.length && (fecha || hora)){
                    rows.push({ key: 'Programación', value: safe(fecha + (hora ? ' ' + hora : '')) });
                }

                if (!rows.length){
                    return '<div class="md-summary-empty">Sin información adicional para mostrar.</div>';
                }

                return rows.map(function(row){
                    return '<div class="md-summary-row">' +
                        '<div class="md-summary-key">' + escapeHtml(row.key) + '</div>' +
                        '<div class="md-summary-value">' + escapeHtml(row.value) + '</div>' +
                        '</div>';
                }).join('');
            }

            function openFrom(el){
                const tipo = safe(el.getAttribute('data-tipo')) || 'EVENTO';
                const titulo = safe(el.getAttribute('data-titulo')) || '-';
                const paciente = safe(el.getAttribute('data-paciente')) || '-';
                const fecha = safe(el.getAttribute('data-fecha')) || '-';
                const hora = safe(el.getAttribute('data-hora')) || '-';
                const qf = safe(el.getAttribute('data-quirofano'));
                const detalle = safe(el.getAttribute('data-detalle'));
                const link = safe(el.getAttribute('data-link')) || '#';
                const isProcedimiento = tipo === 'PROCEDIMIENTO';

                dlgTitle.textContent = isProcedimiento ? 'PROCEDIMIENTO / CIRUGÍA' : 'CONSULTA';
                dlgSub.textContent = titulo;

                dlgPaciente.textContent = paciente;
                dlgTipo.textContent = titulo;

                dlgFecha.textContent = fecha;
                dlgHora.textContent = hora;

                if (isProcedimiento){
                    dlgExtraField.classList.remove('md-field--hidden');
                    dlgExtraLabel.textContent = 'Quirófano';
                    dlgExtraValue.textContent = qf || 'Por asignar';
                } else {
                    dlgExtraField.classList.add('md-field--hidden');
                    dlgExtraLabel.textContent = 'Quirófano';
                    dlgExtraValue.textContent = '—';
                }

                dlgDetalle.innerHTML = buildSummaryRows(detalle, titulo, paciente, fecha, hora, qf, isProcedimiento);
                dlgGo.href = link;

                if (typeof dlg.showModal === 'function') dlg.showModal();
            }

            function closeDlg(){
                if (dlg.open) dlg.close();
            }

            document.addEventListener('click', function(ev){
                const onlyBtn = ev.target.closest('.js-open-only');
                if (onlyBtn) {
                    ev.preventDefault();
                    const card = onlyBtn.closest('.js-open-modal');
                    if (card) openFrom(card);
                    return;
                }

                const directGo = ev.target.closest('.js-direct-go');
                if (directGo) return;

                const card = ev.target.closest('.js-open-modal');
                if (card) openFrom(card);
            });

            btnClose.addEventListener('click', closeDlg);
            btnCancel.addEventListener('click', closeDlg);

            document.addEventListener('keydown', function(ev){
                if (ev.key === 'Escape') closeDlg();
            });
        })();
(() => {
    const pageSize = 3;
    for (const panel of document.querySelectorAll('.db-panel')) {
        const previous = panel.querySelector('[data-db-prev]');
        if (!previous) continue;

        const rows = [...panel.querySelectorAll('.db-item')];
        const next = panel.querySelector('[data-db-next]');
        const status = panel.querySelector('[data-db-page]');
        const total = Math.ceil(rows.length / pageSize);
        let page = 0;

        function showPage() {
            const start = page * pageSize;
            rows.forEach((row, index) => { row.hidden = index < start || index >= start + pageSize; });
            status.textContent = 'Página ' + (page + 1) + ' de ' + total;
            previous.disabled = page === 0;
            next.disabled = page === total - 1;
        }

        previous.addEventListener('click', () => {
            page--;
            showPage();
            if (previous.disabled) next.focus();
        });
        next.addEventListener('click', () => {
            page++;
            showPage();
            if (next.disabled) previous.focus();
        });
        showPage();
    }
})();
