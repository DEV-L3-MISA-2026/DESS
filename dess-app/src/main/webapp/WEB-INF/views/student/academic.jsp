<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="student.table.programs" var="programsLabel"/>
<fmt:message key="student.table.groups" var="groupsLabel"/>
<fmt:message key="student.table.courses" var="coursesLabel"/>

<section class="panel" aria-labelledby="student-programs-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-programs-title"><fmt:message key="student.programs.title"/></h2>
            <p class="panel-note"><fmt:message key="student.programs.note"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.programs}">
            <c:set var="emptyState" value="${page.programsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${programsLabel}">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.program"/></th>
                        <th scope="col"><fmt:message key="student.column.version"/></th>
                        <th scope="col"><fmt:message key="student.column.start"/></th>
                        <th scope="col"><fmt:message key="student.column.end"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="program" items="${page.programs}">
                        <tr>
                            <td><c:out value="${program.program}"/></td>
                            <td class="mono"><c:out value="${program.version}"/></td>
                            <td class="mono"><c:out value="${program.startDate}"/></td>
                            <td class="mono"><c:out value="${program.endDate}"/></td>
                            <td>
                                <c:set var="badge" value="${program.status}"/>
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

<section class="panel" aria-labelledby="student-groups-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-groups-title"><fmt:message key="student.groups.title"/></h2>
            <p class="panel-note"><fmt:message key="student.groups.note"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.groups}">
            <c:set var="emptyState" value="${page.groupsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${groupsLabel}">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.code"/></th>
                        <th scope="col"><fmt:message key="student.column.name"/></th>
                        <th scope="col"><fmt:message key="student.column.period"/></th>
                        <th scope="col"><fmt:message key="student.column.enrolled"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="group" items="${page.groups}">
                        <tr>
                            <td class="mono"><c:out value="${group.code}"/></td>
                            <td><c:out value="${group.name}"/></td>
                            <td><c:out value="${group.period}"/></td>
                            <td class="mono"><c:out value="${group.enrolledAt}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel" aria-labelledby="student-courses-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-courses-title"><fmt:message key="student.courses.title"/></h2>
            <p class="panel-note"><fmt:message key="student.courses.note"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.courses}">
            <c:set var="emptyState" value="${page.coursesEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${coursesLabel}">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.code"/></th>
                        <th scope="col"><fmt:message key="student.column.name"/></th>
                        <th scope="col"><fmt:message key="student.column.period"/></th>
                        <th scope="col"><fmt:message key="student.column.groups"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="course" items="${page.courses}">
                        <tr>
                            <td class="mono"><c:out value="${course.code}"/></td>
                            <td><c:out value="${course.title}"/></td>
                            <td><c:out value="${course.period}"/></td>
                            <td><c:out value="${course.groups}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
