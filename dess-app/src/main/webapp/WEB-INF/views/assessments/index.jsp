<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="assessments-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="assessments-title">Assessment definitions</h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
        <c:if test="${canWrite}">
            <button class="btn" type="button" data-open-create-dialog
                    aria-haspopup="dialog" aria-controls="create-assessment-dialog">
                Create assessment
            </button>
        </c:if>
    </div>

    <form method="get" action="${ctx}/app/assessments" class="row" role="search"
          aria-label="Filter assessments">
        <div class="field grow">
            <label for="filterType">Type</label>
            <select id="filterType" name="type">
                <option value="">All types</option>
                <c:forEach var="option" items="${page.typeFilterOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="field grow">
            <label for="filterCourse">Course</label>
            <select id="filterCourse" name="course">
                <option value="">All courses</option>
                <c:forEach var="course" items="${page.courseFilterOptions}">
                    <option value="${course.value}" ${course.selectedAttribute}><c:out value="${course.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="field grow">
            <label for="filterGroup">Class group</label>
            <select id="filterGroup" name="group">
                <option value="">All class groups</option>
                <c:forEach var="group" items="${page.groupFilterOptions}">
                    <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-actions compact">
            <button class="btn btn-ghost" type="submit">Filter</button>
            <c:if test="${page.filtersActive}">
                <a class="btn btn-ghost" href="${ctx}/app/assessments">Clear filters</a>
            </c:if>
        </div>
    </form>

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
                        <th scope="col">Class group</th>
                        <th scope="col">Type</th>
                        <th scope="col">Maximum score</th>
                        <th scope="col">Duration</th>
                        <th scope="col">Status</th>
                        <th scope="col">Created (UTC)</th>
                        <th scope="col">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="assessment" items="${page.assessments}">
                        <tr>
                            <td><c:out value="${assessment.title}"/></td>
                            <td><c:out value="${assessment.course}"/></td>
                            <td><c:out value="${assessment.studentGroup}"/></td>
                            <td><c:out value="${assessment.type}"/></td>
                            <td class="mono"><c:out value="${assessment.maximumScore}"/></td>
                            <td><c:out value="${assessment.duration}"/></td>
                            <td>
                                <c:set var="badge" value="${assessment.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td class="mono"><c:out value="${assessment.createdAt}"/></td>
                            <td>
                                <div class="row-actions">
                                    <a class="btn btn-ghost btn-sm"
                                       href="${ctx}${assessment.eligibilityHref}">Eligibility</a>
                                    <c:if test="${canWrite}">
                                        <button class="btn btn-ghost btn-sm" type="button"
                                                data-open-edit-dialog
                                                aria-haspopup="dialog"
                                                aria-controls="edit-assessment-dialog"
                                                data-assessment-id="<c:out value='${assessment.id}'/>"
                                                data-title="<c:out value='${assessment.title}'/>"
                                                data-course-id="<c:out value='${assessment.courseId}'/>"
                                                data-student-group-id="<c:out value='${assessment.studentGroupId}'/>"
                                                data-type="<c:out value='${assessment.typeValue}'/>"
                                                data-maximum-score="<c:out value='${assessment.maximumScore}'/>"
                                                data-duration-minutes="<c:out value='${assessment.durationMinutes}'/>">
                                            Edit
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
                                                    Deactivate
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
                                                    Reactivate
                                                </button>
                                            </c:otherwise>
                                        </c:choose>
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
                    <h2 id="create-assessment-title">Create an assessment</h2>
                    <p>A definition of what is evaluated. Exam sessions are scheduled separately.</p>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="Close dialog">&times;</button>
            </div>
            <div class="dialog-body">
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
                        <div class="grid">
                            <div class="field">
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
                                <label for="studentGroupId">Class group</label>
                                <select id="studentGroupId" name="studentGroupId"
                                        <c:if test="${not empty page.errors.studentGroupId}">aria-invalid="true" aria-describedby="studentGroupId-error"</c:if>>
                                    <option value="">No class group</option>
                                    <c:forEach var="group" items="${page.groupOptions}">
                                        <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                                    </c:forEach>
                                </select>
                                <c:choose>
                                    <c:when test="${page.hasGroups}">
                                        <p class="hint">The class this assessment is for. Optional.</p>
                                    </c:when>
                                    <c:otherwise>
                                        <p class="hint">No class group yet. Create one in
                                            Academic, Student groups, or leave this empty.</p>
                                    </c:otherwise>
                                </c:choose>
                                <c:if test="${not empty page.errors.studentGroupId}">
                                    <p class="field-error" id="studentGroupId-error"><c:out value="${page.errors.studentGroupId}"/></p>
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
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog>Cancel</button>
                <c:if test="${not empty page.courseOptions}">
                    <button class="btn" type="submit">Create assessment</button>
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
                    <h2 id="edit-assessment-title">Edit assessment</h2>
                    <p>Update the definition. Existing results are kept, and the
                        maximum score cannot go below the highest existing result.</p>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="Close dialog">&times;</button>
            </div>
            <div class="dialog-body">
                <c:if test="${not empty page.editErrors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.editErrors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.editErrors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

                <div class="grid">
                    <div class="field">
                        <label for="editCourseId">Course <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="editCourseId" name="courseId" required
                                <c:if test="${not empty page.editErrors.editCourseId}">aria-invalid="true" aria-describedby="editCourseId-error"</c:if>>
                            <option value="">Choose a course</option>
                            <c:forEach var="course" items="${page.editCourseOptions}">
                                <option value="${course.value}" ${course.selectedAttribute}><c:out value="${course.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.editErrors.editCourseId}">
                            <p class="field-error" id="editCourseId-error"><c:out value="${page.editErrors.editCourseId}"/></p>
                        </c:if>
                    </div>


                    <div class="field">
                        <label for="editStudentGroupId">Class group</label>
                        <select id="editStudentGroupId" name="studentGroupId"
                                <c:if test="${not empty page.editErrors.editStudentGroupId}">aria-invalid="true" aria-describedby="editStudentGroupId-error"</c:if>>
                            <option value="">No class group</option>
                            <c:forEach var="group" items="${page.editGroupOptions}">
                                <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                            </c:forEach>
                        </select>
                        <p class="hint">The class this assessment is for. Optional.</p>
                        <c:if test="${not empty page.editErrors.editStudentGroupId}">
                            <p class="field-error" id="editStudentGroupId-error"><c:out value="${page.editErrors.editStudentGroupId}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editTitle">Title <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="editTitle" name="title" type="text" required maxlength="200"
                               value="<c:out value='${page.editForm.title}'/>"
                               <c:if test="${not empty page.editErrors.editTitle}">aria-invalid="true" aria-describedby="editTitle-error"</c:if>>
                        <c:if test="${not empty page.editErrors.editTitle}">
                            <p class="field-error" id="editTitle-error"><c:out value="${page.editErrors.editTitle}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editType">Type <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="editType" name="type" required
                                <c:if test="${not empty page.editErrors.editType}">aria-invalid="true" aria-describedby="editType-error"</c:if>>
                            <option value="">Choose a type</option>
                            <c:forEach var="option" items="${page.editTypeOptions}">
                                <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.editErrors.editType}">
                            <p class="field-error" id="editType-error"><c:out value="${page.editErrors.editType}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editMaximumScore">Maximum score <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="editMaximumScore" name="maximumScore" type="number" required
                               min="0.01" max="9999.99" step="0.01"
                               value="<c:out value='${page.editForm.maximumScore}'/>"
                               <c:if test="${not empty page.editErrors.editMaximumScore}">aria-invalid="true" aria-describedby="editMaximumScore-error"</c:if>>
                        <p class="hint">Greater than zero, with at most two decimal places.</p>
                        <c:if test="${not empty page.editErrors.editMaximumScore}">
                            <p class="field-error" id="editMaximumScore-error"><c:out value="${page.editErrors.editMaximumScore}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="editDurationMinutes">Duration (minutes) <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="editDurationMinutes" name="durationMinutes" type="number" required
                               min="1" step="1"
                               value="<c:out value='${page.editForm.durationMinutes}'/>"
                               <c:if test="${not empty page.editErrors.editDurationMinutes}">aria-invalid="true" aria-describedby="editDurationMinutes-error"</c:if>>
                        <p class="hint">Whole minutes, greater than zero.</p>
                        <c:if test="${not empty page.editErrors.editDurationMinutes}">
                            <p class="field-error" id="editDurationMinutes-error"><c:out value="${page.editErrors.editDurationMinutes}"/></p>
                        </c:if>
                    </div>
                </div>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog>Cancel</button>
                <button class="btn" type="submit">Save changes</button>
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
                    <h2 id="confirm-assessment-title">Deactivate assessment</h2>
                </div>
                <button type="button" class="icon-btn" data-close-dialog
                        aria-label="Close dialog">&times;</button>
            </div>
            <div class="dialog-body">
                <p id="confirm-assessment-message"></p>
            </div>
            <div class="dialog-foot">
                <button type="button" class="btn btn-ghost" data-close-dialog
                        id="confirm-cancel">Cancel</button>
                <button class="btn btn-danger" type="submit"
                        id="confirm-submit">Deactivate</button>
            </div>
        </form>
    </dialog>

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
        wireDialog(createDialog);
        wireDialog(editDialog);
        wireDialog(confirmDialog);

        Array.prototype.forEach.call(
            document.querySelectorAll('[data-open-create-dialog]'),
            function (button) {
                button.addEventListener('click', function () {
                    openDialog(createDialog, '#courseId');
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
                    document.getElementById('editCourseId').value =
                        button.getAttribute('data-course-id') || '';
                    document.getElementById('editStudentGroupId').value =
                        button.getAttribute('data-student-group-id') || '';
                    document.getElementById('editType').value =
                        button.getAttribute('data-type') || '';
                    document.getElementById('editMaximumScore').value =
                        button.getAttribute('data-maximum-score') || '';
                    document.getElementById('editDurationMinutes').value =
                        button.getAttribute('data-duration-minutes') || '';
                    openDialog(editDialog, '#editCourseId');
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
                    document.getElementById('confirm-assessment-title').textContent =
                        reactivate ? 'Reactivate assessment' : 'Deactivate assessment';
                    document.getElementById('confirm-assessment-message').textContent =
                        reactivate
                            ? 'Reactivate "' + title + '"? It will accept new results again. '
                                + 'Existing results are kept.'
                            : 'Deactivate "' + title + '"? It will no longer accept new '
                                + 'results. Existing results are kept, and the assessment '
                                + 'is not deleted.';
                    var submit = document.getElementById('confirm-submit');
                    submit.textContent = reactivate ? 'Reactivate' : 'Deactivate';
                    submit.className = reactivate ? 'btn' : 'btn btn-danger';
                    openDialog(confirmDialog, '#confirm-cancel');
                });
            });

        if (createDialog && createDialog.hasAttribute('data-open-on-load')) {
            openDialog(createDialog, '#courseId');
        }
        if (editDialog && editDialog.hasAttribute('data-open-on-load')) {
            openDialog(editDialog, '#editCourseId');
        }
    })();
    </script>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
