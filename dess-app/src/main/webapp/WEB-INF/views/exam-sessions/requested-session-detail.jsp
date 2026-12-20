<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="requested-session-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="requested-session-title"><c:out value="${page.request.assessment}"/></h2>
            <p class="panel-note"><fmt:message key="sessionRequests.professor"/> : <c:out value="${page.request.professor}"/></p>
            <p class="panel-note"><c:out value="${page.request.course}"/></p>
            <p class="panel-note"><c:out value="${page.request.hierarchy}"/></p>
        </div>
        <div class="form-actions compact">
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/exam?assessmentId=${page.assessmentId}">
                <fmt:message key="sessionRequests.backToExam"/>
            </a>
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions">
                <fmt:message key="examSessions.backToSessions"/>
            </a>
        </div>
    </div>

    <dl class="detail-grid">
        <div>
            <dt><fmt:message key="student.column.status"/></dt>
            <dd>
                <c:set var="badge" value="${page.request.status}"/>
                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
            </dd>
        </div>
        <div>
            <dt><fmt:message key="professor.column.schedule"/></dt>
            <dd class="mono"><c:out value="${page.request.startsAt}"/><br><c:out value="${page.request.endsAt}"/></dd>
        </div>
        <div>
            <dt><fmt:message key="student.column.room"/></dt>
            <dd><c:out value="${page.request.room}"/></dd>
        </div>
        <div>
            <dt><fmt:message key="sessionRequests.candidates"/></dt>
            <dd><c:out value="${page.request.candidateCount}"/></dd>
        </div>
    </dl>

    <p><fmt:message key="sessionRequests.candidates"/> (<c:out value="${page.request.candidateCount}"/>) :
        <c:out value="${page.request.candidates}"/></p>
    <p><fmt:message key="professor.request.invigilators"/> : <c:out value="${page.request.invigilators}"/></p>

    <c:if test="${not empty page.request.reason}">
        <p class="flash info" role="status"><c:out value="${page.request.reason}"/></p>
    </c:if>
    <c:if test="${not empty page.error}">
        <div class="flash error" role="alert"><c:out value="${page.error}"/></div>
    </c:if>

    <c:choose>
        <c:when test="${page.request.pending and page.canWrite}">
            <h3 class="section-title"><fmt:message key="sessionRequests.conflicts"/></h3>
            <p class="hint"><fmt:message key="sessionRequests.hint"/></p>
            <form method="post" action="${ctx}/app/exam-sessions/detail" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="requestId" value="${page.request.id}">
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
                <c:set var="placementCandidates" value="${page.placementCandidates}"/>
                <c:set var="placementModeValue" value="${page.placementMode}"/>
                <c:set var="placementBlockedValue" value="${page.placementBlocked}"/>
                <c:set var="placementSeats" value="${page.placementSeats}"/>
                <%@ include file="/WEB-INF/views/components/placement.jspf" %>
                <div class="form-actions">
                    <button class="btn btn-primary" type="submit" name="action" value="approveRequest" data-disable-on-submit>
                        <fmt:message key="sessionRequests.approve"/>
                    </button>
                </div>
            </form>
            <form method="post" action="${ctx}/app/exam-sessions/detail" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="requestId" value="${page.request.id}">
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
        <c:when test="${not empty page.request.createdSessionId}">
            <a class="btn" href="${ctx}/app/exam-sessions/detail?sessionId=${page.request.createdSessionId}">
                <fmt:message key="professor.requests.openSession"/>
            </a>
        </c:when>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
