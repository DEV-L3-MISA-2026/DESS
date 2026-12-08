<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="examinations.chooseDay" var="chooseDayLabel"/>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title"><fmt:message key="examinations.sessionsOn"/> <c:out value="${page.dayLabel}"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <form method="get" action="${ctx}/app/examinations" class="row" role="search" aria-label="${chooseDayLabel}">
        <div class="form-actions compact">
            <a class="btn btn-ghost" href="${ctx}/app/examinations?day=<c:out value='${page.previousDayValue}'/>"><fmt:message key="examinations.previousDay"/></a>
        </div>
        <div class="field grow">
            <label for="day"><fmt:message key="examinations.dayUtc"/></label>
            <input id="day" name="day" type="date" required
                   value="<c:out value='${page.dayValue}'/>">
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit"><fmt:message key="examinations.showDay"/></button>
            <a class="btn btn-ghost" href="${ctx}/app/examinations?day=<c:out value='${page.nextDayValue}'/>"><fmt:message key="examinations.nextDay"/></a>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty page.groups}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="stack">
                <c:forEach var="group" items="${page.groups}">
                    <div>
                        <h3 class="form-section-title"><c:out value="${group.room}"/></h3>
                        <ul>
                            <c:forEach var="session" items="${group.sessions}">
                                <li>
                                    <span class="mono"><c:out value="${session.startsAt}"/> - <c:out value="${session.endsAt}"/></span>
                                    &middot; <c:out value="${session.candidateLabel}"/>
                                    &middot; <c:out value="${session.invigilatorLabel}"/>
                                </li>
                            </c:forEach>
                        </ul>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
