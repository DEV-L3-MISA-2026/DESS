<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title"><fmt:message key="examSessions.listTitle"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/> - <fmt:message key="examSessions.localTimeNote"/></p>
        </div>
        <c:if test="${canWrite}">
            <a class="btn" href="${ctx}/app/exam-sessions/schedule"><fmt:message key="examSessions.planSession"/></a>
        </c:if>
    </div>


    <form method="get" action="${ctx}/app/exam-sessions/sessions" class="compact-filters" role="search" data-auto-filter>
        <div class="field field-search">
            <label for="sessionSearch"><fmt:message key="examSessions.searchHuman"/></label>
            <input id="sessionSearch" name="q" type="search" value="<c:out value='${page.query}'/>"
                   placeholder="<fmt:message key='examSessions.searchPlaceholder'/>">
        </div>
        <div class="field">
            <label for="sessionStatus"><fmt:message key="examSessions.status"/></label>
            <select id="sessionStatus" name="status">
                <option value="active" ${page.status eq 'active' ? 'selected' : ''}><fmt:message key="examSessions.activeSessions"/></option>
                <option value="cancelled" ${page.status eq 'cancelled' ? 'selected' : ''}><fmt:message key="examSessions.cancelledSessions"/></option>
                <option value="all" ${page.status eq 'all' ? 'selected' : ''}><fmt:message key="examSessions.allStatuses"/></option>
            </select>
        </div>
        <div class="field">
            <label for="sessionPeriod"><fmt:message key="examSessions.period"/></label>
            <select id="sessionPeriod" name="period">
                <option value="all" ${page.period eq 'all' ? 'selected' : ''}><fmt:message key="examSessions.allPeriods"/></option>
                <option value="upcoming" ${page.period eq 'upcoming' ? 'selected' : ''}><fmt:message key="examSessions.upcoming"/></option>
                <option value="today" ${page.period eq 'today' ? 'selected' : ''}><fmt:message key="examSessions.today"/></option>
                <option value="week" ${page.period eq 'week' ? 'selected' : ''}><fmt:message key="examSessions.thisWeek"/></option>
                <option value="past" ${page.period eq 'past' ? 'selected' : ''}><fmt:message key="examSessions.past"/></option>
            </select>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="sessionRoom"/>
            <c:set var="searchName" value="roomId"/>
            <c:set var="searchScope" value="rooms"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="scheduling.rooms"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.roomId}"/>
            <c:set var="searchValueLabel" value="${page.roomLabel}"/>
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
        <div class="field field-search">
            <c:set var="searchId" value="sessionExam"/>
            <c:set var="searchName" value="assessmentId"/>
            <c:set var="searchScope" value="assessments"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="examSessions.exam"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.assessmentId}"/>
            <c:set var="searchValueLabel" value="${page.assessmentLabel}"/>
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
        <div class="field field-search">
            <c:set var="searchId" value="sessionCourse"/>
            <c:set var="searchName" value="course"/>
            <c:set var="searchScope" value="courses"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="filters.ecue"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterCourse}"/>
            <c:set var="searchValueLabel" value="${page.filterCourseLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>
        <div class="field">
            <label for="filterLevel"><fmt:message key="filters.level"/></label>
            <select id="filterLevel" name="level">
                <option value=""></option>
                <c:forEach var="level" items="${['L1','L2','L3','M1','M2','A1','A2','A3','A4','A5']}">
                    <option value="${level}" ${page.filterLevel == level ? 'selected' : ''}>${level}</option>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <label for="filterSemester"><c:out value="${page.periodLabel}"/></label>
            <select id="filterSemester" name="semester">
                <option value=""></option>
                <c:forEach var="semester" begin="1" end="12">
                    <option value="${semester}" ${page.filterSemester == semester ? 'selected' : ''}>${semester}</option>
                </c:forEach>
            </select>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="filterTeachingUnit"/>
            <c:set var="searchName" value="teachingUnit"/>
            <c:set var="searchScope" value="teaching-units"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="filters.teachingUnit"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterTeachingUnit}"/>
            <c:set var="searchValueLabel" value="${page.filterTeachingUnitLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="filterUnit"/>
            <c:set var="searchName" value="unit"/>
            <c:set var="searchScope" value="units"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="filters.hierarchy"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterUnit}"/>
            <c:set var="searchValueLabel" value="${page.filterUnitLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>
        <div class="form-actions">
            <button class="btn" type="submit"><fmt:message key="examSessions.filter"/></button>
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions"><fmt:message key="common.clear"/></a>
        </div>
    </form>
    <p class="hint"><fmt:message key="examSessions.searchHumanHint"/></p>

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <%-- Consult, filter, open only. Candidats, plan de salle,
                 résultats et annulation se font dans le détail. --%>
            <ul class="session-card-list">
                <c:forEach var="session" items="${page.sessions}">
                    <li class="session-card">
                        <div class="session-card-head">
                            <h3 class="session-card-title">
                                <a href="${ctx}/app/exam-sessions/detail?sessionId=${session.id}"
                                   title="<c:out value='${session.assessment}'/>"
                                   aria-label="<fmt:message key='examSessions.openSession'/> : <c:out value='${session.assessment}'/>">
                                    <c:out value="${session.assessment}"/>
                                </a>
                            </h3>
                            <c:set var="badge" value="${session.booking}"/>
                            <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                        </div>
                        <div class="session-card-meta">
                            <c:if test="${not empty session.course}">
                                <span><c:out value="${session.course}"/></span>
                            </c:if>
                            <c:if test="${not empty session.hierarchy}">
                                <span class="session-card-hierarchy"><c:out value="${session.hierarchy}"/></span>
                            </c:if>
                            <span class="mono"><c:out value="${session.startsAt}"/> - <c:out value="${session.endsAt}"/></span>
                            <span><c:out value="${session.room}"/></span>
                            <span><fmt:message key="examSessions.candidates"/> : <c:out value="${session.candidateCount}"/></span>
                            <c:if test="${not empty session.invigilators}">
                                <span><fmt:message key="examSessions.invigilators"/> : <c:out value="${session.invigilators}"/></span>
                            </c:if>
                            <c:if test="${session.cancelled}">
                                <span><c:out value="${session.cancelledLabel}"/></span>
                            </c:if>
                        </div>
                    </li>
                </c:forEach>
            </ul>
            <nav class="pagination" aria-label="<fmt:message key='examSessions.listTitle'/>">
                <c:if test="${page.hasPreviousPage}">
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions?q=${page.query}&amp;status=${page.status}&amp;period=${page.period}&amp;roomId=${page.roomId}&amp;assessmentId=${page.assessmentId}&amp;page=${page.pageNumber - 1}"><fmt:message key="examSessions.previousPage"/></a>
                </c:if>
                <span><fmt:message key="examSessions.pageOf"><fmt:param value="${page.pageNumber}"/><fmt:param value="${page.pageCount}"/></fmt:message></span>
                <c:if test="${page.hasNextPage}">
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions?q=${page.query}&amp;status=${page.status}&amp;period=${page.period}&amp;roomId=${page.roomId}&amp;assessmentId=${page.assessmentId}&amp;page=${page.pageNumber + 1}"><fmt:message key="examSessions.nextPage"/></a>
                </c:if>
            </nav>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
