<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="detail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="detail-title"><fmt:message key="academic.offeringDetail"/></h2>
            <p class="panel-note">
                <strong><c:out value="${page.courseCode}"/></strong> - <c:out value="${page.courseTitle}"/>
                · <fmt:message key="academic.period"/> <c:out value="${page.academicPeriodId}"/>
                · <c:out value="${page.sessionCountLabel}"/>
            </p>
            <p class="hint">
                <fmt:message key="academic.groupsLabel"/>:
                <c:forEach var="groupId" items="${page.groupIds}" varStatus="status">
                    <span class="mono"><c:out value="${groupId}"/></span><c:if test="${not status.last}">, </c:if>
                </c:forEach>
            </p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.teachingSessions'/>">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="academic.sessionId"/></th>
                        <th scope="col"><fmt:message key="academic.startsUtc"/></th>
                        <th scope="col"><fmt:message key="academic.endsUtc"/></th>
                        <th scope="col"><fmt:message key="academic.room"/></th>
                        <th scope="col"><fmt:message key="academic.status"/></th>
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
                                <c:choose>
                                    <c:when test="${session.cancelled}">
                                        <span class="badge off"><fmt:message key="badge.bookingCancelled"/></span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge ok"><fmt:message key="badge.bookingActive"/></span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <p class="hint"><a href="${ctx}/app/academic/groups?action=offers"><fmt:message key="academic.backToGroupPrograms"/></a></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
