/* Server-paginated room availability.
   Search, status, capacity, page and date/time changes fetch one page
   from the server with GET, without reloading the wizard step. The
   chosen room stays selected even when its tile is on another page:
   a hidden roomId input carries it until its tile renders again.
   Slot proposals appear only when no room fits. */
(function () {
    'use strict';
    document.querySelectorAll('[data-room-availability]').forEach(function (root) {
        var form = root.closest('form');
        var list = root.querySelector('[data-room-list]');
        if (!form || !list) { return; }
        var tools = root.querySelector('[data-room-tools]');
        var search = root.querySelector('[data-room-search]');
        var statusFilter = root.querySelector('[data-room-status-filter]');
        var capacityFilter = root.querySelector('[data-room-capacity-filter]');
        var results = root.querySelector('[data-room-results]');
        var empty = root.querySelector('[data-room-empty]');
        var errorBox = root.querySelector('[data-room-error]');
        var loading = root.querySelector('[data-room-loading]');
        var nav = root.querySelector('[data-room-pagination]');
        var pagesBox = root.querySelector('[data-room-pages]');
        var prev = root.querySelector('[data-room-prev]');
        var next = root.querySelector('[data-room-next]');
        var statusLine = root.querySelector('[data-room-status]');
        var selectedLine = root.querySelector('[data-room-selected]');
        var detail = root.querySelector('[data-room-detail]');
        var endpoint = root.getAttribute('data-room-endpoint');
        var page = Number(root.getAttribute('data-room-page')) || 1;
        var pageCount = Number(root.getAttribute('data-room-page-count')) || 1;
        var total = Number(root.getAttribute('data-room-total')) || 0;
        var size = Number(root.getAttribute('data-room-page-size')) || 6;
        var selectedId = root.getAttribute('data-room-selected-id') || '';
        var selectedCode = root.getAttribute('data-room-selected-code') || '';
        var timer = null;
        var lastSlot = '';
        var requestSeq = 0;
        if (tools) { tools.hidden = false; }

        function fmt(template) {
            var args = Array.prototype.slice.call(arguments, 1);
            var index = 0;
            return (template || '').replace(/%s|\{\d+\}/g, function () {
                var value = args[index];
                index += 1;
                return value == null ? '' : value;
            });
        }
        function esc(text) {
            var div = document.createElement('div');
            div.textContent = text == null ? '' : String(text);
            return div.innerHTML;
        }
        function field(name) {
            var input = form.querySelector('[name="' + name + '"]');
            return input ? input.value : '';
        }
        function candidateCount() {
            var boxes = form.querySelectorAll('[name="candidateIds"]:checked');
            if (boxes.length) { return boxes.length; }
            return Number(root.getAttribute('data-room-candidate-count')) || 0;
        }
        function syncHiddenSelection() {
            var rendered = selectedId && list.querySelector(
                'input[name="roomId"][value="' + selectedId + '"]');
            var hidden = form.querySelector('[data-room-hidden-selection]');
            if (selectedId && !rendered) {
                if (!hidden) {
                    hidden = document.createElement('input');
                    hidden.type = 'hidden';
                    hidden.name = 'roomId';
                    hidden.setAttribute('data-room-hidden-selection', '');
                    form.appendChild(hidden);
                }
                hidden.value = selectedId;
            } else if (hidden) {
                hidden.remove();
            }
            if (selectedLine) {
                var show = !!selectedId && !rendered;
                selectedLine.hidden = !show;
                selectedLine.textContent = show
                    ? fmt(nav.getAttribute('data-selected-template'), selectedCode)
                    : '';
            }
        }
        function showDetail(tile) {
            if (!detail || !tile) { return; }
            detail.hidden = false;
            var set = function (selector, text) {
                var node = detail.querySelector(selector);
                if (node) { node.textContent = text || ''; }
            };
            set('[data-room-detail-code]', tile.dataset.detailCode);
            set('[data-room-detail-name]', tile.dataset.detailName);
            set('[data-room-detail-state]', tile.dataset.detailState);
            set('[data-room-detail-places]', tile.dataset.detailPlaces);
            set('[data-room-detail-layout]', tile.dataset.detailLayout);
            set('[data-room-detail-unit]', tile.dataset.detailUnit);
            set('[data-room-detail-reason]', tile.dataset.detailReason);
            set('[data-room-detail-day]', tile.dataset.detailDay);
            var timeline = detail.querySelector('[data-room-detail-timeline]');
            if (timeline) {
                timeline.innerHTML = '';
                (tile.dataset.detailTimeline || '').split('|').filter(Boolean)
                    .forEach(function (part) {
                        var bits = part.split(',');
                        var block = document.createElement('span');
                        block.className = 'room-timeline-block kind-' + bits[2];
                        block.style.left = bits[0] + '%';
                        block.style.width = bits[1] + '%';
                        timeline.appendChild(block);
                    });
                var requested = (tile.dataset.detailRequested || '').split(',');
                if (requested[0]) {
                    var mark = document.createElement('span');
                    mark.className = 'room-timeline-requested';
                    mark.style.left = requested[0] + '%';
                    mark.style.width = requested[1] + '%';
                    timeline.appendChild(mark);
                }
            }
        }
        function bindTiles() {
            list.querySelectorAll('.room-tile-wrap').forEach(function (tile) {
                var radio = tile.querySelector('input[name="roomId"]');
                if (radio) {
                    radio.addEventListener('change', function () {
                        selectedId = radio.value;
                        selectedCode = tile.dataset.detailCode || '';
                        list.querySelectorAll('.room-choice').forEach(function (label) {
                            label.classList.toggle('is-selected',
                                label.contains(radio));
                            var badge = label.querySelector('[data-room-selected-badge]');
                            if (badge) { badge.hidden = !label.contains(radio); }
                        });
                        syncHiddenSelection();
                        showDetail(tile);
                        form.dispatchEvent(new Event('change', { bubbles: true }));
                    });
                }
                var info = tile.querySelector('[data-room-info]');
                if (info) {
                    info.addEventListener('click', function () { showDetail(tile); });
                }
            });
        }
        function renderPagination() {
            if (!nav) { return; }
            nav.hidden = pageCount <= 1;
            if (prev) { prev.disabled = page <= 1; }
            if (next) { next.disabled = page >= pageCount; }
            if (statusLine) {
                statusLine.textContent = fmt(
                    nav.getAttribute('data-page-template'), page, pageCount);
            }
            if (pagesBox) {
                pagesBox.innerHTML = '';
                for (var number = 1; number <= pageCount; number += 1) {
                    (function (target) {
                        var button = document.createElement('button');
                        button.type = 'button';
                        button.className = 'btn btn-ghost room-pagination-btn'
                            + (target === page ? ' is-current' : '');
                        button.textContent = target;
                        button.setAttribute('aria-label', fmt(
                            nav.getAttribute('data-go-to-template'), target));
                        if (target === page) {
                            button.setAttribute('aria-current', 'page');
                        }
                        button.addEventListener('click', function () {
                            page = target;
                            fetchPage();
                        });
                        pagesBox.appendChild(button);
                    }(number));
                }
            }
            if (results) {
                results.textContent = fmt(
                    root.getAttribute('data-results-template'),
                    list.querySelectorAll('.room-tile-wrap').length, total);
            }
            if (empty) { empty.hidden = total !== 0; }
        }
        function renderRooms(data) {
            var waiting = root.querySelector('[data-room-waiting]');
            if (waiting) { waiting.hidden = true; }
            total = data.total; page = data.page; pageCount = data.pageCount;
            list.innerHTML = data.rooms.map(function (room) {
                var selected = room.id === selectedId || room.selected;
                if (selected) { selectedId = room.id; selectedCode = room.code; }
                return '<li class="room-tile-wrap"'
                    + ' data-detail-code="' + esc(room.code) + '"'
                    + ' data-detail-name="' + esc(room.name) + '"'
                    + ' data-detail-state="' + esc(room.stateLabel) + '"'
                    + ' data-detail-places="' + esc(room.placesLabel) + '"'
                    + ' data-detail-layout="' + esc(room.layoutLabel) + '"'
                    + ' data-detail-unit="' + esc(room.unitLabel) + '"'
                    + ' data-detail-reason="' + esc(room.reason) + '"'
                    + ' data-detail-day="' + esc((room.dayList || []).join(' · ')) + '"'
                    + ' data-detail-timeline="' + esc((room.timeline || []).join('|')) + '"'
                    + ' data-detail-requested="' + (room.requestedInWindow
                        ? esc(room.requestedLeft) + ',' + esc(room.requestedWidth) : ',') + '">'
                    + '<label class="room-choice state-' + esc(room.stateClass)
                    + (selected ? ' is-selected' : '')
                    + (room.selectable ? '' : ' is-blocked') + '" title="'
                    + esc(room.code + ' - ' + room.name) + '">'
                    + '<span class="room-choice-head">'
                    + '<input type="radio" name="roomId" value="' + esc(room.id) + '"'
                    + (selected ? ' checked' : '')
                    + (room.selectable ? '' : ' disabled') + '>'
                    + '<span class="room-choice-code">' + esc(room.code) + '</span></span>'
                    + '<span class="room-choice-name">' + esc(room.name) + '</span>'
                    + '<span class="room-choice-places">' + esc(room.placesLabel) + '</span>'
                    + '<span class="room-state-badge state-' + esc(room.stateClass) + '">'
                    + esc(room.stateLabel) + '</span>'
                    + '<span class="room-selected-badge" data-room-selected-badge'
                    + (selected ? '' : ' hidden') + '>Sélectionnée</span>'
                    + '</label>'
                    + '<button class="btn btn-ghost btn-sm room-info-btn" type="button" data-room-info>'
                    + 'Détails</button></li>';
            }).join('');
            bindTiles();
            syncHiddenSelection();
            renderPagination();
            renderProposals(data);
        }
        function renderProposals(data) {
            var box = root.querySelector('[data-room-proposals]');
            if (data.anySelectable) {
                if (box) { box.remove(); }
                return;
            }
            if (!box) {
                box = document.createElement('div');
                box.setAttribute('data-room-proposals', '');
                root.appendChild(box);
            }
            if (!data.proposals || !data.proposals.length) {
                box.innerHTML = '<p class="hint">Aucune salle ne convient sur ce créneau, '
                    + 'et aucun autre créneau libre trouvé sur 14 jours.</p>';
                return;
            }
            box.innerHTML = '<h4 class="section-subtitle">Aucune salle ne convient, '
                + 'créneaux proposés</h4><ul class="slot-proposal-list">'
                + data.proposals.map(function (proposal, index) {
                    return '<li class="slot-proposal' + (proposal.blocked ? ' is-blocked' : '') + '">'
                        + '<span class="slot-proposal-main"><strong>' + esc(proposal.dateLabel)
                        + '</strong> <span>' + esc(proposal.timeLabel) + '</span> <span>'
                        + esc(proposal.roomLabel) + '</span> <span>' + esc(proposal.placesLabel)
                        + '</span> <span class="hint">' + esc(proposal.reason) + '</span></span>'
                        + '<button class="btn btn-ghost" type="button" data-proposal-index="'
                        + index + '"' + (proposal.blocked ? ' disabled' : '')
                        + '>Utiliser ce créneau</button></li>';
                }).join('') + '</ul>';
            box.querySelectorAll('[data-proposal-index]').forEach(function (button) {
                button.addEventListener('click', function () {
                    var proposal = data.proposals[Number(button.dataset.proposalIndex)];
                    var parts = proposal.value.split('|');
                    var starts = form.querySelector('[name="startsAt"]');
                    var ends = form.querySelector('[name="endsAt"]');
                    if (starts && parts[0]) { starts.value = parts[1].slice(0, 16); }
                    if (ends && parts[1]) { ends.value = parts[2].slice(0, 16); }
                    if (starts) { starts.dispatchEvent(new Event('change', {bubbles: true})); }
                    if (ends) { ends.dispatchEvent(new Event('change', {bubbles: true})); }
                    selectedId = parts[0] || '';
                    page = 1;
                    fetchPage();
                });
            });
        }
        function fetchPage() {
            if (!endpoint) { return; }
            var seq = ++requestSeq;
            if (loading) { loading.hidden = false; }
            if (errorBox) { errorBox.hidden = true; }
            var params = new URLSearchParams({
                startsAt: field('startsAt'), endsAt: field('endsAt'),
                candidateCount: candidateCount(),
                assessmentId: field('assessmentId'),
                q: search ? search.value : '',
                status: statusFilter ? statusFilter.value : 'all',
                capacity: capacityFilter ? capacityFilter.value : 0,
                page: page, size: size,
                selectedRoomId: selectedId,
                onlyHierarchy: root.getAttribute('data-room-only-hierarchy') || 'false'
            });
            fetch(endpoint + '?' + params.toString(), {
                method: 'GET', credentials: 'same-origin',
                headers: { 'Accept': 'application/json' }
            }).then(function (response) {
                if (!response.ok) { throw new Error('HTTP ' + response.status); }
                return response.json();
            }).then(function (data) {
                if (seq !== requestSeq) { return; }
                if (loading) { loading.hidden = true; }
                renderRooms(data);
            }).catch(function () {
                if (seq !== requestSeq) { return; }
                if (loading) { loading.hidden = true; }
                if (errorBox) {
                    errorBox.hidden = false;
                    errorBox.innerHTML = 'Chargement des salles impossible. '
                        + '<button class="btn btn-ghost btn-sm" type="button" '
                        + 'data-room-retry>Réessayer</button>';
                    var retry = errorBox.querySelector('[data-room-retry]');
                    if (retry) { retry.addEventListener('click', fetchPage); }
                }
            });
        }
        function scheduleFetch(resetPage) {
            if (resetPage) { page = 1; }
            window.clearTimeout(timer);
            timer = window.setTimeout(fetchPage, 300);
        }
        if (search) {
            search.addEventListener('input', function () { scheduleFetch(true); });
        }
        [statusFilter, capacityFilter].forEach(function (filter) {
            if (filter) {
                filter.addEventListener('change', function () { scheduleFetch(true); });
            }
        });
        ['startsAt', 'endsAt'].forEach(function (name) {
            var input = form.querySelector('[name="' + name + '"]');
            if (input) {
                input.addEventListener('change', function () { scheduleFetch(true); });
            }
        });
        /* The wizard date picker writes hidden startsAt/endsAt without a
           change event: watch the whole form and refetch when the slot
           value actually changed. */
        function watchSlot() {
            var slot = field('startsAt') + '|' + field('endsAt');
            if (slot !== lastSlot && field('startsAt') && field('endsAt')) {
                lastSlot = slot;
                scheduleFetch(true);
            }
        }
        form.addEventListener('change', watchSlot);
        form.addEventListener('click', function () {
            window.setTimeout(watchSlot, 50);
        });
        form.querySelectorAll('[name="candidateIds"]').forEach(function (box) {
            box.addEventListener('change', function () { scheduleFetch(true); });
        });
        if (prev) { prev.addEventListener('click', function () {
            if (page > 1) { page -= 1; fetchPage(); } }); }
        if (next) { next.addEventListener('click', function () {
            if (page < pageCount) { page += 1; fetchPage(); } }); }
        bindTiles();
        syncHiddenSelection();
        renderPagination();
    });
}());
