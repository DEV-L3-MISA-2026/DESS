<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="candidates-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="candidates-title">Eligible students</h2>
            <p class="panel-note"><c:out value="${page.group.sessionLabel}"/></p>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.group.candidates}">
            <c:set var="emptyState" value="${page.candidatesEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Eligible students">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Student</th>
                        <th scope="col">Linked</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="candidate" items="${page.group.candidates}">
                        <tr>
                            <td><c:out value="${candidate.label}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${candidate.selected}">Yes</c:when>
                                    <c:otherwise>No</c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
            <p class="hint">Link students from
                <a href="${ctx}/app/exam-sessions/sessions">the management page</a>.</p>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
