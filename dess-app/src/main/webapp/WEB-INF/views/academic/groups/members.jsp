<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="members-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="members-title"><fmt:message key="academic.groupMembers"/></h2>
            <p class="panel-note"><c:out value="${page.memberCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.members}">
            <c:set var="emptyState" value="${page.membersEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.groupMembers'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="academic.student"/></th>
                        <th scope="col"><fmt:message key="academic.enrolledAtUtc"/></th>
                        <th scope="col"><fmt:message key="academic.leftAtUtc"/></th>
                        <th scope="col"><fmt:message key="academic.status"/></th>
                        <th scope="col"><fmt:message key="academic.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="member" items="${page.members}">
                        <tr>
                            <td class="cell-wrap" data-label="<fmt:message key='academic.student'/>"><c:out value="${member.studentLabel}"/></td>
                            <td class="mono" data-label="<fmt:message key='academic.enrolledAtUtc'/>"><c:out value="${member.enrolledAtLabel}"/></td>
                            <td class="mono" data-label="<fmt:message key='academic.leftAtUtc'/>"><c:out value="${member.leftAtLabel}"/></td>
                            <td data-label="<fmt:message key='academic.status'/>">
                                <c:choose>
                                    <c:when test="${member.current}">
                                        <span class="badge ok"><fmt:message key="badge.active"/></span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge off"><fmt:message key="badge.inactive"/></span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td data-label="<fmt:message key='academic.actions'/>">
                                <c:if test="${page.canWrite and member.current}">
                                    <form method="post" action="${ctx}/app/academic/groups" class="inline" autocomplete="off" data-soft>
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="leave">
                                        <input type="hidden" name="enrollmentId" value="<c:out value='${member.enrollmentId}'/>">
                                        <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
                                        <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
                                        <button class="btn btn-danger btn-sm" type="submit"><fmt:message key="academic.leaveGroup"/></button>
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
        <h3 class="form-section-title"><fmt:message key="academic.enrollStudentTitle"/></h3>
        <c:if test="${not empty page.enrollErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.enrollErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.enrollErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/groups" class="form-row" autocomplete="off" data-soft data-soft-anchor="#members">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="enroll">
            <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
            <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
            <div class="field grow">
                <label for="studentId"><fmt:message key="academic.student"/> *</label>
                <select id="studentId" name="studentId" required
                        <c:if test="${not empty page.enrollErrors.studentId}">aria-invalid="true" aria-describedby="studentId-error"</c:if>>
                    <c:forEach var="option" items="${page.students}">
                        <option value="<c:out value='${option.value}'/>" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty page.enrollErrors.studentId}">
                    <p class="field-error" id="studentId-error"><c:out value="${page.enrollErrors.studentId}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="academic.enrollStudentAction"/></button>
            </div>
        </form>
    </c:if>

    <p class="hint"><a href="${ctx}/app/academic/groups"><fmt:message key="academic.backToGroups"/></a></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
