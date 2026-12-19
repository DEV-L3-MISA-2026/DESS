<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="professor.table.sessions" var="sessionsLabel"/>

<section class="panel" aria-labelledby="professor-sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="professor-sessions-title"><fmt:message key="professor.sessions.title"/></h2>
            <p class="panel-note"><c:out value="${page.professorName}"/> - <c:out value="${page.countLabel}"/></p>
            <p class="panel-note"><fmt:message key="professor.localTime"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${sessionsLabel}">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.starts"/></th>
                        <th scope="col"><fmt:message key="student.column.ends"/></th>
                        <th scope="col"><fmt:message key="student.column.assessment"/></th>
                        <th scope="col"><fmt:message key="student.column.course"/></th>
                        <th scope="col"><fmt:message key="student.column.room"/></th>
                        <th scope="col"><fmt:message key="professor.column.candidates"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                        <th scope="col"><fmt:message key="professor.column.publication"/></th>
                        <th scope="col"><fmt:message key="professor.column.open"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td class="mono" data-label="<fmt:message key='student.column.starts'/>"><c:out value="${session.startsAt}"/></td>
                            <td class="mono" data-label="<fmt:message key='student.column.ends'/>"><c:out value="${session.endsAt}"/></td>
                            <td data-label="<fmt:message key='student.column.assessment'/>"><c:out value="${session.assessment}"/></td>
                            <td data-label="<fmt:message key='student.column.course'/>"><c:out value="${session.course}"/></td>
                            <td data-label="<fmt:message key='student.column.room'/>"><c:out value="${session.room}"/></td>
                            <td data-label="<fmt:message key='professor.column.candidates'/>"><c:out value="${session.candidateCount}"/></td>
                            <td data-label="<fmt:message key='student.column.status'/>">
                                <c:set var="badge" value="${session.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="<fmt:message key='professor.column.publication'/>">
                                <c:set var="badge" value="${session.publication}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="<fmt:message key='professor.column.open'/>">
                                <a class="btn btn-sm" href="${ctx}/app/professor/session?sessionId=${session.sessionId}"><fmt:message key="professor.openSession"/></a>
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
