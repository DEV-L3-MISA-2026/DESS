<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="academic.periodsLabel" var="periodsLabel"/>
<fmt:message key="academic.coursesLabel" var="coursesLabel"/>
<fmt:message key="academic.pagesLabel" var="pagesLabel"/>

<section class="panel" id="pages" aria-labelledby="academic-pages-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="academic-pages-title"><fmt:message key="academic.pages"/></h2>
            <p class="panel-note"><fmt:message key="academic.pagesNote"/></p>
        </div>
    </div>
    <nav aria-label="${pagesLabel}">
        <div class="menu-grid">
            <a class="menu-card" href="${ctx}/app/academic/groups">
                <span class="menu-card-title"><fmt:message key="academic.groupsPage"/></span>
                <span class="menu-card-note"><fmt:message key="academic.groupsPageNote"/></span>
            </a>
            <a class="menu-card" href="${ctx}/app/academic/groups?action=offers">
                <span class="menu-card-title"><fmt:message key="academic.groupAcademicPage"/></span>
                <span class="menu-card-note"><fmt:message key="academic.groupAcademicPageNote"/></span>
            </a>
        </div>
    </nav>
</section>

<section class="panel" id="periods" aria-labelledby="periods-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="periods-title"><fmt:message key="academic.periods"/></h2>
            <p class="panel-note"><c:out value="${page.periodCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.periods}">
            <c:set var="emptyState" value="${page.periodsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${periodsLabel}">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="academic.year"/></th>
                        <th scope="col"><fmt:message key="academic.periodType"/></th>
                        <th scope="col"><fmt:message key="academic.term"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="period" items="${page.periods}">
                        <tr>
                            <td class="mono"><c:out value="${period.academicYear}"/></td>
                            <td><c:out value="${period.typeLabel}"/></td>
                            <td><c:out value="${period.termLabel}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${canWrite}">
        <h3 class="form-section-title"><fmt:message key="academic.addPeriod"/></h3>
        <c:if test="${not empty page.periodErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.periodErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.periodErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic" class="form-row" autocomplete="off" data-soft data-soft-anchor="#periods">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createPeriod">
            <div class="field">
                <label for="academicYear"><fmt:message key="academic.year"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="academicYear" name="academicYear" type="text" required
                       placeholder="2026-2027" autocomplete="off"
                       value="<c:out value='${page.periodForm.academicYear}'/>"
                       <c:if test="${not empty page.periodErrors.academicYear}">aria-invalid="true" aria-describedby="academicYear-error"</c:if>>
                <c:if test="${not empty page.periodErrors.academicYear}">
                    <p class="field-error" id="academicYear-error"><c:out value="${page.periodErrors.academicYear}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="periodType">
                    <fmt:message key="academic.periodType"/>
                    <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span>
                    <span class="info-tip" tabindex="0" role="note"
                          aria-label="<fmt:message key='academic.periodType'/>"
                          aria-describedby="periodType-help"><span aria-hidden="true">i</span><span class="info-tip-text" role="tooltip" id="periodType-help"><c:out value="${page.periodTypeHelp}"/></span></span>
                </label>
                <select id="periodType" name="type" required data-period-type
                        data-period-counts="<c:out value='${page.periodTypeCounts}'/>"
                        data-period-labels="<c:out value='${page.periodLabelPatterns}'/>"
                        data-period-max="<c:out value='${page.maxPeriodCount}'/>"
                        <c:if test="${not empty page.periodErrors.type}">aria-invalid="true" aria-describedby="periodType-error"</c:if>>
                    <c:forEach var="option" items="${page.periodTypeOptions}">
                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty page.periodErrors.type}">
                    <p class="field-error" id="periodType-error"><c:out value="${page.periodErrors.type}"/></p>
                </c:if>
            </div>
            <div class="field" data-period-count-field <c:if test="${not page.customPeriodCount}">hidden</c:if>>
                <label for="periodCount"><fmt:message key="academic.periodCountLabel"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="periodCount" name="periodCount" type="number" min="1" max="${page.maxPeriodCount}"
                       value="<c:out value='${page.selectedPeriodCount}'/>" data-period-count
                       <c:if test="${not empty page.periodErrors.periodCount}">aria-invalid="true" aria-describedby="periodCount-error"</c:if>>
                <c:if test="${not empty page.periodErrors.periodCount}">
                    <p class="field-error" id="periodCount-error"><c:out value="${page.periodErrors.periodCount}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="term"><fmt:message key="academic.term"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <select id="term" name="term" required data-period-term
                        <c:if test="${not empty page.periodErrors.term}">aria-invalid="true" aria-describedby="term-error"</c:if>>
                    <c:forEach var="option" items="${page.termOptions}">
                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty page.periodErrors.term}">
                    <p class="field-error" id="term-error"><c:out value="${page.periodErrors.term}"/></p>
                </c:if>
            </div>
            <div class="field grow" data-period-name-field <c:if test="${not page.namedPeriodType}">hidden</c:if>>
                <label for="periodLabel"><fmt:message key="academic.periodName"/></label>
                <input id="periodLabel" name="label" type="text" maxlength="100" autocomplete="off"
                       value="<c:out value='${page.periodForm.label}'/>"
                       aria-describedby="periodLabel-help"
                       <c:if test="${not empty page.periodErrors.label}">aria-invalid="true"</c:if>>
                <p class="hint" id="periodLabel-help"><fmt:message key="academic.periodNameHelp"/></p>
                <c:if test="${not empty page.periodErrors.label}">
                    <p class="field-error"><c:out value="${page.periodErrors.label}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="academic.addPeriodAction"/></button>
            </div>
        </form>
    </c:if>
