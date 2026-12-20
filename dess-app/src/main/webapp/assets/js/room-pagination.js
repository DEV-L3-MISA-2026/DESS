/*
 * Pagination for the ranked room list (room-availability.jspf), shared by
 * the requested session detail, the session reschedule form, the creation
 * wizard and the professor request. Six rooms per page.
 *
 * Progressive enhancement: without JavaScript every room stays visible.
 * With it, only the current page shows, but every radio stays in the
 * form, so a room chosen on another page is still submitted. The first
 * page shown is the one holding the chosen room, which is how a criteria
 * change (new times, new invigilators, an applied proposal) keeps a
 * still valid selection on screen after the server re-renders the panel.
 */
(function () {
    'use strict';

    function fill(template, values) {
        var text = template || '';
        values.forEach(function (value) {
            text = text.replace('%s', String(value));
        });
        return text;
    }

    function initPanel(panel) {
        if (panel.hasAttribute('data-room-pagination-ready')) {
            return;
        }
        var list = panel.querySelector('[data-room-list]');
        var nav = panel.querySelector('[data-room-pagination]');
        if (!list || !nav) {
            return;
        }
        var items = Array.prototype.slice.call(list.children);
        var pageSize = parseInt(list.getAttribute('data-page-size'), 10) || 6;
        var pageCount = Math.ceil(items.length / pageSize);
        if (pageCount < 2) {
            return;
        }
        panel.setAttribute('data-room-pagination-ready', '');

        var prev = nav.querySelector('[data-room-prev]');
        var next = nav.querySelector('[data-room-next]');
        var pages = nav.querySelector('[data-room-pages]');
        var status = nav.querySelector('[data-room-status]');
        var selectedNote = nav.querySelector('[data-room-selected]');
        var pageButtons = [];

        function chosenIndex() {
            for (var i = 0; i < items.length; i++) {
                var radio = items[i].querySelector('input[type="radio"]');
                if (radio && radio.checked) {
                    return i;
                }
            }
            return -1;
        }

        var chosen = chosenIndex();
        var current = chosen >= 0 ? Math.floor(chosen / pageSize) : 0;

        function render() {
            items.forEach(function (item, index) {
                item.hidden = Math.floor(index / pageSize) !== current;
            });
            prev.disabled = current === 0;
            next.disabled = current === pageCount - 1;
            status.textContent = fill(nav.getAttribute('data-page-template'),
                [current + 1, pageCount]);
            pageButtons.forEach(function (button, index) {
                var isCurrent = index === current;
                button.classList.toggle('is-current', isCurrent);
                if (isCurrent) {
                    button.setAttribute('aria-current', 'page');
                } else {
                    button.removeAttribute('aria-current');
                }
            });
            var index = chosenIndex();
            var onOtherPage = index >= 0
                && Math.floor(index / pageSize) !== current;
            if (onOtherPage) {
                var code = items[index].querySelector('.room-choice-code');
                selectedNote.textContent = fill(
                    nav.getAttribute('data-selected-template'),
                    [code ? code.textContent.trim() : '']);
                selectedNote.hidden = false;
            } else {
                selectedNote.hidden = true;
                selectedNote.textContent = '';
            }
            nav.hidden = false;
            // A button that just became disabled must not drop focus.
            var active = document.activeElement;
            if (active && active.disabled && nav.contains(active)) {
                (active === prev ? next : prev).focus();
            }
        }

        function goTo(page) {
            current = Math.max(0, Math.min(pageCount - 1, page));
            render();
        }

        for (var page = 0; page < pageCount; page++) {
            var button = document.createElement('button');
            button.type = 'button';
            button.className = 'btn btn-ghost room-pagination-page';
            button.textContent = String(page + 1);
            button.setAttribute('aria-label', fill(
                nav.getAttribute('data-go-to-template'), [page + 1]));
            (function (target) {
                button.addEventListener('click', function () { goTo(target); });
            })(page);
            pages.appendChild(button);
            pageButtons.push(button);
        }
        prev.addEventListener('click', function () { goTo(current - 1); });
        next.addEventListener('click', function () { goTo(current + 1); });

        // Keep the chosen card marked and the other-page note honest.
        list.addEventListener('change', function (event) {
            if (!event.target.matches('input[type="radio"]')) {
                return;
            }
            items.forEach(function (item) {
                var radio = item.querySelector('input[type="radio"]');
                var card = item.querySelector('.room-choice');
                if (card && radio) {
                    card.classList.toggle('is-selected', radio.checked);
                }
            });
            render();
        });

        render();
    }

    function initAll() {
        Array.prototype.forEach.call(
            document.querySelectorAll('[data-room-availability]'), initPanel);
    }

    initAll();
    // Soft forms swap the main content in place after a criteria change.
    document.addEventListener('dess:content', initAll);
})();
