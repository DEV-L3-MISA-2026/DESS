<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<nav class="toolbar" aria-label="<fmt:message key='people.typeLabel'/>">
    <a class="btn ${page.section == 'students' ? '' : 'btn-ghost'} btn-sm"
       href="${ctx}/app/people?section=students"
       <c:if test="${page.section == 'students'}">aria-current="page"</c:if>><fmt:message key="people.students"/></a>
    <a class="btn ${page.section == 'teachers' ? '' : 'btn-ghost'} btn-sm"
       href="${ctx}/app/people?section=teachers"
       <c:if test="${page.section == 'teachers'}">aria-current="page"</c:if>><fmt:message key="people.teachers"/></a>
</nav>

<c:if test="${not empty page.scopeNote}">
    <div class="flash info" role="note"><c:out value="${page.scopeNote}"/></div>
</c:if>

<c:if test="${page.section == 'students'}">
    <section class="panel" aria-labelledby="student-list-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="student-list-title"><fmt:message key="people.students"/></h2>
                <p class="panel-note"><c:out value="${page.countLabel}"/></p>
            </div>
            <form class="toolbar" method="get" action="${ctx}/app/people" role="search">
                <input type="hidden" name="section" value="students">
                <label class="visually-hidden" for="people-q"><fmt:message key="people.searchLabel"/></label>
                <input id="people-q" name="q" type="search" value="<c:out value='${page.query}'/>"
                       placeholder="<fmt:message key='people.searchPlaceholder'/>">
                <button class="btn btn-sm" type="submit"><fmt:message key="people.search"/></button>
                <c:if test="${not empty page.query}">
                    <a class="btn btn-ghost btn-sm" href="${ctx}/app/people?section=students"><fmt:message key="people.clear"/></a>
                </c:if>
                <c:if test="${page.includeInactive}">
                    <input type="hidden" name="includeInactive" value="true">
                </c:if>
                <c:choose>
                    <c:when test="${page.includeInactive}">
                        <a class="btn btn-ghost btn-sm"
                           href="${ctx}/app/people?section=students"><fmt:message key="people.hideInactive"/></a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-ghost btn-sm"
                           href="${ctx}/app/people?section=students&amp;includeInactive=true"><fmt:message key="people.includeInactive"/></a>
                    </c:otherwise>
                </c:choose>
            </form>
        </div>

        <c:choose>
            <c:when test="${page.beyondEnd}">
                <c:set var="emptyState" value="${page.pageEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:when test="${empty page.students}">
                <c:set var="emptyState" value="${page.studentsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='people.listLabel'/>">
                    <table class="table-stack">
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="people.name"/></th>
                            <th scope="col"><fmt:message key="people.email"/></th>
                            <th scope="col"><fmt:message key="people.registrationNumber"/></th>
                            <th scope="col"><fmt:message key="people.classGroups"/></th>
                            <th scope="col"><fmt:message key="people.status"/></th>
                            <th scope="col"><fmt:message key="people.actions"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="student" items="${page.students}">
                            <tr>
                                <td class="cell-wrap" data-label="<fmt:message key='people.name'/>"><c:out value="${student.name}"/></td>
                                <td class="cell-wrap" data-label="<fmt:message key='people.email'/>"><c:out value="${student.email}"/></td>
                                <td class="mono" data-label="<fmt:message key='people.registrationNumber'/>"><c:out value="${student.registrationNumber}"/></td>
                                <td data-label="<fmt:message key='people.classGroups'/>">
                                    <c:choose>
                                        <c:when test="${empty page.studentGroups[student.id]}">
                                            <fmt:message key="people.noGroup"/>
                                        </c:when>
                                        <c:otherwise><c:out value="${page.studentGroups[student.id]}"/></c:otherwise>
                                    </c:choose>
                                </td>
                                <td data-label="<fmt:message key='people.status'/>">
                                    <c:set var="badge" value="${student.status}"/>
                                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                </td>
                                <td data-label="<fmt:message key='people.actions'/>">
                                    <c:if test="${canWrite}">
                                        <c:if test="${not empty page.groupOptions}">
                                            <details>
                                                <summary class="btn btn-ghost btn-sm"><fmt:message key="people.enrollGroup"/></summary>
                                                <form method="post" action="${ctx}/app/people" class="stack">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="section" value="students">
                                                    <input type="hidden" name="action" value="enrollGroup">
                                                    <input type="hidden" name="studentId" value="${student.id}">
                                                    <label><fmt:message key="people.chooseGroup"/>
                                                        <select name="groupId" required>
                                                            <option value=""><fmt:message key="people.chooseGroup"/></option>
                                                            <c:forEach var="group" items="${page.groupOptions}">
                                                                <option value="${group.value}"><c:out value="${group.label}"/></option>
                                                            </c:forEach>
                                                        </select>
                                                    </label>
                                                    <button class="btn btn-sm" type="submit"><fmt:message key="people.enroll"/></button>
                                                </form>
                                            </details>
                                        </c:if>
                                        <details>
                                            <summary class="btn btn-ghost btn-sm"><fmt:message key="people.edit"/></summary>
                                            <form method="post" action="${ctx}/app/people" class="stack">
                                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                <input type="hidden" name="section" value="students">
                                                <input type="hidden" name="action" value="update">
                                                <input type="hidden" name="id" value="${student.id}">
                                                <label><fmt:message key="people.firstName"/>
                                                    <input name="firstName" value="<c:out value='${student.firstName}'/>" required>
                                                </label>
                                                <label><fmt:message key="people.lastName"/>
                                                    <input name="lastName" value="<c:out value='${student.lastName}'/>" required>
                                                </label>
                                                <label><fmt:message key="people.email"/>
                                                    <input name="email" type="email" value="<c:out value='${student.email}'/>" required>
                                                </label>
                                                <button class="btn btn-sm" type="submit"><fmt:message key="people.save"/></button>
                                            </form>
                                        </details>
                                        <c:choose>
                                            <c:when test="${student.status.tone == 'ok'}">
                                                <form method="post" action="${ctx}/app/people" class="inline"
                                                      data-confirm="<fmt:message key='people.confirmDeactivateStudent'/>">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="section" value="students">
                                                    <input type="hidden" name="action" value="deactivate">
                                                    <input type="hidden" name="id" value="${student.id}">
                                                    <button class="btn btn-danger btn-sm" type="submit"><fmt:message key="people.deactivate"/></button>
                                                </form>
                                            </c:when>
                                            <c:otherwise>
                                                <form method="post" action="${ctx}/app/people" class="inline">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="section" value="students">
                                                    <input type="hidden" name="action" value="reactivate">
                                                    <input type="hidden" name="id" value="${student.id}">
                                                    <button class="btn btn-sm" type="submit"><fmt:message key="people.reactivate"/></button>
                                                </form>
                                            </c:otherwise>
                                        </c:choose>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>

        <c:if test="${page.showPagination}">
            <%@ include file="/WEB-INF/views/components/pagination.jspf" %>
        </c:if>
    </section>

    <c:if test="${canWrite}">
        <section class="panel" id="create-student" aria-labelledby="create-student-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="create-student-title"><fmt:message key="people.addStudentTitle"/></h2>
                    <p class="panel-note"><fmt:message key="people.uniqueNote"/></p>
                </div>
                <a class="btn btn-ghost btn-sm" href="${ctx}/app/people/import"><fmt:message key="studentImport.link"/></a>
            </div>

            <c:if test="${not empty page.errors.form}">
                <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
            </c:if>
            <c:set var="validationErrors" value="${page.errors}"/>
            <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

            <form method="post" action="${ctx}/app/people" class="stack">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="section" value="students">
                <input type="hidden" name="action" value="create">

                <div class="field-grid">
                    <div class="field">
                        <label for="firstName"><fmt:message key="people.firstName"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="firstName" name="firstName" type="text" required
                               value="<c:out value='${page.form.firstName}'/>"
                               <c:if test="${not empty page.errors.firstName}">aria-invalid="true" aria-describedby="firstName-error"</c:if>>
                        <c:if test="${not empty page.errors.firstName}">
                            <p class="field-error" id="firstName-error"><c:out value="${page.errors.firstName}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="lastName"><fmt:message key="people.lastName"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="lastName" name="lastName" type="text" required
                               value="<c:out value='${page.form.lastName}'/>"
                               <c:if test="${not empty page.errors.lastName}">aria-invalid="true" aria-describedby="lastName-error"</c:if>>
                        <c:if test="${not empty page.errors.lastName}">
                            <p class="field-error" id="lastName-error"><c:out value="${page.errors.lastName}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="email"><fmt:message key="people.email"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="email" name="email" type="email" required
                               value="<c:out value='${page.form.email}'/>"
                               <c:if test="${not empty page.errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
                        <c:if test="${not empty page.errors.email}">
                            <p class="field-error" id="email-error"><c:out value="${page.errors.email}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="registrationNumber"><fmt:message key="people.registrationNumber"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="registrationNumber" name="registrationNumber" type="text" required
                               value="<c:out value='${page.form.registrationNumber}'/>"
                               <c:if test="${not empty page.errors.registrationNumber}">aria-invalid="true" aria-describedby="registrationNumber-error"</c:if>>
                        <c:if test="${not empty page.errors.registrationNumber}">
                            <p class="field-error" id="registrationNumber-error"><c:out value="${page.errors.registrationNumber}"/></p>
                        </c:if>
                    </div>

                    <c:if test="${not empty page.scopeNote}">
                        <div class="field">
                            <label for="create-group"><fmt:message key="people.scopeClass"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                            <select id="create-group" name="groupId" required
                                    aria-describedby="create-group-hint<c:if test='${not empty page.errors.groupId}'> create-group-error</c:if>"
                                    <c:if test="${not empty page.errors.groupId}">aria-invalid="true"</c:if>>
                                <option value=""><fmt:message key="people.scopeChooseClass"/></option>
                                <c:forEach var="group" items="${page.groupOptions}">
                                    <option value="<c:out value='${group.value}'/>" <c:if test="${group.value == page.form.groupId}">selected</c:if>><c:out value="${group.label}"/></option>
                                </c:forEach>
                            </select>
                            <p class="hint" id="create-group-hint"><fmt:message key="people.scopeClassHint"/></p>
                            <c:if test="${not empty page.errors.groupId}">
                                <p class="field-error" id="create-group-error"><c:out value="${page.errors.groupId}"/></p>
                            </c:if>
                        </div>
                    </c:if>
                </div>

                <p class="hint"><fmt:message key="people.allRequired"/></p>

                <div class="form-actions">
                    <button class="btn" type="submit"><fmt:message key="people.createStudent"/></button>
                    <a class="btn btn-ghost" href="${ctx}/app/people"><fmt:message key="people.cancel"/></a>
                </div>
            </form>
        </section>
    </c:if>
