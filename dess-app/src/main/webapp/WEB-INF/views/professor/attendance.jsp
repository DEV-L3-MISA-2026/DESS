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
            <a class="btn btn-ghost" href="${ctx}${page.backUrl}"><fmt:message key="attendance.backToSession"/></a>
        </div>
    </div>

    <c:if test="${not page.started}">
        <p class="flash warning" role="alert"><c:out value="${page.notStartedLabel}"/></p>
    </c:if>
    <div class="attendance-counters" role="status" aria-live="polite">
        <div><strong data-counter="expected">${page.expected}</strong><span><fmt:message key="attendance.counters.expected"/></span></div>
        <div><strong data-counter="present">${page.present}</strong><span><fmt:message key="attendance.counters.present"/></span></div>
        <div><strong data-counter="late">${page.late}</strong><span><fmt:message key="attendance.counters.late"/></span></div>
        <div><strong data-counter="absent">${page.absent}</strong><span><fmt:message key="attendance.counters.absent"/></span></div>
        <div><strong data-counter="notCalled">${page.notCalled}</strong><span><fmt:message key="attendance.counters.notCalled"/></span></div>
        <div><strong data-counter="copies">${page.copies}</strong><span><fmt:message key="attendance.counters.copies"/></span></div>
    </div>


    <c:if test="${page.started}">
    <nav class="attendance-hub no-print" aria-label="Présences">
        <button type="button" class="btn" data-attendance-nav="scan">Scan</button>
        <button type="button" class="btn btn-ghost" data-attendance-nav="appel">Appel</button>
        <button type="button" class="btn btn-ghost" data-attendance-nav="historique">Historique</button>
        <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/detail?sessionId=${page.sessionId}&amp;section=places">Places, plan de salle</a>
    </nav>
    </c:if>
    <c:if test="${page.started}">
    <div class="attendance-grid no-print" data-attendance-section="scan">
        <section class="attendance-card" aria-labelledby="attendance-scan-title">
            <h3 class="section-title" id="attendance-scan-title"><fmt:message key="attendance.scan.title"/></h3>
            <p class="hint"><fmt:message key="attendance.scan.cameraHint"/></p>
            <video id="attendance-video" class="attendance-video" playsinline muted hidden></video>
            <p class="hint" id="attendance-camera-note" role="status"></p>
            <button type="button" class="btn" id="attendance-camera"><fmt:message key="attendance.scan.camera"/></button>
            <form method="post" action="${ctx}${page.formAction}" id="attendance-scan-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="scan">
                <label for="attendance-token"><fmt:message key="attendance.scan.tokenLabel"/></label>
                <input id="attendance-token" name="token" type="text" autocomplete="off">
                <button class="btn" type="submit"><fmt:message key="attendance.scan.submit"/></button>
            </form>
            <form method="post" action="${ctx}${page.formAction}">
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
                    <form method="post" action="${ctx}${page.formAction}"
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

    </c:if>
    <c:if test="${page.started}">
    <section aria-labelledby="attendance-manual-title" data-attendance-section="appel" hidden>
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
                            <form method="post" action="${ctx}${page.formAction}" class="attendance-manual-form">
                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                <input type="hidden" name="action" value="manual">
                                <input type="hidden" name="personId" value="${candidate.personId}">
                                <c:if test="${page.closed}">
                                <input type="text" name="reason" class="attendance-reason" required
                                       placeholder="Motif de correction"
                                       aria-label="Motif de correction">
                                </c:if>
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
        <nav class="attendance-pagination no-print" data-attendance-pagination aria-label="Pagination appel">
            <button type="button" class="btn btn-ghost btn-sm" data-attendance-prev>Précédent</button>
            <span data-attendance-page-status role="status"></span>
            <button type="button" class="btn btn-ghost btn-sm" data-attendance-next>Suivant</button>
        </nav>
        <p class="hint">Place affichée en lecture seule. Changement de place dans Places, plan de salle du détail session.</p>
    </section>

    </c:if>
    <section aria-labelledby="attendance-history-title" data-attendance-section="historique" hidden>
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
