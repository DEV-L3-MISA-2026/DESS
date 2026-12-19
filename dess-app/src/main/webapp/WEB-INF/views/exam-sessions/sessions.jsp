<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>
<fmt:message key="examSessions.listLabel" var="examSessionsLabel"/>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title"><fmt:message key="examSessions.listTitle"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/> - <fmt:message key="examSessions.localTimeNote"/></p>
        </div>
        <c:if test="${canWrite}">
            <a class="btn" href="${ctx}/app/exam-sessions/schedule"><fmt:message key="examSessions.planSession"/></a>
        </c:if>
    </div>

    <form method="get" action="${ctx}/app/exam-sessions/sessions" class="grid" role="search">
        <div class="field">
            <label for="sessionSearch"><fmt:message key="examSessions.searchHuman"/></label>
            <input id="sessionSearch" name="q" type="search" value="<c:out value='${page.query}'/>"
                   placeholder="<fmt:message key='examSessions.searchPlaceholder'/>">
        </div>
        <div class="field">
            <label for="sessionStatus"><fmt:message key="examSessions.status"/></label>
            <select id="sessionStatus" name="status">
                <option value="active" ${page.status eq 'active' ? 'selected' : ''}><fmt:message key="examSessions.activeSessions"/></option>
                <option value="cancelled" ${page.status eq 'cancelled' ? 'selected' : ''}><fmt:message key="examSessions.cancelledSessions"/></option>
                <option value="all" ${page.status eq 'all' ? 'selected' : ''}><fmt:message key="examSessions.allStatuses"/></option>
            </select>
        </div>
        <div class="field">
            <label for="sessionPeriod"><fmt:message key="examSessions.period"/></label>
            <select id="sessionPeriod" name="period">
                <option value="all" ${page.period eq 'all' ? 'selected' : ''}><fmt:message key="examSessions.allPeriods"/></option>
                <option value="upcoming" ${page.period eq 'upcoming' ? 'selected' : ''}><fmt:message key="examSessions.upcoming"/></option>
                <option value="today" ${page.period eq 'today' ? 'selected' : ''}><fmt:message key="examSessions.today"/></option>
                <option value="week" ${page.period eq 'week' ? 'selected' : ''}><fmt:message key="examSessions.thisWeek"/></option>
                <option value="past" ${page.period eq 'past' ? 'selected' : ''}><fmt:message key="examSessions.past"/></option>
            </select>
        </div>
        <div class="field">
            <label for="sessionRoom"><fmt:message key="scheduling.rooms"/></label>
            <select id="sessionRoom" name="roomId">
                <option value=""><fmt:message key="examSessions.allRooms"/></option>
                <c:forEach var="room" items="${page.roomOptions}">
                    <option value="${room.value}" ${room.selectedAttribute}><c:out value="${room.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <label for="sessionExam"><fmt:message key="examSessions.exam"/></label>
            <select id="sessionExam" name="assessmentId">
                <option value=""><fmt:message key="examSessions.allExams"/></option>
                <c:forEach var="exam" items="${page.assessmentOptions}">
                    <option value="${exam.value}" ${exam.selectedAttribute}><c:out value="${exam.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-actions">
            <button class="btn" type="submit"><fmt:message key="examSessions.filter"/></button>
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions"><fmt:message key="common.clear"/></a>
        </div>
    </form>
    <p class="hint"><fmt:message key="examSessions.searchHumanHint"/></p>

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${examSessionsLabel}">
                <table class="table-stack">
                    <thead><tr>
                        <th scope="col"><fmt:message key="examSessions.exam"/></th>
                        <th scope="col"><fmt:message key="scheduling.starts"/></th>
                        <th scope="col"><fmt:message key="scheduling.ends"/></th>
                        <th scope="col"><fmt:message key="scheduling.rooms"/></th>
                        <th scope="col"><fmt:message key="examSessions.candidates"/></th>
                        <th scope="col"><fmt:message key="examSessions.invigilators"/></th>
                        <th scope="col"><fmt:message key="examSessions.booking"/></th>
                        <th scope="col"><fmt:message key="examSessions.audit"/></th>
                        <th scope="col"><fmt:message key="examSessions.actions"/></th>
                    </tr></thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td data-label="<fmt:message key='examSessions.exam'/>">
                                <a href="${ctx}/app/exam-sessions/exam?assessmentId=${session.assessmentId}"><strong><c:out value="${session.assessment}"/></strong></a>
                                <c:if test="${not empty session.course}"><br><span class="muted"><c:out value="${session.course}"/></span></c:if>
                            </td>
                            <td class="mono" data-label="<fmt:message key='scheduling.starts'/>"><c:out value="${session.startsAt}"/></td>
                            <td class="mono" data-label="<fmt:message key='scheduling.ends'/>"><c:out value="${session.endsAt}"/></td>
                            <td data-label="<fmt:message key='scheduling.rooms'/>"><c:out value="${session.room}"/></td>
                            <td data-label="<fmt:message key='examSessions.candidates'/>"><c:out value="${session.candidateCount}"/></td>
                            <td data-label="<fmt:message key='examSessions.invigilators'/>"><c:out value="${session.invigilators}"/></td>
                            <td data-label="<fmt:message key='examSessions.booking'/>">
                                <c:set var="badge" value="${session.booking}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                <c:if test="${session.cancelled}"><br><span class="muted"><c:out value="${session.cancelledLabel}"/></span></c:if>
                            </td>
                            <td data-label="<fmt:message key='examSessions.audit'/>">
                                <fmt:message key="examSessions.createdBy"/> <c:out value="${session.createdBy}"/>
                                <c:if test="${session.cancelled}">
                                    <br><c:out value="${session.cancelledLabel}"/>
                                </c:if>
                            </td>
                            <td data-label="<fmt:message key='examSessions.actions'/>" class="session-actions">
                                <a class="btn btn-sm" href="${ctx}/app/exam-sessions/detail?sessionId=${session.id}"><fmt:message key="examSessions.detail"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/candidates?sessionId=${session.id}"><fmt:message key="examSessions.candidates"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/seating?sessionId=${session.id}"><fmt:message key="examSessions.seatingPlan"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/results/entry?sessionId=${session.id}"><fmt:message key="examSessions.results"/></a>
                                <c:if test="${canWrite and not session.cancelled}">
                                    <button type="button" class="btn btn-danger btn-sm"
                                            data-cancel-session="<c:out value='${session.id}'/>"
                                            data-cancel-label="<c:out value='${session.assessment}'/> &middot; <c:out value='${session.startsAt}'/> &middot; <c:out value='${session.room}'/>">
                                        <fmt:message key="examSessions.cancelSession"/>
                                    </button>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
            <nav class="pagination" aria-label="<fmt:message key='examSessions.listTitle'/>">
                <c:if test="${page.hasPreviousPage}">
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions?q=${page.query}&amp;status=${page.status}&amp;period=${page.period}&amp;roomId=${page.roomId}&amp;assessmentId=${page.assessmentId}&amp;page=${page.pageNumber - 1}"><fmt:message key="examSessions.previousPage"/></a>
                </c:if>
                <span><fmt:message key="examSessions.pageOf"><fmt:param value="${page.pageNumber}"/><fmt:param value="${page.pageCount}"/></fmt:message></span>
                <c:if test="${page.hasNextPage}">
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions?q=${page.query}&amp;status=${page.status}&amp;period=${page.period}&amp;roomId=${page.roomId}&amp;assessmentId=${page.assessmentId}&amp;page=${page.pageNumber + 1}"><fmt:message key="examSessions.nextPage"/></a>
                </c:if>
            </nav>
        </c:otherwise>
    </c:choose>
