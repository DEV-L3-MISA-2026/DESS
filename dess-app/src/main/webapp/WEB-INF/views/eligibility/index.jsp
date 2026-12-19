<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="eligibility-assessment-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="eligibility-assessment-title"><c:out value="${page.assessmentTitle}"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <c:if test="${not page.active}">
        <div class="flash info" role="status"><fmt:message key="eligibility.inactiveNotice"/></div>
    </c:if>

    <fmt:message key="eligibility.detailsLabel" var="detailsLabel"/>
    <div class="table-wrap" tabindex="0" role="region" aria-label="${detailsLabel}">
        <table>
            <tbody>
            <tr>
                <th scope="row"><fmt:message key="assessments.course"/></th>
                <td><c:out value="${page.course}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="assessments.classGroup"/></th>
                <td><c:out value="${page.studentGroup}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="assessments.type"/></th>
                <td><c:out value="${page.type}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="assessments.maximumScore"/></th>
                <td class="mono"><c:out value="${page.maximumScore}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="assessments.duration"/></th>
                <td><c:out value="${page.duration}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="assessments.status"/></th>
                <td>
                    <c:set var="badge" value="${page.status}"/>
                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                </td>
            </tr>
            </tbody>
        </table>
    </div>

    <c:if test="${not empty page.prerequisites}">
        <h3 class="form-section-title"><fmt:message key="eligibility.prerequisites"/></h3>
        <p class="panel-note"><fmt:message key="eligibility.prerequisitesNote"/></p>
        <ul>
            <c:forEach var="prerequisite" items="${page.prerequisites}">
                <li><c:out value="${prerequisite}"/></li>
            </c:forEach>
        </ul>
    </c:if>
</section>

<fmt:message key="eligibility.student" var="colStudent"/>
<fmt:message key="people.registrationNumber" var="colRegistration"/>
<fmt:message key="assessments.classGroup" var="colGroup"/>
<fmt:message key="assessments.eligibility" var="colEligibility"/>
<fmt:message key="eligibility.reason" var="colReason"/>

<c:choose>
    <c:when test="${not page.hasStudents}">
        <section class="panel" aria-labelledby="eligibility-students-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="eligibility-students-title"><fmt:message key="eligibility.students"/></h2>
                </div>
            </div>
            <c:set var="emptyState" value="${page.studentsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </section>
    </c:when>
    <c:otherwise>
        <section class="panel" aria-labelledby="eligible-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="eligible-title"><fmt:message key="eligibility.eligibleTitle"/></h2>
                    <p class="panel-note"><c:out value="${page.eligibleCountLabel}"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.eligibleStudents}">
                    <div class="empty">
                        <strong><fmt:message key="eligibility.noneEligible"/></strong>
                    </div>
                </c:when>
                <c:otherwise>
                    <fmt:message key="eligibility.eligibleTitle" var="eligibleLabel"/>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="${eligibleLabel}">
                        <table class="table-stack">
                            <thead>
                            <tr>
                                <th scope="col"><fmt:message key="eligibility.student"/></th>
                                <th scope="col"><fmt:message key="people.registrationNumber"/></th>
                                <th scope="col"><fmt:message key="assessments.classGroup"/></th>
                                <th scope="col"><fmt:message key="assessments.eligibility"/></th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="student" items="${page.eligibleStudents}">
                                <tr>
                                    <td class="cell-wrap" data-label="${colStudent}"><c:out value="${student.studentName}"/></td>
                                    <td class="mono" data-label="${colRegistration}"><c:out value="${student.registrationNumber}"/></td>
                                    <td data-label="${colGroup}"><c:out value="${student.classGroup}"/></td>
                                    <td data-label="${colEligibility}">
                                        <c:set var="badge" value="${student.status}"/>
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

        <section class="panel" aria-labelledby="ineligible-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="ineligible-title"><fmt:message key="eligibility.ineligibleTitle"/></h2>
                    <p class="panel-note"><c:out value="${page.ineligibleCountLabel}"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.ineligibleStudents}">
                    <div class="empty">
                        <strong><fmt:message key="eligibility.allEligible"/></strong>
                    </div>
                </c:when>
                <c:otherwise>
                    <fmt:message key="eligibility.ineligibleTitle" var="ineligibleLabel"/>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="${ineligibleLabel}">
                        <table class="table-stack">
                            <thead>
                            <tr>
                                <th scope="col"><fmt:message key="eligibility.student"/></th>
                                <th scope="col"><fmt:message key="people.registrationNumber"/></th>
                                <th scope="col"><fmt:message key="assessments.classGroup"/></th>
                                <th scope="col"><fmt:message key="assessments.eligibility"/></th>
                                <th scope="col"><fmt:message key="eligibility.reason"/></th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="student" items="${page.ineligibleStudents}">
                                <tr>
                                    <td class="cell-wrap" data-label="${colStudent}"><c:out value="${student.studentName}"/></td>
                                    <td class="mono" data-label="${colRegistration}"><c:out value="${student.registrationNumber}"/></td>
                                    <td data-label="${colGroup}"><c:out value="${student.classGroup}"/></td>
                                    <td data-label="${colEligibility}">
                                        <c:set var="badge" value="${student.status}"/>
                                        <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                    </td>
                                    <td data-label="${colReason}"><c:out value="${student.reason}"/></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
