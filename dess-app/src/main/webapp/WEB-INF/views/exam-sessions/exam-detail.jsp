<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="exam-detail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="exam-detail-title"><c:out value="${page.title}"/></h2>
            <p class="panel-note"><c:out value="${page.courseLabel}"/></p>
        </div>
        <div class="form-actions compact">
            <a class="btn btn-ghost" href="${ctx}/app/eligibility?assessment=${page.assessmentId}">
                <fmt:message key="assessments.eligibility"/>
            </a>
            <c:if test="${canWrite and page.active}">
                <a class="btn" href="${ctx}/app/exam-sessions/schedule?assessmentId=${page.assessmentId}&amp;step=2">
                    <fmt:message key="examSessions.planSession"/>
                </a>
            </c:if>
        </div>
    </div>


    <dl class="detail-grid">
        <div><dt><fmt:message key="examSessions.type"/></dt><dd><c:out value="${page.typeLabel}"/></dd></div>
        <div><dt><fmt:message key="examSessions.duration"/></dt><dd><c:out value="${page.durationLabel}"/></dd></div>
        <div><dt><fmt:message key="examSessions.maximumScore"/></dt><dd><c:out value="${page.maximumScoreLabel}"/></dd></div>
        <c:if test="${not empty page.groupLabel}">
            <div><dt><fmt:message key="assessments.classGroup"/></dt><dd><c:out value="${page.groupLabel}"/></dd></div>
        </c:if>
        <div><dt><fmt:message key="examSessions.status"/></dt>
            <dd><c:choose><c:when test="${page.active}"><fmt:message key="badge.active"/></c:when>
            <c:otherwise><fmt:message key="badge.inactive"/></c:otherwise></c:choose></dd></div>
    </dl>

    <c:if test="${canWrite}">
        <h3 class="section-title"><fmt:message key="assessments.editInDetail"/></h3>
        <form method="post" action="${ctx}/app/assessments" class="grid">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="updateAssessment">
            <input type="hidden" name="assessmentId" value="${page.assessmentId}">
            <input type="hidden" name="courseId" value="${page.courseId}">
            <input type="hidden" name="returnTo" value="exam">
            <div class="field">
                <label for="editTitle"><fmt:message key="assessments.titleColumn"/></label>
                <input id="editTitle" name="title" type="text" required maxlength="200"
                       value="<c:out value='${page.title}'/>">
            </div>
            <div class="field">
                <label for="editType"><fmt:message key="assessments.type"/></label>
                <select id="editType" name="type" required>
                    <c:forEach var="option" items="${page.typeOptions}">
                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="field">
            <c:set var="searchId" value="editStudentGroupId"/>
            <c:set var="searchName" value="studentGroupId"/>
            <c:set var="searchScope" value="groups"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="assessments.classGroup"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.studentGroupId}"/>
            <c:set var="searchValueLabel" value="${page.groupLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <c:set var="searchClass" value=""/>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
            <c:remove var="searchId"/><c:remove var="searchName"/>
            <c:remove var="searchScope"/><c:remove var="searchBase"/>
            <c:remove var="searchLabel"/><c:remove var="searchRequired"/>
            <c:remove var="searchPlaceholder"/><c:remove var="searchValue"/>
            <c:remove var="searchValueLabel"/><c:remove var="searchError"/>
            <c:remove var="searchHint"/><c:remove var="searchClearLabel"/>
            <c:remove var="searchClass"/>
            </div>
            <div class="field">
                <label for="editMaximumScore"><fmt:message key="assessments.maximumScore"/></label>
                <input id="editMaximumScore" name="maximumScore" type="number" required
                       min="0.01" max="9999.99" step="0.01"
                       value="<c:out value='${page.maximumScoreLabel}'/>">
            </div>
            <div class="field">
                <label for="editDurationMinutes"><fmt:message key="assessments.durationMinutes"/></label>
                <input id="editDurationMinutes" name="durationMinutes" type="number" required
                       min="1" step="1" value="<c:out value='${page.durationMinutes}'/>">
            </div>
            <div class="form-actions">
                <button class="btn" type="submit"><fmt:message key="assessments.saveChanges"/></button>
            </div>
        </form>
        <form method="post" action="${ctx}/app/assessments"
              onsubmit="return confirm('<fmt:message key="assessments.deactivateTitle"/>');">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="${page.active ? 'deactivateAssessment' : 'reactivateAssessment'}">
            <input type="hidden" name="assessmentId" value="${page.assessmentId}">
            <input type="hidden" name="returnTo" value="exam">
            <button class="btn ${page.active ? 'btn-danger' : ''}" type="submit">
                <c:choose>
                    <c:when test="${page.active}"><fmt:message key="assessments.deactivate"/></c:when>
                    <c:otherwise><fmt:message key="assessments.reactivateAction"/></c:otherwise>
                </c:choose>
            </button>
        </form>
    </c:if>
