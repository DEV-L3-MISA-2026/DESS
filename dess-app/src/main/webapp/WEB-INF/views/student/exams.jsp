<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="student.table.exams" var="examsLabel"/>

<section class="panel" aria-labelledby="student-exams-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-exams-title"><fmt:message key="student.exams.title"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.exams}">
            <c:set var="emptyState" value="${page.examsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${examsLabel}">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.starts"/></th>
                        <th scope="col"><fmt:message key="student.column.ends"/></th>
                        <th scope="col"><fmt:message key="student.column.assessment"/></th>
                        <th scope="col"><fmt:message key="student.column.type"/></th>
                        <th scope="col"><fmt:message key="student.column.course"/></th>
                        <th scope="col"><fmt:message key="student.column.room"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="exam" items="${page.exams}">
                        <tr>
                            <td class="mono"><c:out value="${exam.startsAt}"/></td>
                            <td class="mono"><c:out value="${exam.endsAt}"/></td>
                            <td><c:out value="${exam.assessment}"/></td>
                            <td><c:out value="${exam.type}"/></td>
                            <td><c:out value="${exam.course}"/></td>
                            <td><c:out value="${exam.room}"/></td>
                            <td>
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

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
