<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="pending-requests-page" aria-labelledby="pending-requests-title">
    <div class="pending-requests-head">
        <a class="btn btn-ghost pending-requests-back" href="${ctx}/app/exam-sessions">
            <fmt:message key="sessionRequests.backToHub"/>
        </a>
        <p class="pending-requests-count" id="pending-requests-title"><c:out value="${page.pendingCountLabel}"/></p>
    </div>


    <c:set var="examFiltersAction" value="${ctx}/app/exam-sessions/requests"/>
    <%@ include file="/WEB-INF/views/components/exam-filters.jspf" %>
    <c:choose>
        <c:when test="${empty page.pendingRequests}">
            <p class="flash info pending-requests-empty" role="status"><fmt:message key="sessionRequests.pendingEmpty"/></p>
        </c:when>
        <c:otherwise>
            <ul class="pending-request-list">
                <c:forEach var="item" items="${page.pendingRequests}">
                    <li>
                        <article class="pending-request-card">
                            <header class="pending-request-card-head">
                                <div>
                                    <h3 class="pending-request-title"><a href="${ctx}/app/exam-sessions/detail?requestId=${item.id}" title="<c:out value='${item.assessment}'/>"><c:out value="${item.assessment}"/></a></h3>
                                    <p class="pending-request-course"><c:out value="${item.course}"/></p>
                                </div>
                                <c:set var="badge" value="${item.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </header>
                            <p class="pending-request-hierarchy"><c:out value="${item.hierarchy}"/></p>
                            <dl class="pending-request-meta">
                                <div>
                                    <dt><fmt:message key="sessionRequests.professor"/></dt>
                                    <dd><c:out value="${item.professor}"/></dd>
                                </div>
                                <div>
                                    <dt><fmt:message key="professor.column.schedule"/></dt>
                                    <dd><c:out value="${item.startsAt}"/><br><c:out value="${item.endsAt}"/></dd>
                                </div>
                                <div>
                                    <dt><fmt:message key="student.column.room"/></dt>
                                    <dd><c:out value="${item.room}"/></dd>
                                </div>
                            </dl>
                            <footer class="pending-request-card-actions">
                                <a class="btn" href="${ctx}/app/exam-sessions/detail?requestId=${item.id}">
                                    <fmt:message key="sessionRequests.open"/>
                                </a>
                            </footer>
                        </article>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
