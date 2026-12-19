<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="program-versions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="program-versions-title"><fmt:message key="academic.programVersions"/></h2>
            <p class="panel-note">
                <c:set var="badge" value="${page.programStatus}"/>
                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                <c:out value="${page.versionCountLabel}"/>
            </p>
        </div>
        <c:if test="${page.canWrite}">
            <a class="btn btn-sm" href="#add-version"><fmt:message key="academic.addVersion"/></a>
        </c:if>
    </div>

    <c:choose>
        <c:when test="${empty page.versions}">
            <c:set var="emptyState" value="${page.versionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.programVersionsLabel'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="academic.versionCode"/></th>
<                        <th scope="col"><fmt:message key="academic.period"/></th>
                        <th scope="col"><fmt:message key="academic.credits"/></th>
                        <th scope="col"><fmt:message key="academic.status"/></th>
                        <th scope="col"><fmt:message key="people.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="version" items="${page.versions}">
                        <tr>
                            <td class="mono" data-label="<fmt:message key='academic.versionCode'/>">
                                <a href="${ctx}/app/academic/programs?programId=${page.programId}&amp;versionId=${version.id}"
                                   <c:if test="${version.selected}">aria-current="true"</c:if>>
                                    <c:out value="${version.code}"/>
                                </a>
                            </td>
<                            <td data-label="<fmt:message key='academic.period'/>"><c:out value="${version.periodLabel}"/></td>
                            <td class="mono" data-label="<fmt:message key='academic.credits'/>"><c:out value="${version.creditsLabel}"/></td>
                            <td data-label="<fmt:message key='academic.status'/>">
                                <c:set var="badge" value="${version.statusBadge}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="<fmt:message key='people.actions'/>">
                                <c:if test="${page.canWrite and version.activatable}">
                                    <fmt:message key="academic.confirmActivateVersion" var="activateConfirm"/>
                                    <form method="post" action="${ctx}/app/academic/programs" class="inline"
                                          data-confirm="<c:out value='${activateConfirm}'/>">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="programId" value="${page.programId}">
                                        <input type="hidden" name="versionId" value="${version.id}">
                                        <input type="hidden" name="action" value="activateVersion">
                                        <button class="btn btn-sm" type="submit"><fmt:message key="academic.activateVersion"/></button>
                                    </form>
                                </c:if>
                                <c:if test="${page.canWrite and version.deactivatable}">
                                    <fmt:message key="academic.confirmDeactivateVersion" var="deactivateConfirm"/>
                                    <form method="post" action="${ctx}/app/academic/programs" class="inline"
                                          data-confirm="<c:out value='${deactivateConfirm}'/>">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="programId" value="${page.programId}">
                                        <input type="hidden" name="versionId" value="${version.id}">
                                        <input type="hidden" name="action" value="deactivateVersion">
                                        <button class="btn btn-ghost btn-sm" type="submit"><fmt:message key="academic.deactivateVersion"/></button>
                                    </form>
                                </c:if>
                                <c:if test="${page.canWrite and version.archivable}">
                                    <fmt:message key="academic.confirmArchiveVersion" var="archiveConfirm"/>
                                    <form method="post" action="${ctx}/app/academic/programs" class="inline"
                                          data-confirm="<c:out value='${archiveConfirm}'/>">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="programId" value="${page.programId}">
                                        <input type="hidden" name="versionId" value="${version.id}">
                                        <input type="hidden" name="action" value="archiveVersion">
                                        <button class="btn btn-ghost btn-sm" type="submit"><fmt:message key="academic.archiveVersion"/></button>
                                    </form>
                                </c:if>
                                <c:if test="${page.canWrite and version.unarchivable}">
                                    <fmt:message key="academic.confirmUnarchiveVersion" var="unarchiveConfirm"/>
                                    <form method="post" action="${ctx}/app/academic/programs" class="inline"
                                          data-confirm="<c:out value='${unarchiveConfirm}'/>">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="programId" value="${page.programId}">
                                        <input type="hidden" name="versionId" value="${version.id}">
                                        <input type="hidden" name="action" value="unarchiveVersion">
                                        <button class="btn btn-sm" type="submit"><fmt:message key="academic.unarchiveVersion"/></button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${page.canWrite}">
        <h3 class="form-section-title" id="add-version"><fmt:message key="academic.addVersionTitle"/></h3>
        <c:if test="${not empty page.versionErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.versionErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.versionErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/programs" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="programId" value="${page.programId}">
            <input type="hidden" name="action" value="createVersion">
            <div class="field">
                <label for="versionCode"><fmt:message key="academic.versionCode"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="versionCode" name="code" type="text" required maxlength="20"
                       value="<c:out value='${page.versionForm.code}'/>"
                       <c:if test="${not empty page.versionErrors.versionCode}">aria-invalid="true" aria-describedby="versionCode-error"</c:if>>
                <c:if test="${not empty page.versionErrors.versionCode}">
                    <p class="field-error" id="versionCode-error"><c:out value="${page.versionErrors.versionCode}"/></p>
                </c:if>
            </div>
            <div class="field grow">
                <c:choose>
                    <c:when test="${fn:length(page.periodOptions) > 1}">
                        <label for="versionPeriod"><fmt:message key="academic.period"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <select id="versionPeriod" name="periodId" required
                                <c:if test="${not empty page.versionErrors.versionPeriod}">aria-invalid="true" aria-describedby="versionPeriod-error"</c:if>>
                            <c:forEach var="option" items="${page.periodOptions}">
                                <option value="<c:out value='${option.value}'/>" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                    </c:when>
                    <c:otherwise>
                        <p class="hint"><fmt:message key="academic.versionNeedsPeriod"/> <a href="${ctx}/app/academic#periods"><fmt:message key="academic.addPeriodLink"/></a></p>
                    </c:otherwise>
                </c:choose>
                <c:if test="${not empty page.versionErrors.versionPeriod}">
                    <p class="field-error" id="versionPeriod-error"><c:out value="${page.versionErrors.versionPeriod}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="academic.addVersionAction"/></button>
            </div>
        </form>
    </c:if>
