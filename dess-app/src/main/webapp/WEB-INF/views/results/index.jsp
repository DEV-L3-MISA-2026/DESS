<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title">Exam sessions</h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Exam sessions and results">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Starts (UTC)</th>
                        <th scope="col">Ends (UTC)</th>
                        <th scope="col">Room</th>
                        <th scope="col">Candidates</th>
                        <th scope="col">Results</th>
                        <c:if test="${page.canWrite}">
                            <th scope="col">Result entry</th>
                        </c:if>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td class="mono"><c:out value="${session.startsAt}"/></td>
                            <td class="mono"><c:out value="${session.endsAt}"/></td>
                            <td><c:out value="${session.room}"/></td>
                            <td><c:out value="${session.candidateCount}"/></td>
                            <td>
                                <c:set var="badge" value="${session.result}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <c:if test="${page.canWrite}">
                                <td>
                                    <c:choose>
                                        <c:when test="${session.enterable}">
                                            <a class="btn btn-ghost btn-sm"
                                               href="${ctx}/app/results/entry?sessionId=${session.sessionId}">Enter results</a>
                                        </c:when>
                                        <c:otherwise>Cancelled</c:otherwise>
                                    </c:choose>
                                </td>
                            </c:if>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel" aria-labelledby="publications-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="publications-title">Assessment publications</h2>
            <p class="panel-note">Nothing is sent to candidates before a result set is published. A failed delivery stays listed so it can be retried.</p>
        </div>
    </div>

    <c:if test="${empty page.publications}">
        <p class="empty">No exam session yet, so no result set to publish.</p>
    </c:if>
    <c:forEach var="publication" items="${page.publications}">
        <div class="publication">
            <div class="publication-head">
                <span class="publication-title"><c:out value="${publication.assessment}"/></span>
                <c:set var="badge" value="${publication.publishedBadge}"/>
                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
            </div>
            <p class="panel-note"><c:out value="${publication.deliverySummary}"/></p>
            <c:choose>
                <c:when test="${empty publication.deliveries}">
                    <p class="empty">No delivery yet.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="Delivery history">
                        <table>
                            <thead>
                            <tr>
                                <th scope="col">Candidate</th>
                                <th scope="col">Status</th>
                                <th scope="col">Attempted</th>
                                <th scope="col">Failure reason</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="delivery" items="${publication.deliveries}">
                                <tr>
                                    <td><c:out value="${delivery.studentPersonId}"/></td>
                                    <td><c:out value="${delivery.status}"/></td>
                                    <td class="mono"><c:out value="${delivery.attemptedAt}"/></td>
                                    <td><c:out value="${delivery.failureReason}"/></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
            <c:if test="${not publication.published and page.canWrite}">
                <form method="post" action="${ctx}/app/results">
                    <input type="hidden" name="csrfToken" value="${csrfToken}"/>
                    <input type="hidden" name="action" value="publish"/>
                    <input type="hidden" name="assessmentId" value="${publication.assessmentId}"/>
                    <button type="submit" class="btn">Publish results</button>
                </form>
            </c:if>
        </div>
    </c:forEach>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
