
    const InsumosView = (() => {
      const searchInput = document.getElementById('liveSearch');
      const rows = Array.from(document.querySelectorAll('.insumo-row'));
      const resultsHint = document.getElementById('resultsHint');
      const emptySearchRow = document.getElementById('emptySearchRow');

      const importModal = document.getElementById('importModalInsumos');
      const deleteModal = document.getElementById('deleteModalInsumos');
      const deleteForm = document.getElementById('deleteFormInsumos');
      const deleteName = document.getElementById('deleteNameInsumos');

      function normalize(text){
        return (text || '')
                .toString()
                .toLowerCase()
                .normalize('NFD')
                .replace(/[\u0300-\u036f]/g, '');
      }

      function filterRows(){
        if (!searchInput) return;

        const term = normalize(searchInput.value.trim());
        let visibleCount = 0;

        rows.forEach(row => {
          const text = normalize(row.getAttribute('data-search'));
          const match = !term || text.includes(term);
          row.classList.toggle('hidden-row', !match);
          if (match) visibleCount++;
        });

        if (rows.length === 0) {
          if (resultsHint) {
            resultsHint.textContent = 'No hay registros cargados.';
          }
          return;
        }

        if (visibleCount === 0) {
          if (emptySearchRow) emptySearchRow.classList.remove('hidden-row');
          if (resultsHint) resultsHint.textContent = '0 resultados encontrados.';
        } else {
          if (emptySearchRow) emptySearchRow.classList.add('hidden-row');
          if (resultsHint) {
            resultsHint.textContent = term
                    ? 'Resultados encontrados: ' + visibleCount
                    : 'Mostrando todos los registros.';
          }
        }
      }

      function openImport(){
        importModal.classList.add('open');
      }

      function closeImport(){
        importModal.classList.remove('open');
      }

      function openDelete(btn){
        const id = btn.getAttribute('data-id');
        const titulo = btn.getAttribute('data-titulo') || 'Registro';

        deleteForm.setAttribute('action', '/medicamentos/insumos/' + id + '/eliminar');
        deleteName.textContent = titulo;
        deleteModal.classList.add('open');
      }

      function closeDelete(){
        deleteModal.classList.remove('open');
      }

      if (searchInput) {
        searchInput.addEventListener('input', filterRows);
      }

      document.addEventListener('keydown', function(e){
        if (e.key === 'Escape') {
          closeImport();
          closeDelete();
        }
      });

      filterRows();

      return {
        openImport,
        closeImport,
        openDelete,
        closeDelete
      };
    })();
  