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

    <c:if test="${page.canWrite and not empty page.enrollmentBlockedNote}">
        <div class="flash info" role="note"><c:out value="${page.enrollmentBlockedNote}"/></div>
    </c:if>
    <c:if test="${page.canWrite and empty page.enrollmentBlockedNote}">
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
            <c:set var="searchId" value="studentId"/>
            <c:set var="searchName" value="studentId"/>
            <c:set var="searchScope" value="students"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="academic.student"/></c:set>
            <c:set var="searchRequired" value="true"/>
            <c:set var="searchPlaceholder"><fmt:message key="academic.searchStudentPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.enrollForm.studentId}"/>
            <c:set var="searchValueLabel" value="${page.selectedStudentLabel}"/>
            <c:set var="searchError" value="${page.enrollErrors['studentId-input']}"/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <c:set var="searchClass" value="grow"/>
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
            <c:remove var="searchClass"/>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="academic.enrollStudentAction"/></button>
            </div>
        </form>
    </c:if>

    <p class="hint"><a href="${ctx}/app/academic/groups"><fmt:message key="academic.backToGroups"/></a></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