</c:if>

<c:if test="${page.section == 'teachers'}">
    <section class="panel" aria-labelledby="teacher-list-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="teacher-list-title"><fmt:message key="people.teachers"/></h2>
                <p class="panel-note"><c:out value="${page.countLabel}"/></p>
            </div>
            <form class="toolbar" method="get" action="${ctx}/app/people" role="search">
                <input type="hidden" name="section" value="teachers">
                <label class="visually-hidden" for="teacher-q"><fmt:message key="people.searchTeachers"/></label>
                <input id="teacher-q" name="q" type="search"
                       value="<c:out value='${page.query}'/>"
                       placeholder="<fmt:message key='people.teacherSearchPlaceholder'/>">
                <button class="btn btn-sm" type="submit"><fmt:message key="people.search"/></button>
                <c:if test="${page.includeInactive}">
                    <input type="hidden" name="includeInactive" value="true">
                </c:if>
                <c:choose>
                    <c:when test="${page.includeInactive}">
                        <a class="btn btn-ghost btn-sm"
                           href="${ctx}/app/people?section=teachers"><fmt:message key="people.hideInactive"/></a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-ghost btn-sm"
                           href="${ctx}/app/people?section=teachers&amp;includeInactive=true"><fmt:message key="people.includeInactive"/></a>
                    </c:otherwise>
                </c:choose>
                <c:if test="${not empty page.query}">
                    <a class="btn btn-ghost btn-sm"
                       href="${ctx}/app/people?section=teachers"><fmt:message key="people.clear"/></a>
                </c:if>
            </form>
        </div>

        <c:choose>
            <c:when test="${page.beyondEnd}">
                <c:set var="emptyState" value="${page.pageEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:when test="${empty page.teachers}">
                <c:set var="emptyState" value="${page.teachersEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='people.teacherListLabel'/>">
                    <table class="table-stack">
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="people.name"/></th>
                            <th scope="col"><fmt:message key="people.email"/></th>
                            <th scope="col"><fmt:message key="people.academicRank"/></th>
                            <th scope="col"><fmt:message key="people.status"/></th>
                            <th scope="col"><fmt:message key="people.actions"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="teacher" items="${page.teachers}">
                            <tr>
                                <td class="cell-wrap" data-label="<fmt:message key='people.name'/>"><c:out value="${teacher.name}"/></td>
                                <td class="cell-wrap" data-label="<fmt:message key='people.email'/>"><c:out value="${teacher.email}"/></td>
                                <td data-label="<fmt:message key='people.academicRank'/>"><c:out value="${teacher.academicRank}"/></td>
                                <td data-label="<fmt:message key='people.status'/>">
                                    <c:set var="badge" value="${teacher.status}"/>
                                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                </td>
                                <td data-label="<fmt:message key='people.actions'/>">
                                    <c:if test="${canWrite}">
                                        <details>
                                            <summary class="btn btn-ghost btn-sm"><fmt:message key="people.edit"/></summary>
                                            <form method="post" action="${ctx}/app/people" class="stack">
                                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                <input type="hidden" name="section" value="teachers">
                                                <input type="hidden" name="action" value="update">
                                                <input type="hidden" name="id" value="${teacher.id}">
                                                <label><fmt:message key="people.firstName"/>
                                                    <input name="firstName" value="<c:out value='${teacher.firstName}'/>" required>
                                                </label>
                                                <label><fmt:message key="people.lastName"/>
                                                    <input name="lastName" value="<c:out value='${teacher.lastName}'/>" required>
                                                </label>
                                                <label><fmt:message key="people.email"/>
                                                    <input name="email" type="email" value="<c:out value='${teacher.email}'/>" required>
                                                </label>
                                                <label><fmt:message key="people.academicRank"/>
                                                    <input name="academicRank" value="<c:out value='${teacher.academicRank}'/>" required>
                                                </label>
                                                <button class="btn btn-sm" type="submit"><fmt:message key="people.save"/></button>
                                            </form>
                                        </details>
                                        <c:choose>
                                            <c:when test="${teacher.status.tone == 'ok'}">
                                                <form method="post" action="${ctx}/app/people" class="inline"
                                                      data-confirm="<fmt:message key='people.confirmDeactivateTeacher'/>">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="section" value="teachers">
                                                    <input type="hidden" name="action" value="deactivate">
                                                    <input type="hidden" name="id" value="${teacher.id}">
                                                    <button class="btn btn-danger btn-sm" type="submit"><fmt:message key="people.deactivate"/></button>
                                                </form>
                                            </c:when>
                                            <c:otherwise>
                                                <form method="post" action="${ctx}/app/people" class="inline">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="section" value="teachers">
                                                    <input type="hidden" name="action" value="reactivate">
                                                    <input type="hidden" name="id" value="${teacher.id}">
                                                    <button class="btn btn-sm" type="submit"><fmt:message key="people.reactivate"/></button>
                                                </form>
                                            </c:otherwise>
                                        </c:choose>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>

        <c:if test="${page.showPagination}">
            <%@ include file="/WEB-INF/views/components/pagination.jspf" %>
        </c:if>
    </section>

    <c:if test="${canWrite}">
        <section class="panel" id="create-teacher" aria-labelledby="create-teacher-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="create-teacher-title"><fmt:message key="people.addTeacherTitle"/></h2>
                    <p class="panel-note"><fmt:message key="people.teacherUniqueNote"/></p>
                </div>
            </div>

            <c:if test="${not empty page.errors.form}">
                <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
            </c:if>
            <c:set var="validationErrors" value="${page.errors}"/>
            <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

            <form method="post" action="${ctx}/app/people" class="stack">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="section" value="teachers">
                <input type="hidden" name="action" value="create">

                <div class="field-grid">
                    <div class="field">
                        <label for="teacherFirstName"><fmt:message key="people.firstName"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="teacherFirstName" name="firstName" type="text" required
                               value="<c:out value='${page.form.firstName}'/>"
                               <c:if test="${not empty page.errors.firstName}">aria-invalid="true" aria-describedby="teacherFirstName-error"</c:if>>
                        <c:if test="${not empty page.errors.firstName}">
                            <p class="field-error" id="teacherFirstName-error"><c:out value="${page.errors.firstName}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="teacherLastName"><fmt:message key="people.lastName"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="teacherLastName" name="lastName" type="text" required
                               value="<c:out value='${page.form.lastName}'/>"
                               <c:if test="${not empty page.errors.lastName}">aria-invalid="true" aria-describedby="teacherLastName-error"</c:if>>
                        <c:if test="${not empty page.errors.lastName}">
                            <p class="field-error" id="teacherLastName-error"><c:out value="${page.errors.lastName}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="teacherEmail"><fmt:message key="people.email"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="teacherEmail" name="email" type="email" required
                               value="<c:out value='${page.form.email}'/>"
                               <c:if test="${not empty page.errors.email}">aria-invalid="true" aria-describedby="teacherEmail-error"</c:if>>
                        <c:if test="${not empty page.errors.email}">
                            <p class="field-error" id="teacherEmail-error"><c:out value="${page.errors.email}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="teacherAcademicRank"><fmt:message key="people.academicRank"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                        <input id="teacherAcademicRank" name="academicRank" type="text" required
                               value="<c:out value='${page.form.academicRank}'/>"
                               <c:if test="${not empty page.errors.academicRank}">aria-invalid="true" aria-describedby="teacherAcademicRank-error"</c:if>>
                        <c:if test="${not empty page.errors.academicRank}">
                            <p class="field-error" id="teacherAcademicRank-error"><c:out value="${page.errors.academicRank}"/></p>
                        </c:if>
                    </div>
                </div>

                <p class="hint"><fmt:message key="people.allRequired"/></p>
                <div class="form-actions">
                    <button class="btn" type="submit"><fmt:message key="people.createTeacher"/></button>
                    <a class="btn btn-ghost" href="${ctx}/app/people?section=teachers"><fmt:message key="people.cancel"/></a>
                </div>
            </form>
        </section>
    </c:if>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