</section>

<c:if test="${not empty page.selectedVersion}">
    <section class="panel" aria-labelledby="program-curriculum-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="program-curriculum-title"><c:out value="${page.curriculumTitle}"/></h2>
                <p class="panel-note">
                    <c:out value="${page.totalCreditsLabel}"/> ·
                    <c:out value="${page.moduleCountLabel}"/>
                </p>
                <p class="panel-note"><c:out value="${page.declaredRangeLabel}"/></p>
            </div>
        </div>

        <c:choose>
            <c:when test="${empty page.modules}">
                <c:set var="emptyState" value="${page.modulesEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.curriculumLabel'/>">
                    <table class="table-stack">
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="academic.course"/></th>
                            <th scope="col"><fmt:message key="academic.credits"/></th>
                            <th scope="col"><fmt:message key="academic.prerequisites"/></th>
                            <c:if test="${page.canManageCurriculum}">
                                <th scope="col"><fmt:message key="people.actions"/></th>
                            </c:if>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="module" items="${page.modules}">
                            <tr>
                                <td data-label="<fmt:message key='academic.course'/>"><c:out value="${module.courseTitle}"/></td>
                                <td class="mono" data-label="<fmt:message key='academic.credits'/>"><c:out value="${module.credits}"/></td>
                                <td data-label="<fmt:message key='academic.prerequisites'/>">
                                    <c:choose>
                                        <c:when test="${module.hasPrerequisites}">
                                            <c:forEach var="prerequisite" items="${module.prerequisites}" varStatus="status"><c:out value="${prerequisite}"/><c:if test="${not status.last}">; </c:if></c:forEach>
                                        </c:when>
                                        <c:otherwise><fmt:message key="common.none"/></c:otherwise>
                                    </c:choose>
                                </td>
                                <c:if test="${page.canManageCurriculum}">
                                    <td data-label="<fmt:message key='people.actions'/>">
                                        <fmt:message key="academic.confirmRemoveModule" var="removeConfirm"/>
                                        <form method="post" action="${ctx}/app/academic/programs" class="inline"
                                              data-confirm="<c:out value='${removeConfirm}'/>">
                                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                                            <input type="hidden" name="programId" value="${page.programId}">
                                            <input type="hidden" name="versionId" value="${page.selectedVersion.id}">
                                            <input type="hidden" name="action" value="removeModule">
                                            <input type="hidden" name="courseId" value="${module.courseId}">
                                            <button class="btn btn-ghost btn-sm" type="submit"><fmt:message key="academic.removeModule"/></button>
                                        </form>
                                    </td>
                                </c:if>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>

        <c:if test="${page.canManageCurriculum}">
            <h3 class="form-section-title" id="credit-range-title"><fmt:message key="academic.creditRangeTitle"/></h3>
            <c:if test="${not empty page.creditErrors.form}">
                <div class="flash error" role="alert"><c:out value="${page.creditErrors.form}"/></div>
            </c:if>
            <c:set var="validationErrors" value="${page.creditErrors}"/>
            <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
            <form method="post" action="${ctx}/app/academic/programs" class="form-row">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="programId" value="${page.programId}">
                <input type="hidden" name="versionId" value="${page.selectedVersion.id}">
                <input type="hidden" name="action" value="setCreditRange">
                <div class="field">
                    <label for="minCredits"><fmt:message key="academic.minCredits"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                    <input id="minCredits" name="minCredits" type="number" min="0" step="1" required
                           value="<c:out value='${page.creditMinValue}'/>"
                           <c:if test="${not empty page.creditErrors.minCredits}">aria-invalid="true" aria-describedby="minCredits-error"</c:if>>
                    <c:if test="${not empty page.creditErrors.minCredits}">
                        <p class="field-error" id="minCredits-error"><c:out value="${page.creditErrors.minCredits}"/></p>
                    </c:if>
                </div>
                <div class="field">
                    <label for="maxCredits"><fmt:message key="academic.maxCredits"/></label>
                    <input id="maxCredits" name="maxCredits" type="number" min="0" step="1"
                           value="<c:out value='${page.creditMaxValue}'/>"
                           <c:if test="${not empty page.creditErrors.maxCredits}">aria-invalid="true" aria-describedby="maxCredits-error"</c:if>>
                    <c:if test="${not empty page.creditErrors.maxCredits}">
                        <p class="field-error" id="maxCredits-error"><c:out value="${page.creditErrors.maxCredits}"/></p>
                    </c:if>
                </div>
                <div class="form-actions compact">
                    <button class="btn" type="submit"><fmt:message key="academic.saveCreditRange"/></button>
                </div>
            </form>

            <c:if test="${not empty page.courseOptions}">
                <h3 class="form-section-title" id="add-module-title"><fmt:message key="academic.addModuleTitle"/></h3>
                <c:if test="${not empty page.moduleErrors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.moduleErrors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.moduleErrors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
                <form method="post" action="${ctx}/app/academic/programs" class="form-row">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="programId" value="${page.programId}">
                    <input type="hidden" name="versionId" value="${page.selectedVersion.id}">
                    <input type="hidden" name="action" value="addModule">
                    <div class="field">
                        <label for="moduleCourseId"><fmt:message key="academic.course"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <select id="moduleCourseId" name="courseId" required
                                <c:if test="${not empty page.moduleErrors.courseId}">aria-invalid="true" aria-describedby="moduleCourseId-error"</c:if>>
                            <option value=""><fmt:message key="academic.chooseCourse"/></option>
                            <c:forEach var="option" items="${page.courseOptions}">
                                <option value="${option.value}" <c:out value="${option.selectedAttribute}"/>><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.moduleErrors.courseId}">
                            <p class="field-error" id="moduleCourseId-error"><c:out value="${page.moduleErrors.courseId}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="moduleCredits"><fmt:message key="academic.credits"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="moduleCredits" name="credits" type="number" min="1" step="1" required
                               value="<c:out value='${page.moduleForm.credits}'/>"
                               <c:if test="${not empty page.moduleErrors.credits}">aria-invalid="true" aria-describedby="moduleCredits-error"</c:if>>
                        <c:if test="${not empty page.moduleErrors.credits}">
                            <p class="field-error" id="moduleCredits-error"><c:out value="${page.moduleErrors.credits}"/></p>
                        </c:if>
                    </div>
                    <div class="form-actions compact">
                        <button class="btn" type="submit"><fmt:message key="academic.addModuleAction"/></button>
                    </div>
                </form>
            </c:if>
        </c:if>
    </section>
