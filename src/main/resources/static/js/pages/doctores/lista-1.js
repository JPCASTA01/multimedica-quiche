
        const DoctorImport = (() => {
            const importModal = () => document.getElementById('importModalDoctores');
            const dropzone = () => document.getElementById('doctorDropzone');
            const fileInput = () => document.getElementById('doctorFileInput');
            const fileName = () => document.getElementById('doctorFileName');

            const deleteModal = () => document.getElementById('deleteModalDoctor');
            const deleteForm = () => document.getElementById('deleteDoctorForm');
            const deleteName = () => document.getElementById('deleteDoctorName');

            const openImport = () => importModal().classList.add('open');
            const closeImport = () => importModal().classList.remove('open');

            const pickFile = () => fileInput().click();

            const setFileName = (file) => {
                if (!file) {
                    fileName().textContent = "Plantilla sugerida: plantilla_doctores.xlsx";
                    return;
                }
                fileName().textContent = file.name;
            };

            const openDelete = (btn) => {
                const id = btn.getAttribute('data-id');
                const nombre = btn.getAttribute('data-nombre') || 'Doctor';

                deleteName().textContent = nombre;
                deleteForm().action = `/doctores/${id}/eliminar`;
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
    