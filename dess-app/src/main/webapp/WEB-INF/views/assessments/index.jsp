<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="assessments-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="assessments-title"><fmt:message key="assessments.listTitle"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
        <c:if test="${canWrite}">
            <button class="btn" type="button" data-open-create-dialog
                    aria-haspopup="dialog" aria-controls="create-assessment-dialog">
                <fmt:message key="assessments.createAction"/>
            </button>
        </c:if>
    </div>

    <form method="get" action="${ctx}/app/assessments" class="row" role="search"
          aria-label="<fmt:message key='assessments.filterLabel'/>">
        <div class="field grow">
            <label for="filterType"><fmt:message key="assessments.type"/></label>
            <select id="filterType" name="type">
                <option value=""><fmt:message key="assessments.allTypes"/></option>
                <c:forEach var="option" items="${page.typeFilterOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="field grow">
            <c:set var="searchId" value="filterCourse"/>
            <c:set var="searchName" value="course"/>
            <c:set var="searchScope" value="courses"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="assessments.course"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterCourse}"/>
            <c:set var="searchValueLabel" value="${page.filterCourseLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
            <c:remove var="searchId"/>
            <c:remove var="searchName"/>
            <c:remove var="searchScope"/>
            <c:remove var="searchBase"/>
            <c:remove var="searchLabel"/>
            <c:remove var="searchRequired"/>
            <c:remove var="searchPlaceholder"/>
            <c:remove var="searchValue"/>
            <c:remove var="searchValueLabel"/>
            <c:remove var="searchError"/>
            <c:remove var="searchHint"/>
            <c:remove var="searchClearLabel"/>
        </div>
        <div class="field grow">
            <label for="filterGroup"><fmt:message key="assessments.classGroup"/></label>
            <select id="filterGroup" name="group">
                <option value=""><fmt:message key="assessments.allClassGroups"/></option>
                <c:forEach var="group" items="${page.groupFilterOptions}">
                    <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-actions compact">
            <button class="btn btn-ghost" type="submit"><fmt:message key="assessments.filter"/></button>
            <c:if test="${page.filtersActive}">
                <a class="btn btn-ghost" href="${ctx}/app/assessments"><fmt:message key="assessments.clearFilters"/></a>
            </c:if>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty page.assessments}">
            <c:set var="emptyState" value="${page.assessmentsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <fmt:message key="assessments.titleColumn" var="colTitle"/>
            <fmt:message key="assessments.course" var="colCourse"/>
            <fmt:message key="assessments.classGroup" var="colGroup"/>
            <fmt:message key="assessments.type" var="colType"/>
            <fmt:message key="assessments.maximumScore" var="colMaximum"/>
            <fmt:message key="assessments.duration" var="colDuration"/>
            <fmt:message key="assessments.status" var="colStatus"/>
            <fmt:message key="assessments.actions" var="colActions"/>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='assessments.listLabel'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="assessments.titleColumn"/></th>
                        <th scope="col"><fmt:message key="assessments.course"/></th>
                        <th scope="col"><fmt:message key="assessments.classGroup"/></th>
                        <th scope="col"><fmt:message key="assessments.type"/></th>
                        <th scope="col"><fmt:message key="assessments.maximumScore"/></th>
                        <th scope="col"><fmt:message key="assessments.duration"/></th>
                        <th scope="col"><fmt:message key="assessments.status"/></th>
                        <th scope="col"><fmt:message key="assessments.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="assessment" items="${page.assessments}">
                        <tr>
                            <td class="cell-wrap" data-label="${colTitle}">
                                <a href="${ctx}/app/exam-sessions/exam?assessmentId=${assessment.id}"><c:out value="${assessment.title}"/></a>
                                <c:if test="${assessment.retake}">
                                    <br><span class="hint"><fmt:message key="assessments.retakeOf"><fmt:param><c:out value="${assessment.retakeOfTitle}"/></fmt:param></fmt:message></span>
                                </c:if>
                            </td>
                            <td class="cell-wrap" data-label="${colCourse}"><c:out value="${assessment.course}"/></td>
                            <td data-label="${colGroup}"><c:out value="${assessment.studentGroup}"/></td>
                            <td data-label="${colType}"><c:out value="${assessment.type}"/></td>
                            <td class="mono" data-label="${colMaximum}"><c:out value="${assessment.maximumScore}"/></td>
                            <td data-label="${colDuration}"><c:out value="${assessment.duration}"/></td>
                            <td data-label="${colStatus}">
                                <c:set var="badge" value="${assessment.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td data-label="${colActions}">
                                <div class="row-actions">
                                    <a class="btn btn-ghost btn-sm"
                                       href="${ctx}/app/exam-sessions/exam?assessmentId=${assessment.id}"><fmt:message key="examSessions.sessionsOfExam"/></a>
                                    <a class="btn btn-ghost btn-sm"
                                       href="${ctx}${assessment.eligibilityHref}"><fmt:message key="assessments.eligibility"/></a>
                                    <c:if test="${canWrite}">
                                        <button class="btn btn-ghost btn-sm" type="button"
                                                data-open-edit-dialog
                                                aria-haspopup="dialog"
                                                aria-controls="edit-assessment-dialog"
                                                data-assessment-id="<c:out value='${assessment.id}'/>"
                                                data-title="<c:out value='${assessment.title}'/>"
                                                data-course-id="<c:out value='${assessment.courseId}'/>"
                                                data-course-label="<c:out value='${assessment.course}'/>"
                                                data-student-group-id="<c:out value='${assessment.studentGroupId}'/>"
                                                data-type="<c:out value='${assessment.typeValue}'/>"
                                                data-maximum-score="<c:out value='${assessment.maximumScore}'/>"
                                                data-duration-minutes="<c:out value='${assessment.durationMinutes}'/>">
                                            <fmt:message key="assessments.edit"/>
                                        </button>
                                        <c:choose>
                                            <c:when test="${assessment.active}">
                                                <button class="btn btn-ghost btn-sm" type="button"
                                                        data-open-confirm-dialog
                                                        aria-haspopup="dialog"
                                                        aria-controls="confirm-assessment-dialog"
                                                        data-action="deactivateAssessment"
                                                        data-assessment-id="<c:out value='${assessment.id}'/>"
                                                        data-title="<c:out value='${assessment.title}'/>">
                                                    <fmt:message key="assessments.deactivate"/>
                                                </button>
                                            </c:when>
                                            <c:otherwise>
                                                <button class="btn btn-ghost btn-sm" type="button"
                                                        data-open-confirm-dialog
                                                        aria-haspopup="dialog"
                                                        aria-controls="confirm-assessment-dialog"
                                                        data-action="reactivateAssessment"
                                                        data-assessment-id="<c:out value='${assessment.id}'/>"
                                                        data-title="<c:out value='${assessment.title}'/>">
                                                    <fmt:message key="assessments.reactivateAction"/>
                                                </button>
                                            </c:otherwise>
                                        </c:choose>
                                        <c:if test="${not assessment.retake}">
                                            <fmt:message key="assessments.retakeDefaultTitle" var="retakeTitle"><fmt:param value="${assessment.title}"/></fmt:message>
                                            <button class="btn btn-ghost btn-sm" type="button"
                                                    data-open-retake-dialog
                                                    aria-haspopup="dialog"
                                                    aria-controls="retake-assessment-dialog"
                                                    data-assessment-id="<c:out value='${assessment.id}'/>"
                                                    data-original="<c:out value='${assessment.title}'/>"
                                                    data-title="<c:out value='${retakeTitle}'/>"
                                                    data-maximum-score="<c:out value='${assessment.maximumScore}'/>"
                                                    data-duration-minutes="<c:out value='${assessment.durationMinutes}'/>">
                                                <fmt:message key="assessments.createRetake"/>
                                            </button>
                                        </c:if>
                                    </c:if>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<c:if test="${canWrite}">
    <dialog id="create-assessment-dialog" aria-labelledby="create-assessment-title"
            <c:if test="${page.createDialogOpen}">data-open-on-load</c:if>>
        <form method="post" action="${ctx}/app/assessments" class="dialog-form">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createAssessment">
            <input type="hidden" name="returnType" value="<c:out value='${page.filterType}'/>">
            <input type="hidden" name="returnCourse" value="<c:out value='${page.filterCourse}'/>">
            <input type="hidden" name="returnGroup" value="<c:out value='${page.filterGroup}'/>">
            <div class="dialog-head">
                <div>
                    <h2 id="create-assessment-title"><fmt:message key="assessments.create"/></h2>
                    <p><fmt:message key="assessments.dialogNote"/></p>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="<fmt:message key='common.closeDialog'/>">&times;</button>
            </div>
            <div class="dialog-body">
                <c:if test="${not empty page.errors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.errors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

                <c:choose>
                    <c:when test="${not page.hasCourses}">
                        <c:set var="emptyState" value="${page.courseEmpty}"/>
                        <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
                    </c:when>
                    <c:otherwise>
                        <div class="grid">
                            <div class="field">
                                <c:set var="searchId" value="courseId"/>
                                <c:set var="searchName" value="courseId"/>
                                <c:set var="searchScope" value="assessment-courses"/>
                                <c:set var="searchBase" value="${ctx}/api/search"/>
                                <c:set var="searchLabel"><fmt:message key="assessments.course"/></c:set>
                                <c:set var="searchRequired" value="true"/>
                                <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
                                <c:set var="searchValue" value="${page.form.courseId}"/>
                                <c:set var="searchValueLabel" value="${page.selectedCourseLabel}"/>
                                <c:set var="searchError" value="${page.errors.courseId}"/>
                                <c:set var="searchHint"><fmt:message key="assessments.hierarchyHint"/></c:set>
                                <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
                                <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
                                <c:remove var="searchId"/>
                                <c:remove var="searchName"/>
                                <c:remove var="searchScope"/>
                                <c:remove var="searchBase"/>
                                <c:remove var="searchLabel"/>
                                <c:remove var="searchRequired"/>
                                <c:remove var="searchPlaceholder"/>
                                <c:remove var="searchValue"/>
                                <c:remove var="searchValueLabel"/>
                                <c:remove var="searchError"/>
                                <c:remove var="searchHint"/>
                                <c:remove var="searchClearLabel"/>
                            </div>


                            <div class="field">
                                <label for="studentGroupId"><fmt:message key="assessments.classGroup"/></label>
                                <select id="studentGroupId" name="studentGroupId"
                                        <c:if test="${not empty page.errors.studentGroupId}">aria-invalid="true" aria-describedby="studentGroupId-error"</c:if>>
                                    <option value=""><fmt:message key="assessments.noClassGroup"/></option>
                                    <c:forEach var="group" items="${page.groupOptions}">
                                        <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                                    </c:forEach>
                                </select>
                                <c:choose>
                                    <c:when test="${page.hasGroups}">
                                        <p class="hint"><fmt:message key="assessments.groupHint"/></p>
                                    </c:when>
                                    <c:otherwise>
                                        <p class="hint"><fmt:message key="assessments.noGroupsHint"/></p>
                                    </c:otherwise>
                                </c:choose>
                                <c:if test="${not empty page.errors.studentGroupId}">
                                    <p class="field-error" id="studentGroupId-error"><c:out value="${page.errors.studentGroupId}"/></p>
                                </c:if>
                            </div>

                            <div class="field">
                                <label for="title"><fmt:message key="assessments.titleColumn"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <input id="title" name="title" type="text" required maxlength="200"
                                       value="<c:out value='${page.form.title}'/>"
                                       <c:if test="${not empty page.errors.title}">aria-invalid="true" aria-describedby="title-error"</c:if>>
                                <c:if test="${not empty page.errors.title}">
                                    <p class="field-error" id="title-error"><c:out value="${page.errors.title}"/></p>
                                </c:if>
                            </div>

                            <div class="field">
                                <label for="type"><fmt:message key="assessments.type"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <select id="type" name="type" required
                                        <c:if test="${not empty page.errors.type}">aria-invalid="true" aria-describedby="type-error"</c:if>>
                                    <option value=""><fmt:message key="assessments.chooseType"/></option>
                                    <c:forEach var="option" items="${page.typeOptions}">
                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                                <c:if test="${not empty page.errors.type}">
                                    <p class="field-error" id="type-error"><c:out value="${page.errors.type}"/></p>
                                </c:if>
                            </div>

                            <div class="field">
                                <label for="maximumScore"><fmt:message key="assessments.maximumScore"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <input id="maximumScore" name="maximumScore" type="number" required
                                       min="0.01" max="9999.99" step="0.01"
                                       value="<c:out value='${page.form.maximumScore}'/>"
                                       <c:if test="${not empty page.errors.maximumScore}">aria-invalid="true" aria-describedby="maximumScore-error"</c:if>>
                                <p class="hint"><fmt:message key="assessments.maximumScoreHint"/></p>
                                <c:if test="${not empty page.errors.maximumScore}">
                                    <p class="field-error" id="maximumScore-error"><c:out value="${page.errors.maximumScore}"/></p>
                                </c:if>
                            </div>

                            <div class="field">
                                <label for="durationMinutes"><fmt:message key="assessments.durationMinutes"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <input id="durationMinutes" name="durationMinutes" type="number" required
                                       min="1" step="1"
                                       value="<c:out value='${page.form.durationMinutes}'/>"
                                       <c:if test="${not empty page.errors.durationMinutes}">aria-invalid="true" aria-describedby="durationMinutes-error"</c:if>>
                                <p class="hint"><fmt:message key="assessments.durationHint"/></p>
                                <c:if test="${not empty page.errors.durationMinutes}">
                                    <p class="field-error" id="durationMinutes-error"><c:out value="${page.errors.durationMinutes}"/></p>
                                </c:if>
                            </div>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog><fmt:message key="common.cancel"/></button>
                <c:if test="${page.hasCourses}">
                    <button class="btn" type="submit"><fmt:message key="assessments.createAction"/></button>
                </c:if>
            </div>
        </form>
    </dialog>

    <dialog id="edit-assessment-dialog" aria-labelledby="edit-assessment-title"
            <c:if test="${page.editDialogOpen}">data-open-on-load</c:if>>
        <form method="post" action="${ctx}/app/assessments" class="dialog-form">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="updateAssessment">
            <input type="hidden" name="assessmentId" id="editAssessmentId"
                   value="<c:out value='${page.editForm.assessmentId}'/>">
            <input type="hidden" name="returnType" value="<c:out value='${page.filterType}'/>">
            <input type="hidden" name="returnCourse" value="<c:out value='${page.filterCourse}'/>">
            <input type="hidden" name="returnGroup" value="<c:out value='${page.filterGroup}'/>">
            <div class="dialog-head">
                <div>
                    <h2 id="edit-assessment-title"><fmt:message key="assessments.editTitle"/></h2>
                    <p><fmt:message key="assessments.editNote"/></p>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="<fmt:message key='common.closeDialog'/>">&times;</button>
            </div>
            <div class="dialog-body">
                <c:if test="${not empty page.editErrors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.editErrors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.editErrors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

                <div class="grid">
                    <div class="field">
                        <c:set var="searchId" value="editCourseId"/>
                        <c:set var="searchName" value="courseId"/>
                        <c:set var="searchScope" value="assessment-courses"/>
                        <c:set var="searchBase" value="${ctx}/api/search"/>
                        <c:set var="searchLabel"><fmt:message key="assessments.course"/></c:set>
                        <c:set var="searchRequired" value="true"/>
                        <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
                        <c:set var="searchValue" value="${page.editForm.courseId}"/>
                        <c:set var="searchValueLabel" value="${page.selectedEditCourseLabel}"/>
                        <c:set var="searchError" value="${page.editErrors.editCourseId}"/>
                        <c:set var="searchHint"><fmt:message key="assessments.hierarchyHint"/></c:set>
                        <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
                        <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
                        <c:remove var="searchId"/>
                        <c:remove var="searchName"/>
                        <c:remove var="searchScope"/>
                        <c:remove var="searchBase"/>
                        <c:remove var="searchLabel"/>
                        <c:remove var="searchRequired"/>
                        <c:remove var="searchPlaceholder"/>
                        <c:remove var="searchValue"/>
                        <c:remove var="searchValueLabel"/>
                        <c:remove var="searchError"/>
                        <c:remove var="searchHint"/>
                        <c:remove var="searchClearLabel"/>
                    </div>


                    <div class="field">
                        <label for="editStudentGroupId"><fmt:message key="assessments.classGroup"/></label>
                        <select id="editStudentGroupId" name="studentGroupId"
                                <c:if test="${not empty page.editErrors.editStudentGroupId}">aria-invalid="true" aria-describedby="editStudentGroupId-error"</c:if>>
                            <option value=""><fmt:message key="assessments.noClassGroup"/></option>
                            <c:forEach var="group" items="${page.editGroupOptions}">
                                <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                            </c:forEach>
                        </select>
                        <p class="hint"><fmt:message key="assessments.groupHint"/></p>
                        <c:if test="${not empty page.editErrors.editStudentGroupId}">
                            <p class="field-error" id="editStudentGroupId-error"><c:out value="${page.editErrors.editStudentGroupId}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editTitle"><fmt:message key="assessments.titleColumn"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="editTitle" name="title" type="text" required maxlength="200"
                               value="<c:out value='${page.editForm.title}'/>"
                               <c:if test="${not empty page.editErrors.editTitle}">aria-invalid="true" aria-describedby="editTitle-error"</c:if>>
                        <c:if test="${not empty page.editErrors.editTitle}">
                            <p class="field-error" id="editTitle-error"><c:out value="${page.editErrors.editTitle}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editType"><fmt:message key="assessments.type"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <select id="editType" name="type" required
                                <c:if test="${not empty page.editErrors.editType}">aria-invalid="true" aria-describedby="editType-error"</c:if>>
                            <option value=""><fmt:message key="assessments.chooseType"/></option>
                            <c:forEach var="option" items="${page.editTypeOptions}">
                                <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.editErrors.editType}">
                            <p class="field-error" id="editType-error"><c:out value="${page.editErrors.editType}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editMaximumScore"><fmt:message key="assessments.maximumScore"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="editMaximumScore" name="maximumScore" type="number" required
                               min="0.01" max="9999.99" step="0.01"
                               value="<c:out value='${page.editForm.maximumScore}'/>"
                               <c:if test="${not empty page.editErrors.editMaximumScore}">aria-invalid="true" aria-describedby="editMaximumScore-error"</c:if>>
                        <p class="hint"><fmt:message key="assessments.maximumScoreHint"/></p>
                        <c:if test="${not empty page.editErrors.editMaximumScore}">
                            <p class="field-error" id="editMaximumScore-error"><c:out value="${page.editErrors.editMaximumScore}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editDurationMinutes"><fmt:message key="assessments.durationMinutes"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="editDurationMinutes" name="durationMinutes" type="number" required
                               min="1" step="1"
                               value="<c:out value='${page.editForm.durationMinutes}'/>"
                               <c:if test="${not empty page.editErrors.editDurationMinutes}">aria-invalid="true" aria-describedby="editDurationMinutes-error"</c:if>>
                        <p class="hint"><fmt:message key="assessments.durationHint"/></p>
                        <c:if test="${not empty page.editErrors.editDurationMinutes}">
                            <p class="field-error" id="editDurationMinutes-error"><c:out value="${page.editErrors.editDurationMinutes}"/></p>
                        </c:if>
                    </div>
                </div>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog><fmt:message key="common.cancel"/></button>
                <button class="btn" type="submit"><fmt:message key="assessments.saveChanges"/></button>
            </div>
        </form>
    </dialog>

    <dialog id="retake-assessment-dialog" aria-labelledby="retake-assessment-title">
        <form method="post" action="${ctx}/app/assessments" class="dialog-form">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createRetake">
            <input type="hidden" name="assessmentId" id="retakeAssessmentId" value="">
            <input type="hidden" name="returnType" value="<c:out value='${page.filterType}'/>">
            <input type="hidden" name="returnCourse" value="<c:out value='${page.filterCourse}'/>">
            <input type="hidden" name="returnGroup" value="<c:out value='${page.filterGroup}'/>">
            <div class="dialog-head">
                <div>
                    <h2 id="retake-assessment-title"><fmt:message key="assessments.createRetake"/></h2>
                    <p id="retake-original"></p>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="<fmt:message key='common.closeDialog'/>">&times;</button>
            </div>
            <div class="dialog-body">
                <p class="hint"><fmt:message key="assessments.retakeHint"/></p>
                <div class="field">
                    <label for="retakeTitle"><fmt:message key="assessments.titleColumn"/></label>
                    <input id="retakeTitle" name="title" required maxlength="200">
                </div>
                <div class="field">
                    <label for="retakeMaximumScore"><fmt:message key="assessments.maximumScore"/></label>
                    <input id="retakeMaximumScore" name="maximumScore" inputmode="decimal" required>
                </div>
                <div class="field">
                    <label for="retakeDurationMinutes"><fmt:message key="assessments.durationMinutes"/></label>
                    <input id="retakeDurationMinutes" name="durationMinutes" type="number" min="1" required>
                </div>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog><fmt:message key="common.cancel"/></button>
                <button class="btn" type="submit"><fmt:message key="assessments.createRetakeAction"/></button>
            </div>
        </form>
    </dialog>

    <dialog id="confirm-assessment-dialog" aria-labelledby="confirm-assessment-title">
        <form method="post" action="${ctx}/app/assessments" class="dialog-form">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" id="confirmAction" value="">
            <input type="hidden" name="assessmentId" id="confirmAssessmentId" value="">
            <input type="hidden" name="returnType" value="<c:out value='${page.filterType}'/>">
            <input type="hidden" name="returnCourse" value="<c:out value='${page.filterCourse}'/>">
            <input type="hidden" name="returnGroup" value="<c:out value='${page.filterGroup}'/>">
            <div class="dialog-head">
                <div>
                    <h2 id="confirm-assessment-title"><fmt:message key="assessments.deactivateTitle"/></h2>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="<fmt:message key='common.closeDialog'/>">&times;</button>
            </div>
            <div class="dialog-body">
                <p id="confirm-assessment-message"></p>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog
                        id="confirm-cancel"><fmt:message key="common.cancel"/></button>
                <button class="btn btn-danger" type="submit"
                        id="confirm-submit"><fmt:message key="assessments.deactivate"/></button>
            </div>
        </form>
    </dialog>

    <div hidden>
        <span id="msg-retake-of"><fmt:message key="assessments.retakeOf"><fmt:param value="@@TITLE@@"/></fmt:message></span>
        <span id="msg-reactivate-title"><fmt:message key="assessments.reactivateTitle"/></span>
        <span id="msg-deactivate-title"><fmt:message key="assessments.deactivateTitle"/></span>
        <span id="msg-reactivate"><fmt:message key="assessments.reactivateAction"/></span>
        <span id="msg-deactivate"><fmt:message key="assessments.deactivate"/></span>
        <span id="msg-reactivate-message"><fmt:message key="assessments.reactivateMessage"><fmt:param value="@@TITLE@@"/></fmt:message></span>
        <span id="msg-deactivate-message"><fmt:message key="assessments.deactivateMessage"><fmt:param value="@@TITLE@@"/></fmt:message></span>
    </div>

    <script>
    (function () {
        function openDialog(dialog, focusSelector) {
            if (!dialog) return;
            if (typeof dialog.showModal === 'function') {
                if (!dialog.open) dialog.showModal();
            } else {
                dialog.setAttribute('open', '');
            }
            var target = dialog.querySelector('[aria-invalid="true"]')
                || (focusSelector ? dialog.querySelector(focusSelector) : null)
                || dialog.querySelector('[data-close-dialog]');
            if (target) target.focus();
        }

        function closeDialog(dialog) {
            if (typeof dialog.close === 'function' && dialog.open) {
                dialog.close();
            } else {
                dialog.removeAttribute('open');
            }
        }

        function wireDialog(dialog) {
            if (!dialog) return;
            Array.prototype.forEach.call(
                dialog.querySelectorAll('[data-close-dialog]'),
                function (button) {
                    button.addEventListener('click', function () {
                        closeDialog(dialog);
                    });
                });
            dialog.addEventListener('click', function (event) {
                if (event.target === dialog) closeDialog(dialog);
            });
        }

        var createDialog = document.getElementById('create-assessment-dialog');
        var editDialog = document.getElementById('edit-assessment-dialog');
        var confirmDialog = document.getElementById('confirm-assessment-dialog');
        var retakeDialog = document.getElementById('retake-assessment-dialog');
        wireDialog(retakeDialog);
        wireDialog(createDialog);
        wireDialog(editDialog);
        wireDialog(confirmDialog);

        Array.prototype.forEach.call(
            document.querySelectorAll('[data-open-create-dialog]'),
            function (button) {
                button.addEventListener('click', function () {
                    openDialog(createDialog, '#courseId-input');
                });
            });

        Array.prototype.forEach.call(
            document.querySelectorAll('[data-open-edit-dialog]'),
            function (button) {
                button.addEventListener('click', function () {
                    document.getElementById('editAssessmentId').value =
                        button.getAttribute('data-assessment-id') || '';
                    document.getElementById('editTitle').value =
                        button.getAttribute('data-title') || '';
                    // The course field is a search-select: set its hidden value,
                    // the text people see, and its clear button together.
                    var courseRoot = editDialog.querySelector('[data-search-select]');
                    var courseId = button.getAttribute('data-course-id') || '';
                    courseRoot.querySelector('[data-search-value]').value = courseId;
                    document.getElementById('editCourseId-input').value =
                        button.getAttribute('data-course-label') || '';
                    courseRoot.querySelector('[data-search-clear]').hidden = !courseId;
                    document.getElementById('editStudentGroupId').value =
                        button.getAttribute('data-student-group-id') || '';
                    document.getElementById('editType').value =
                        button.getAttribute('data-type') || '';
                    document.getElementById('editMaximumScore').value =
                        button.getAttribute('data-maximum-score') || '';
                    document.getElementById('editDurationMinutes').value =
                        button.getAttribute('data-duration-minutes') || '';
                    openDialog(editDialog, '#editCourseId-input');
                });
            });

        Array.prototype.forEach.call(
            document.querySelectorAll('[data-open-retake-dialog]'),
            function (button) {
                button.addEventListener('click', function () {
                    document.getElementById('retakeAssessmentId').value =
                        button.getAttribute('data-assessment-id') || '';
                    document.getElementById('retake-original').textContent =
                        document.getElementById('msg-retake-of').textContent
                            .replace('@@TITLE@@', button.getAttribute('data-original') || '');
                    document.getElementById('retakeTitle').value =
                        button.getAttribute('data-title') || '';
                    document.getElementById('retakeMaximumScore').value =
                        button.getAttribute('data-maximum-score') || '';
                    document.getElementById('retakeDurationMinutes').value =
                        button.getAttribute('data-duration-minutes') || '';
                    openDialog(retakeDialog, '#retakeTitle');
                });
            });

        Array.prototype.forEach.call(
            document.querySelectorAll('[data-open-confirm-dialog]'),
            function (button) {
                button.addEventListener('click', function () {
                    var reactivate =
                        button.getAttribute('data-action') === 'reactivateAssessment';
                    var title = button.getAttribute('data-title') || '';
                    document.getElementById('confirmAction').value =
                        button.getAttribute('data-action') || '';
                    document.getElementById('confirmAssessmentId').value =
                        button.getAttribute('data-assessment-id') || '';
                    var message = function (id) {
                        return document.getElementById(id).textContent;
                    };
                    document.getElementById('confirm-assessment-title').textContent =
                        message(reactivate ? 'msg-reactivate-title' : 'msg-deactivate-title');
                    document.getElementById('confirm-assessment-message').textContent =
                        message(reactivate ? 'msg-reactivate-message' : 'msg-deactivate-message')
                            .replace('@@TITLE@@', title);
                    var submit = document.getElementById('confirm-submit');
                    submit.textContent = message(reactivate ? 'msg-reactivate' : 'msg-deactivate');
                    submit.className = reactivate ? 'btn' : 'btn btn-danger';
                    openDialog(confirmDialog, '#confirm-cancel');
                });
            });

        if (createDialog && createDialog.hasAttribute('data-open-on-load')) {
            openDialog(createDialog, '#courseId-input');
        }
        if (editDialog && editDialog.hasAttribute('data-open-on-load')) {
            openDialog(editDialog, '#editCourseId-input');
        }
    })();
    </script>
</c:if>

<%@ include file="/WEB-INF/views/components/filter-select.jspf" %>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
