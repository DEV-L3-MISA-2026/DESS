<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="examSessions.listLabel" var="examSessionsLabel"/>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title"><fmt:message key="examSessions.listTitle"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <form method="get" action="${ctx}/app/exam-sessions/sessions" class="row" role="search">
        <div class="field grow">
            <label for="sessionSearch"><fmt:message key="examSessions.searchLabel"/></label>
            <input id="sessionSearch" name="q" type="search"
                   value="<c:out value='${page.query}'/>"
                   placeholder="<fmt:message key='examSessions.searchPlaceholder'/>">
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit"><fmt:message key="common.search"/></button>
            <c:if test="${not empty page.query}">
                <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions"><fmt:message key="common.clear"/></a>
            </c:if>
        </div>
    </form>
    <p class="hint"><fmt:message key="examSessions.searchHint"/></p>

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${examSessionsLabel}">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="examSessions.sessionId"/></th>
                        <th scope="col"><fmt:message key="assessments.listTitle"/></th>
                        <th scope="col"><fmt:message key="scheduling.starts"/></th>
                        <th scope="col"><fmt:message key="scheduling.ends"/></th>
                        <th scope="col"><fmt:message key="scheduling.rooms"/></th>
                        <th scope="col"><fmt:message key="examSessions.candidates"/></th>
                        <th scope="col"><fmt:message key="examSessions.invigilators"/></th>
                        <th scope="col"><fmt:message key="examSessions.booking"/></th>
                        <th scope="col"><fmt:message key="examSessions.audit"/></th>
                        <th scope="col"><fmt:message key="examSessions.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td class="mono"><c:out value="${session.id}"/></td>
                            <td><c:out value="${session.assessment}"/></td>
                            <td class="mono"><c:out value="${session.startsAt}"/></td>
                            <td class="mono"><c:out value="${session.endsAt}"/></td>
                            <td><c:out value="${session.room}"/></td>
                            <td><c:out value="${session.candidateCount}"/></td>
                            <td><c:out value="${session.invigilators}"/></td>
                            <td>
                                <c:set var="badge" value="${session.booking}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td>
                                <fmt:message key="examSessions.createdBy"/> <c:out value="${session.createdBy}"/>
                                <c:if test="${session.cancelled}">
                                    <br><c:out value="${session.cancelledLabel}"/>
                                </c:if>
                            </td>
                            <td>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/candidates?sessionId=<c:out value='${session.id}'/>"><fmt:message key="examSessions.candidates"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/seating?sessionId=<c:out value='${session.id}'/>"><fmt:message key="examSessions.seating"/></a>
                                <c:if test="${canWrite and not session.cancelled}">
                                    <button type="button" class="btn btn-danger btn-sm"
                                            data-cancel-session="<c:out value='${session.id}'/>">
                                        <fmt:message key="examSessions.cancelSession"/>
                                    </button>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<c:if test="${canWrite}">
    <c:if test="${not empty page.cancelErrors}">
        <div class="flash error" role="alert">
            <strong><fmt:message key="examSessions.notCancelled"/></strong>
            <ul>
                <c:forEach var="entry" items="${page.cancelErrors}">
                    <li><c:out value="${entry.value}"/></li>
                </c:forEach>
            </ul>
        </div>
    </c:if>

    <dialog id="cancel-session-dialog" aria-labelledby="cancel-session-title">
        <div class="dialog-form">
            <div class="dialog-head">
                <div>
                    <h2 id="cancel-session-title"><fmt:message key="examSessions.cancelTitle"/></h2>
                    <p><fmt:message key="examSessions.cancelDescription"/></p>
                </div>
            </div>
            <div class="dialog-body">
                <p><fmt:message key="examSessions.sessionId"/>: <span class="mono" id="cancel-session-label"></span></p>
                <p class="hint"><fmt:message key="examSessions.cancelHint"/></p>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog><fmt:message key="examSessions.keepSession"/></button>
                <form method="post" action="${ctx}/app/exam-sessions/sessions">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="cancelSession">
                    <input type="hidden" name="sessionId" id="cancel-session-id" value="">
                    <button type="submit" class="btn btn-danger"><fmt:message key="examSessions.cancelSession"/></button>
                </form>
            </div>
        </div>
    </dialog>
</c:if>

<script>
(function () {
    var dialog = document.getElementById('cancel-session-dialog');
    if (!dialog) return;

    var idField = document.getElementById('cancel-session-id');
    var label = document.getElementById('cancel-session-label');

    Array.prototype.forEach.call(document.querySelectorAll('[data-cancel-session]'), function (button) {
        button.addEventListener('click', function () {
            var id = button.getAttribute('data-cancel-session');
            idField.value = id;
            label.textContent = id;
            dialog.showModal();
        });
    });

    Array.prototype.forEach.call(dialog.querySelectorAll('[data-close-dialog]'), function (button) {
        button.addEventListener('click', function () { dialog.close(); });
    });
})();
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
