<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="session-requests-title">
    <h2 class="section-title" id="session-requests-title"><fmt:message key="sessionRequests.title"/></h2>
    <p class="panel-note"><fmt:message key="sessionRequests.hint"/></p>
    <c:choose>
        <c:when test="${empty page.requests}">
            <p class="flash info" role="status"><fmt:message key="sessionRequests.empty"/></p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region">
                <table class="table-stack">
                    <thead><tr>
                        <th scope="col"><fmt:message key="sessionRequests.professor"/></th>
                        <th scope="col"><fmt:message key="student.column.assessment"/></th>
                        <th scope="col"><fmt:message key="professor.column.schedule"/></th>
                        <th scope="col"><fmt:message key="student.column.room"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                        <th scope="col"><fmt:message key="professor.column.open"/></th>
                    </tr></thead>
                    <tbody>
                    <c:forEach var="item" items="${page.requests}">
                        <tr>
                            <td data-label="<fmt:message key='sessionRequests.professor'/>"><c:out value="${item.professor}"/></td>
                            <td data-label="<fmt:message key='student.column.assessment'/>">
                                <c:out value="${item.assessment}"/><br><small><c:out value="${item.course}"/></small><br>
                                <small><c:out value="${item.hierarchy}"/></small>
                            </td>
                            <td class="mono" data-label="<fmt:message key='professor.column.schedule'/>">
                                <c:out value="${item.startsAt}"/><br><c:out value="${item.endsAt}"/>
                            </td>
                            <td data-label="<fmt:message key='student.column.room'/>"><c:out value="${item.room}"/></td>
                            <td data-label="<fmt:message key='student.column.status'/>">
                                <c:set var="badge" value="${item.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="<fmt:message key='professor.column.open'/>">
                                <a class="btn btn-sm" href="${ctx}/app/exam-sessions/requests?requestId=${item.id}">
                                    <fmt:message key="sessionRequests.open"/>
                                </a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<c:if test="${not empty page.selected}">
<section class="panel" aria-labelledby="session-request-detail-title">
    <h2 class="section-title" id="session-request-detail-title"><c:out value="${page.selected.assessment}"/></h2>
    <p class="panel-note"><c:out value="${page.selected.professor}"/> - <c:out value="${page.selected.course}"/></p>
    <p class="panel-note"><c:out value="${page.selected.hierarchy}"/></p>
    <p><fmt:message key="sessionRequests.candidates"/> (<c:out value="${page.selected.candidateCount}"/>) :
        <c:out value="${page.selected.candidates}"/></p>
    <p><fmt:message key="professor.request.invigilators"/> : <c:out value="${page.selected.invigilators}"/></p>
    <c:if test="${not empty page.selected.reason}">
        <p class="flash info" role="status"><c:out value="${page.selected.reason}"/></p>
    </c:if>
    <c:if test="${not empty page.error}">
        <div class="flash error" role="alert"><c:out value="${page.error}"/></div>
    </c:if>
    <c:choose>
        <c:when test="${page.selected.pending and page.canWrite}">
            <form method="post" action="${ctx}/app/exam-sessions/requests" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="requestId" value="${page.selected.id}">
                <div class="field">
                    <label for="approveStart"><fmt:message key="examSessions.newStart"/></label>
                    <input id="approveStart" name="startsAt" type="datetime-local" step="900" required value="${page.startsAtInput}">
                </div>
                <div class="field">
                    <label for="approveEnd"><fmt:message key="examSessions.newEnd"/></label>
                    <input id="approveEnd" name="endsAt" type="datetime-local" step="900" required value="${page.endsAtInput}">
                </div>
                <fieldset class="span-2">
                    <legend><fmt:message key="professor.request.invigilators"/></legend>
                    <ul class="checkbox-list">
                    <c:forEach var="invigilator" items="${page.invigilators}">
                        <li><label class="checkbox">
                            <input type="checkbox" name="invigilatorIds" value="${invigilator.id}" ${invigilator.checkedAttribute}>
                            <c:out value="${invigilator.name}"/>
                        </label></li>
                    </c:forEach>
                    </ul>
                </fieldset>
                <c:set var="availabilityPanel" value="${page.roomAvailability}"/>
                <c:set var="availabilityCheckAction" value="checkApproval"/>
                <c:set var="availabilityProposeAction" value="proposeApproval"/>
                <c:set var="availabilityProposalAction" value="applyApprovalProposal"/>
                <%@ include file="/WEB-INF/views/components/room-availability.jspf" %>
                <div class="form-actions">
                    <button class="btn btn-primary" type="submit" name="action" value="approveRequest" data-disable-on-submit>
                        <fmt:message key="sessionRequests.approve"/>
                    </button>
                </div>
            </form>
            <form method="post" action="${ctx}/app/exam-sessions/requests" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="requestId" value="${page.selected.id}">
                <div class="field span-2">
                    <label for="rejectReason"><fmt:message key="sessionRequests.rejectReason"/></label>
                    <textarea id="rejectReason" name="reason" required maxlength="1000"></textarea>
                </div>
                <div class="form-actions">
                    <button class="btn btn-danger" type="submit" name="action" value="rejectRequest" data-disable-on-submit>
                        <fmt:message key="sessionRequests.reject"/>
                    </button>
                </div>
            </form>
        </c:when>
        <c:when test="${not empty page.selected.createdSessionId}">
            <a class="btn" href="${ctx}/app/exam-sessions/detail?sessionId=${page.selected.createdSessionId}">
                <fmt:message key="professor.requests.openSession"/>
            </a>
        </c:when>
    </c:choose>
</section>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