</section>

<section class="panel" id="courses" aria-labelledby="courses-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="courses-title"><fmt:message key="academic.courses"/></h2>
            <p class="panel-note"><c:out value="${page.courseCountLabel}"/></p>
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
                        <th scope="col"><fmt:message key="academic.id"/></th>
                        <th scope="col"><fmt:message key="academic.code"/></th>
                        <th scope="col"><fmt:message key="academic.titleColumn"/></th>
                        <th scope="col"><fmt:message key="academic.status"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="course" items="${page.courses}">
                        <tr>
                            <td class="mono"><c:out value="${course.id}"/></td>
                            <td class="mono"><c:out value="${course.code}"/></td>
                            <td><c:out value="${course.title}"/></td>
                            <td>
                                <c:set var="badge" value="${course.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${canWrite}">
        <h3 class="form-section-title"><fmt:message key="academic.addCourse"/></h3>
        <c:if test="${not empty page.courseErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.courseErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.courseErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic" class="form-row" autocomplete="off" data-soft data-soft-anchor="#courses">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createCourse">
            <div class="field">
                <label for="courseCode"><fmt:message key="academic.code"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="courseCode" name="code" type="text" required
                       value="<c:out value='${page.courseForm.code}'/>"
                       <c:if test="${not empty page.courseErrors.courseCode}">aria-invalid="true" aria-describedby="courseCode-error"</c:if>>
                <c:if test="${not empty page.courseErrors.courseCode}">
                    <p class="field-error" id="courseCode-error"><c:out value="${page.courseErrors.courseCode}"/></p>
                </c:if>
            </div>
            <div class="field grow">
                <label for="courseTitle"><fmt:message key="academic.titleColumn"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="courseTitle" name="title" type="text" required
                       value="<c:out value='${page.courseForm.title}'/>"
                       <c:if test="${not empty page.courseErrors.courseTitle}">aria-invalid="true" aria-describedby="courseTitle-error"</c:if>>
                <c:if test="${not empty page.courseErrors.courseTitle}">
                    <p class="field-error" id="courseTitle-error"><c:out value="${page.courseErrors.courseTitle}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="academic.addCourseAction"/></button>
            </div>
        </form>
    </c:if>
</section>

<script src="${ctx}/assets/js/academic.js?v=${applicationScope.assetVersion}" defer></script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
