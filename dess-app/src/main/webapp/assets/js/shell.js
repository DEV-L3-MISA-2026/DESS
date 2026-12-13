/*
 * DESS application shell behaviour.
 *
 * Two controls share the same behaviour:
 * - the toggle in the sidebar header collapses the rail on wide screens;
 * - the top bar toggle opens the off-canvas drawer on phones.
 *
 * Only one of them is visible at a time. The rail state is stored in
 * localStorage and restored by an inline script in head.jspf, so the sidebar
 * does not flicker on load. Confirmation prompts are handled here too, so
 * every page behaves the same way.
 */
(function () {
    'use strict';

    var STORAGE_KEY = 'dess.nav.rail';
    var root = document.documentElement;
    var shell = document.querySelector('.dess-shell');
    var body = document.body;
    var toggles = Array.prototype.slice.call(
        document.querySelectorAll('[data-nav-toggle]')
    );
    var toggle = toggles[0] || null;
    var sidebar = document.getElementById('dess-sidebar');
    var main = document.querySelector('.dess-main');
    var scrim = document.querySelector('.dess-scrim');
    var closeButtons = Array.prototype.slice.call(
        document.querySelectorAll('[data-nav-close]')
    );
    var desktopQuery = window.matchMedia('(min-width: 768px)');

    function labels() {
        return toggle ? {
            collapse: toggle.getAttribute('data-label-collapse') || 'Collapse navigation',
            expand: toggle.getAttribute('data-label-expand') || 'Expand navigation',
            open: toggle.getAttribute('data-label-open') || 'Open navigation',
            close: toggle.getAttribute('data-label-close') || 'Close navigation'
        } : null;
    }

    function storedRail() {
        try {
            return window.localStorage.getItem(STORAGE_KEY) === 'true';
        } catch (error) {
            return false;
        }
    }

    function storeRail(collapsed) {
        try {
            window.localStorage.setItem(STORAGE_KEY, collapsed ? 'true' : 'false');
        } catch (error) {
            // Private mode or blocked storage: the rail still works per page.
        }
    }

    function setLabel(text, expanded) {
        toggles.forEach(function (button) {
            button.setAttribute('aria-label', text);
            button.setAttribute('aria-expanded', expanded ? 'true' : 'false');
            button.setAttribute('title', text);
        });
    }

    function visibleToggle() {
        return toggles.filter(function (button) {
            return button.getClientRects().length > 0;
        })[0] || null;
    }

    function isRail() {
        return root.hasAttribute('data-nav-rail');
    }

    /* Desktop: collapse and expand the rail. */
    function setRail(collapsed, remember) {
        if (collapsed) {
            root.setAttribute('data-nav-rail', '');
        } else {
            root.removeAttribute('data-nav-rail');
        }

        if (remember) {
            storeRail(collapsed);
        }

        setLabel(collapsed ? labels().expand : labels().collapse, !collapsed);
    }

    /* Phone: open and close the drawer. */
    function isDrawerOpen() {
        return body.classList.contains('nav-open');
    }

    function focusableItems() {
        if (!sidebar) {
            return [];
        }

        return Array.prototype.filter.call(
            sidebar.querySelectorAll(
                'a[href], button:not([disabled]), input:not([disabled]), ' +
                'select:not([disabled]), textarea:not([disabled]), ' +
                '[tabindex]:not([tabindex="-1"])'
            ),
            function (element) {
                return element.getClientRects().length > 0;
            }
        );
    }

    function setDrawer(open, returnFocus) {
        if (!toggle || !sidebar) {
            return;
        }

        body.classList.toggle('nav-open', open);
        sidebar.classList.toggle('is-open', open);
        setLabel(open ? labels().close : labels().open, open);

        // While the drawer is open, take the page behind it out of the tab
        // order and the accessibility tree. Inert also blocks pointer events,
        // so the scrim is the only way to reach the page behind the drawer.
        if (main) {
            if (open) {
                main.setAttribute('inert', '');
            } else {
                main.removeAttribute('inert');
            }
        }

        if (scrim) {
            scrim.hidden = !open;
        }

        if (open) {
            var first = sidebar.querySelector('a, button');

            if (first) {
                first.focus();
            }
        } else if (returnFocus) {
            var opener = visibleToggle();

            if (opener) {
                opener.focus();
            }
        }
    }

    function syncMode() {
        if (!toggle) {
            return;
        }

        if (desktopQuery.matches) {
            // Leaving the phone layout closes an open drawer and hands the
            // page back to the keyboard before the rail is restored.
            if (isDrawerOpen()) {
                setDrawer(false, false);
            }

            setRail(storedRail(), false);
        } else {
            setDrawer(isDrawerOpen(), false);
        }
    }

    if (toggle && shell) {
        syncMode();

        toggles.forEach(function (button) {
            button.addEventListener('click', function () {
                if (desktopQuery.matches) {
                    setRail(!isRail(), true);
                } else {
                    setDrawer(!isDrawerOpen(), true);
                }
            });
        });

        closeButtons.forEach(function (button) {
            button.addEventListener('click', function () {
                setDrawer(false, true);
            });
        });

        if (sidebar) {
            sidebar.querySelectorAll('a').forEach(function (link) {
                link.addEventListener('click', function () {
                    if (!desktopQuery.matches) {
                        setDrawer(false, false);
                    }
                });
            });
        }

        document.addEventListener('keydown', function (event) {
            if (!isDrawerOpen()) {
                return;
            }

            if (event.key === 'Escape') {
                setDrawer(false, true);
                return;
            }

            if (event.key !== 'Tab') {
                return;
            }

            var items = focusableItems();

            if (items.length === 0) {
                return;
            }

            var first = items[0];
            var last = items[items.length - 1];
            var active = document.activeElement;
            var outside = !sidebar.contains(active);

            if (event.shiftKey && (active === first || outside)) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && (active === last || outside)) {
                event.preventDefault();
                first.focus();
            }
        });

        if (desktopQuery.addEventListener) {
            desktopQuery.addEventListener('change', syncMode);
        } else if (desktopQuery.addListener) {
            desktopQuery.addListener(syncMode);
        }
    }

    document.addEventListener('submit', function (event) {
        var message = event.target.getAttribute('data-confirm');

        if (message && !window.confirm(message)) {
            event.preventDefault();
        }
    });
})();
