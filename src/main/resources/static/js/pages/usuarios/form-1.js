
        (function(){
            const rolInput = document.getElementById('rolSelect');
            const tiles = document.getElementById('modulosTiles');
            const modulesWrap = document.getElementById('modulosPermisosWrap');
            const permisosSection = document.getElementById('permisosSection');
            const moduleChecks = Array.from(document.querySelectorAll('.u-tile-check[data-module-name]'));
            const submodules = Array.from(document.querySelectorAll('.u-submodule-check[data-submodule-parent]'));
            const submodulePanels = Array.from(document.querySelectorAll('[data-submodule-group]'));
            const moduloInicialSelect = document.getElementById('moduloInicialSelect');
            const activoSwitchCard = document.getElementById('activoSwitchCard');
            const activoSwitchInput = document.getElementById('activoSwitchInput');
            const usuarioForm = document.getElementById('usuarioForm');
            const guardarUsuarioBtn = document.getElementById('guardarUsuarioBtn');

            function getModuleCheck(moduleName){
                return moduleChecks.find(cb => cb.dataset.moduleName === moduleName) || null;
            }

            function syncModuleTiles(){
                if(!tiles) return;
                tiles.querySelectorAll('[data-tile="true"]').forEach(tile => {
                    const cb = tile.querySelector('.u-tile-check');
                    if(!cb) return;
                    tile.classList.toggle('is-checked', cb.checked);
                });
            }

            function syncSubmoduleTiles(){
                submodules.forEach(cb => {
                    const card = cb.closest('.u-submodule-switch');
                    if(!card) return;
                    card.classList.toggle('is-on', cb.checked);
                });
            }

            function syncPanels(){
                submodulePanels.forEach(panel => {
                    const parentName = panel.dataset.submoduleGroup;
                    const parentCheck = getModuleCheck(parentName);
                    if (!parentCheck) return;

                    const children = submodules.filter(cb => cb.dataset.submoduleParent === parentName);
                    const anyChecked = children.some(cb => cb.checked);

                    if (anyChecked && !parentCheck.checked) {
                        parentCheck.checked = true;
                    }

                    if (!parentCheck.checked) {
                        children.forEach(cb => {
                            cb.checked = false;
                        });
                    }

                    panel.classList.toggle('is-hidden', !parentCheck.checked);
                    panel.classList.toggle('is-active', parentCheck.checked);
                });

                syncSubmoduleTiles();
                syncModuloInicial();
            }

            function syncModuloInicial(){
                if (!moduloInicialSelect) return;

                const enabledModules = new Set(
                    moduleChecks.filter(cb => cb.checked).map(cb => cb.value)
                );

                Array.from(moduloInicialSelect.options).forEach(option => {
                    if (!option.value) return;
                    option.disabled = !enabledModules.has(option.value);
                });

                if (moduloInicialSelect.value && !enabledModules.has(moduloInicialSelect.value)) {
                    moduloInicialSelect.value = '';
                }
            }

            function refreshAdmin(){
                const isAdmin = rolInput && (rolInput.value || '').trim().toUpperCase() === 'ADMIN';
                if (permisosSection) {
                    permisosSection.classList.toggle('u-permissions-hidden', isAdmin);
                }

                syncModuleTiles();
                syncPanels();
            }

            if (tiles) {
                tiles.querySelectorAll('[data-tile="true"]').forEach(tile => {
                    const cb = tile.querySelector('.u-tile-check[data-module-name]');
                    if(!cb) return;

                    tile.classList.toggle('is-checked', cb.checked);

                    cb.addEventListener('change', () => {
                        tile.classList.toggle('is-checked', cb.checked);
                        syncModuleTiles();
                        syncPanels();
                    });

                });
            }

            if (modulesWrap && submodules.length) {
                submodules.forEach(cb => {
                    cb.addEventListener('change', () => {
                        if (cb.checked) {
                            const parentCheck = getModuleCheck(cb.dataset.submoduleParent);
                            if (parentCheck && !parentCheck.checked) {
                                parentCheck.checked = true;
                            }
                        }
                        syncModuleTiles();
                        syncPanels();
                    });

                });

                syncPanels();
            }

            function syncActivoSwitch(){
                if (!activoSwitchCard || !activoSwitchInput) return;
                activoSwitchCard.classList.toggle('is-on', activoSwitchInput.checked);
                activoSwitchCard.setAttribute('aria-pressed', activoSwitchInput.checked ? 'true' : 'false');
            }

            if (activoSwitchCard && activoSwitchInput) {
                activoSwitchCard.addEventListener('click', (e) => {
                    e.preventDefault();
                    activoSwitchInput.checked = !activoSwitchInput.checked;
                    activoSwitchInput.dispatchEvent(new Event('change', { bubbles: true }));
                });

                activoSwitchCard.addEventListener('keydown', (e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        activoSwitchInput.checked = !activoSwitchInput.checked;
                        activoSwitchInput.dispatchEvent(new Event('change', { bubbles: true }));
                    }
                });

                activoSwitchInput.addEventListener('change', syncActivoSwitch);
                syncActivoSwitch();
            }

            if (rolInput) {
                rolInput.addEventListener('change', refreshAdmin);
                refreshAdmin();
            } else {
                syncModuleTiles();
                syncPanels();
            }

            if (usuarioForm && guardarUsuarioBtn && guardarUsuarioBtn.dataset.editMode === 'true') {
                guardarUsuarioBtn.addEventListener('click', function (event) {
                    event.preventDefault();
                    guardarUsuarioBtn.disabled = true;
                    HTMLFormElement.prototype.submit.call(usuarioForm);
                });
            }

        })();
    