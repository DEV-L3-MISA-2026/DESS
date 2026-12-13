<%@ page pageEncoding="UTF-8" %>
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
                · <c:out value="${page.sessionCountLabel}"/>
            </p>
            <p class="hint">
                Groups:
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

    <p class="hint"><a href="${ctx}/app/academic/groups?action=offers">Back to group programs</a></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
