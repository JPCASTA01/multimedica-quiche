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

    const MOBILE_BREAKPOINT = 980;
    const isMobileViewport = () => window.innerWidth <= MOBILE_BREAKPOINT;
    function syncDesktopViewportMode() {
        window.MedidentViewport?.refresh();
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
        syncTopbarPillsStartPosition();
    }

    function syncTopbarPillsStartPosition() {
        if (!isMobileViewport()) return;

        document.querySelectorAll('.tb-center').forEach((nav) => {
            nav.scrollLeft = 0;
        });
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
    syncTopbarPillsStartPosition();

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

    /* =========================
   MEDIDENT Date Picker Global
   ========================= */

    function formatIsoDate(date) {
        const y = date.getFullYear();
        const m = String(date.getMonth() + 1).padStart(2, '0');
        const d = String(date.getDate()).padStart(2, '0');
        return `${y}-${m}-${d}`;
    }

    function formatDisplayDate(iso) {
        if (!iso) return '';
        const [y, m, d] = iso.split('-');
        if (!y || !m || !d) return iso;
        return `${d}-${m}-${y}`;
    }

    function parseIsoDate(iso) {
        if (!iso) return null;
        const parts = iso.split('-').map(Number);
        if (parts.length !== 3 || parts.some(Number.isNaN)) return null;
        return new Date(parts[0], parts[1] - 1, parts[2], 12, 0, 0);
    }

    function sameDate(a, b) {
        return !!a && !!b
            && a.getFullYear() === b.getFullYear()
            && a.getMonth() === b.getMonth()
            && a.getDate() === b.getDate();
    }

    function buildCalendarDays(viewDate) {
        const year = viewDate.getFullYear();
        const month = viewDate.getMonth();

        const first = new Date(year, month, 1, 12, 0, 0);
        const last = new Date(year, month + 1, 0, 12, 0, 0);

        const startWeekDay = (first.getDay() + 6) % 7;
        const totalDays = last.getDate();

        const cells = [];

        for (let i = 0; i < startWeekDay; i++) {
            const prev = new Date(year, month, 1 - (startWeekDay - i), 12, 0, 0);
            cells.push({ date: prev, muted: true });
        }

        for (let day = 1; day <= totalDays; day++) {
            cells.push({ date: new Date(year, month, day, 12, 0, 0), muted: false });
        }

        while (cells.length % 7 !== 0) {
            const nextDay = cells.length - (startWeekDay + totalDays) + 1;
            const next = new Date(year, month + 1, nextDay, 12, 0, 0);
            cells.push({ date: next, muted: true });
        }

        return cells;
    }

    function getScrollableContainer() {
        const page = document.querySelector('.page');
        if (!page) return window;

        const pageStyle = getComputedStyle(page);
        const canScrollInsidePage =
            page.scrollHeight > page.clientHeight &&
            pageStyle.overflowY !== 'visible' &&
            pageStyle.overflowY !== 'hidden';

        return canScrollInsidePage ? page : window;
    }

    function getScrollRestoreKey() {
        return 'md-scroll-restore:' + window.location.pathname;
    }

    function saveScrollPosition() {
        try {
            const scroller = getScrollableContainer();
            const y = scroller === window
                ? (window.scrollY || window.pageYOffset || 0)
                : scroller.scrollTop;

            sessionStorage.setItem(getScrollRestoreKey(), String(y));
        } catch (e) {
        }
    }

    function restoreSavedScrollPosition() {
        try {
            const raw = sessionStorage.getItem(getScrollRestoreKey());
            if (!raw) return;

            sessionStorage.removeItem(getScrollRestoreKey());

            const y = Number(raw);
            if (!Number.isFinite(y)) return;

            const scroller = getScrollableContainer();

            requestAnimationFrame(() => {
                if (scroller === window) {
                    window.scrollTo({
                        top: y,
                        behavior: 'auto'
                    });
                } else {
                    scroller.scrollTo({
                        top: y,
                        behavior: 'auto'
                    });
                }
            });
        } catch (e) {
        }
    }

    function initMedidentDatePickers() {
        const pickers = Array.from(document.querySelectorAll('[data-md-date-picker]'));
        if (!pickers.length) return;

        let openPickerApi = null;
        let globalOverlay = document.querySelector('.md-date-global-overlay');

        if (!globalOverlay) {
            globalOverlay = document.createElement('button');
            globalOverlay.type = 'button';
            globalOverlay.className = 'md-date-global-overlay';
            globalOverlay.setAttribute('aria-label', 'Cerrar calendario');
            document.body.appendChild(globalOverlay);
        }

        const setGlobalOverlayVisible = (visible) => {
            if (!globalOverlay) return;
            globalOverlay.classList.toggle('is-active', !!visible);
        };

        const closeAllPickers = () => {
            pickers.forEach((picker) => {
                picker.classList.remove('is-open');
                picker.classList.remove('is-upward');

                const popover = picker.querySelector('[data-md-date-popover]');
                if (popover) popover.hidden = true;
            });

            document.body.classList.remove('md-date-open');
            setGlobalOverlayVisible(false);
            openPickerApi = null;
        };

        pickers.forEach((picker) => {
            const targetSelector = picker.getAttribute('data-target-input');
            const hiddenInput = targetSelector ? document.querySelector(targetSelector) : null;
            const trigger = picker.querySelector('[data-md-date-trigger]');
            const label = picker.querySelector('[data-md-date-label]');
            const popover = picker.querySelector('[data-md-date-popover]');
            const title = picker.querySelector('[data-md-date-title]');
            const grid = picker.querySelector('[data-md-date-grid]');
            const todayBtn = picker.querySelector('[data-md-date-today]');
            const closeBtn = picker.querySelector('[data-md-date-close]');
            const submitCode = picker.getAttribute('data-submit');
            const submitFormMode = picker.getAttribute('data-submit-form');

            if (!hiddenInput || !trigger || !label || !popover || !title || !grid) return;

            if (!trigger.querySelector('.md-date-trigger-icon')) {
                const icon = document.createElement('span');
                icon.className = 'md-date-trigger-icon';
                icon.setAttribute('aria-hidden', 'true');
                icon.innerHTML = `
                    <svg viewBox="0 0 24 24" fill="none">
                        <path d="M7 2V5" stroke="currentColor" stroke-width="2" stroke-linecap="round"></path>
                        <path d="M17 2V5" stroke="currentColor" stroke-width="2" stroke-linecap="round"></path>
                        <path d="M3 9H21" stroke="currentColor" stroke-width="2" stroke-linecap="round"></path>
                        <rect x="3" y="4" width="18" height="17" rx="3" stroke="currentColor" stroke-width="2"></rect>
                    </svg>`;
                trigger.insertBefore(icon, trigger.firstChild);
            }

            label.classList.add('md-date-trigger-text');

            if (!trigger.querySelector('.md-date-trigger-caret')) {
                const caret = document.createElement('span');
                caret.className = 'md-date-trigger-caret';
                caret.setAttribute('aria-hidden', 'true');
                caret.innerHTML = `
                    <svg viewBox="0 0 12 12" fill="none">
                        <path d="M3 4.5L6 7.5L9 4.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"></path>
                    </svg>`;
                trigger.appendChild(caret);
            }

            const baseLabelText = (label.textContent || '').trim();
            const normalizedBaseLabel = /^seleccionar fecha/i.test(baseLabelText) ? '-' : baseLabelText;
            const placeholderText = (picker.getAttribute('data-placeholder') || normalizedBaseLabel || '-').trim();

            if (!hiddenInput || !trigger || !label || !popover || !title || !grid) return;

            const updateLabel = () => {
                const formatted = formatDisplayDate((hiddenInput.value || '').trim());
                label.textContent = formatted || placeholderText;
                label.classList.toggle('is-placeholder', !formatted);
                trigger.classList.toggle('is-empty', !formatted);
            };

            let overlayBtn = picker.querySelector('[data-md-date-close-overlay]');
            if (!overlayBtn) {
                overlayBtn = document.createElement('button');
                overlayBtn.type = 'button';
                overlayBtn.className = 'md-date-overlay';
                overlayBtn.setAttribute('data-md-date-close-overlay', '');
                overlayBtn.setAttribute('aria-label', 'Cerrar calendario');
                picker.insertBefore(overlayBtn, popover);
            } else {
                overlayBtn.classList.add('md-date-overlay');
            }

            let selectedDate = parseIsoDate(hiddenInput.value) || new Date();
            let viewDate = new Date(selectedDate.getFullYear(), selectedDate.getMonth(), 1, 12, 0, 0);

            const monthFormatter = new Intl.DateTimeFormat('es-ES', {
                month: 'long',
                year: 'numeric'
            });

            const positionPopover = () => {
                picker.classList.remove('is-upward');

                const rect = trigger.getBoundingClientRect();
                const viewportHeight = window.innerHeight || document.documentElement.clientHeight || 0;
                const estimatedHeight = Math.max(popover.offsetHeight || 0, 340);

                const spaceBelow = viewportHeight - rect.bottom;
                const spaceAbove = rect.top;

                if (spaceBelow < estimatedHeight && spaceAbove > spaceBelow) {
                    picker.classList.add('is-upward');
                }
            };

            const render = () => {
                title.textContent = monthFormatter.format(viewDate).replace(/^\w/, (c) => c.toUpperCase());
                grid.innerHTML = '';

                const today = new Date();
                const cells = buildCalendarDays(viewDate);

                cells.forEach((cell) => {
                    const btn = document.createElement('button');
                    btn.type = 'button';
                    btn.className = 'md-date-day';
                    btn.textContent = cell.date.getDate();

                    if (cell.muted) btn.classList.add('is-muted');
                    if (sameDate(cell.date, today)) btn.classList.add('is-today');
                    if (sameDate(cell.date, selectedDate)) btn.classList.add('is-selected');

                    btn.addEventListener('click', () => {
                        selectedDate = new Date(
                            cell.date.getFullYear(),
                            cell.date.getMonth(),
                            cell.date.getDate(),
                            12, 0, 0
                        );

                        hiddenInput.value = formatIsoDate(selectedDate);
                        updateLabel();
                        render();
                        close();

                        if (submitFormMode === 'nearest') {
                            saveScrollPosition();
                            const form = picker.closest('form');
                            if (form) {
                                form.submit();
                            }
                        } else if (submitCode) {
                            saveScrollPosition();

                            try {
                                new Function(submitCode)();
                            } catch (e) {
                                console.error('No se pudo ejecutar submit del datepicker', e);
                            }
                        }
                    });

                    grid.appendChild(btn);
                });
            };

            const open = () => {
                closeAllPickers();

                picker.classList.add('is-open');
                popover.hidden = false;
                document.body.classList.add('md-date-open');
                setGlobalOverlayVisible(true);
                openPickerApi = api;

                requestAnimationFrame(() => {
                    positionPopover();
                });
            };

            const close = () => {
                picker.classList.remove('is-open');
                picker.classList.remove('is-upward');
                popover.hidden = true;

                if (openPickerApi === api) {
                    openPickerApi = null;
                }

                if (!document.querySelector('[data-md-date-picker].is-open')) {
                    document.body.classList.remove('md-date-open');
                    setGlobalOverlayVisible(false);
                }
            };

            const api = {
                picker,
                open,
                close,
                positionPopover
            };

            trigger.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();

                if (picker.classList.contains('is-open')) {
                    close();
                } else {
                    open();
                }
            });

            picker.querySelectorAll('[data-md-nav]').forEach((navBtn) => {
                const navDelta = Number(navBtn.getAttribute('data-md-nav') || '0');
                navBtn.textContent = navDelta < 0 ? '<' : '>';

                navBtn.addEventListener('click', () => {
                    const delta = Number(navBtn.getAttribute('data-md-nav') || '0');
                    viewDate = new Date(viewDate.getFullYear(), viewDate.getMonth() + delta, 1, 12, 0, 0);
                    render();

                    if (picker.classList.contains('is-open')) {
                        requestAnimationFrame(() => {
                            positionPopover();
                        });
                    }
                });
            });

            picker.querySelectorAll('[data-md-nav-year]').forEach((navBtn) => {
                navBtn.addEventListener('click', () => {
                    const delta = Number(navBtn.getAttribute('data-md-nav-year') || '0');
                    viewDate = new Date(viewDate.getFullYear() + delta, viewDate.getMonth(), 1, 12, 0, 0);
                    render();

                    if (picker.classList.contains('is-open')) {
                        requestAnimationFrame(() => {
                            positionPopover();
                        });
                    }
                });
            });

            if (todayBtn) {
                todayBtn.addEventListener('click', () => {
                    const now = new Date();
                    viewDate = new Date(now.getFullYear(), now.getMonth(), 1, 12, 0, 0);

                    selectedDate = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 12, 0, 0);
                    hiddenInput.value = formatIsoDate(selectedDate);
                    updateLabel();
                    render();
                    close();

                    if (submitFormMode === 'nearest') {
                        saveScrollPosition();
                        const form = picker.closest('form');
                        if (form) {
                            form.submit();
                        }
                    } else if (submitCode) {
                        saveScrollPosition();

                        try {
                            new Function(submitCode)();
                        } catch (e) {
                            console.error('No se pudo ejecutar submit del datepicker', e);
                        }
                    }
                });
            }

            if (closeBtn) {
                closeBtn.addEventListener('click', close);
            }

            picker.querySelectorAll('[data-md-date-close-overlay]').forEach((overlay) => {
                overlay.addEventListener('click', (e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    close();
                });
            });

            updateLabel();
            render();
            close();
        });

        document.addEventListener('click', (e) => {
            if (!e.target.closest('[data-md-date-picker]')) {
                closeAllPickers();
            }
        });

        if (globalOverlay) {
            globalOverlay.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                closeAllPickers();
            });
        }

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                closeAllPickers();
            }
        });

        window.addEventListener('resize', () => {
            if (openPickerApi) {
                openPickerApi.positionPopover();
            }
        });

        window.addEventListener('scroll', () => {
            if (openPickerApi) {
                openPickerApi.positionPopover();
            }
        }, { passive: true });
    }

    function normalizeDeleteActionButtons(root = document) {
        const selector = 'table, .table, .row-actions, .td-actions, .acciones-grid';
        const scopes = [...root.querySelectorAll(selector)];
        if (root instanceof Element) {
            if (root.matches(selector)) scopes.push(root);
            else if (root.closest(selector)) scopes.push(root);
        }
        if (!scopes.length) return;

        const isDeleteLabel = (label) => {
            const normalized = (label || '').replace(/\s+/g, ' ').trim().toLowerCase();
            return normalized === 'eliminar' || normalized.startsWith('eliminar ');
        };
        const candidates = new Set();

        scopes.forEach((scope) => {
            if (scope.matches('button, a')) candidates.add(scope);
            scope.querySelectorAll('button, a').forEach((el) => candidates.add(el));
        });

        candidates.forEach((el) => {
            if (el.dataset.deleteCanonicalReady === 'true') return;
            if (!isDeleteLabel(el.textContent)) return;

            el.classList.add('btn-delete-icon');
            if (!el.getAttribute('title')) el.setAttribute('title', 'Eliminar');
            if (!el.getAttribute('aria-label')) el.setAttribute('aria-label', 'Eliminar');
            el.textContent = '\u00D7';
            el.dataset.deleteCanonicalReady = 'true';
        });
    }

    function installDeleteButtonNormalizerObserver() {
        const pending = new Set();
        let rafId = null;
        const observer = new MutationObserver((mutations) => {
            for (const mutation of mutations) {
                for (const node of mutation.addedNodes) {
                    if (node instanceof Element) pending.add(node);
                }
            }
            if (!pending.size || rafId !== null) return;
            rafId = requestAnimationFrame(() => {
                for (const node of pending) {
                    if (!node.isConnected) continue;
                    let parent = node.parentElement;
                    while (parent && !pending.has(parent)) parent = parent.parentElement;
                    if (!parent) normalizeDeleteActionButtons(node);
                }
                pending.clear();
                rafId = null;
            });
        });
        observer.observe(document.body, {childList: true, subtree: true});
    }

    restoreSavedScrollPosition();
    initMedidentDatePickers();
    normalizeDeleteActionButtons();
    installDeleteButtonNormalizerObserver();
});