</section>

<section class="panel" aria-labelledby="exam-sessions-title">
    <h2 class="section-title" id="exam-sessions-title"><fmt:message key="examSessions.sessionsOfExam"/></h2>
    <p class="panel-note"><fmt:message key="examSessions.localTimeNote"/></p>
    <c:if test="${page.showRequests and not empty page.pendingRequests}">
        <h3 class="section-title"><fmt:message key="sessionRequests.pendingForExam"/></h3>
        <p class="panel-note"><c:out value="${page.pendingCountLabel}"/></p>
        <ul class="session-card-list">
            <c:forEach var="item" items="${page.pendingRequests}">
                <li class="session-card">
                    <div class="session-card-head">
                        <h4 class="session-card-title">
                            <a href="${ctx}/app/exam-sessions/detail?requestId=${item.id}"
                               title="<c:out value='${item.professor}'/>">
                                <c:out value="${item.professor}"/>
                            </a>
                        </h4>
                        <c:set var="badge" value="${item.status}"/>
                        <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                    </div>
                    <div class="session-card-meta">
                        <span title="<c:out value='${item.hierarchy}'/>"><c:out value="${item.hierarchy}"/></span>
                        <span class="mono"><c:out value="${item.startsAt}"/> - <c:out value="${item.endsAt}"/></span>
                        <span><c:out value="${item.room}"/></span>
                        <span><fmt:message key="examSessions.candidates"/> : <c:out value="${item.candidateCount}"/></span>
                    </div>
                </li>
            </c:forEach>
        </ul>
    </c:if>
    <c:choose>
        <c:when test="${empty page.sessions and empty page.pendingRequests}">
            <p class="hint"><fmt:message key="examSessions.noSessionsForExam"/></p>
            <c:if test="${canWrite and page.active}">
                <a class="btn" href="${ctx}/app/exam-sessions/schedule?assessmentId=${page.assessmentId}&amp;step=2">
                    <fmt:message key="examSessions.planFirstSession"/>
                </a>
            </c:if>
        </c:when>
        <c:when test="${not empty page.sessions}">
            <ul class="session-card-list">
                <c:forEach var="session" items="${page.sessions}">
                    <li class="session-card">
                        <div class="session-card-head">
                            <h4 class="session-card-title">
                                <a href="${ctx}/app/exam-sessions/detail?sessionId=${session.id}"
                                   title="<c:out value='${session.assessment}'/>">
                                    <c:out value="${session.startsAt}"/>
                                </a>
                            </h4>
                            <c:set var="badge" value="${session.booking}"/>
                            <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                        </div>
                        <div class="session-card-meta">
                            <span class="mono"><c:out value="${session.startsAt}"/> - <c:out value="${session.endsAt}"/></span>
                            <span><c:out value="${session.room}"/></span>
                            <span><fmt:message key="examSessions.candidates"/> : <c:out value="${session.candidateCount}"/></span>
                            <c:if test="${not empty session.invigilators}">
                                <span><fmt:message key="examSessions.invigilators"/> : <c:out value="${session.invigilators}"/></span>
                            </c:if>
                        </div>
                    </li>
                </c:forEach>
            </ul>
        </c:when>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
