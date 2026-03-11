// Global UI behaviors (MEDIDENT)

document.addEventListener('DOMContentLoaded', () => {
    // ------------------------------------------------------------
    // Sidebar toggle (mobile drawer + desktop click expand)
    // ------------------------------------------------------------
    const sidebar = document.querySelector('.sidebar');

    // Acepta ambos (por compatibilidad). El canonico es data-toggle-sidebar.
    const sidebarToggles = document.querySelectorAll('[data-toggle-sidebar], [data-sidebar-toggle]');

    // Backdrop (crea si no existe)
    let backdrop = document.querySelector('.backdrop');
    if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.className = 'backdrop';
        document.body.appendChild(backdrop);
    }

    // ✅ Unificado con topbar/sidebar (980px)
    const isMobile = () => window.matchMedia('(max-width: 980px)').matches;

    const openSidebar = () => {
        if (!sidebar) return;
        sidebar.classList.add('expanded');

        if (isMobile()) {
            backdrop.classList.add('show');
            document.body.classList.add('sidebar-open');
        }
    };

    const closeSidebar = () => {
        if (!sidebar) return;
        sidebar.classList.remove('expanded');

        backdrop.classList.remove('show');
        document.body.classList.remove('sidebar-open');
    };

    const toggleSidebar = () => {
        if (!sidebar) return;
        const willOpen = !sidebar.classList.contains('expanded');
        if (willOpen) openSidebar();
        else closeSidebar();
    };

    // Click en cualquier toggle (topbar o sidebar)
    if (sidebar && sidebarToggles.length) {
        sidebarToggles.forEach((btn) => {
            btn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                toggleSidebar();
            });
        });
    }

    // Click en backdrop cierra
    backdrop.addEventListener('click', () => closeSidebar());

    // ESC cierra
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closeSidebar();
    });

    // Si cambia a desktop, quitar backdrop/lock y dejar el sidebar sin "drawer"
    window.addEventListener('resize', () => {
        if (!isMobile()) {
            backdrop.classList.remove('show');
            document.body.classList.remove('sidebar-open');
            // Mantenemos expanded en desktop si el usuario lo dejó así.
        } else {
            // En mobile si el sidebar está abierto, asegurar backdrop/lock
            if (sidebar && sidebar.classList.contains('expanded')) {
                backdrop.classList.add('show');
                document.body.classList.add('sidebar-open');
            }
        }
    });

    // ------------------------------------------------------------
    // Dropdowns (simple)
    // ------------------------------------------------------------
    const dropdowns = document.querySelectorAll('.dropdown');
    dropdowns.forEach((dd) => {
        const trigger = dd.querySelector('.dropdown-trigger');
        const menu = dd.querySelector('.dropdown-menu');
        if (!trigger || !menu) return;

        trigger.addEventListener('click', (e) => {
            e.stopPropagation();
            // close others
            dropdowns.forEach((o) => {
                if (o !== dd) o.classList.remove('open');
            });
            dd.classList.toggle('open');
        });
    });

    document.addEventListener('click', () => {
        dropdowns.forEach((dd) => dd.classList.remove('open'));
    });

    // ------------------------------------------------------------
    // Confirm modal (blur) for any element with [data-confirm]
    // ------------------------------------------------------------
    function ensureConfirmModal() {
        if (document.getElementById('md-confirm-overlay')) return;

        const style = document.createElement('style');
        style.textContent = `
      .md-confirm-overlay{
        position:fixed; inset:0;
        background: rgba(0,0,0,.35);
        backdrop-filter: blur(10px);
        display:none;
        align-items:center;
        justify-content:center;
        z-index: 9999;
        padding: 20px;
      }
      .md-confirm-overlay.open{ display:flex; }
      .md-confirm-card{
        width:min(520px, 100%);
        background:#fff;
        border-radius: 16px;
        box-shadow: 0 18px 60px rgba(0,0,0,.28);
        padding: 18px 18px 14px;
      }
      .md-confirm-title{
        font-size: 18px;
        font-weight: 800;
        margin: 0 0 6px 0;
        color:#0f172a;
      }
      .md-confirm-message{
        margin: 0 0 14px 0;
        color:#334155;
        line-height: 1.4;
      }
      .md-confirm-actions{
        display:flex;
        gap:10px;
        justify-content:flex-end;
      }
      .md-confirm-actions .btn{
        min-width: 110px;
      }
    `;
        document.head.appendChild(style);

        const overlay = document.createElement('div');
        overlay.id = 'md-confirm-overlay';
        overlay.className = 'md-confirm-overlay';
        overlay.innerHTML = `
      <div class="md-confirm-card" role="dialog" aria-modal="true" aria-label="Confirmacion">
        <p class="md-confirm-title" id="mdConfirmTitle">Confirmar</p>
        <p class="md-confirm-message" id="mdConfirmMessage">Estas seguro?</p>
        <div class="md-confirm-actions">
          <button type="button" class="btn btn-secondary" id="mdConfirmCancel">Cancelar</button>
          <button type="button" class="btn btn-danger" id="mdConfirmOk">Confirmar</button>
        </div>
      </div>
    `;
        document.body.appendChild(overlay);

        overlay.addEventListener('click', (e) => {
            if (e.target === overlay) closeConfirm();
        });

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') closeConfirm();
        });
    }

    let pendingAction = null;

    function openConfirm(opts) {
        ensureConfirmModal();
        const overlay = document.getElementById('md-confirm-overlay');
        const msg = document.getElementById('mdConfirmMessage');
        const ok = document.getElementById('mdConfirmOk');
        const cancel = document.getElementById('mdConfirmCancel');

        msg.textContent = opts.message || 'Estas seguro?';
        ok.textContent = opts.confirmText || 'Confirmar';

        ok.classList.remove('btn-danger', 'btn-primary', 'btn-success');
        ok.classList.add(opts.confirmClass || 'btn-danger');

        pendingAction = opts.onConfirm || null;

        ok.onclick = () => {
            const fn = pendingAction;
            pendingAction = null;
            closeConfirm();
            if (typeof fn === 'function') fn();
        };

        cancel.onclick = () => {
            pendingAction = null;
            closeConfirm();
        };

        overlay.classList.add('open');
    }

    function closeConfirm() {
        const overlay = document.getElementById('md-confirm-overlay');
        if (overlay) overlay.classList.remove('open');
    }

    document.addEventListener('click', (e) => {
        const el = e.target.closest('[data-confirm]');
        if (!el) return;

        e.preventDefault();
        e.stopPropagation();

        const message = el.getAttribute('data-confirm-message') || 'Estas seguro?';
        const confirmText = el.getAttribute('data-confirm-confirmtext') || 'Confirmar';
        const confirmClass = el.getAttribute('data-confirm-confirmclass') || 'btn-danger';

        const form = el.closest('form');
        if (form) {
            openConfirm({
                message,
                confirmText,
                confirmClass,
                onConfirm: () => form.submit()
            });
            return;
        }

        if (el.tagName === 'A' && el.href) {
            const href = el.href;
            openConfirm({
                message,
                confirmText,
                confirmClass,
                onConfirm: () => { window.location.href = href; }
            });
        }
    });

    // ------------------------------------------------------------
    // Scroll to hash with offset
    // ------------------------------------------------------------
    function scrollToHashWithOffset() {
        const hash = window.location.hash;
        if (!hash) return;

        const target = document.querySelector(hash);
        if (!target) return;

        requestAnimationFrame(() => {
            const y = target.getBoundingClientRect().top + window.pageYOffset;
            const offset = 90;
            window.scrollTo({ top: Math.max(0, y - offset), behavior: 'smooth' });
        });
    }
    scrollToHashWithOffset();
});
