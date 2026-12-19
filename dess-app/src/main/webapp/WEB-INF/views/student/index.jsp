<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="student.dashboard.summary" var="summaryLabel"/>
<fmt:message key="student.dashboard.upcomingSessions" var="upcomingSessionsLabel"/>
<fmt:message key="student.dashboard.upcomingExams" var="upcomingExamsLabel"/>

<section class="panel" aria-labelledby="student-profile-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-profile-title"><fmt:message key="student.identity"/></h2>
        </div>
    </div>
    <div class="table-wrap" tabindex="0" role="region" aria-label="${summaryLabel}">
        <table>
            <tbody>
            <tr>
                <th scope="row"><fmt:message key="student.name"/></th>
                <td><c:out value="${page.studentName}"/></td>
            </tr>
            <c:if test="${not empty page.registrationNumber}">
                <tr>
                    <th scope="row"><fmt:message key="student.registration"/></th>
                    <td class="mono"><c:out value="${page.registrationNumber}"/></td>
                </tr>
            </c:if>
            <tr>
                <th scope="row"><fmt:message key="student.email"/></th>
                <td><c:out value="${page.email}"/></td>
            </tr>
            </tbody>
        </table>
    </div>
</section>

<section class="overview-section" aria-labelledby="student-counts-title">
    <h2 class="section-title" id="student-counts-title"><fmt:message key="student.dashboard.summary"/></h2>
    <ul class="stat-grid">
        <c:forEach var="card" items="${page.stats}">
            <li class="stat-card">
                <a class="stat-link" href="${ctx}${card.href}">
                    <span class="stat-copy">
                        <span class="stat-value"><c:out value="${card.value}"/></span>
                        <span class="stat-label"><c:out value="${card.label}"/></span>
                        <span class="stat-note"><c:out value="${card.note}"/></span>
                    </span>
                </a>
            </li>
        </c:forEach>
    </ul>
</section>

<div class="overview-grid">
    <section class="panel" aria-labelledby="student-sessions-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="student-sessions-title"><fmt:message key="student.dashboard.upcomingSessions"/></h2>
            </div>
            <a class="btn btn-sm" href="${ctx}/app/student/schedule"><fmt:message key="student.dashboard.openSchedule"/></a>
        </div>

        <c:choose>
            <c:when test="${empty page.upcomingSessions}">
                <c:set var="emptyState" value="${page.sessionsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="${upcomingSessionsLabel}">
                    <table>
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="student.column.starts"/></th>
                            <th scope="col"><fmt:message key="student.column.ends"/></th>
                            <th scope="col"><fmt:message key="student.column.course"/></th>
                            <th scope="col"><fmt:message key="student.column.room"/></th>
                            <th scope="col"><fmt:message key="student.column.status"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="session" items="${page.upcomingSessions}">
                            <tr>
                                <td class="mono"><c:out value="${session.startsAt}"/></td>
                                <td class="mono"><c:out value="${session.endsAt}"/></td>
                                <td><c:out value="${session.course}"/></td>
                                <td><c:out value="${session.room}"/></td>
                                <td>
                                    <c:set var="badge" value="${session.status}"/>
                                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="panel" aria-labelledby="student-exams-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="student-exams-title"><fmt:message key="student.dashboard.upcomingExams"/></h2>
            </div>
            <a class="btn btn-sm" href="${ctx}/app/student/exams"><fmt:message key="student.dashboard.openExams"/></a>
        </div>

        <c:choose>
            <c:when test="${empty page.upcomingExams}">
                <c:set var="emptyState" value="${page.examsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="${upcomingExamsLabel}">
                    <table class="table-stack">
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="student.column.starts"/></th>
                            <th scope="col"><fmt:message key="student.column.ends"/></th>
                            <th scope="col"><fmt:message key="student.column.assessment"/></th>
                            <th scope="col"><fmt:message key="student.column.room"/></th>
                            <th scope="col"><fmt:message key="student.column.seat"/></th>
                            <th scope="col"><fmt:message key="student.column.status"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="exam" items="${page.upcomingExams}">
                            <tr>
                                <td class="mono" data-label="<fmt:message key='student.column.starts'/>"><c:out value="${exam.startsAt}"/></td>
                                <td class="mono" data-label="<fmt:message key='student.column.ends'/>"><c:out value="${exam.endsAt}"/></td>
                                <td data-label="<fmt:message key='student.column.assessment'/>"><c:out value="${exam.assessment}"/></td>
                                <td data-label="<fmt:message key='student.column.room'/>"><c:out value="${exam.room}"/></td>
                                <td data-label="<fmt:message key='student.column.seat'/>"><c:out value="${exam.seat}"/></td>
                                <td data-label="<fmt:message key='student.column.status'/>">
                                    <c:set var="badge" value="${exam.status}"/>
                                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
