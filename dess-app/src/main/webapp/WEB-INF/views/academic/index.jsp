<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="periods-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="periods-title">Academic periods</h2>
            <p class="panel-note"><c:out value="${page.periodCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.periods}">
            <c:set var="emptyState" value="${page.periodsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Academic periods">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Academic year</th>
                        <th scope="col">Term</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="period" items="${page.periods}">
                        <tr>
                            <td class="mono"><c:out value="${period.academicYear}"/></td>
                            <td><c:out value="${period.termLabel}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${canWrite}">
        <h3 class="form-section-title">Add a period</h3>
        <c:if test="${not empty page.periodErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.periodErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.periodErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createPeriod">
            <div class="field">
                <label for="academicYear">Academic year <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="academicYear" name="academicYear" type="text" required
                       placeholder="2026-2027"
                       value="<c:out value='${page.periodForm.academicYear}'/>"
                       <c:if test="${not empty page.periodErrors.academicYear}">aria-invalid="true" aria-describedby="academicYear-error"</c:if>>
                <c:if test="${not empty page.periodErrors.academicYear}">
                    <p class="field-error" id="academicYear-error"><c:out value="${page.periodErrors.academicYear}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="term">Term <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <select id="term" name="term" required
                        <c:if test="${not empty page.periodErrors.term}">aria-invalid="true" aria-describedby="term-error"</c:if>>
                    <c:forEach var="option" items="${page.termOptions}">
                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty page.periodErrors.term}">
                    <p class="field-error" id="term-error"><c:out value="${page.periodErrors.term}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Add period</button>
            </div>
        </form>
    </c:if>
</section>

