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
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.starts"/></th>
                        <th scope="col"><fmt:message key="student.column.ends"/></th>
                        <th scope="col"><fmt:message key="student.column.assessment"/></th>
                        <th scope="col"><fmt:message key="student.column.type"/></th>
                        <th scope="col"><fmt:message key="student.column.course"/></th>
                        <th scope="col"><fmt:message key="student.column.room"/></th>
                        <th scope="col"><fmt:message key="student.column.seat"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                        <th scope="col"><fmt:message key="attendance.student.open"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="exam" items="${page.exams}">
                        <tr>
                            <td class="mono" data-label="<fmt:message key='student.column.starts'/>"><c:out value="${exam.startsAt}"/></td>
                            <td class="mono" data-label="<fmt:message key='student.column.ends'/>"><c:out value="${exam.endsAt}"/></td>
                            <td data-label="<fmt:message key='student.column.assessment'/>"><c:out value="${exam.assessment}"/></td>
                            <td data-label="<fmt:message key='student.column.type'/>"><c:out value="${exam.type}"/></td>
                            <td data-label="<fmt:message key='student.column.course'/>"><c:out value="${exam.course}"/></td>
                            <td data-label="<fmt:message key='student.column.room'/>"><c:out value="${exam.room}"/></td>
                            <td data-label="<fmt:message key='student.column.seat'/>"><c:out value="${exam.seat}"/></td>
                            <td data-label="<fmt:message key='student.column.status'/>">
                                <c:set var="badge" value="${exam.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="<fmt:message key='attendance.student.open'/>">
                                <a class="btn btn-sm" href="${ctx}/app/student/exam-qr?sessionId=${exam.sessionId}"><fmt:message key="attendance.student.open"/></a>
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
