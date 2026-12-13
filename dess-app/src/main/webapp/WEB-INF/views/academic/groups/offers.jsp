<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<section class="panel" aria-labelledby="group-selection-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="group-selection-title"><fmt:message key="academic.chooseGroupTitle"/></h2>
            <p class="panel-note"><fmt:message key="academic.chooseGroupNote"/></p>
        </div>
    </div>

    <form method="get" action="${ctx}/app/academic/groups" class="form-row" autocomplete="off">
        <input type="hidden" name="action" value="offers">
        <div class="field">
            <label for="periodId"><fmt:message key="academic.period"/></label>
            <select id="periodId" name="periodId">
                <c:forEach var="option" items="${page.periodOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="field grow">
            <label for="groupId"><fmt:message key="academic.group"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
            <select id="groupId" name="groupId" required>
                <c:forEach var="option" items="${page.groupOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit"><fmt:message key="academic.showGroup"/></button>
        </div>
    </form>
</section>

<c:choose>
    <c:when test="${not page.groupSelected}">
        <div class="flash info" role="status"><fmt:message key="academic.selectGroupFirst"/></div>
    </c:when>
    <c:otherwise>
        <section class="panel" aria-labelledby="group-summary-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="group-summary-title"><fmt:message key="academic.programTitle"/> · <c:out value="${page.groupCode}"/> · <c:out value="${page.groupName}"/></h2>
                    <p class="panel-note"><fmt:message key="academic.programIdentity"/> <c:out value="${page.periodLabel}"/></p>
                </div>
            </div>
        </section>

        <section class="panel" id="offers" aria-labelledby="group-offers-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="group-offers-title"><fmt:message key="academic.programCourses"/></h2>
                    <p class="panel-note"><c:out value="${page.offeringCountLabel}"/></p>
                </div>
            </div>

            <c:choose>
                <c:when test="${empty page.offerings}">
                    <c:set var="emptyState" value="${page.offeringsEmpty}"/>
                    <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.groupOffers'/>">
                        <table>
                            <thead>
                            <tr>
                                <th scope="col"><fmt:message key="academic.course"/></th>
                                <th scope="col"><fmt:message key="academic.teachers"/></th>
                                <th scope="col"><fmt:message key="academic.sessions"/></th>
                                <th scope="col"><fmt:message key="academic.actions"/></th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="offering" items="${page.offerings}">
                                <tr>
                                    <td>
                                        <strong class="mono"><c:out value="${offering.courseCode}"/></strong>
                                        <span class="hint"><c:out value="${offering.courseTitle}"/></span>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${empty offering.teachers}">
                                                <span class="hint"><fmt:message key="academic.noTeacher"/></span>
                                            </c:when>
                                            <c:otherwise>
                                                <ul class="plain-list">
                                                    <c:forEach var="teacher" items="${offering.teachers}">
                                                        <li>
                                                            <c:out value="${teacher.label}"/>
                                                            <c:if test="${page.canWrite}">
                                                                <form method="post" action="${ctx}/app/academic/groups" class="inline" autocomplete="off" data-soft data-soft-anchor="#offers">
                                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                                    <input type="hidden" name="action" value="removeTeacher">
                                                                    <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
                                                                    <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
                                                                    <input type="hidden" name="offeringId" value="<c:out value='${offering.id}'/>">
                                                                    <input type="hidden" name="teacherId" value="<c:out value='${teacher.teacherId}'/>">
                                                                    <button class="btn btn-ghost btn-sm" type="submit"><fmt:message key="academic.removeTeacher"/></button>
                                                                </form>
                                                            </c:if>
                                                        </li>
                                                    </c:forEach>
                                                </ul>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td><c:out value="${offering.sessionCount}"/></td>
                                    <td>
                                        <a class="btn btn-ghost btn-sm" href="${ctx}/app/academic/offerings?action=detail&offeringId=<c:out value='${offering.id}'/>"><fmt:message key="academic.viewOffering"/></a>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>

            <c:if test="${page.canWrite}">
                <h3 class="form-section-title"><fmt:message key="academic.addCourseTeacherTitle"/></h3>
                <p class="hint"><fmt:message key="academic.addCourseTeacherHelp"/></p>
                <c:if test="${not empty page.offeringErrors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.offeringErrors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.offeringErrors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
                <c:choose>
                    <c:when test="${empty page.courseOptions or empty page.teacherOptions}">
                        <p class="hint"><fmt:message key="academic.addCourseNeedsData"/></p>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${ctx}/app/academic/groups" class="form-row" autocomplete="off" data-soft data-soft-anchor="#offers">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="createOffering">
                            <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
                            <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
                            <div class="field grow">
                                <label for="courseId"><fmt:message key="academic.course"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <select id="courseId" name="courseId" required
                                        <c:if test="${not empty page.offeringErrors.courseId}">aria-invalid="true" aria-describedby="courseId-error"</c:if>>
                                    <c:forEach var="option" items="${page.courseOptions}">
                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                                <c:if test="${not empty page.offeringErrors.courseId}">
                                    <p class="field-error" id="courseId-error"><c:out value="${page.offeringErrors.courseId}"/></p>
                                </c:if>
                            </div>
                            <div class="field grow">
                                <label for="newTeacherId"><fmt:message key="academic.teacher"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <select id="newTeacherId" name="teacherId" required
                                        <c:if test="${not empty page.offeringErrors.teacherId}">aria-invalid="true" aria-describedby="newTeacherId-error"</c:if>>
                                    <c:forEach var="option" items="${page.teacherOptions}">
                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                                <c:if test="${not empty page.offeringErrors.teacherId}">
                                    <p class="field-error" id="newTeacherId-error"><c:out value="${page.offeringErrors.teacherId}"/></p>
                                </c:if>
                            </div>
                            <div class="form-actions compact">
                                <button class="btn" type="submit"><fmt:message key="academic.addCourseTeacherAction"/></button>
                            </div>
                        </form>
                    </c:otherwise>
                </c:choose>

                <h3 class="form-section-title"><fmt:message key="academic.assignTeacherTitle"/></h3>
                <c:if test="${not empty page.assignmentErrors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.assignmentErrors.form}"/></div>
                </c:if>
                <c:set var="validationErrors" value="${page.assignmentErrors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
                <c:choose>
                    <c:when test="${empty page.offerings or empty page.teacherOptions}">
                        <p class="hint"><fmt:message key="academic.assignTeacherNeedsData"/></p>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${ctx}/app/academic/groups" class="form-row" autocomplete="off" data-soft data-soft-anchor="#offers">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="assignTeacher">
                            <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
                            <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
                            <div class="field grow">
                                <label for="offeringId"><fmt:message key="academic.offering"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <select id="offeringId" name="offeringId" required>
                                    <c:forEach var="option" items="${page.offeringOptions}">
                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="field grow">
                                <label for="teacherId"><fmt:message key="academic.teacher"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                                <select id="teacherId" name="teacherId" required>
                                    <c:forEach var="option" items="${page.teacherOptions}">
                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="form-actions compact">
                                <button class="btn" type="submit"><fmt:message key="academic.assignTeacherAction"/></button>
                            </div>
                        </form>
                    </c:otherwise>
                </c:choose>
            </c:if>
        </section>
    </c:otherwise>
</c:choose>

<p class="hint"><a href="${ctx}/app/academic/groups"><fmt:message key="academic.backToGroups"/></a></p>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
