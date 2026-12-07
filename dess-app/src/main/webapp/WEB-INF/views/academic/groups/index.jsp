<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="groups-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="groups-title">Student groups</h2>
            <p class="panel-note"><c:out value="${page.groupCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.groups}">
            <c:set var="emptyState" value="${page.groupsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Student groups">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Code</th>
                        <th scope="col">Name</th>
                        <th scope="col">Owning unit</th>
                        <th scope="col">Period</th>
                        <th scope="col">Status</th>
                        <th scope="col">Members</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="group" items="${page.groups}">
                        <tr>
                            <td class="mono"><c:out value="${group.code}"/></td>
                            <td><c:out value="${group.name}"/></td>
                            <td><c:out value="${group.owningUnitId}"/></td>
                            <td><c:out value="${group.academicPeriodId}"/></td>
                            <td>
                                <c:set var="badge" value="${group.active ? 'ACTIVE' : 'INACTIVE'}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/academic/groups?action=members&groupId=<c:out value='${group.id}'/>&periodId=<c:out value='${group.academicPeriodId}'/>">View members</a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${page.canWrite}">
        <h3 class="form-section-title">Add a group</h3>
        <c:if test="${not empty page.groupErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.groupErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.groupErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/groups" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createGroup">
            <div class="field">
                <label for="groupCode">Code <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="groupCode" name="code" type="text" required
                       value="<c:out value='${page.groupForm.code}'/>"
                       <c:if test="${not empty page.groupErrors.groupCode}">aria-invalid="true" aria-describedby="groupCode-error"</c:if>>
                <c:if test="${not empty page.groupErrors.groupCode}">
                    <p class="field-error" id="groupCode-error"><c:out value="${page.groupErrors.groupCode}"/></p>
                </c:if>
            </div>
            <div class="field grow">
                <label for="groupName">Name <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="groupName" name="name" type="text" required
                       value="<c:out value='${page.groupForm.name}'/>"
                       <c:if test="${not empty page.groupErrors.groupName}">aria-invalid="true" aria-describedby="groupName-error"</c:if>>
                <c:if test="${not empty page.groupErrors.groupName}">
                    <p class="field-error" id="groupName-error"><c:out value="${page.groupErrors.groupName}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="owningUnitId">Owning unit id <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="owningUnitId" name="owningUnitId" type="text" required
                       value="<c:out value='${page.groupForm.owningUnitId}'/>"
                       <c:if test="${not empty page.groupErrors.owningUnitId}">aria-invalid="true" aria-describedby="owningUnitId-error"</c:if>>
                <c:if test="${not empty page.groupErrors.owningUnitId}">
                    <p class="field-error" id="owningUnitId-error"><c:out value="${page.groupErrors.owningUnitId}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="periodId">Period id <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                <input id="periodId" name="periodId" type="number" required
                       value="<c:out value='${page.groupForm.periodId}'/>"
                       <c:if test="${not empty page.groupErrors.periodId}">aria-invalid="true" aria-describedby="periodId-error"</c:if>>
                <c:if test="${not empty page.groupErrors.periodId}">
                    <p class="field-error" id="periodId-error"><c:out value="${page.groupErrors.periodId}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Add group</button>
            </div>
        </form>
    </c:if>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
