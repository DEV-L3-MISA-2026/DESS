<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="nav.examinations" var="examHubLabel"/>

<section class="panel exam-hub" aria-labelledby="exam-hub-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="exam-hub-title"><fmt:message key="nav.examinations"/></h2>
        </div>
    </div>
    <c:set var="contextSelector" value="true"/>
    <c:remove var="contextSelector"/>
    <nav aria-label="${examHubLabel}">
        <div class="menu-grid">
            <c:if test="${canWrite}">
                <a class="menu-card" href="${ctx}/app/assessments">
                    <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none"
                         stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                         stroke-linejoin="round" aria-hidden="true">
                        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                        <path d="M14 2v6h6"/>
                        <path d="M12 11v6M9 14h6"/>
                    </svg>
                    <span class="menu-card-title"><fmt:message key="examSessions.cardCreateTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="examSessions.cardCreateNote"/></span>
                </a>
                <a class="menu-card" href="${ctx}/app/assessments/create">
                    <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none"
                         stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                         stroke-linejoin="round" aria-hidden="true">
                        <path d="M12 20h9"/>
                        <path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/>
                    </svg>
                    <span class="menu-card-title"><fmt:message key="examSessions.cardCreateExamTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="examSessions.cardCreateExamNote"/></span>
                </a>
                <a class="menu-card" href="${ctx}/app/exam-sessions/schedule">
                    <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none"
                         stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                         stroke-linejoin="round" aria-hidden="true">
                        <rect x="3" y="4" width="18" height="17" rx="2"/>
                        <path d="M8 2v4M16 2v4M3 9h18"/>
                        <path d="M12 13v6M9 16h6"/>
                    </svg>
                    <span class="menu-card-title"><fmt:message key="examSessions.cardScheduleExamTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="examSessions.cardScheduleNote"/></span>
                </a>
            </c:if>
            <a class="menu-card" href="${ctx}/app/exam-sessions/sessions">
                <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none"
                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                     stroke-linejoin="round" aria-hidden="true">
                    <path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>
                </svg>
                <span class="menu-card-title"><fmt:message key="examSessions.listTitle"/></span>
                <span class="menu-card-note"><fmt:message key="examSessions.toolSessionsNote"/></span>
            </a>
            <c:if test="${page.showRequests}">
                <a class="menu-card menu-card-pending" href="${ctx}/app/exam-sessions/requests">
                    <c:if test="${page.pendingCount > 0}">
                        <span class="menu-card-badge" aria-hidden="true"><c:out value="${page.pendingCount}"/></span>
                    </c:if>
                    <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none"
                         stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                         stroke-linejoin="round" aria-hidden="true">
                        <path d="M4 4h16v16H4z"/>
                        <path d="M8 9h8M8 13h5"/>
                        <circle cx="17" cy="17" r="3"/>
                        <path d="M17 15.5V17l1 1"/>
                    </svg>
                    <span class="menu-card-title"><fmt:message key="sessionRequests.pendingTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="sessionRequests.cardPendingNote"/></span>
                    <span class="visually-hidden"><c:out value="${page.pendingCountLabel}"/></span>
                </a>
            </c:if>
            <a class="menu-card" href="${ctx}/app/results">
                <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none"
                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                     stroke-linejoin="round" aria-hidden="true">
                    <path d="M3 3v18h18"/>
                    <path d="m7 14 4-4 4 4 5-6"/>
                </svg>
                <span class="menu-card-title"><fmt:message key="examSessions.cardResultsExamTitle"/></span>
                <span class="menu-card-note"><fmt:message key="examSessions.cardResultsNote"/></span>
            </a>
        </div>
    </nav>
</section>


<%@ include file="/WEB-INF/views/components/foot.jspf" %>
