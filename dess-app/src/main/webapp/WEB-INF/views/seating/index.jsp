<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel seating-panel" aria-labelledby="seating-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="seating-title"><fmt:message key="seating.planTitle"/></h2>
            <p class="panel-note"><c:out value="${page.sessionLabel}"/></p>
            <p class="panel-note">
                <c:choose>
                    <c:when test="${page.multiSession}">
                        <fmt:message key="seating.sharedRoom"><fmt:param value="${page.sharedSessionCount}"/></fmt:message>
                    </c:when>
                    <c:otherwise><fmt:message key="seating.singleRoom"/></c:otherwise>
                </c:choose>
            </p>
        </div>
        <div class="form-actions compact no-print">
            <button type="button" class="btn btn-ghost" id="print-seating"><fmt:message key="seating.print"/></button>
        </div>
    </div>

    <c:if test="${not empty page.seatErrors.form}">
        <div class="flash error" role="alert"><c:out value="${page.seatErrors.form}"/></div>
    </c:if>
    <c:if test="${page.preview}">
        <div class="flash seating-preview-banner" role="status">
            <strong><fmt:message key="seating.previewTitle"/></strong>
            <fmt:message key="seating.previewText"><fmt:param value="${page.previewCount}"/></fmt:message>
        </div>
    </c:if>
    <c:if test="${not page.layoutConfigured}">
        <p class="hint seating-default-note">
            <fmt:message key="seating.defaultLayout"/>
            <a href="${ctx}/app/scheduling"><fmt:message key="seating.configureRoom"/></a>
        </p>
    </c:if>

    <div class="seating-counters" aria-label="<fmt:message key='seating.planTitle'/>">
        <div><strong><c:out value="${page.capacity}"/></strong><span><fmt:message key="seating.capacity"/></span></div>
        <div><strong><c:out value="${page.seatedCandidateCount}"/>/<c:out value="${page.candidateCount}"/></strong><span><fmt:message key="seating.candidatesPlaced"/></span></div>
        <div><strong><c:out value="${page.freeCount}"/></strong><span><fmt:message key="seating.placesFree"/></span></div>
        <div><strong><c:out value="${page.unseatedCandidateCount}"/></strong><span><fmt:message key="seating.unseated"/></span></div>
        <c:if test="${page.blockedCount gt 0}">
            <div><strong><c:out value="${page.blockedCount}"/></strong><span><fmt:message key="seating.placesBlocked"/></span></div>
        </c:if>
    </div>

    <c:if test="${not empty page.legend}">
        <div class="seating-legend" aria-label="<fmt:message key='seating.legend'/>">
            <h3><fmt:message key="seating.legend"/></h3>
            <ul>
                <c:forEach var="item" items="${page.legend}">
                    <li>
                        <span class="seating-swatch seating-color-${item.colorIndex}" aria-hidden="true"></span>
                        <span><strong><c:out value="${item.label}"/></strong>
                        <small><c:out value="${item.detail}"/> -
                        <fmt:message key="seating.legendCount">
                            <fmt:param value="${item.seatedCount}"/><fmt:param value="${item.candidateCount}"/>
                        </fmt:message></small></span>
                    </li>
                </c:forEach>
            </ul>
        </div>
    </c:if>

    <div class="field seating-search no-print">
        <label for="seating-search"><fmt:message key="seating.searchCandidate"/></label>
        <input id="seating-search" type="search" autocomplete="off"
               placeholder="<fmt:message key='seating.searchPlaceholder'/>">
    </div>
    <p class="hint no-print"><fmt:message key="seating.manualHint"/></p>
    <p class="seating-selection-status" id="seating-selection-status" role="status" aria-live="polite"></p>

    <div class="seating-room" role="group" aria-label="<fmt:message key='seating.planTitle'/>">
        <div class="seating-front">
            <span class="seating-door" aria-label="<fmt:message key='seating.door'/>">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 21V4a1 1 0 0 1 1-1h9a1 1 0 0 1 1 1v17M3 21h18M13 12h.01" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>
                <fmt:message key="seating.door"/>
            </span>
            <span class="seating-board"><fmt:message key="seating.board"/></span>
            <span class="seating-door-spacer" aria-hidden="true"></span>
        </div>

        <c:forEach var="row" items="${page.rows}" varStatus="rowStatus">
            <div class="seating-row" style="--seating-columns:${page.gridColumns}">
                <span class="seating-row-label">
                    <fmt:message key="seating.row"><fmt:param value="${rowStatus.index + 1}"/></fmt:message>
                </span>
                <c:forEach var="seat" items="${row}">
                    <button type="button"
                            class="seating-seat seating-${seat.state} seating-color-${seat.colorIndex}"
                            style="grid-column:${seat.gridColumn + 1}"
                            data-seat-number="${seat.seatNumber}"
                            data-state="${seat.state}"
                            data-candidate-key="<c:if test='${seat.occupied}'>${seat.sessionId}:${seat.personId}</c:if>"
                            data-candidate-name="<c:out value='${seat.candidateLabel}'/>"
                            data-search="<c:out value='${seat.searchText}'/>"
                            aria-label="<c:out value='${seat.ariaLabel}'/>"
                            aria-pressed="false"
                            <c:if test="${seat.blocked}">disabled</c:if>>
                        <svg class="seating-desk-icon" viewBox="0 0 48 36" aria-hidden="true">
                            <rect x="7" y="7" width="34" height="13" rx="3"></rect>
                            <path d="M12 20v8M36 20v8M15 29h18"></path>
                            <path d="M17 31v3M31 31v3"></path>
                        </svg>
                        <span class="seating-seat-number"><c:out value="${seat.seatNumber}"/></span>
                        <c:choose>
                            <c:when test="${seat.occupied}">
                                <span class="seating-initials" aria-hidden="true"><c:out value="${seat.initials}"/></span>
                                <span class="seating-name"><c:out value="${seat.candidateLabel}"/></span>
                                <c:if test="${not empty seat.groupLabel}">
                                    <span class="seating-group"><c:out value="${seat.groupLabel}"/></span>
                                </c:if>
                                <c:if test="${seat.proposed}">
                                    <span class="seating-state-label"><fmt:message key="seating.proposed"/></span>
                                </c:if>
                            </c:when>
                            <c:when test="${seat.blocked}">
                                <span class="seating-state-label"><fmt:message key="seating.blocked"/></span>
                            </c:when>
                            <c:otherwise>
                                <span class="seating-state-label"><fmt:message key="seating.free"/></span>
                            </c:otherwise>
                        </c:choose>
                    </button>
                </c:forEach>
            </div>
        </c:forEach>
    </div>

    <c:if test="${canWrite and not empty page.unseatedCandidates}">
        <section class="seating-unseated no-print" aria-labelledby="seating-unseated-title">
            <h3 id="seating-unseated-title"><fmt:message key="seating.unseated"/> (<c:out value="${page.unseatedCandidateCount}"/>)</h3>
            <div class="seating-candidate-chips">
                <c:forEach var="candidate" items="${page.unseatedCandidates}">
                    <button type="button" class="seating-candidate-chip"
                            data-candidate-key="${candidate.value}"
                            data-candidate-name="<c:out value='${candidate.label}'/>"
                            aria-pressed="false">
                        <c:out value="${candidate.label}"/>
                    </button>
                </c:forEach>
            </div>
        </section>
    </c:if>

    <c:if test="${canWrite}">
        <div class="seating-actions no-print">
            <form method="post" action="${ctx}/app/exam-sessions/seating" id="seating-assign-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="assignSeat">
                <input type="hidden" name="sessionId" value="${page.sessionId}">
                <input type="hidden" name="candidateKey" id="seating-assign-candidate">
                <input type="hidden" name="seatNumber" id="seating-assign-seat">
            </form>
            <form method="post" action="${ctx}/app/exam-sessions/seating" id="seating-swap-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="swapSeats">
                <input type="hidden" name="sessionId" value="${page.sessionId}">
                <input type="hidden" name="firstCandidateKey" id="seating-swap-first">
                <input type="hidden" name="secondCandidateKey" id="seating-swap-second">
            </form>
            <form method="post" action="${ctx}/app/exam-sessions/seating" id="seating-remove-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="removeSeat">
                <input type="hidden" name="sessionId" value="${page.sessionId}">
                <input type="hidden" name="candidateKey" id="seating-remove-candidate">
                <button type="button" class="btn btn-ghost" id="seating-remove-button" disabled>
                    <fmt:message key="seating.removeSeat"/>
                </button>
            </form>
            <button type="button" class="btn btn-ghost" id="seating-clear-selection">
                <fmt:message key="seating.clearSelection"/>
            </button>
        </div>

        <section class="seating-auto no-print" aria-labelledby="seating-auto-title">
            <h3 id="seating-auto-title"><fmt:message key="seating.autoTitle"/></h3>
            <p class="hint"><fmt:message key="seating.autoHint"/></p>
            <form method="post" action="${ctx}/app/exam-sessions/seating" class="seating-auto-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="previewAuto">
                <input type="hidden" name="sessionId" value="${page.sessionId}">
                <div class="field">
                    <label for="seating-auto-mode"><fmt:message key="seating.autoMode"/></label>
                    <select id="seating-auto-mode" name="mode">
                        <c:if test="${page.multiSession or page.multiGroup}">
                            <option value="ALTERNATE_LEVELS" ${empty page.previewMode or page.previewMode eq 'ALTERNATE_LEVELS' ? 'selected' : ''}><fmt:message key="seating.autoAlternate"/></option>
                        </c:if>
                        <option value="ALPHABETICAL" ${page.previewMode eq 'ALPHABETICAL' ? 'selected' : ''}><fmt:message key="seating.autoAlphabetical"/></option>
                        <option value="ROW_BY_ROW" ${page.previewMode eq 'ROW_BY_ROW' ? 'selected' : ''}><fmt:message key="seating.autoRowByRow"/></option>
                        <option value="SPACED" ${page.previewMode eq 'SPACED' ? 'selected' : ''}><fmt:message key="seating.autoSpaced"/></option>
                    </select>
                </div>
                <label class="checkbox">
                    <input type="checkbox" name="redoAutomatic" value="true" ${page.previewRedo ? 'checked' : ''}>
                    <span><fmt:message key="seating.autoRedo"/></span>
                </label>
                <button class="btn btn-ghost" type="submit"><fmt:message key="seating.autoPreview"/></button>
            </form>
            <c:if test="${page.preview}">
                <div class="form-actions">
                    <form method="post" action="${ctx}/app/exam-sessions/seating">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="applyAuto">
                        <input type="hidden" name="sessionId" value="${page.sessionId}">
                        <input type="hidden" name="mode" value="${page.previewMode}">
                        <input type="hidden" name="redoAutomatic" value="${page.previewRedo}">
                        <button class="btn" type="submit" data-disable-on-submit><fmt:message key="seating.autoApply"/></button>
                    </form>
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/seating?sessionId=${page.sessionId}">
                        <fmt:message key="seating.autoCancel"/>
                    </a>
                </div>
            </c:if>
            <form method="post" action="${ctx}/app/exam-sessions/seating"
                  onsubmit="return confirm('<fmt:message key="seating.confirmClearAuto"/>');">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="clearAuto">
                <input type="hidden" name="sessionId" value="${page.sessionId}">
                <button class="btn btn-ghost" type="submit"><fmt:message key="seating.autoClear"/></button>
            </form>
        </section>

        <details class="seating-manual-fallback no-print">
            <summary><fmt:message key="seating.assign"/></summary>
            <c:choose>
                <c:when test="${empty page.candidates}">
                    <p class="hint"><fmt:message key="seating.noCandidates"/></p>
                </c:when>
                <c:otherwise>
                    <form method="post" action="${ctx}/app/exam-sessions/seating" class="grid">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="assignSeat">
                        <input type="hidden" name="sessionId" value="${page.sessionId}">
                        <div class="field">
                            <label for="candidateKey"><fmt:message key="results.candidate"/></label>
                            <select id="candidateKey" name="candidateKey" required>
                                <option value=""><fmt:message key="seating.chooseCandidate"/></option>
                                <c:forEach var="candidate" items="${page.candidates}">
                                    <option value="${candidate.value}" ${candidate.selectedAttribute}><c:out value="${candidate.label}"/></option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="field">
                            <label for="seatNumber"><fmt:message key="seating.seatNumber"/></label>
                            <input id="seatNumber" name="seatNumber" type="number" min="1" max="${page.capacity + page.blockedCount}" required
                                   value="<c:out value='${page.seatForm.seatNumber}'/>">
                        </div>
                        <div class="form-actions span-2">
                            <button class="btn" type="submit" data-disable-on-submit><fmt:message key="seating.assignAction"/></button>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </details>
    </c:if>

    <section class="seating-print-list" aria-labelledby="seating-list-title">
        <h3 id="seating-list-title"><fmt:message key="seating.listByGroup"/></h3>
        <c:choose>
            <c:when test="${empty page.seats}">
                <c:set var="emptyState" value="${page.seatsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0">
                    <table class="table-stack">
                        <thead><tr>
                            <th scope="col"><fmt:message key="seating.seat"/></th>
                            <th scope="col"><fmt:message key="results.candidate"/></th>
                            <th scope="col"><fmt:message key="seating.group"/></th>
                            <th scope="col"><fmt:message key="seating.session"/></th>
                            <th scope="col"><fmt:message key="seating.source"/></th>
                        </tr></thead>
                        <tbody>
                        <c:forEach var="seat" items="${page.seats}">
                            <tr>
                                <td data-label="<fmt:message key='seating.seat'/>"><c:out value="${seat.seatNumber}"/></td>
                                <td data-label="<fmt:message key='results.candidate'/>"><c:out value="${seat.candidateLabel}"/></td>
                                <td data-label="<fmt:message key='seating.group'/>">
                                    <c:choose><c:when test="${empty seat.groupLabel}"><fmt:message key="seating.noGroup"/></c:when>
                                    <c:otherwise><c:out value="${seat.groupLabel}"/></c:otherwise></c:choose>
                                </td>
                                <td data-label="<fmt:message key='seating.session'/>"><c:out value="${seat.sessionLabel}"/></td>
                                <td data-label="<fmt:message key='seating.source'/>">
                                    <c:choose><c:when test="${seat.source eq 'AUTOMATIC'}"><fmt:message key="seating.sourceAutomatic"/></c:when>
                                    <c:otherwise><fmt:message key="seating.sourceManual"/></c:otherwise></c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</section>

