<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="offerings-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="offerings-title">Course offerings</h2>
            <p class="panel-note"><c:out value="${page.offeringCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.offerings}">
            <c:set var="emptyState" value="${page.offeringsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Course offerings">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Id</th>
                        <th scope="col">Course code</th>
                        <th scope="col">Course title</th>
                        <th scope="col">Period</th>
                        <th scope="col">Groups</th>
                        <th scope="col">Sessions</th>
                        <th scope="col">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="offering" items="${page.offerings}">
                        <tr>
                            <td class="mono"><c:out value="${offering.id}"/></td>
                            <td><c:out value="${offering.courseCode}"/></td>
                            <td><c:out value="${offering.courseTitle}"/></td>
                            <td><c:out value="${offering.academicPeriodId}"/></td>
                            <td><c:out value="${offering.groupCount}"/></td>
                            <td><c:out value="${offering.sessionCount}"/></td>
                            <td>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/academic/offerings?action=detail&offeringId=<c:out value='${offering.id}'/>">View</a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${page.canWrite}">
        <h3 class="form-section-title">Create a course offering</h3>
        <c:if test="${not empty page.offeringErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.offeringErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.offeringErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/offerings" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createOffering">
            <div class="field">
                <label for="courseId">Course id *</label>
                <input id="courseId" name="courseId" type="text" required value="<c:out value='${page.offeringForm.courseId}'/>">
            </div>
            <div class="field">
                <label for="periodId">Period id *</label>
                <input id="periodId" name="periodId" type="number" required value="<c:out value='${page.offeringForm.periodId}'/>">
            </div>
            <div class="field grow">
                <label for="groupIds">Group ids *</label>
                <input id="groupIds" name="groupIds" type="text" required placeholder="uuid-1,uuid-2" value="<c:out value='${page.offeringForm.groupIds}'/>">
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Create offering</button>
            </div>
        </form>
    </c:if>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
