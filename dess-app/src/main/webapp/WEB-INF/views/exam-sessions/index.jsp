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

    <form method="get" action="${ctx}/app/exam-sessions" class="row" role="search">
        <div class="field grow">
            <label for="sessionSearch"><fmt:message key="examSessions.searchLabel"/></label>
            <input id="sessionSearch" name="q" type="search"
                   value="<c:out value='${page.query}'/>"
                   placeholder="<fmt:message key='examSessions.searchPlaceholder'/>">
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit"><fmt:message key="common.search"/></button>
            <c:if test="${not empty page.query}">
                <a class="btn btn-ghost" href="${ctx}/app/exam-sessions"><fmt:message key="common.clear"/></a>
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

    <c:if test="${canWrite}">
        <h3 class="form-section-title"><fmt:message key="examSessions.schedule"/></h3>
        <p class="hint">The step-by-step assistant picks the assessment, room and time,
        candidates and invigilators by name, then reviews everything before creating
        the session.</p>
        <div class="form-actions">
            <a class="btn" href="${ctx}/app/exam-sessions/schedule">Schedule step by step</a>
        </div>
    </c:if>
</section>

<c:if test="${canWrite}">
    <section class="panel" aria-labelledby="invigilators-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="invigilators-title"><fmt:message key="examSessions.assignInvigilators"/></h2>
                <p class="panel-note"><fmt:message key="examSessions.assignNote"/></p>
            </div>
        </div>
        <c:if test="${not empty page.invigilatorErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.invigilatorErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.invigilatorErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <c:choose>
            <c:when test="${empty page.selectableSessions}">
                <c:set var="emptyState" value="${page.selectableSessionsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/app/exam-sessions" class="grid">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="assignInvigilators">
                    <div class="field">
                        <label for="sessionId"><fmt:message key="examSessions.session"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <select id="sessionId" name="sessionId" required
                                <c:if test="${not empty page.invigilatorErrors.sessionId}">aria-invalid="true" aria-describedby="sessionId-error"</c:if>>
                            <option value=""><fmt:message key="examSessions.chooseSession"/></option>
                            <c:forEach var="session" items="${page.selectableSessions}">
                                <option value="${session.value}" ${session.selectedAttribute}><c:out value="${session.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.invigilatorErrors.sessionId}">
                            <p class="field-error" id="sessionId-error"><c:out value="${page.invigilatorErrors.sessionId}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <span id="assignInvigilatorsLabel">Teachers</span>
                        <ul class="checkbox-list">
                            <c:forEach var="teacher" items="${page.teacherOptions}">
                                <li>
                                    <label>
                                        <input type="checkbox" name="invigilatorId"
                                               value="${teacher.value}" ${teacher.selected ? 'checked' : ''}>
                                        <c:out value="${teacher.label}"/>
                                    </label>
                                </li>
                            </c:forEach>
                        </ul>
                        <p class="hint">Ticked teachers replace the invigilators. Only
                        teachers are accepted.</p>
                        <c:if test="${not empty page.invigilatorErrors.invigilators}">
                            <p class="field-error" id="assignInvigilators-error"><c:out value="${page.invigilatorErrors.invigilators}"/></p>
                        </c:if>
                    </div>
                    <div class="form-actions span-2">
                        <button class="btn" type="submit"><fmt:message key="examSessions.updateInvigilators"/></button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </section>

<c:if test="${canWrite}">
    <section class="panel" aria-labelledby="candidates-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="candidates-title">Link candidates</h2>
                <p class="panel-note">Replaces the linked candidates. Only eligible
                students are accepted; the reason is shown for each rejected name.</p>
            </div>
        </div>
        <c:if test="${not empty page.candidatesErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.candidatesErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.candidatesErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <c:choose>
            <c:when test="${empty page.selectableSessions}">
                <p class="hint">No active session to update. Schedule a session first.</p>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/app/exam-sessions" class="grid">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="linkCandidates">
                    <div class="field">
                        <label for="candidateSessionId">Session <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="candidateSessionId" name="sessionId" required data-narrow="candidateSession"
                                <c:if test="${not empty page.candidatesErrors.sessionId}">aria-invalid="true" aria-describedby="candidateSessionId-error"</c:if>>
                            <option value="">Choose a session</option>
                            <c:forEach var="session" items="${page.selectableSessions}">
                                <option value="${session.value}" ${session.value == page.candidatesForm.sessionId ? 'selected' : ''}><c:out value="${session.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.candidatesErrors.sessionId}">
                            <p class="field-error" id="candidateSessionId-error"><c:out value="${page.candidatesErrors.sessionId}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <span id="linkCandidatesLabel">Students</span>
                        <input id="candidateFilter" type="text" data-filters-list="candidateList"
                               autocomplete="off" placeholder="Type to narrow the list"
                               aria-labelledby="linkCandidatesLabel">
                        <p class="hint" data-filter-count-for-list="candidateList"></p>
                        <ul class="checkbox-list" id="candidateList" data-page-size="20">
                            <c:forEach var="candidate" items="${page.studentOptions}">
                                <li>
                                    <label>
                                        <input type="checkbox" name="candidateId"
                                               value="${candidate.value}" ${candidate.selected ? 'checked' : ''}>
                                        <c:out value="${candidate.label}"/>
                                    </label>
                                </li>
                            </c:forEach>
                        </ul>
                        <p class="hint">Pick a session first to narrow the list to its
                        eligible students. Ticked students replace the linked candidates.
                        Leave empty to unlink everyone; an ineligible tick is rejected
                        with its reason.</p>
                        <c:if test="${not empty page.candidatesErrors.candidates}">
                            <p class="field-error" id="linkCandidates-error"><c:out value="${page.candidatesErrors.candidates}"/></p>
                        </c:if>
                    </div>
                    <div class="form-actions span-2">
                        <button class="btn" type="submit">Link candidates</button>
                    </div>
                </form>

            </c:otherwise>
        </c:choose>
    </section>
</c:if>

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
                <form method="post" action="${ctx}/app/exam-sessions">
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

<%@ include file="/WEB-INF/views/components/filter-select.jspf" %>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
