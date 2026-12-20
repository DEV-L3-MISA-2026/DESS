<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="professor-request-title">
    <h2 class="section-title" id="professor-request-title"><c:out value="${page.assessment}"/></h2>
    <p class="panel-note"><c:out value="${page.course}"/></p>
    <p class="panel-note"><c:out value="${page.hierarchy}"/></p>
    <p class="hint"><fmt:message key="professor.request.pendingHint"/></p>
    <c:if test="${not empty page.error}">
        <div class="flash error" role="alert"><c:out value="${page.error}"/></div>
    </c:if>
    <form method="post" action="${ctx}/app/professor/request-session" class="grid">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="offeringId" value="${page.offeringId}">
        <input type="hidden" name="assessmentId" value="${page.assessmentId}">
        <div class="field">
            <label for="requestStart"><fmt:message key="examSessions.newStart"/></label>
            <input id="requestStart" name="startsAt" type="datetime-local" step="900" required value="${page.startsAtInput}">
        </div>
        <div class="field">
            <label for="requestEnd"><fmt:message key="examSessions.newEnd"/></label>
            <input id="requestEnd" name="endsAt" type="datetime-local" step="900" required value="${page.endsAtInput}">
            <p class="hint"><fmt:message key="professor.request.durationHint">
                <fmt:param value="${page.durationMinutes}"/>
            </fmt:message></p>
        </div>
        <fieldset class="span-2">
            <legend>2. <fmt:message key="professor.request.candidates"/></legend>
            <p class="hint"><fmt:message key="professor.request.candidatesHint"/></p>
            <c:choose>
                <c:when test="${empty page.candidates}">
                    <p class="flash warning" role="status"><fmt:message key="professor.request.noCandidate"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="checkbox-list">
                    <c:forEach var="candidate" items="${page.candidates}">
                        <li><label class="checkbox">
                            <input type="checkbox" name="candidateIds" value="${candidate.id}" ${candidate.checkedAttribute}>
                            <c:out value="${candidate.name}"/>
                            <c:if test="${not empty candidate.detail}"><small><c:out value="${candidate.detail}"/></small></c:if>
                        </label></li>
                    </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </fieldset>
        <c:set var="availabilityPanel" value="${page.roomAvailability}"/>
        <c:set var="availabilityCheckAction" value="checkRequest"/>
        <c:set var="availabilityProposeAction" value="proposeRequest"/>
        <c:set var="availabilityProposalAction" value="applyRequestProposal"/>
        <%@ include file="/WEB-INF/views/components/room-availability.jspf" %>
        <c:set var="placementCandidates" value="${page.candidates}"/>
        <%@ include file="/WEB-INF/views/components/placement.jspf" %>
        <fieldset class="span-2">
            <legend>5. <fmt:message key="professor.request.invigilators"/></legend>
            <ul class="checkbox-list">
            <c:forEach var="invigilator" items="${page.invigilators}">
                <li><label class="checkbox">
                    <input type="checkbox" name="invigilatorIds" value="${invigilator.id}" ${invigilator.checkedAttribute}>
                    <c:out value="${invigilator.name}"/>
                </label></li>
            </c:forEach>
            </ul>
        </fieldset>
        <p class="hint">6. Vérification avant envoi.</p>
        <div class="form-actions">
            <button class="btn btn-primary" type="submit" name="action" value="submitRequest" data-disable-on-submit>
                <fmt:message key="professor.request.submit"/>
            </button>
            <a class="btn btn-ghost" href="${ctx}/app/professor/courses"><fmt:message key="common.cancel"/></a>
        </div>
    </form>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
