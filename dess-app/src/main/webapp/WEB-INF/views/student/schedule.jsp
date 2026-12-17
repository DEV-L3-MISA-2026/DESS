<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="student.table.sessions" var="sessionsLabel"/>

<section class="panel" aria-labelledby="student-schedule-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-schedule-title"><fmt:message key="student.schedule.title"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${sessionsLabel}">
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
                    <c:forEach var="session" items="${page.sessions}">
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

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
