<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="assessments-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="assessments-title">Assessment definitions</h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.assessments}">
            <c:set var="emptyState" value="${page.assessmentsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Assessment definitions">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Title</th>
                        <th scope="col">Course</th>
                        <th scope="col">Type</th>
                        <th scope="col">Maximum score</th>
                        <th scope="col">Duration</th>
                        <th scope="col">Status</th>
                        <th scope="col">Created (UTC)</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="assessment" items="${page.assessments}">
                        <tr>
                            <td><c:out value="${assessment.title}"/></td>
                            <td><c:out value="${assessment.course}"/></td>
                            <td><c:out value="${assessment.type}"/></td>
                            <td class="mono"><c:out value="${assessment.maximumScore}"/></td>
                            <td><c:out value="${assessment.duration}"/></td>
                            <td>
                                <c:set var="badge" value="${assessment.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td class="mono"><c:out value="${assessment.createdAt}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${canWrite}">
        <h3 class="form-section-title">Create an assessment</h3>
        <c:if test="${not empty page.errors.form}">
            <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.errors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

        <c:choose>
            <c:when test="${empty page.courseOptions}">
                <c:set var="emptyState" value="${page.courseEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/app/assessments" class="grid">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="createAssessment">

                    <div class="field">
                        <label for="courseId-filter">Filter courses</label>
                        <input id="courseId-filter" name="courseFilter" type="text"
                               data-filters="courseId" autocomplete="off"
                               placeholder="Type to narrow the list">
                        <p class="hint" data-filter-count-for="courseId"></p>
                        <label for="courseId">Course <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="courseId" name="courseId" required
                                <c:if test="${not empty page.errors.courseId}">aria-invalid="true" aria-describedby="courseId-error"</c:if>>
                            <option value="">Choose a course</option>
                            <c:forEach var="course" items="${page.courseOptions}">
                                <option value="${course.value}" ${course.selectedAttribute}><c:out value="${course.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.errors.courseId}">
                            <p class="field-error" id="courseId-error"><c:out value="${page.errors.courseId}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="title">Title <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="title" name="title" type="text" required maxlength="200"
                               value="<c:out value='${page.form.title}'/>"
                               <c:if test="${not empty page.errors.title}">aria-invalid="true" aria-describedby="title-error"</c:if>>
                        <c:if test="${not empty page.errors.title}">
                            <p class="field-error" id="title-error"><c:out value="${page.errors.title}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="type">Type <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="type" name="type" required
                                <c:if test="${not empty page.errors.type}">aria-invalid="true" aria-describedby="type-error"</c:if>>
                            <option value="">Choose a type</option>
                            <c:forEach var="option" items="${page.typeOptions}">
                                <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.errors.type}">
                            <p class="field-error" id="type-error"><c:out value="${page.errors.type}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="maximumScore">Maximum score <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="maximumScore" name="maximumScore" type="number" required
                               min="0.01" max="9999.99" step="0.01"
                               value="<c:out value='${page.form.maximumScore}'/>"
                               <c:if test="${not empty page.errors.maximumScore}">aria-invalid="true" aria-describedby="maximumScore-error"</c:if>>
                        <p class="hint">Greater than zero, with at most two decimal places.</p>
                        <c:if test="${not empty page.errors.maximumScore}">
                            <p class="field-error" id="maximumScore-error"><c:out value="${page.errors.maximumScore}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="durationMinutes">Duration (minutes) <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="durationMinutes" name="durationMinutes" type="number" required
                               min="1" step="1"
                               value="<c:out value='${page.form.durationMinutes}'/>"
                               <c:if test="${not empty page.errors.durationMinutes}">aria-invalid="true" aria-describedby="durationMinutes-error"</c:if>>
                        <p class="hint">Whole minutes, greater than zero.</p>
                        <c:if test="${not empty page.errors.durationMinutes}">
                            <p class="field-error" id="durationMinutes-error"><c:out value="${page.errors.durationMinutes}"/></p>
                        </c:if>
                    </div>

                    <div class="form-actions span-2">
                        <button class="btn" type="submit">Create assessment</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </c:if>
</section>

<%@ include file="/WEB-INF/views/components/filter-select.jspf" %>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