// Shared topbar behavior; the global script runs after the document has been parsed.

    (() => {
      const topbar = document.querySelector('.topbar');
      if (!topbar) return;

      const agendaMenu = topbar.querySelector('#agendaMenu');
      const stockMenu = topbar.querySelector('#stockAlertsMenu');
      const userMenu = topbar.querySelector('#userMenu');

      const stockGroupControls = () => topbar.querySelectorAll('.stock-alert-group-control');
      const stockAlertItems = () => topbar.querySelectorAll('.stock-alert-item[data-stock-origin]');
      const stockAlertsList = () => topbar.querySelector('#stockAlertsList');
      const modal = topbar.querySelector('#stockConfirmModal');
      const btnCancel = topbar.querySelector('#stockConfirmCancel');
      const btnAccept = topbar.querySelector('#stockConfirmAccept');
      const text = topbar.querySelector('#stockConfirmText');
      const adminModal = topbar.querySelector('#stockAdminOnlyModal');
      const adminAccept = topbar.querySelector('#stockAdminOnlyAccept');

      let pendingForm = null;
      let activeStockOrigin = null;

      function setActiveStockOrigin(origin) {
        activeStockOrigin = activeStockOrigin === origin ? null : origin;

        stockGroupControls().forEach(control => {
          const isActive = activeStockOrigin !== null
            && control.getAttribute('data-stock-origin') === activeStockOrigin;
          control.classList.toggle('is-active', isActive);

          const filter = control.querySelector('.js-stock-alert-filter');
          if (filter) {
            filter.setAttribute('aria-expanded', String(isActive));
          }

          const actions = control.querySelector('.stock-alert-active-actions');
          if (actions) {
            actions.setAttribute('aria-hidden', String(!isActive));
          }
        });

        stockAlertItems().forEach(item => {
          item.hidden = activeStockOrigin === null
            || item.getAttribute('data-stock-origin') !== activeStockOrigin;
        });

        if (stockAlertsList()) {
          stockAlertsList().hidden = activeStockOrigin === null;
        }
      }

      function resetStockSelection() {
        if (activeStockOrigin !== null) {
          setActiveStockOrigin(activeStockOrigin);
        }
      }

      function closeDetailsMenu(menu) {
        if (menu && menu.hasAttribute('open')) {
          menu.removeAttribute('open');
        }
      }

      function closeFloatingMenus() {
        closeDetailsMenu(agendaMenu);
        closeDetailsMenu(stockMenu);
        closeDetailsMenu(userMenu);
      }

      function openConfirm(form) {
        if (!modal || !text) return;
        pendingForm = form;
        const name = form.getAttribute('data-alert-name') || 'esta alerta';
        text.textContent = `¿Seguro que deseas descartar ${name}?`;
        modal.classList.add('open');
        modal.setAttribute('aria-hidden', 'false');
      }

      function closeConfirm() {
        if (!modal) return;
        pendingForm = null;
        modal.classList.remove('open');
        modal.setAttribute('aria-hidden', 'true');
      }

      function openAdminOnly() {
        if (!adminModal) return;
        adminModal.classList.add('open');
        adminModal.setAttribute('aria-hidden', 'false');
      }

      function closeAdminOnly() {
        if (!adminModal) return;
        adminModal.classList.remove('open');
        adminModal.setAttribute('aria-hidden', 'true');
      }

      topbar.addEventListener('submit', e => {
        const form = e.target.closest('.js-alert-dismiss-form');
        if (form) { e.preventDefault(); openConfirm(form); }
      });
      topbar.addEventListener('click', e => {
        if (e.target.closest('.js-alert-admin-only')) {
          e.preventDefault(); openAdminOnly();
        }
        const filter = e.target.closest('.js-stock-alert-filter');
        if (filter) { e.preventDefault(); setActiveStockOrigin(filter.dataset.stockOrigin); }
      });

      let loadingStock = false;
      async function loadStockPanel() {
        if (loadingStock) return;
        loadingStock = true;
        const panel = stockMenu.querySelector('[data-panel-url]');
        panel.textContent = 'Cargando alertas…';
        try {
          const response = await fetch(panel.dataset.panelUrl, { cache: 'no-store', headers: { Accept: 'text/html' } });
          if (!response.ok || response.redirected) throw new Error('No se pudo cargar el panel');
          const parsed = new DOMParser().parseFromString(await response.text(), 'text/html');
          const content = parsed.querySelector('.stock-alerts-dropdown[data-count]');
          if (!content) throw new Error('Respuesta inesperada');
          panel.replaceChildren(...content.childNodes);
          activeStockOrigin = null;
          const summary = stockMenu.querySelector('summary');
          const hasAlerts = Number(content.dataset.count) > 0;
          summary.classList.toggle('is-danger', hasAlerts);
          summary.classList.toggle('is-ok', !hasAlerts);
        } catch (error) {
          panel.textContent = 'No se pudieron cargar las alertas. Cierra y vuelve a abrir para reintentar.';
        } finally { loadingStock = false; }
      }

      if (btnCancel) {
        btnCancel.addEventListener('click', closeConfirm);
      }

      const backdrop = modal ? modal.querySelector('.stock-confirm-backdrop') : null;
      if (backdrop) {
        backdrop.addEventListener('click', closeConfirm);
      }

      const adminBackdrop = adminModal ? adminModal.querySelector('.stock-confirm-backdrop') : null;
      if (adminBackdrop) {
        adminBackdrop.addEventListener('click', closeAdminOnly);
      }

      if (btnAccept) {
        btnAccept.addEventListener('click', function () {
          if (pendingForm) {
            pendingForm.submit();
          }
        });
      }

      if (adminAccept) {
        adminAccept.addEventListener('click', closeAdminOnly);
      }

      document.addEventListener('click', function (e) {
        const clickedInsideAgenda = agendaMenu && agendaMenu.contains(e.target);
        const clickedInsideStock = stockMenu && stockMenu.contains(e.target);
        const clickedInsideUser = userMenu && userMenu.contains(e.target);

        if (!clickedInsideAgenda) {
          closeDetailsMenu(agendaMenu);
        }
        if (!clickedInsideStock) {
          closeDetailsMenu(stockMenu);
        }
        if (!clickedInsideUser) {
          closeDetailsMenu(userMenu);
        }
      });

      document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') {
          closeFloatingMenus();
          closeConfirm();
          closeAdminOnly();
        }
      });

      if (agendaMenu) {
        agendaMenu.addEventListener('toggle', function () {
          if (agendaMenu.open) {
            closeDetailsMenu(stockMenu);
            closeDetailsMenu(userMenu);
          }
        });
      }

      if (stockMenu) {
        stockMenu.addEventListener('toggle', function () {
          if (stockMenu.open) {
            loadStockPanel();
            closeDetailsMenu(agendaMenu);
            closeDetailsMenu(userMenu);
          } else {
            resetStockSelection();
          }
        });
      }

      if (userMenu) {
        userMenu.addEventListener('toggle', function () {
          if (userMenu.open) {
            closeDetailsMenu(agendaMenu);
            closeDetailsMenu(stockMenu);
          }
        });
      }
    })();
