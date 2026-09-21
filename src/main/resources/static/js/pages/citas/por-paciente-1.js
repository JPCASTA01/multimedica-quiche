
        function closeEmpty(){
            const m = document.getElementById('md-empty');
            if(m) m.classList.remove('show');
        }

        let _pendingForm = null;
        function openConfirm(form, message){
            _pendingForm = form;
            document.getElementById('md-message').textContent = message || 'Seguro que deseas eliminar este registro?';
            document.getElementById('md-confirm').classList.add('show');
            document.getElementById('md-confirm').setAttribute('aria-hidden', 'false');
            return false;
        }

        function closeConfirm(){
            _pendingForm = null;
            document.getElementById('md-confirm').classList.remove('show');
            document.getElementById('md-confirm').setAttribute('aria-hidden', 'true');
        }

        function confirmSubmit(){
            if(_pendingForm) _pendingForm.submit();
        }

        document.addEventListener('keydown', (e) => {
            if(e.key === 'Escape'){
                const c = document.getElementById('md-confirm');
                if(c && c.classList.contains('show')) closeConfirm();
                const e2 = document.getElementById('md-empty');
                if(e2 && e2.classList.contains('show')) closeEmpty();
            }
        });
    