<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="members-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="members-title">Group members</h2>
            <p class="panel-note"><c:out value="${page.memberCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.members}">
            <c:set var="emptyState" value="${page.membersEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Group members">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Student id</th>
                        <th scope="col">Enrolled at (UTC)</th>
                        <th scope="col">Left at (UTC)</th>
                        <th scope="col">Status</th>
                        <th scope="col">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="member" items="${page.members}">
                        <tr>
                            <td class="mono"><c:out value="${member.studentId}"/></td>
                            <td class="mono"><c:out value="${member.enrolledAt}"/></td>
                            <td class="mono"><c:out value="${member.leftAtLabel}"/></td>
                            <td>
                                <c:set var="badge" value="${member.current ? 'ACTIVE' : 'INACTIVE'}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td>
                                <c:if test="${page.canWrite and member.current}">
                                    <form method="post" action="${ctx}/app/academic/groups" style="display:inline">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="leave">
                                        <input type="hidden" name="enrollmentId" value="<c:out value='${member.enrollmentId}'/>">
                                        <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
                                        <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
                                        <button class="btn btn-danger btn-sm" type="submit">Leave</button>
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
        <h3 class="form-section-title">Enroll a student</h3>
        <c:if test="${not empty page.enrollErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.enrollErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.enrollErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/groups" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="enroll">
            <input type="hidden" name="groupId" value="<c:out value='${page.groupId}'/>">
            <input type="hidden" name="periodId" value="<c:out value='${page.periodId}'/>">
            <div class="field">
                <label for="studentId">Student id <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="studentId" name="studentId" type="number" required
                       value="<c:out value='${page.enrollForm.studentId}'/>"
                       <c:if test="${not empty page.enrollErrors.studentId}">aria-invalid="true" aria-describedby="studentId-error"</c:if>>
                <c:if test="${not empty page.enrollErrors.studentId}">
                    <p class="field-error" id="studentId-error"><c:out value="${page.enrollErrors.studentId}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Enroll</button>
            </div>
        </form>
    </c:if>

    <p class="hint">
        <a href="${ctx}/app/academic/groups">Back to groups</a>
    </p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
