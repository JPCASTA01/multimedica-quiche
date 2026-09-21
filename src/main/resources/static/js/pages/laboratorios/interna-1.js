
    const InvLab = (() => {
      const importModal = document.getElementById('importModalLab');
      const deleteModal = document.getElementById('deleteModalLab');
      const fileInput = document.getElementById('fileInputLab');
      const fileName = document.getElementById('fileNameLab');
      const dropzone = document.getElementById('dropzoneLab');
      const deleteForm = document.getElementById('deleteFormLab');
      const deleteName = document.getElementById('deleteNameLab');

      function openImport(){
        importModal.classList.add('show');
      }

      function closeImport(){
        importModal.classList.remove('show');
      }

      function pickFile(){
        fileInput.click();
      }

      function openDelete(btn){
        const id = btn.getAttribute('data-id');
        const nombre = btn.getAttribute('data-nombre') || 'Registro';
        deleteForm.setAttribute('action', '/inventario/laboratorios/eliminar/' + id);
        deleteName.textContent = nombre;
        deleteModal.classList.add('show');
      }

      function closeDelete(){
        deleteModal.classList.remove('show');
      }

      if (fileInput) {
        fileInput.addEventListener('change', () => {
          const f = fileInput.files && fileInput.files[0];
          fileName.textContent = f ? f.name : 'Debe llamarse: plantilla_laboratorios.xlsx';
        });
      }

      if (dropzone) {
        ['dragenter', 'dragover'].forEach(evt =>
                dropzone.addEventListener(evt, e => {
                  e.preventDefault();
                  e.stopPropagation();
                  dropzone.classList.add('is-drag');
                })
        );

        ['dragleave', 'drop'].forEach(evt =>
                dropzone.addEventListener(evt, e => {
                  e.preventDefault();
                  e.stopPropagation();
                  dropzone.classList.remove('is-drag');
                })
        );

        dropzone.addEventListener('drop', e => {
          const files = e.dataTransfer.files;
          if (files && files.length > 0) {
            fileInput.files = files;
            fileName.textContent = files[0].name;
          }
        });
      }

      return {
        openImport,
        closeImport,
        pickFile,
        openDelete,
        closeDelete
      };
    })();
  