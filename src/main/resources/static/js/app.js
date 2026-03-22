// Global UI behaviors (MEDIDENT)

document.addEventListener('DOMContentLoaded', () => {
    const sidebar = document.querySelector('.sidebar');
    const layout = document.querySelector('.layout');
    const sidebarToggles = document.querySelectorAll('[data-toggle-sidebar], [data-sidebar-toggle]');

    let backdrop = document.querySelector('.backdrop');
    if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.className = 'backdrop';
        document.body.appendChild(backdrop);
    }

    const DESKTOP_BASE_WIDTH = 1280;

    const isDesktopOnly = () => document.body.classList.contains('app-desktop-only');
    const isTouchLike = () =>
        window.matchMedia('(pointer: coarse)').matches ||
        'ontouchstart' in window ||
        (navigator.maxTouchPoints || 0) > 0;

    const isMobile = () => !isDesktopOnly() && window.matchMedia('(max-width: 980px)').matches;

    function syncDesktopViewportMode() {
        if (!isDesktopOnly()) return;

        const shouldUseDesktopPan = isTouchLike() && window.innerWidth < DESKTOP_BASE_WIDTH;

        document.body.style.setProperty('--desktop-base-width', String(DESKTOP_BASE_WIDTH));
        document.body.classList.toggle('desktop-touch-pan', shouldUseDesktopPan);

        if (shouldUseDesktopPan) {
            document.body.style.setProperty('--desktop-stage-width', `${DESKTOP_BASE_WIDTH}px`);
            document.body.style.setProperty('--desktop-stage-height', '100%');
            document.body.classList.remove('sidebar-open');
            backdrop.classList.remove('show');
        } else {
            document.body.style.setProperty('--desktop-stage-width', '100%');
            document.body.style.setProperty('--desktop-stage-height', '100%');
        }
    }

    const syncDesktopState = () => {
        if (!layout || !sidebar) return;

        if (isMobile()) {
            layout.classList.remove('sidebar-expanded');
            return;
        }

        if (sidebar.classList.contains('expanded')) {
            layout.classList.add('sidebar-expanded');
        } else {
            layout.classList.remove('sidebar-expanded');
        }
    };

    const openSidebar = () => {
        if (!sidebar) return;

        sidebar.classList.add('expanded');

        if (isMobile()) {
            backdrop.classList.add('show');
            document.body.classList.add('sidebar-open');
        } else {
            layout?.classList.add('sidebar-expanded');
        }
    };

    const closeSidebar = () => {
        if (!sidebar) return;

        sidebar.classList.remove('expanded');
        backdrop.classList.remove('show');
        document.body.classList.remove('sidebar-open');
        layout?.classList.remove('sidebar-expanded');
    };

    const toggleSidebar = () => {
        if (!sidebar) return;

        if (sidebar.classList.contains('expanded')) {
            closeSidebar();
        } else {
            openSidebar();
        }
    };

    if (sidebar && sidebarToggles.length) {
        sidebarToggles.forEach((btn) => {
            btn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                toggleSidebar();
            });
        });
    }

    backdrop.addEventListener('click', () => closeSidebar());

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closeSidebar();
    });

    function handleResponsiveRefresh() {
        if (sidebar) {
            if (!isMobile()) {
                backdrop.classList.remove('show');
                document.body.classList.remove('sidebar-open');
                syncDesktopState();
            } else {
                layout?.classList.remove('sidebar-expanded');

                if (sidebar.classList.contains('expanded')) {
                    backdrop.classList.add('show');
                    document.body.classList.add('sidebar-open');
                }
            }
        }

        syncDesktopViewportMode();
    }

    let responsiveRefreshRaf = null;

    function queueResponsiveRefresh() {
        if (responsiveRefreshRaf) {
            cancelAnimationFrame(responsiveRefreshRaf);
        }
        responsiveRefreshRaf = requestAnimationFrame(() => {
            handleResponsiveRefresh();
            responsiveRefreshRaf = null;
        });
    }

    window.addEventListener('resize', queueResponsiveRefresh, { passive: true });
    window.addEventListener('orientationchange', () => {
        setTimeout(handleResponsiveRefresh, 120);
    }, { passive: true });

    syncDesktopState();
    syncDesktopViewportMode();

    const dropdowns = document.querySelectorAll('.dropdown');
    dropdowns.forEach((dd) => {
        const trigger = dd.querySelector('.dropdown-trigger');
        const menu = dd.querySelector('.dropdown-menu');
        if (!trigger || !menu) return;

        trigger.addEventListener('click', (e) => {
            e.stopPropagation();

            dropdowns.forEach((o) => {
                if (o !== dd) o.classList.remove('open');
            });

            dd.classList.toggle('open');
        });
    });

    document.addEventListener('click', () => {
        dropdowns.forEach((dd) => dd.classList.remove('open'));
    });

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

    function scrollToHashWithOffset() {
        const hash = window.location.hash;
        if (!hash) return;

        const target = document.querySelector(hash);
        if (!target) return;

        requestAnimationFrame(() => {
            const page = document.querySelector('.page');
            if (!page) return;

            const canScrollInsidePage = page.scrollHeight > page.clientHeight && getComputedStyle(page).overflowY !== 'visible';

            if (canScrollInsidePage) {
                const targetTop = target.getBoundingClientRect().top;
                const pageTop = page.getBoundingClientRect().top;
                const currentScroll = page.scrollTop;
                const offset = 20;

                page.scrollTo({
                    top: currentScroll + (targetTop - pageTop) - offset,
                    behavior: 'smooth'
                });
                return;
            }

            const absoluteTop = target.getBoundingClientRect().top + window.scrollY - 20;
            window.scrollTo({
                top: absoluteTop,
                behavior: 'smooth'
            });
        });
    }

    scrollToHashWithOffset();
});