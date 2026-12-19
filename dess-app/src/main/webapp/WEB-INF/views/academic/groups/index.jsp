<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" id="groups" aria-labelledby="groups-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="groups-title"><fmt:message key="academic.groupsPage"/></h2>
            <p class="panel-note"><c:out value="${page.groupCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.groups}">
            <c:set var="emptyState" value="${page.groupsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.groupsPage'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="academic.name"/></th>
                        <th scope="col"><fmt:message key="academic.owningUnit"/></th>
                        <th scope="col"><fmt:message key="academic.period"/></th>
                        <th scope="col"><fmt:message key="academic.status"/></th>
                        <th scope="col"><fmt:message key="academic.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="group" items="${page.groups}">
                        <tr>
                            <td class="cell-wrap" data-label="<fmt:message key='academic.name'/>">
                                <div class="group-tree-name group-tree-depth-${group.indent}">
                                    <c:out value="${group.name}"/>
                                    <c:if test="${not empty group.treeNote}">
                                        <span class="group-tree-note"><c:out value="${group.treeNote}"/></span>
                                    </c:if>
                                </div>
                            </td>
                            <td data-label="<fmt:message key='academic.owningUnit'/>"><c:out value="${group.owningUnitLabel}"/></td>
                            <td data-label="<fmt:message key='academic.period'/>"><c:out value="${group.periodLabel}"/></td>
                            <td data-label="<fmt:message key='academic.status'/>">
                                <c:choose>
                                    <c:when test="${group.active}">
                                        <span class="badge ok"><fmt:message key="badge.active"/></span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge off"><fmt:message key="badge.inactive"/></span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td data-label="<fmt:message key='academic.actions'/>">
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/academic/groups?action=offers&groupId=<c:out value='${group.id}'/>&periodId=<c:out value='${group.academicPeriodId}'/>"><fmt:message key="academic.groupOffers"/></a>
                                <a class="btn btn-ghost btn-sm" href="${ctx}/app/academic/groups?action=members&groupId=<c:out value='${group.id}'/>&periodId=<c:out value='${group.academicPeriodId}'/>"><fmt:message key="academic.members"/></a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${page.canWrite}">
        <h3 class="form-section-title"><fmt:message key="academic.addGroupTitle"/></h3>
        <c:if test="${not empty page.groupErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.groupErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.groupErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/academic/groups" class="form-row" autocomplete="off" data-soft data-soft-anchor="#groups">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createGroup">
            <div class="field grow">
                <label for="groupName"><fmt:message key="academic.name"/> *</label>
                <input id="groupName" name="name" type="text" required maxlength="200" value="<c:out value='${page.groupForm.name}'/>"
                       <c:if test="${not empty page.groupErrors.groupName}">aria-invalid="true" aria-describedby="groupName-error"</c:if>>
                <c:if test="${not empty page.groupErrors.groupName}">
                    <p class="field-error" id="groupName-error"><c:out value="${page.groupErrors.groupName}"/></p>
                </c:if>
            </div>
            <div class="field grow">
                <label for="parentId"><fmt:message key="academic.parentGroup"/></label>
                <select id="parentId" name="parentId" aria-describedby="parentId-hint<c:if test='${not empty page.groupErrors.parentId}'> parentId-error</c:if>"
                        <c:if test="${not empty page.groupErrors.parentId}">aria-invalid="true"</c:if>>
                    <c:forEach var="option" items="${page.parentGroups}">
                        <option value="<c:out value='${option.value}'/>" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <p class="hint" id="parentId-hint"><fmt:message key="academic.parentGroupHint"/></p>
                <c:if test="${not empty page.groupErrors.parentId}">
                    <p class="field-error" id="parentId-error"><c:out value="${page.groupErrors.parentId}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="owningUnitId"><fmt:message key="academic.owningUnit"/> *</label>
                <select id="owningUnitId" name="owningUnitId" required aria-describedby="owningUnitId-hint<c:if test='${not empty page.groupErrors.owningUnitId}'> owningUnitId-error</c:if>"
                        <c:if test="${not empty page.groupErrors.owningUnitId}">aria-invalid="true"</c:if>>
                    <c:forEach var="option" items="${page.owningUnits}">
                        <option value="<c:out value='${option.value}'/>" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <p class="hint" id="owningUnitId-hint"><fmt:message key="academic.owningUnitHint"/></p>
                <c:if test="${not empty page.groupErrors.owningUnitId}">
                    <p class="field-error" id="owningUnitId-error"><c:out value="${page.groupErrors.owningUnitId}"/></p>
                </c:if>
            </div>
            <div class="field">
                <label for="periodId"><fmt:message key="academic.period"/> *</label>
                <select id="periodId" name="periodId" required
                        <c:if test="${not empty page.groupErrors.periodId}">aria-invalid="true" aria-describedby="periodId-error"</c:if>>
                    <c:forEach var="option" items="${page.periods}">
                        <option value="<c:out value='${option.value}'/>" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty page.groupErrors.periodId}">
                    <p class="field-error" id="periodId-error"><c:out value="${page.groupErrors.periodId}"/></p>
                </c:if>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="academic.addGroupAction"/></button>
            </div>
        </form>
    </c:if>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
