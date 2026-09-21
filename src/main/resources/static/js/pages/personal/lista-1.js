
        const PersonalImport = (() => {
            const importModal = () => document.getElementById('importModalPersonal');
            const dropzone = () => document.getElementById('personalDropzone');
            const fileInput = () => document.getElementById('personalFileInput');
            const fileName = () => document.getElementById('personalFileName');

            const deleteModal = () => document.getElementById('deleteModalPersonal');
            const deleteForm = () => document.getElementById('deletePersonalForm');
            const deleteName = () => document.getElementById('deletePersonalName');

            const openImport = () => importModal().classList.add('open');
            const closeImport = () => importModal().classList.remove('open');
            const pickFile = () => fileInput().click();

            const setFileName = (file) => {
                if (!file) {
                    fileName().textContent = 'Plantilla sugerida: plantilla_personal.xlsx';
                    return;
                }
                fileName().textContent = file.name;
            };

            const openDelete = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Personal';
                deleteName().textContent = nombre;
                deleteForm().action = `/personal/${id}/eliminar`;
                deleteModal().classList.add('open');
            };

            const closeDelete = () => deleteModal().classList.remove('open');

            const bind = () => {
                const input = fileInput();
                input.addEventListener('change', () => setFileName(input.files?.[0]));

                const drop = dropzone();
                ['dragenter', 'dragover'].forEach(ev => drop.addEventListener(ev, (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    drop.classList.add('is-drag');
                }));

                ['dragleave', 'drop'].forEach(ev => drop.addEventListener(ev, (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    drop.classList.remove('is-drag');
                }));

                drop.addEventListener('drop', (e) => {
                    const file = e.dataTransfer.files?.[0];
                    if (!file) return;
                    input.files = e.dataTransfer.files;
                    setFileName(file);
                });
            };

            window.addEventListener('load', bind);
            return { openImport, closeImport, pickFile, openDelete, closeDelete };
        })();
    