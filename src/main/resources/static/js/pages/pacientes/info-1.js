
                (function () {
                    const form = document.getElementById('frmEditarPaciente');
                    const btn = document.getElementById('btnGuardarCambiosPaciente');
                    const inputFoto = document.getElementById('fotoPerfil');

                    if (form && btn) {
                        form.addEventListener('submit', function () {
                            btn.disabled = true;
                            btn.dataset.originalText = btn.textContent;
                            btn.textContent = 'Guardando...';
                        });
                    }

                    if (!inputFoto) return;

                    inputFoto.addEventListener('change', function () {
                        const file = this.files && this.files[0] ? this.files[0] : null;
                        if (!file) return;

                        const avatar = document.querySelector('.perfil-avatar');
                        if (!avatar) return;

                        let img = avatar.querySelector('img');
                        let span = avatar.querySelector('span');

                        if (!img) {
                            img = document.createElement('img');
                            img.alt = 'Vista previa foto de perfil';
                            avatar.appendChild(img);
                        }

                        const reader = new FileReader();
                        reader.onload = function (e) {
                            img.src = e.target.result;
                            img.style.display = 'block';
                            if (span) span.style.display = 'none';
                        };
                        reader.readAsDataURL(file);
                    });
                })();
            