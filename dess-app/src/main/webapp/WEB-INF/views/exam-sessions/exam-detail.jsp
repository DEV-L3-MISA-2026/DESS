<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="exam-detail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="exam-detail-title"><c:out value="${page.title}"/></h2>
            <p class="panel-note"><c:out value="${page.courseLabel}"/></p>
        </div>
        <c:if test="${canWrite and page.active}">
            <a class="btn" href="${ctx}/app/exam-sessions/schedule?assessmentId=${page.assessmentId}&amp;step=2">
                <fmt:message key="examSessions.planSession"/>
            </a>
        </c:if>
    </div>
    <dl class="detail-grid">
        <div><dt><fmt:message key="examSessions.type"/></dt><dd><c:out value="${page.typeLabel}"/></dd></div>
        <div><dt><fmt:message key="examSessions.duration"/></dt><dd><c:out value="${page.durationLabel}"/></dd></div>
        <div><dt><fmt:message key="examSessions.maximumScore"/></dt><dd><c:out value="${page.maximumScoreLabel}"/></dd></div>
        <c:if test="${not empty page.groupLabel}">
            <div><dt><fmt:message key="assessments.classGroup"/></dt><dd><c:out value="${page.groupLabel}"/></dd></div>
        </c:if>
        <div><dt><fmt:message key="examSessions.status"/></dt>
            <dd><c:choose><c:when test="${page.active}"><fmt:message key="badge.active"/></c:when>
            <c:otherwise><fmt:message key="badge.inactive"/></c:otherwise></c:choose></dd></div>
    </dl>
</section>

<section class="panel" aria-labelledby="exam-sessions-title">
    <h2 class="section-title" id="exam-sessions-title"><fmt:message key="examSessions.sessionsOfExam"/></h2>
    <p class="panel-note"><fmt:message key="examSessions.localTimeNote"/></p>
    <c:choose>
        <c:when test="${empty page.sessions}">
            <p class="hint"><fmt:message key="examSessions.noSessionsForExam"/></p>
            <c:if test="${canWrite and page.active}">
                <a class="btn" href="${ctx}/app/exam-sessions/schedule?assessmentId=${page.assessmentId}&amp;step=2">
                    <fmt:message key="examSessions.planFirstSession"/>
                </a>
            </c:if>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0">
                <table class="table-stack">
                    <thead><tr>
                        <th scope="col"><fmt:message key="scheduling.starts"/></th>
                        <th scope="col"><fmt:message key="scheduling.ends"/></th>
                        <th scope="col"><fmt:message key="scheduling.rooms"/></th>
                        <th scope="col"><fmt:message key="examSessions.candidates"/></th>
                        <th scope="col"><fmt:message key="examSessions.invigilators"/></th>
                        <th scope="col"><fmt:message key="examSessions.booking"/></th>
                        <th scope="col"><fmt:message key="examSessions.actions"/></th>
                    </tr></thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td class="mono" data-label="<fmt:message key='scheduling.starts'/>"><c:out value="${session.startsAt}"/></td>
                            <td class="mono" data-label="<fmt:message key='scheduling.ends'/>"><c:out value="${session.endsAt}"/></td>
                            <td data-label="<fmt:message key='scheduling.rooms'/>"><c:out value="${session.room}"/></td>
                            <td data-label="<fmt:message key='examSessions.candidates'/>"><c:out value="${session.candidateCount}"/></td>
                            <td data-label="<fmt:message key='examSessions.invigilators'/>"><c:out value="${session.invigilators}"/></td>
                            <td data-label="<fmt:message key='examSessions.booking'/>">
                                <c:set var="badge" value="${session.booking}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="<fmt:message key='examSessions.actions'/>" class="session-actions">
                                <a class="btn btn-sm" href="${ctx}/app/exam-sessions/detail?sessionId=${session.id}"><fmt:message key="examSessions.detail"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/exam-sessions/seating?sessionId=${session.id}"><fmt:message key="examSessions.seatingPlan"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/results/entry?sessionId=${session.id}"><fmt:message key="examSessions.results"/></a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
