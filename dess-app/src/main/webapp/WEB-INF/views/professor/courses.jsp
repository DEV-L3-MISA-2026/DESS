<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="professor-courses-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="professor-courses-title"><fmt:message key="professor.courses.title"/></h2>
            <p class="panel-note"><c:out value="${page.professorName}"/></p>
            <p class="panel-note"><fmt:message key="professor.courses.hint"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.courses}">
            <p class="flash info" role="status"><fmt:message key="professor.courses.empty"/></p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region">
                <table class="table-stack">
                    <thead><tr>
                        <th scope="col"><fmt:message key="professor.courses.course"/></th>
                        <th scope="col"><fmt:message key="professor.courses.hierarchy"/></th>
                        <th scope="col"><fmt:message key="professor.courses.groups"/></th>
                        <th scope="col"><fmt:message key="professor.courses.assessments"/></th>
                    </tr></thead>
                    <tbody>
                    <c:forEach var="course" items="${page.courses}">
                        <tr>
                            <td data-label="<fmt:message key='professor.courses.course'/>">
                                <strong><c:out value="${course.course}"/></strong><br>
                                <small><c:out value="${course.period}"/></small><br>
                                <small><fmt:message key="professor.courses.teachers"/> : <c:out value="${course.teachers}"/></small>
                            </td>
                            <td data-label="<fmt:message key='professor.courses.hierarchy'/>"><c:out value="${course.hierarchy}"/></td>
                            <td data-label="<fmt:message key='professor.courses.groups'/>"><c:out value="${course.groups}"/></td>
                            <td data-label="<fmt:message key='professor.courses.assessments'/>">
                                <p>
                                    <a class="btn btn-sm" href="${ctx}/app/professor/create-exam?offeringId=${course.offeringId}">
                                        <fmt:message key="professor.createExam.action"/>
                                    </a>
                                </p>
                                <c:choose>
                                    <c:when test="${empty course.assessments}">
                                        <fmt:message key="professor.courses.noAssessment"/>
                                    </c:when>
                                    <c:otherwise>
                                        <ul>
                                        <c:forEach var="assessment" items="${course.assessments}">
                                            <li>
                                                <c:out value="${assessment.title}"/>
                                                (<c:out value="${assessment.durationMinutes}"/> min)
                                                <a class="btn btn-sm" href="${ctx}/app/professor/request-session?offeringId=${course.offeringId}&amp;assessmentId=${assessment.id}">
                                                    <fmt:message key="professor.request.action"/>
                                                </a>
                                                <c:if test="${not assessment.retake}">
                                                    <a class="btn btn-ghost btn-sm" href="${ctx}/app/professor/create-exam?offeringId=${course.offeringId}&amp;retakeOf=${assessment.id}">
                                                        <fmt:message key="assessments.createRetake"/>
                                                    </a>
                                                </c:if>
                                            </li>
                                        </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel" aria-labelledby="professor-requests-title">
    <h2 class="section-title" id="professor-requests-title"><fmt:message key="professor.requests.title"/></h2>
    <c:choose>
        <c:when test="${empty page.requests}">
            <p class="flash info" role="status"><fmt:message key="professor.requests.empty"/></p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region">
                <table class="table-stack">
                    <thead><tr>
                        <th scope="col"><fmt:message key="student.column.assessment"/></th>
                        <th scope="col"><fmt:message key="professor.column.schedule"/></th>
                        <th scope="col"><fmt:message key="student.column.room"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                        <th scope="col"><fmt:message key="professor.requests.decision"/></th>
                    </tr></thead>
                    <tbody>
                    <c:forEach var="item" items="${page.requests}">
                        <tr>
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
                            <td data-label="<fmt:message key='professor.requests.decision'/>">
                                <c:if test="${not empty item.reason}"><c:out value="${item.reason}"/></c:if>
                                <c:if test="${not empty item.createdSessionId}">
                                    <a class="btn btn-sm" href="${ctx}/app/professor/session?sessionId=${item.createdSessionId}">
                                        <fmt:message key="professor.requests.openSession"/>
                                    </a>
                                </c:if>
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