</c:if>

<c:if test="${not empty page.selectedVersion}">
    <section class="panel" aria-labelledby="program-enrollments-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="program-enrollments-title"><c:out value="${page.enrollmentsTitle}"/></h2>
                <p class="panel-note"><c:out value="${page.enrollmentCountLabel}"/></p>
            </div>
        </div>

        <c:choose>
            <c:when test="${empty page.enrollments}">
                <c:set var="emptyState" value="${page.enrollmentsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.programEnrollmentsLabel'/>">
                    <table class="table-stack">
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="people.name"/></th>
                            <th scope="col"><fmt:message key="people.registrationNumber"/></th>
                            <th scope="col"><fmt:message key="academic.startDate"/></th>
                            <th scope="col"><fmt:message key="academic.endDate"/></th>
                            <th scope="col"><fmt:message key="academic.status"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="enrollment" items="${page.enrollments}">
                            <tr>
                                <td data-label="<fmt:message key='people.name'/>"><c:out value="${enrollment.studentName}"/></td>
                                <td class="mono" data-label="<fmt:message key='people.registrationNumber'/>"><c:out value="${enrollment.registrationNumber}"/></td>
                                <td class="mono" data-label="<fmt:message key='academic.startDate'/>"><c:out value="${enrollment.startDateLabel}"/></td>
                                <td class="mono" data-label="<fmt:message key='academic.endDate'/>"><c:out value="${enrollment.endDateLabel}"/></td>
                                <td data-label="<fmt:message key='academic.status'/>">
                                    <c:set var="badge" value="${enrollment.statusBadge}"/>
                                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>

        <c:choose>
            <c:when test="${page.canEnroll}">
                <h3 class="form-section-title"><fmt:message key="academic.enrollStudentTitle"/></h3>
                <c:if test="${not empty page.enrollErrors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.enrollErrors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.enrollErrors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
                <form method="post" action="${ctx}/app/academic/programs" class="form-row">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="programId" value="${page.programId}">
                    <input type="hidden" name="versionId" value="${page.selectedVersion.id}">
                    <input type="hidden" name="action" value="enroll">
                    <div class="field">
                        <label for="studentId"><fmt:message key="academic.student"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <select id="studentId" name="studentId" required
                                <c:if test="${not empty page.enrollErrors.studentId}">aria-invalid="true" aria-describedby="studentId-error"</c:if>>
                            <option value=""><fmt:message key="academic.chooseStudent"/></option>
                            <c:forEach var="option" items="${page.studentOptions}">
                                <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.enrollErrors.studentId}">
                            <p class="field-error" id="studentId-error"><c:out value="${page.enrollErrors.studentId}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="startDate"><fmt:message key="academic.startDate"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="startDate" name="startDate" type="date" required
                               value="<c:out value='${page.enrollForm.startDate}'/>"
                               <c:if test="${not empty page.enrollErrors.startDate}">aria-invalid="true" aria-describedby="startDate-error"</c:if>>
                        <c:if test="${not empty page.enrollErrors.startDate}">
                            <p class="field-error" id="startDate-error"><c:out value="${page.enrollErrors.startDate}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="endDate"><fmt:message key="academic.endDate"/></label>
                        <input id="endDate" name="endDate" type="date"
                               value="<c:out value='${page.enrollForm.endDate}'/>"
                               <c:if test="${not empty page.enrollErrors.endDate}">aria-invalid="true" aria-describedby="endDate-error"</c:if>>
                        <c:if test="${not empty page.enrollErrors.endDate}">
                            <p class="field-error" id="endDate-error"><c:out value="${page.enrollErrors.endDate}"/></p>
                        </c:if>
                    </div>
                    <div class="form-actions compact">
                        <button class="btn" type="submit"><fmt:message key="academic.enrollStudentAction"/></button>
                    </div>
                </form>
            </c:when>
            <c:when test="${page.canWrite}">
                <p class="hint"><fmt:message key="academic.versionMustBeActive"/></p>
            </c:when>
        </c:choose>
    </section>
</c:if>

<p class="hint"><a href="${ctx}/app/academic"><fmt:message key="academic.backToAcademic"/></a></p>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
