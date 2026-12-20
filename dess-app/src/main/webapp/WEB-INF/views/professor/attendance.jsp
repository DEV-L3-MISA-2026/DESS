<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel attendance-panel" aria-labelledby="attendance-title"
         data-attendance data-session-id="${page.sessionId}">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="attendance-title"><c:out value="${page.assessment}"/></h2>
            <p class="panel-note"><c:out value="${page.course}"/> · <c:out value="${page.room}"/></p>
            <p class="panel-note mono"><c:out value="${page.startsAt}"/> - <c:out value="${page.endsAt}"/></p>
            <c:if test="${not empty page.sharedLabel}">
                <p class="panel-note"><c:out value="${page.sharedLabel}"/></p>
            </c:if>
            <c:if test="${page.closed}">
                <p class="panel-note"><strong><c:out value="${page.closedLabel}"/></strong></p>
            </c:if>
        </div>
        <div class="form-actions compact no-print">
            <button type="button" class="btn btn-ghost" onclick="window.print()"><fmt:message key="attendance.manual.print"/></button>
            <a class="btn btn-ghost" href="${ctx}/app/professor/session?sessionId=${page.sessionId}"><fmt:message key="attendance.backToSession"/></a>
        </div>
    </div>

    <div class="attendance-counters" role="status" aria-live="polite">
        <div><strong data-counter="expected">${page.expected}</strong><span><fmt:message key="attendance.counters.expected"/></span></div>
        <div><strong data-counter="present">${page.present}</strong><span><fmt:message key="attendance.counters.present"/></span></div>
        <div><strong data-counter="late">${page.late}</strong><span><fmt:message key="attendance.counters.late"/></span></div>
        <div><strong data-counter="absent">${page.absent}</strong><span><fmt:message key="attendance.counters.absent"/></span></div>
        <div><strong data-counter="notCalled">${page.notCalled}</strong><span><fmt:message key="attendance.counters.notCalled"/></span></div>
        <div><strong data-counter="copies">${page.copies}</strong><span><fmt:message key="attendance.counters.copies"/></span></div>
    </div>

    <form method="post" action="${ctx}/app/professor/attendance?sessionId=${page.sessionId}" class="attendance-mode no-print">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="mode">
        <fieldset>
            <legend><fmt:message key="attendance.mode.label"/></legend>
            <label class="checkbox">
                <input type="radio" name="placementMode" value="FREE" ${page.freePlacement ? 'checked' : ''}>
                <span><strong><fmt:message key="attendance.mode.free"/></strong><br>
                <small><fmt:message key="attendance.mode.freeHint"/></small></span>
            </label>
            <label class="checkbox">
                <input type="radio" name="placementMode" value="ASSIGNED" ${page.freePlacement ? '' : 'checked'}>
                <span><strong><fmt:message key="attendance.mode.assigned"/></strong><br>
                <small><fmt:message key="attendance.mode.assignedHint"/></small></span>
            </label>
        </fieldset>
        <button class="btn btn-ghost" type="submit"><fmt:message key="attendance.mode.save"/></button>
    </form>

    <div class="attendance-grid no-print">
        <section class="attendance-card" aria-labelledby="attendance-scan-title">
            <h3 class="section-title" id="attendance-scan-title"><fmt:message key="attendance.scan.title"/></h3>
            <p class="hint"><fmt:message key="attendance.scan.cameraHint"/></p>
            <video id="attendance-video" class="attendance-video" playsinline muted hidden></video>
            <p class="hint" id="attendance-camera-note" role="status"></p>
            <button type="button" class="btn" id="attendance-camera"><fmt:message key="attendance.scan.camera"/></button>
            <form method="post" action="${ctx}/app/professor/attendance?sessionId=${page.sessionId}" id="attendance-scan-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="scan">
                <label for="attendance-token"><fmt:message key="attendance.scan.tokenLabel"/></label>
                <input id="attendance-token" name="token" type="text" autocomplete="off">
                <button class="btn" type="submit"><fmt:message key="attendance.scan.submit"/></button>
            </form>
            <form method="post" action="${ctx}/app/professor/attendance?sessionId=${page.sessionId}">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="code">
                <label for="attendance-code"><fmt:message key="attendance.scan.codeLabel"/></label>
                <input id="attendance-code" name="code" type="text" autocomplete="off"
                       autocapitalize="characters" placeholder="XXXX-XXXX">
                <button class="btn btn-ghost" type="submit"><fmt:message key="attendance.scan.codeSubmit"/></button>
            </form>
        </section>

        <section class="attendance-card" aria-labelledby="attendance-close-title">
            <h3 class="section-title" id="attendance-close-title"><fmt:message key="attendance.close.title"/></h3>
            <p class="hint"><fmt:message key="attendance.close.hint"/></p>
            <c:choose>
                <c:when test="${page.closed}">
                    <p><strong><c:out value="${page.closedLabel}"/></strong></p>
                </c:when>
                <c:otherwise>
                    <form method="post" action="${ctx}/app/professor/attendance?sessionId=${page.sessionId}"
                          onsubmit="return confirm('<fmt:message key="attendance.close.button"/> ?');">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="close">
                        <label class="checkbox">
                            <input type="checkbox" name="confirmClose">
                            <span><fmt:message key="attendance.close.confirm"/></span>
                        </label>
                        <button class="btn" type="submit"><fmt:message key="attendance.close.button"/></button>
                    </form>
                </c:otherwise>
            </c:choose>
        </section>
    </div>

    <section aria-labelledby="attendance-manual-title">
        <h3 class="section-title" id="attendance-manual-title"><fmt:message key="attendance.manual.title"/></h3>
        <div class="field no-print">
            <label for="attendance-search"><fmt:message key="attendance.manual.search"/></label>
            <input id="attendance-search" type="search" data-attendance-search>
        </div>
        <div class="table-wrap" tabindex="0" role="region">
            <table class="table-stack attendance-table">
                <thead>
                <tr>
                    <th scope="col"><fmt:message key="attendance.column.candidate"/></th>
                    <th scope="col"><fmt:message key="attendance.column.group"/></th>
                    <th scope="col"><fmt:message key="attendance.column.status"/></th>
                    <th scope="col"><fmt:message key="attendance.column.hour"/></th>
                    <th scope="col"><fmt:message key="attendance.column.proposedSeat"/></th>
                    <th scope="col"><fmt:message key="attendance.column.actualSeat"/></th>
                    <th scope="col" class="no-print"><fmt:message key="attendance.column.actions"/></th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="candidate" items="${page.candidates}">
                    <tr data-attendance-row data-search="${candidate.searchText}"
                        data-person-id="${candidate.personId}" tabindex="0">
                        <td data-label="<fmt:message key='attendance.column.candidate'/>">
                            <strong><c:out value="${candidate.name}"/></strong>
                        </td>
                        <td data-label="<fmt:message key='attendance.column.group'/>"><c:out value="${candidate.groupLabel}"/></td>
                        <td data-label="<fmt:message key='attendance.column.status'/>">
                            <span class="attendance-status is-${candidate.statusKind}"><c:out value="${candidate.statusLabel}"/></span>
                        </td>
                        <td class="mono" data-label="<fmt:message key='attendance.column.hour'/>"><c:out value="${candidate.markedAt}"/></td>
                        <td data-label="<fmt:message key='attendance.column.proposedSeat'/>"><c:out value="${candidate.proposedSeat}"/></td>
                        <td data-label="<fmt:message key='attendance.column.actualSeat'/>"><c:out value="${candidate.actualSeat}"/></td>
                        <td class="no-print" data-label="<fmt:message key='attendance.column.actions'/>">
                            <form method="post" action="${ctx}/app/professor/attendance?sessionId=${page.sessionId}" class="attendance-manual-form">
                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                <input type="hidden" name="action" value="manual">
                                <input type="hidden" name="personId" value="${candidate.personId}">
                                <input type="text" name="reason" class="attendance-reason"
                                       placeholder="<fmt:message key='attendance.manual.reason'/>"
                                       aria-label="<fmt:message key='attendance.manual.reason'/>">
                                <button class="btn btn-sm" type="submit" name="status" value="PRESENT"><fmt:message key="attendance.manual.present"/></button>
                                <button class="btn btn-sm btn-ghost" type="submit" name="status" value="LATE"><fmt:message key="attendance.manual.late"/></button>
                                <button class="btn btn-sm btn-ghost" type="submit" name="status" value="ABSENT"><fmt:message key="attendance.manual.absent"/></button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </section>

    <section class="no-print" aria-labelledby="attendance-seat-title">
        <h3 class="section-title" id="attendance-seat-title"><fmt:message key="attendance.seat.planTitle"/></h3>
        <p class="hint"><fmt:message key="attendance.seat.planHint"/></p>
        <p class="hint" id="attendance-seat-selected" role="status"></p>
        <form method="post" action="${ctx}/app/professor/attendance?sessionId=${page.sessionId}"
              id="attendance-seat-form" class="attendance-seat-form">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="seat">
            <label><fmt:message key="attendance.seat.candidate"/>
                <select name="personId" id="attendance-seat-person" required>
                    <c:forEach var="candidate" items="${page.candidates}">
                        <option value="${candidate.personId}"><c:out value="${candidate.name}"/></option>
                    </c:forEach>
                </select>
            </label>
            <label><fmt:message key="attendance.seat.number"/>
                <input name="seatNumber" id="attendance-seat-number" type="number" min="1" required>
            </label>
            <button class="btn" type="submit"><fmt:message key="attendance.seat.change"/></button>
        </form>
        <div class="attendance-seat-plan" data-attendance-seats>
            <c:forEach var="seat" items="${page.seats}">
                <button type="button" class="attendance-seat is-${seat.state}"
                        data-seat-number="${seat.number}" ${seat.state == 'blocked' ? 'disabled' : ''}>
                    <strong>${seat.number}</strong>
                    <span><c:out value="${seat.label}"/></span>
                    <c:if test="${not empty seat.sessionLabel}">
                        <small><c:out value="${seat.sessionLabel}"/></small>
                    </c:if>
                </button>
            </c:forEach>
        </div>
    </section>

    <section aria-labelledby="attendance-history-title">
        <h3 class="section-title" id="attendance-history-title"><fmt:message key="attendance.history.title"/></h3>
        <c:choose>
            <c:when test="${empty page.history}">
                <p class="hint"><fmt:message key="attendance.history.empty"/></p>
            </c:when>
            <c:otherwise>
                <ul class="attendance-history">
                    <c:forEach var="line" items="${page.history}">
                        <li><c:out value="${line}"/></li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>
</section>

<script src="${ctx}/assets/js/attendance.js?v=${applicationScope.assetVersion}"></script>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
