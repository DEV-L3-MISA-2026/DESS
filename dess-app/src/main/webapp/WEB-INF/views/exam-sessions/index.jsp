<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title">Exam sessions</h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <form method="get" action="${ctx}/app/exam-sessions" class="row" role="search">
        <div class="field grow">
            <label for="sessionSearch">Search by session id</label>
            <input id="sessionSearch" name="q" type="search"
                   value="<c:out value='${page.query}'/>"
                   placeholder="Type part or all of the id">
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit">Search</button>
            <c:if test="${not empty page.query}">
                <a class="btn btn-ghost" href="${ctx}/app/exam-sessions">Clear</a>
            </c:if>
        </div>
    </form>
    <p class="hint">The match is case-insensitive and does not need the full id.</p>

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Exam sessions">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Session id</th>
                        <th scope="col">Assessment</th>
                        <th scope="col">Starts (UTC)</th>
                        <th scope="col">Ends (UTC)</th>
                        <th scope="col">Room</th>
                        <th scope="col">Candidates</th>
                        <th scope="col">Invigilators</th>
                        <th scope="col">Booking</th>
                        <th scope="col">Audit</th>
                        <th scope="col">Actions</th>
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
                                Created by <c:out value="${session.createdBy}"/>
                                <c:if test="${session.cancelled}">
                                    <br><c:out value="${session.cancelledLabel}"/>
                                </c:if>
                            </td>
                            <td>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/candidates?sessionId=<c:out value='${session.id}'/>">Candidates</a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/seating?sessionId=<c:out value='${session.id}'/>">Seating</a>
                                <c:if test="${canWrite and not session.cancelled}">
                                    <button type="button" class="btn btn-danger btn-sm"
                                            data-cancel-session="<c:out value='${session.id}'/>">
                                        Cancel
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
        <h3 class="form-section-title">Schedule an exam session</h3>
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
                <h2 class="section-title" id="invigilators-title">Assign invigilators</h2>
                <p class="panel-note">Replaces the current invigilators and their reservations.
                The room and time range stay the same.</p>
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
                        <label for="sessionId">Session <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="sessionId" name="sessionId" required
                                <c:if test="${not empty page.invigilatorErrors.sessionId}">aria-invalid="true" aria-describedby="sessionId-error"</c:if>>
                            <option value="">Choose a session</option>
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
                        <button class="btn" type="submit">Update invigilators</button>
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
            <strong>The session was not cancelled.</strong>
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
                    <h2 id="cancel-session-title">Cancel exam session</h2>
                    <p>This releases the booking and keeps the session, marked as cancelled.</p>
                </div>
            </div>
            <div class="dialog-body">
                <p>Session id: <span class="mono" id="cancel-session-label"></span></p>
                <p class="hint">This cannot be undone. The room and the invigilators become
                available again for the same time range. The session stays listed with
                who cancelled it and when.</p>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog>Keep session</button>
                <form method="post" action="${ctx}/app/exam-sessions">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="cancelSession">
                    <input type="hidden" name="sessionId" id="cancel-session-id" value="">
                    <button type="submit" class="btn btn-danger">Cancel session</button>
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
