<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>
<section class="panel" aria-labelledby="candidates-title">
    <div class="panel-head"><div>
        <h2 class="section-title" id="candidates-title"><fmt:message key="examSessions.eligibleCandidates"/></h2>
        <p class="panel-note"><c:out value="${page.group.sessionLabel}"/></p>
        <p class="panel-note"><c:out value="${page.countLabel}"/></p>
    </div></div>
    <c:choose>
        <c:when test="${empty page.group.candidates}">
            <c:set var="emptyState" value="${page.candidatesEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0">
                <table class="table-stack">
                    <thead><tr>
                        <th scope="col"><fmt:message key="results.candidate"/></th>
                        <th scope="col"><fmt:message key="examSessions.linked"/></th>
                    </tr></thead>
                    <tbody>
                    <c:forEach var="candidate" items="${page.group.candidates}">
                        <tr>
                            <td data-label="<fmt:message key='results.candidate'/>"><c:out value="${candidate.label}"/></td>
                            <td data-label="<fmt:message key='examSessions.linked'/>">
                                <c:choose><c:when test="${candidate.selected}"><fmt:message key="examSessions.linked"/></c:when>
                                <c:otherwise><fmt:message key="examSessions.notLinked"/></c:otherwise></c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
            <p class="hint"><a href="${ctx}/app/exam-sessions/detail?sessionId=${page.group.sessionId}#candidates"><fmt:message key="examSessions.updateCandidates"/></a></p>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