</section>

<c:if test="${canWrite}">
    <dialog id="cancel-session-dialog" aria-labelledby="cancel-session-title">
        <div class="dialog-form">
            <div class="dialog-head">
                <div>
                    <h2 id="cancel-session-title"><fmt:message key="examSessions.cancelTitle"/></h2>
                    <p><fmt:message key="examSessions.cancelDescription"/></p>
                </div>
            </div>
            <div class="dialog-body">
                <p><strong id="cancel-session-label"></strong></p>
                <p class="hint"><fmt:message key="examSessions.cancelHint"/></p>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog><fmt:message key="examSessions.keepSession"/></button>
                <form method="post" action="${ctx}/app/exam-sessions/sessions">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="cancelSession">
                    <input type="hidden" name="sessionId" id="cancel-session-id" value="">
                    <button type="submit" class="btn btn-danger" data-disable-on-submit><fmt:message key="examSessions.cancelSession"/></button>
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
    document.querySelectorAll('[data-cancel-session]').forEach(function (button) {
        button.addEventListener('click', function () {
            var id = button.getAttribute('data-cancel-session');
            idField.value = id;
            label.textContent = button.getAttribute('data-cancel-label');
            dialog.showModal();
        });
    });
    dialog.querySelectorAll('[data-close-dialog]').forEach(function (button) {
        button.addEventListener('click', function () { dialog.close(); });
    });
    document.querySelectorAll('[data-disable-on-submit]').forEach(function (button) {
        if (button.form) button.form.addEventListener('submit', function () { button.disabled = true; });
    });
})();
</script>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
