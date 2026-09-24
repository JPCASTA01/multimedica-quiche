(() => {
    const form = document.getElementById('rifAutoForm');
    if (!form) return;
    const desde = document.getElementById('rifDesde');
    const hasta = document.getElementById('rifHasta');
    const buttons = [...document.querySelectorAll('[data-col-filter]')];
    const dialog = document.getElementById('rifFilterDialog');
    const list = document.getElementById('rifFilterOptions');
    const search = document.getElementById('rifFilterSearch');
    const params = new URLSearchParams(location.search);
    const normalize = value => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleUpperCase().trim();
    let activeButton;
    let checks = [];

    function syncDates() {
        const single = form.querySelector('[name="fechaModo"]:checked').value === 'dia';
        document.getElementById('rifHastaField').hidden = single;
        document.getElementById('rifDesdeLabel').textContent = single ? 'Fecha' : 'Desde';
    }
    form.querySelectorAll('[name="fechaModo"]').forEach(radio => radio.addEventListener('change', syncDates));
    desde.addEventListener('change', syncDates);
    form.addEventListener('submit', () => {
        if (form.querySelector('[name="fechaModo"]:checked').value === 'dia') hasta.value = desde.value;
    });
    syncDates();

    function setFilter(index, value) {
        const name = `tf${index}`;
        let input = form.querySelector(`[name="${name}"]`);
        if (!input) {
            input = document.createElement('input');
            input.type = 'hidden';
            input.name = name;
            form.append(input);
        }
        input.value = value;
    }
    function close() { dialog.close(); }
    dialog.addEventListener('close', () => {
        activeButton?.setAttribute('aria-expanded', 'false');
        activeButton?.focus();
    });
    document.getElementById('rifFilterCancel').addEventListener('click', close);
    dialog.addEventListener('click', event => { if (event.target === dialog) close(); });

    buttons.forEach(button => {
        const index = button.dataset.colFilter;
        const raw = params.get(`tf${index}`);
        if (raw) {
            button.classList.add('is-filtered');
            button.title = `${button.dataset.label}: filtro aplicado`;
        }
        button.addEventListener('click', () => {
            activeButton = button;
            button.setAttribute('aria-expanded', 'true');
            document.getElementById('rifFilterTitle').textContent = `Filtrar ${button.dataset.label}`;
            search.value = '';
            list.replaceChildren();
            let selected;
            if (raw?.startsWith('[')) {
                try { selected = new Set(JSON.parse(raw)); } catch { selected = new Set(); }
            }
            const values = [...document.querySelector(`[data-filter-options="${index}"]`).options].map(option => option.value);
            selected?.forEach(value => { if (typeof value === 'string' && !values.includes(value)) values.push(value); });
            checks = values.map(value => {
                const label = document.createElement('label');
                const check = document.createElement('input');
                check.type = 'checkbox';
                check.value = value;
                check.checked = selected ? selected.has(value) : !raw || normalize(value).includes(normalize(raw));
                const text = document.createElement('span');
                text.textContent = value || '(Vacío)';
                label.append(check, text);
                list.append(label);
                return check;
            });
            if (!checks.length) list.textContent = 'No hay valores en este periodo.';
            dialog.showModal();
            search.focus();
        });
    });
    search.addEventListener('input', () => {
        const query = normalize(search.value);
        checks.forEach(check => { check.parentElement.hidden = !normalize(check.value).includes(query); });
    });
    document.getElementById('rifSelectAll').addEventListener('click', () => {
        checks.filter(check => !check.parentElement.hidden).forEach(check => { check.checked = true; });
    });
    document.getElementById('rifSelectNone').addEventListener('click', () => {
        checks.forEach(check => { check.checked = false; });
    });
    function apply() {
        const selected = checks.filter(check => check.checked).map(check => check.value);
        setFilter(activeButton.dataset.colFilter, selected.length === checks.length ? '' : JSON.stringify(selected));
        close();
        form.requestSubmit();
    }
    document.getElementById('rifFilterForm').addEventListener('submit', event => {
        event.preventDefault();
        apply();
    });
    dialog.addEventListener('keydown', event => {
        if (event.key === 'Enter' && event.target.tagName !== 'BUTTON' && !event.isComposing) {
            event.preventDefault();
            apply();
        }
    });
    document.getElementById('rifClearFilters').addEventListener('click', () => {
        buttons.forEach(button => setFilter(button.dataset.colFilter, ''));
        try { localStorage.removeItem('contabilidad.reporteInsumosFarmacia.tableFilters.v1'); } catch { /* Optional storage. */ }
        form.requestSubmit();
    });
})();
