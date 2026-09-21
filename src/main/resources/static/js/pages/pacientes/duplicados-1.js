
        let _pendingConfirmForm = null;

        function openConfirmAction(form, title, message){
            _pendingConfirmForm = form;
            document.getElementById('md-confirm-title').textContent = title || 'Confirmar acción';
            document.getElementById('md-confirm-body').textContent = message || 'Confirma para continuar.';
            const modal = document.getElementById('md-confirm-action');
            modal.classList.add('show');
            modal.setAttribute('aria-hidden', 'false');
        }

        function closeConfirmAction(){
            _pendingConfirmForm = null;
            const modal = document.getElementById('md-confirm-action');
            modal.classList.remove('show');
            modal.setAttribute('aria-hidden', 'true');
        }

        function submitConfirmAction(){
            if (_pendingConfirmForm) {
                _pendingConfirmForm.submit();
            }
        }

        document.querySelectorAll('.js-confirm-action').forEach(btn => {
            btn.addEventListener('click', function(e){
                e.preventDefault();
                const title = this.getAttribute('data-confirm-title');
                const message = this.getAttribute('data-confirm-message');
                openConfirmAction(this.form, title, message);
            });
        });

        (() => {
            const modal = document.getElementById('md-confirm-action');
            if (!modal) return;
            const backdrop = modal.querySelector('.md-backdrop');
            if (backdrop) backdrop.addEventListener('click', closeConfirmAction);
        })();

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                const modal = document.getElementById('md-confirm-action');
                if (modal && modal.classList.contains('show')) {
                    closeConfirmAction();
                }
            }
        });
    