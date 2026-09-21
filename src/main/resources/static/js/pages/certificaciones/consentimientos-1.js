
        (function(){
            const mDelete = document.getElementById('mDelete');
            const mDeleteTxt = document.getElementById('mDeleteTxt');
            const mDeleteForm = document.getElementById('mDeleteForm');

            const mEdit = document.getElementById('mEdit');
            const mEditForm = document.getElementById('mEditForm');
            const mEditNombre = document.getElementById('mEditNombre');

            function open(m){ if(m) m.classList.add('open'); }
            function close(m){ if(m) m.classList.remove('open'); }

            document.querySelectorAll('[data-close]').forEach(b=>{
                b.addEventListener('click', ()=>{
                    const id = b.getAttribute('data-close');
                    close(document.getElementById(id));
                });
            });

            document.addEventListener('keydown', (e)=>{
                if(e.key === 'Escape'){
                    close(mDelete);
                    close(mEdit);
                }
            });

            // Eliminar
            document.querySelectorAll('button[data-del-id]').forEach(btn=>{
                btn.addEventListener('click', ()=>{
                    const id = btn.getAttribute('data-del-id');
                    const nombre = btn.getAttribute('data-del-nombre') || '';
                    if(mDeleteTxt) mDeleteTxt.textContent = 'Se eliminará "' + nombre + '". ¿Deseas continuar?';
                    if(mDeleteForm) mDeleteForm.action = '/certificaciones/consentimientos/' + encodeURIComponent(id) + '/eliminar';
                    open(mDelete);
                });
            });

            // Editar
            document.querySelectorAll('button[data-edit-id]').forEach(btn=>{
                btn.addEventListener('click', ()=>{
                    const id = btn.getAttribute('data-edit-id');
                    const nombre = btn.getAttribute('data-edit-nombre') || '';
                    if(mEditNombre) mEditNombre.value = nombre;
                    if(mEditForm) mEditForm.action = '/certificaciones/consentimientos/' + encodeURIComponent(id) + '/editar';
                    open(mEdit);
                });
            });
        })();
    