<script>
(function () {
    var printButton = document.getElementById('print-seating');
    if (printButton) printButton.addEventListener('click', function () { window.print(); });

    var search = document.getElementById('seating-search');
    var seats = Array.prototype.slice.call(document.querySelectorAll('.seating-seat'));
    if (search) {
        search.addEventListener('input', function () {
            var query = search.value.trim().toLocaleLowerCase();
            seats.forEach(function (seat) {
                var match = query && (seat.getAttribute('data-search') || '').indexOf(query) >= 0;
                seat.classList.toggle('seating-search-match', !!match);
                seat.classList.toggle('seating-search-dim', !!query && !match);
            });
        });
    }

    var selectedCandidate = '';
    var selectedCandidateName = '';
    var selectedSeat = '';
    var status = document.getElementById('seating-selection-status');
    var removeButton = document.getElementById('seating-remove-button');

    function clearSelection() {
        selectedCandidate = '';
        selectedCandidateName = '';
        selectedSeat = '';
        document.querySelectorAll('.seating-selected').forEach(function (el) {
            el.classList.remove('seating-selected');
            el.setAttribute('aria-pressed', 'false');
        });
        if (status) status.textContent = '';
        if (removeButton) removeButton.disabled = true;
    }
    function select(element, candidate, name, seat) {
        clearSelection();
        selectedCandidate = candidate || '';
        selectedCandidateName = name || '';
        selectedSeat = seat || '';
        if (element) {
            element.classList.add('seating-selected');
            element.setAttribute('aria-pressed', 'true');
        }
        if (status) status.textContent = name || (seat ? seat : '');
        if (removeButton) removeButton.disabled = !candidate;
    }
    function submitAssign(candidate, seat) {
        document.getElementById('seating-assign-candidate').value = candidate;
        document.getElementById('seating-assign-seat').value = seat;
        document.getElementById('seating-assign-form').submit();
    }
    function submitSwap(first, second) {
        document.getElementById('seating-swap-first').value = first;
        document.getElementById('seating-swap-second').value = second;
        document.getElementById('seating-swap-form').submit();
    }

    document.querySelectorAll('.seating-candidate-chip').forEach(function (chip) {
        chip.addEventListener('click', function () {
            var candidate = chip.getAttribute('data-candidate-key');
            var name = chip.getAttribute('data-candidate-name');
            if (selectedSeat && !selectedCandidate) {
                submitAssign(candidate, selectedSeat);
                return;
            }
            select(chip, candidate, name, '');
        });
    });

    seats.forEach(function (seat) {
        seat.addEventListener('click', function () {
            var state = seat.getAttribute('data-state');
            var number = seat.getAttribute('data-seat-number');
            var candidate = seat.getAttribute('data-candidate-key');
            var name = seat.getAttribute('data-candidate-name');
            if (state === 'free') {
                if (selectedCandidate) {
                    submitAssign(selectedCandidate, number);
                } else {
                    select(seat, '', '', number);
                }
                return;
            }
            if (state === 'occupied' || state === 'proposed') {
                if (selectedCandidate && selectedCandidate !== candidate && selectedSeat) {
                    submitSwap(selectedCandidate, candidate);
                } else {
                    select(seat, candidate, name, number);
                }
            }
        });
    });

    var clearButton = document.getElementById('seating-clear-selection');
    if (clearButton) clearButton.addEventListener('click', clearSelection);
    if (removeButton) {
        removeButton.addEventListener('click', function () {
            if (!selectedCandidate) return;
            if (!window.confirm('<fmt:message key="seating.confirmRemove"/>')) return;
            document.getElementById('seating-remove-candidate').value = selectedCandidate;
            document.getElementById('seating-remove-form').submit();
        });
    }
    document.querySelectorAll('[data-disable-on-submit]').forEach(function (button) {
        button.form.addEventListener('submit', function () { button.disabled = true; });
    });
})();
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