<section class="panel" aria-labelledby="programs-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="programs-title">Programs</h2>
            <p class="panel-note"><c:out value="${page.programCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.programs}">
            <c:set var="emptyState" value="${page.programsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Academic programs">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Code</th>
                        <th scope="col">Name</th>
                        <th scope="col">Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="program" items="${page.programs}">
                        <tr>
                            <td class="mono"><c:out value="${program.code}"/></td>
                            <td><c:out value="${program.name}"/></td>
                            <td>
                                <c:set var="badge" value="${program.status}"/>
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
        <h3 class="form-section-title">Add a program and its first version</h3>
        <c:if test="${not empty page.programErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.programErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.programErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createProgram">
            <div class="field">
                <label for="programCode">Program code <span class="req" aria-hidden="true">*</span></label>
                <input id="programCode" name="code" type="text" required maxlength="20"
                       value="<c:out value='${page.programForm.code}'/>">
            </div>
            <div class="field grow">
                <label for="programName">Program name <span class="req" aria-hidden="true">*</span></label>
                <input id="programName" name="name" type="text" required maxlength="200"
                       value="<c:out value='${page.programForm.name}'/>">
            </div>
            <div class="field">
                <label for="firstVersionCode">First version code <span class="req" aria-hidden="true">*</span></label>
                <input id="firstVersionCode" name="versionCode" type="text" required maxlength="20"
                       value="<c:out value='${page.programForm.versionCode}'/>">
            </div>
            <div class="field">
                <label for="firstEffectiveFrom">Effective from <span class="req" aria-hidden="true">*</span></label>
                <input id="firstEffectiveFrom" name="effectiveFrom" type="date" required
                       value="<c:out value='${page.programForm.effectiveFrom}'/>">
            </div>
            <div class="field">
                <label for="firstEffectiveTo">Effective to</label>
                <input id="firstEffectiveTo" name="effectiveTo" type="date"
                       value="<c:out value='${page.programForm.effectiveTo}'/>">
            </div>
            <div class="field">
                <label for="firstMinCredits">Minimum credits</label>
                <input id="firstMinCredits" name="minCredits" type="number" min="0" value="<c:out value='${empty page.programForm.minCredits ? "0" : page.programForm.minCredits}'/>">
            </div>
            <div class="field">
                <label for="firstMaxCredits">Maximum credits</label>
                <input id="firstMaxCredits" name="maxCredits" type="number" min="0"
                       value="<c:out value='${page.programForm.maxCredits}'/>">
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Create program with first version</button>
            </div>
        </form>
    </c:if>

    <c:if test="${not empty page.programs}">
        <h3 class="form-section-title">Program hierarchy</h3>
        <c:forEach var="program" items="${page.programs}">
            <article class="panel nested-panel">
                <h4><c:out value="${program.code}"/> — <c:out value="${program.name}"/></h4>
                <c:set var="badge" value="${program.status}"/>
                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>

                <c:if test="${canWrite}">
                    <form method="post" action="${ctx}/app/academic" class="form-row">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="createProgramVersion">
                        <input type="hidden" name="programId" value="${program.id}">
                        <div class="field"><label for="versionCode-${program.id}">Version code *</label>
                            <input id="versionCode-${program.id}" name="versionCode" type="text" required maxlength="20"></div>
                        <div class="field"><label for="effectiveFrom-${program.id}">Effective from *</label>
                            <input id="effectiveFrom-${program.id}" name="effectiveFrom" type="date" required></div>
                        <div class="field"><label for="effectiveTo-${program.id}">Effective to</label>
                            <input id="effectiveTo-${program.id}" name="effectiveTo" type="date"></div>
                        <div class="field"><label for="minCredits-${program.id}">Minimum credits</label>
                            <input id="minCredits-${program.id}" name="minCredits" type="number" min="0" value="0"></div>
                        <div class="field"><label for="maxCredits-${program.id}">Maximum credits</label>
                            <input id="maxCredits-${program.id}" name="maxCredits" type="number" min="0"></div>
                        <div class="form-actions compact"><button class="btn secondary" type="submit">Add version</button></div>
                    </form>
                </c:if>

                <c:choose>
                    <c:when test="${empty program.versions}">
                        <p>No version is attached to this program.</p>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="version" items="${program.versions}">
                            <section class="panel nested-panel">
                                <div class="panel-head">
                                    <h5><c:out value="${version.code}"/></h5>
                                    <c:set var="badge" value="${version.status}"/>
                                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                                </div>
                                <p>Effective: <c:out value="${version.effectiveFrom}"/><c:if test="${not empty version.effectiveTo}"> to <c:out value="${version.effectiveTo}"/></c:if></p>
                                <p>Credits: <strong><c:out value="${version.totalCredits}"/></strong>
                                    / minimum <c:out value="${version.minCredits}"/><c:choose><c:when test="${not empty version.maxCredits}"> / maximum <c:out value="${version.maxCredits}"/></c:when><c:otherwise> / no maximum</c:otherwise></c:choose></p>

                                <c:if test="${canWrite and version.draft}">
                                    <form method="post" action="${ctx}/app/academic" class="form-row">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="setProgramVersionCredits">
                                        <input type="hidden" name="programVersionId" value="${version.id}">
                                        <div class="field"><label for="rangeMin-${version.id}">Minimum credits</label>
                                            <input id="rangeMin-${version.id}" name="minCredits" type="number" min="0" value="${version.minCredits}"></div>
                                        <div class="field"><label for="rangeMax-${version.id}">Maximum credits</label>
                                            <input id="rangeMax-${version.id}" name="maxCredits" type="number" min="0" value="<c:out value='${version.maxCredits}'/>" ></div>
                                        <button class="btn secondary" type="submit">Update range</button>
                                    </form>
                                </c:if>

                                <c:choose>
                                    <c:when test="${empty version.modules}"><p>No course in this version.</p></c:when>
                                    <c:otherwise>
                                        <ul>
                                            <c:forEach var="module" items="${version.modules}">
                                                <li>
                                                    <c:out value="${module.courseCode}"/> — <c:out value="${module.courseTitle}"/> — <c:out value="${module.credits}"/> credits
                                                    <c:if test="${canWrite and version.draft}">
                                                        <form method="post" action="${ctx}/app/academic">
                                                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                            <input type="hidden" name="action" value="removeProgramVersionModule">
                                                            <input type="hidden" name="programVersionId" value="${version.id}">
                                                            <input type="hidden" name="courseId" value="${module.courseId}">
                                                            <button class="btn danger" type="submit" onclick="return confirm('Remove this course from the version?')">Remove</button>
                                                        </form>
                                                    </c:if>
                                                </li>
                                            </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>

                                <c:if test="${canWrite and version.draft}">
                                    <form method="post" action="${ctx}/app/academic" class="form-row">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="addProgramVersionModule">
                                        <input type="hidden" name="programVersionId" value="${version.id}">
                                        <div class="field"><label for="course-${version.id}">Course</label>
                                            <select id="course-${version.id}" name="courseId" required>
                                                <c:forEach var="course" items="${version.availableCourses}">
                                                    <option value="${course.id}"><c:out value="${course.code}"/> — <c:out value="${course.title}"/></option>
                                                </c:forEach>
                                            </select>
                                        </div>
                                        <div class="field"><label for="credits-${version.id}">Credits</label>
                                            <input id="credits-${version.id}" name="credits" type="number" min="1" required value="1"></div>
                                        <button class="btn" type="submit">Add course</button>
                                    </form>
                                </c:if>
                                <c:if test="${canWrite and not empty version.status}">
                                    <c:if test="${version.draft}">
                                        <form method="post" action="${ctx}/app/academic">
                                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                                            <input type="hidden" name="action" value="activateProgramVersion">
                                            <input type="hidden" name="programVersionId" value="${version.id}">
                                            <button class="btn" type="submit">Activate version</button>
                                        </form>
                                    </c:if>
                                </c:if>
                            </section>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </article>
        </c:forEach>
    </c:if>
</section>

<section class="panel" aria-labelledby="courses-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="courses-title">Courses</h2>
            <p class="panel-note"><c:out value="${page.courseCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.courses}">
            <c:set var="emptyState" value="${page.coursesEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Course catalogue">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Id</th>
                        <th scope="col">Code</th>
                        <th scope="col">Title</th>
                        <th scope="col">Status</th>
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
        <h3 class="form-section-title">Add a course</h3>
        <c:if test="${not empty page.courseErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.courseErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.courseErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createCourse">
            <div class="field">
                <label for="courseCode">Code <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="courseCode" name="code" type="text" required
                       value="<c:out value='${page.courseForm.code}'/>"
                       <c:if test="${not empty page.courseErrors.courseCode}">aria-invalid="true" aria-describedby="courseCode-error"</c:if>>
                <c:if test="${not empty page.courseErrors.courseCode}">
                    <p class="field-error" id="courseCode-error"><c:out value="${page.courseErrors.courseCode}"/></p>
                </c:if>
            </div>
            <div class="field grow">
                <label for="courseTitle">Title <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="courseTitle" name="title" type="text" required
                       value="<c:out value='${page.courseForm.title}'/>"
                       <c:if test="${not empty page.courseErrors.courseTitle}">aria-invalid="true" aria-describedby="courseTitle-error"</c:if>>
                <c:if test="${not empty page.courseErrors.courseTitle}">
                    <p class="field-error" id="courseTitle-error"><c:out value="${page.courseErrors.courseTitle}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Add course</button>
            </div>
        </form>
    </c:if>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
