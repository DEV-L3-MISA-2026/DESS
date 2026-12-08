<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="detail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="detail-title">Offering detail</h2>
            <p class="panel-note">
                <strong><c:out value="${page.courseCode}"/></strong> - <c:out value="${page.courseTitle}"/>
                · Period <c:out value="${page.academicPeriodId}"/>
                · <c:out value="${page.groupCountLabel}"/>
                · <c:out value="${page.teacherCountLabel}"/>
                · <c:out value="${page.sessionCountLabel}"/>
            </p>
        </div>
    </div>

    <c:if test="${page.canWrite}">
        <h3 class="form-section-title">Assign a group</h3>
        <c:if test="${not empty page.groupErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.groupErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.groupErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/offerings" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="assignGroup">
            <input type="hidden" name="offeringId" value="<c:out value='${page.offeringId}'/>">
            <div class="field">
                <label for="groupId">Group id <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="groupId" name="groupId" type="text" required
                       value="<c:out value='${page.groupForm.groupId}'/>"
                       <c:if test="${not empty page.groupErrors.groupId}">aria-invalid="true" aria-describedby="groupId-error"</c:if>>
                <c:if test="${not empty page.groupErrors.groupId}">
                    <p class="field-error" id="groupId-error"><c:out value="${page.groupErrors.groupId}"/></p>
                </c:if>
                <p class="hint">UUID of a student group from the same period.</p>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Assign group</button>
            </div>
        </form>
    </c:if>

    <c:choose>
        <c:when test="${empty page.groups}">
            <c:set var="emptyState" value="${page.groupsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Groups">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Group id</th>
                        <th scope="col">Code</th>
                        <th scope="col">Name</th>
                        <th scope="col">Owning unit</th>
                        <th scope="col">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="group" items="${page.groups}">
                        <tr>
                            <td class="mono"><c:out value="${group.groupId}"/></td>
                            <td><c:out value="${group.code}"/></td>
                            <td><c:out value="${group.name}"/></td>
                            <td><c:out value="${group.owningUnitId}"/></td>
                            <td>
                                <c:if test="${page.canWrite}">
                                    <form method="post" action="${ctx}/app/academic/offerings" class="inline">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="removeGroup">
                                        <input type="hidden" name="offeringId" value="<c:out value='${page.offeringId}'/>">
                                        <input type="hidden" name="groupId" value="<c:out value='${group.groupId}'/>">
                                        <button class="btn btn-sm btn-danger" type="submit"
                                                onclick="return confirm('Remove this group from the offering?')">
                                            Remove
                                        </button>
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
        <h3 class="form-section-title">Assign a teacher</h3>
        <c:if test="${not empty page.teacherErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.teacherErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.teacherErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/offerings" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="assignTeacher">
            <input type="hidden" name="offeringId" value="<c:out value='${page.offeringId}'/>">
            <div class="field">
                <label for="teacherPersonId">Teacher id <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="teacherPersonId" name="teacherPersonId" type="number" required
                       value="<c:out value='${page.teacherForm.teacherPersonId}'/>"
                       <c:if test="${not empty page.teacherErrors.teacherPersonId}">aria-invalid="true" aria-describedby="teacherPersonId-error"</c:if>>
                <c:if test="${not empty page.teacherErrors.teacherPersonId}">
                    <p class="field-error" id="teacherPersonId-error"><c:out value="${page.teacherErrors.teacherPersonId}"/></p>
                </c:if>
                <p class="hint">Numeric Person id of a professor.</p>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Assign teacher</button>
            </div>
        </form>
    </c:if>

    <c:choose>
        <c:when test="${empty page.teachers}">
            <c:set var="emptyState" value="${page.teachersEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Teachers">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Teacher id</th>
                        <th scope="col">Name</th>
                        <th scope="col">Email</th>
                        <th scope="col">Rank</th>
                        <th scope="col">Assigned at</th>
                        <th scope="col">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="teacher" items="${page.teachers}">
                        <tr>
                            <td class="mono"><c:out value="${teacher.teacherPersonId}"/></td>
                            <td><c:out value="${teacher.name}"/></td>
                            <td><c:out value="${teacher.email}"/></td>
                            <td><c:out value="${teacher.academicRank}"/></td>
                            <td class="mono"><c:out value="${teacher.assignedAt}"/></td>
                            <td>
                                <c:if test="${page.canWrite}">
                                    <form method="post" action="${ctx}/app/academic/offerings" class="inline">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="removeTeacher">
                                        <input type="hidden" name="offeringId" value="<c:out value='${page.offeringId}'/>">
                                        <input type="hidden" name="teacherPersonId" value="<c:out value='${teacher.teacherPersonId}'/>">
                                        <button class="btn btn-sm btn-danger" type="submit"
                                                onclick="return confirm('Remove this teacher from the offering?')">
                                            Remove
                                        </button>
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

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Teaching sessions">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Session id</th>
                        <th scope="col">Starts (UTC)</th>
                        <th scope="col">Ends (UTC)</th>
                        <th scope="col">Room</th>
                        <th scope="col">Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td class="mono"><c:out value="${session.id}"/></td>
                            <td class="mono"><c:out value="${session.startsAt}"/></td>
                            <td class="mono"><c:out value="${session.endsAt}"/></td>
                            <td><c:out value="${session.roomLabel}"/></td>
                            <td>
                                <c:set var="badge" value="${session.cancelled ? 'CANCELLED' : 'ACTIVE'}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <p class="hint"><a href="${ctx}/app/academic/offerings">Back to offerings</a></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
