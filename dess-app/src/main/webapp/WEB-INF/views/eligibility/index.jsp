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
        <div class="flash info" role="status">This assessment is inactive, so no
            student is eligible. Reactivate it from the assessments list to
            accept new results again.</div>
    </c:if>

    <div class="table-wrap" tabindex="0" role="region" aria-label="Assessment details">
        <table>
            <tbody>
            <tr>
                <th scope="row">Course</th>
                <td><c:out value="${page.course}"/></td>
            </tr>
            <tr>
                <th scope="row">Class group</th>
                <td><c:out value="${page.studentGroup}"/></td>
            </tr>
            <tr>
                <th scope="row">Type</th>
                <td><c:out value="${page.type}"/></td>
            </tr>
            <tr>
                <th scope="row">Maximum score</th>
                <td class="mono"><c:out value="${page.maximumScore}"/></td>
            </tr>
            <tr>
                <th scope="row">Duration</th>
                <td><c:out value="${page.duration}"/></td>
            </tr>
            <tr>
                <th scope="row">Status</th>
                <td>
                    <c:set var="badge" value="${page.status}"/>
                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                </td>
            </tr>
            </tbody>
        </table>
    </div>

    <c:if test="${not empty page.prerequisites}">
        <h3 class="form-section-title">Prerequisites</h3>
        <p class="panel-note">Declared for this course, shown as information
            only. Eligibility does not reject a student on a prerequisite yet.</p>
        <ul>
            <c:forEach var="prerequisite" items="${page.prerequisites}">
                <li><c:out value="${prerequisite}"/></li>
            </c:forEach>
        </ul>
    </c:if>
</section>

<c:choose>
    <c:when test="${not page.hasStudents}">
        <section class="panel" aria-labelledby="eligibility-students-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="eligibility-students-title">Students</h2>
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
                    <h2 class="section-title" id="eligible-title">Eligible students</h2>
                    <p class="panel-note"><c:out value="${page.eligibleCountLabel}"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.eligibleStudents}">
                    <div class="empty">
                        <strong>No student is eligible for this assessment.</strong>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="Eligible students">
                        <table>
                            <thead>
                            <tr>
                                <th scope="col">Student</th>
                                <th scope="col">Registration number</th>
                                <th scope="col">Class group</th>
                                <th scope="col">Eligibility</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="student" items="${page.eligibleStudents}">
                                <tr>
                                    <td><c:out value="${student.studentName}"/></td>
                                    <td class="mono"><c:out value="${student.registrationNumber}"/></td>
                                    <td><c:out value="${student.classGroup}"/></td>
                                    <td>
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
                    <h2 class="section-title" id="ineligible-title">Students who are not eligible</h2>
                    <p class="panel-note"><c:out value="${page.ineligibleCountLabel}"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.ineligibleStudents}">
                    <div class="empty">
                        <strong>Every student is eligible for this assessment.</strong>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="Students who are not eligible">
                        <table>
                            <thead>
                            <tr>
                                <th scope="col">Student</th>
                                <th scope="col">Registration number</th>
                                <th scope="col">Class group</th>
                                <th scope="col">Eligibility</th>
                                <th scope="col">Reason</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="student" items="${page.ineligibleStudents}">
                                <tr>
                                    <td><c:out value="${student.studentName}"/></td>
                                    <td class="mono"><c:out value="${student.registrationNumber}"/></td>
                                    <td><c:out value="${student.classGroup}"/></td>
                                    <td>
                                        <c:set var="badge" value="${student.status}"/>
                                        <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                    </td>
                                    <td><c:out value="${student.reason}"/></td>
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
