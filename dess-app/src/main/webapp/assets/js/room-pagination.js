/*
 * Room tiles (room-availability.jspf), shared by the requested session
 * detail, the session reschedule form, the creation wizard and the
 * professor request. Square tiles, six per page, with a search by code
 * or name, a status filter and a minimum places filter over the rooms
 * the server fetched for the exam hierarchy.
 *
 * Progressive enhancement: without JavaScript every fetched room stays
 * visible and the tools stay hidden. With it, only the current page of
 * results shows, but every radio stays in the form, so a room chosen
 * then hidden by the search or another page is still submitted, and a
 * note names it. The first page shown is the one holding the chosen
 * room, which is how a criteria change keeps a still valid selection
 * on screen after the server re-renders the panel. The day timeline and
 * the full detail show for one room only: the chosen one, or the one
 * whose info button was pressed.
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

    function normalize(text) {
        return (text || '').toLowerCase()
            .normalize('NFD').replace(/[\u0300-\u036f]/g, '');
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
        if (!items.length) {
            return;
        }
        panel.setAttribute('data-room-pagination-ready', '');
        var pageSize = parseInt(list.getAttribute('data-page-size'), 10) || 6;
        var tools = panel.querySelector('[data-room-tools]');
        var search = panel.querySelector('[data-room-search]');
        var statusFilter = panel.querySelector('[data-room-status-filter]');
        var capacityFilter = panel.querySelector('[data-room-capacity-filter]');
        var results = panel.querySelector('[data-room-results]');
        var empty = panel.querySelector('[data-room-empty]');
        var prev = nav.querySelector('[data-room-prev]');
        var next = nav.querySelector('[data-room-next]');
        var pages = nav.querySelector('[data-room-pages]');
        var status = nav.querySelector('[data-room-status]');
        var selectedNote = nav.querySelector('[data-room-selected]');
        var detail = panel.querySelector('[data-room-detail]');
        var filtered = items.slice();
        var current = 0;

        function chosenItem() {
            for (var i = 0; i < items.length; i++) {
                var radio = items[i].querySelector('input[type="radio"]');
                if (radio && radio.checked) {
                    return items[i];
                }
            }
            return null;
        }

        function matches(item) {
            var query = normalize(search ? search.value.trim() : '');
            if (query && normalize(item.getAttribute('data-room-search-text'))
                    .indexOf(query) === -1) {
                return false;
            }
            var state = item.getAttribute('data-room-state');
            var wanted = statusFilter ? statusFilter.value : 'all';
            if (wanted === 'available' && state !== 'free' && state !== 'shared') {
                return false;
            }
            if (wanted === 'blocked' && (state === 'free' || state === 'shared')) {
                return false;
            }
            var minPlaces = capacityFilter
                ? parseInt(capacityFilter.value, 10) || 0 : 0;
            return (parseInt(item.getAttribute('data-room-places'), 10) || 0)
                >= minPlaces;
        }

        function showDetail(item) {
            if (!detail || !item) {
                return;
            }
            function set(selector, value) {
                var el = detail.querySelector(selector);
                if (el) {
                    el.textContent = value || '';
                }
            }
            set('[data-room-detail-code]', item.getAttribute('data-detail-code'));
            set('[data-room-detail-name]', item.getAttribute('data-detail-name'));
            set('[data-room-detail-state]', item.getAttribute('data-detail-state'));
            set('[data-room-detail-places]', item.getAttribute('data-detail-places'));
            set('[data-room-detail-layout]', item.getAttribute('data-detail-layout'));
            var unit = item.getAttribute('data-detail-unit');
            set('[data-room-detail-unit]', unit || '');
            set('[data-room-detail-reason]', item.getAttribute('data-detail-reason'));
            set('[data-room-detail-day]', item.getAttribute('data-detail-day'));
            var timeline = detail.querySelector('[data-room-detail-timeline]');
            if (timeline) {
                timeline.textContent = '';
                (item.getAttribute('data-detail-timeline') || '')
                    .split('|').filter(Boolean).forEach(function (part) {
                        var bits = part.split(',');
                        var block = document.createElement('span');
                        block.className = 'room-timeline-block kind-' + bits[2];
                        block.style.left = bits[0] + '%';
                        block.style.width = bits[1] + '%';
                        timeline.appendChild(block);
                    });
                var requested = (item.getAttribute('data-detail-requested') || '')
                    .split(',');
                if (requested[0]) {
                    var frame = document.createElement('span');
                    frame.className = 'room-timeline-requested';
                    frame.style.left = requested[0] + '%';
                    frame.style.width = requested[1] + '%';
                    timeline.appendChild(frame);
                }
            }
            detail.hidden = false;
        }

        function render() {
            var pageCount = Math.max(1, Math.ceil(filtered.length / pageSize));
            current = Math.max(0, Math.min(pageCount - 1, current));
            items.forEach(function (item) {
                var index = filtered.indexOf(item);
                item.hidden = index === -1
                    || Math.floor(index / pageSize) !== current;
            });
            if (results) {
                results.textContent = fill(
                    panel.getAttribute('data-results-template'),
                    [filtered.length, items.length]);
            }
            if (empty) {
                empty.hidden = filtered.length !== 0;
            }
            pages.textContent = '';
            for (var page = 0; page < pageCount; page++) {
                var button = document.createElement('button');
                button.type = 'button';
                button.className = 'btn btn-ghost room-pagination-page';
                button.textContent = String(page + 1);
                button.setAttribute('aria-label', fill(
                    nav.getAttribute('data-go-to-template'), [page + 1]));
                if (page === current) {
                    button.classList.add('is-current');
                    button.setAttribute('aria-current', 'page');
                }
                (function (target) {
                    button.addEventListener('click', function () {
                        current = target;
                        render();
                    });
                })(page);
                pages.appendChild(button);
            }
            prev.disabled = current === 0;
            next.disabled = current === pageCount - 1;
            status.textContent = fill(nav.getAttribute('data-page-template'),
                [current + 1, pageCount]);
            nav.hidden = pageCount < 2;
            var chosen = chosenItem();
            var chosenIndex = chosen ? filtered.indexOf(chosen) : -1;
            var chosenVisible = chosenIndex >= 0
                && Math.floor(chosenIndex / pageSize) === current;
            if (chosen && !chosenVisible) {
                var code = chosen.querySelector('.room-choice-code');
                var template = chosenIndex === -1
                    ? panel.getAttribute('data-selected-hidden-template')
                    : nav.getAttribute('data-selected-template');
                selectedNote.textContent = fill(template,
                    [code ? code.textContent.trim() : '']);
                selectedNote.hidden = false;
                if (nav.hidden) {
                    nav.hidden = false;
                }
            } else {
                selectedNote.hidden = true;
                selectedNote.textContent = '';
            }
            var active = document.activeElement;
            if (active && active.disabled && nav.contains(active)) {
                (active === prev ? next : prev).focus();
            }
        }

        function applyFilters() {
            filtered = items.filter(matches);
            current = 0;
            render();
        }

        if (tools) {
            tools.hidden = false;
        }
        if (search) {
            search.addEventListener('input', applyFilters);
        }
        if (statusFilter) {
            statusFilter.addEventListener('change', applyFilters);
        }
        if (capacityFilter) {
            capacityFilter.addEventListener('change', applyFilters);
        }
        prev.addEventListener('click', function () {
            current -= 1;
            render();
        });
        next.addEventListener('click', function () {
            current += 1;
            render();
        });

        list.addEventListener('change', function (event) {
            if (!event.target.matches('input[type="radio"]')) {
                return;
            }
            items.forEach(function (item) {
                var radio = item.querySelector('input[type="radio"]');
                var card = item.querySelector('.room-choice');
                var badge = item.querySelector('[data-room-selected-badge]');
                if (card && radio) {
                    card.classList.toggle('is-selected', radio.checked);
                }
                if (badge && radio) {
                    badge.hidden = !radio.checked;
                }
            });
            showDetail(chosenItem());
            render();
        });

        list.addEventListener('click', function (event) {
            var info = event.target.closest('[data-room-info]');
            if (info) {
                showDetail(info.closest('li'));
            }
        });

        var chosen = filtered.indexOf(chosenItem());
        current = chosen >= 0 ? Math.floor(chosen / pageSize) : 0;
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
