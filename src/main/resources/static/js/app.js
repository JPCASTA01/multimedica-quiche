// Global UI behaviors (MEDIDENT)

document.addEventListener('DOMContentLoaded', () => {
    const sidebar = document.querySelector('.sidebar');
    const layout = document.querySelector('.layout');
    const sidebarToggles = document.querySelectorAll('[data-toggle-sidebar], [data-sidebar-toggle]');

    let backdrop = document.querySelector('.backdrop');
    if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.className = 'backdrop';
        backdrop.setAttribute('aria-hidden', 'true');
        document.body.appendChild(backdrop);
    }

    const DESKTOP_BASE_WIDTH = 1280;

    const isDesktopOnly = () => document.body.classList.contains('app-desktop-only');
    const isTouchLike = () =>
        window.matchMedia('(pointer: coarse)').matches ||
        'ontouchstart' in window ||
        (navigator.maxTouchPoints || 0) > 0;

    function syncDesktopViewportMode() {
        if (!isDesktopOnly()) {
            document.body.classList.remove('desktop-touch-pan');
            document.body.style.removeProperty('--desktop-base-width');
            document.body.style.removeProperty('--desktop-stage-width');
            document.body.style.removeProperty('--desktop-stage-height');
            return;
        }

        const shouldUseDesktopPan = isTouchLike() && window.innerWidth < DESKTOP_BASE_WIDTH;

        document.body.style.setProperty('--desktop-base-width', String(DESKTOP_BASE_WIDTH));
        document.body.classList.toggle('desktop-touch-pan', shouldUseDesktopPan);

        if (shouldUseDesktopPan) {
            document.body.style.setProperty('--desktop-stage-width', `${DESKTOP_BASE_WIDTH}px`);
            document.body.style.setProperty('--desktop-stage-height', '100%');
        } else {
            document.body.style.setProperty('--desktop-stage-width', '100%');
            document.body.style.setProperty('--desktop-stage-height', '100dvh');
        }
    }

    function syncSidebarState() {
        if (!layout || !sidebar) return;

        layout.classList.toggle('sidebar-expanded', sidebar.classList.contains('expanded'));
        backdrop.classList.remove('show');
        document.body.classList.remove('sidebar-open');
    }

    const openSidebar = () => {
        if (!sidebar) return;
        sidebar.classList.add('expanded');
        syncSidebarState();
    };

    const closeSidebar = () => {
        if (!sidebar) return;
        sidebar.classList.remove('expanded');
        syncSidebarState();
    };

    const toggleSidebar = () => {
        if (!sidebar) return;
        sidebar.classList.toggle('expanded');
        syncSidebarState();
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

    backdrop.addEventListener('click', () => {
        backdrop.classList.remove('show');
        document.body.classList.remove('sidebar-open');
    });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            closeSidebar();

            document.querySelectorAll('.stock-alerts[open], .agenda-menu[open], .user-menu[open]').forEach((el) => {
                el.removeAttribute('open');
            });
        }
    });

    function handleResponsiveRefresh() {
        syncDesktopViewportMode();
        syncSidebarState();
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

    syncDesktopViewportMode();
    syncSidebarState();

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

    const detailsMenus = document.querySelectorAll('.stock-alerts, .agenda-menu, .user-menu');
    detailsMenus.forEach((menu) => {
        const summary = menu.querySelector('summary');
        if (!summary) return;

        summary.addEventListener('click', () => {
            detailsMenus.forEach((other) => {
                if (other !== menu) {
                    other.removeAttribute('open');
                }
            });
        });
    });

    document.addEventListener('click', (e) => {
        const insideDetails = e.target.closest('.stock-alerts, .agenda-menu, .user-menu');
        if (insideDetails) return;

        detailsMenus.forEach((menu) => menu.removeAttribute('open'));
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

    const inlineMoneyEditors = document.querySelectorAll('.js-inline-money-editor');

    inlineMoneyEditors.forEach((editor) => {
        const editBtn = editor.querySelector('.js-inline-money-edit');
        const form = editor.querySelector('.gm-money-form');
        const input = editor.querySelector('.gm-money-input');

        if (!editBtn || !form || !input) return;

        const openEditor = () => {
            editor.classList.add('is-editing');
            input.dataset.originalValue = input.value || '';
            requestAnimationFrame(() => {
                input.focus();
                input.select();
            });
        };

        const closeEditor = (restoreOriginal) => {
            if (restoreOriginal) {
                input.value = input.dataset.originalValue || input.value || '';
            }
            editor.classList.remove('is-editing');
        };

        const submitIfNeeded = () => {
            const current = (input.value || '').trim();
            const original = (input.dataset.originalValue || '').trim();

            if (!current) {
                closeEditor(true);
                return;
            }

            if (current === original) {
                closeEditor(false);
                return;
            }

            form.requestSubmit();
        };

        editBtn.addEventListener('click', (e) => {
            e.preventDefault();
            e.stopPropagation();
            openEditor();
        });

        input.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') {
                e.preventDefault();
                submitIfNeeded();
                return;
            }

            if (e.key === 'Escape') {
                e.preventDefault();
                closeEditor(true);
            }
        });

        input.addEventListener('blur', () => {
            setTimeout(() => {
                if (editor.contains(document.activeElement)) return;
                submitIfNeeded();
            }, 120);
        });

        form.addEventListener('submit', () => {
            editor.classList.remove('is-editing');
        });
    });
});