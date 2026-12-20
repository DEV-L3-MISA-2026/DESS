<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="results.listLabel" var="resultsListLabel"/>
<fmt:message key="results.deliveryHistory" var="deliveryHistoryLabel"/>
<fmt:message key="results.assessment" var="colAssessment"/>
<fmt:message key="scheduling.starts" var="colStarts"/>
<fmt:message key="scheduling.ends" var="colEnds"/>
<fmt:message key="scheduling.rooms" var="colRoom"/>
<fmt:message key="examSessions.candidates" var="colCandidates"/>
<fmt:message key="results.results" var="colResults"/>
<fmt:message key="results.resultEntry" var="colEntry"/>
<fmt:message key="results.candidate" var="colCandidate"/>
<fmt:message key="results.status" var="colStatus"/>
<fmt:message key="results.attempted" var="colAttempted"/>
<fmt:message key="results.failureReason" var="colFailure"/>

<section class="panel" aria-labelledby="sessions-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="sessions-title"><fmt:message key="examSessions.listTitle"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        <c:if test="${not page.canEnterGrades}"><p class="panel-note"><fmt:message key="results.responsibleProfessorOnly"/></p></c:if>
        </div>
    </div>


    <c:set var="examFiltersAction" value="${ctx}/app/results"/>
    <%@ include file="/WEB-INF/views/components/exam-filters.jspf" %>
    <c:choose>
        <c:when test="${empty page.sessions}">
            <c:set var="emptyState" value="${page.sessionsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${resultsListLabel}">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="results.assessment"/></th>
                        <th scope="col"><fmt:message key="scheduling.starts"/></th>
                        <th scope="col"><fmt:message key="scheduling.ends"/></th>
                        <th scope="col"><fmt:message key="scheduling.rooms"/></th>
                        <th scope="col"><fmt:message key="examSessions.candidates"/></th>
                        <th scope="col"><fmt:message key="results.results"/></th>
                        <c:if test="${page.canEnterGrades}">
                            <th scope="col"><fmt:message key="results.resultEntry"/></th>
                        </c:if>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="session" items="${page.sessions}">
                        <tr>
                            <td class="cell-wrap" data-label="${colAssessment}"><c:out value="${session.assessment}"/></td>
                            <td class="mono" data-label="${colStarts}"><c:out value="${session.startsAt}"/></td>
                            <td class="mono" data-label="${colEnds}"><c:out value="${session.endsAt}"/></td>
                            <td data-label="${colRoom}"><c:out value="${session.room}"/></td>
                            <td data-label="${colCandidates}"><c:out value="${session.candidateCount}"/></td>
                            <td data-label="${colResults}">
                                <c:set var="badge" value="${session.result}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <c:if test="${page.canEnterGrades}">
                                <td data-label="${colEntry}">
                                    <c:choose>
                                        <c:when test="${session.enterable}">
                                            <a class="btn btn-ghost btn-sm"
                                               href="${ctx}/app/results/entry?sessionId=${session.sessionId}"><fmt:message key="results.enterResults"/></a>
                                        </c:when>
                                        <c:otherwise><fmt:message key="badge.bookingCancelled"/></c:otherwise>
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

<section class="panel" aria-labelledby="averages-link-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="averages-link-title"><fmt:message key="results.averagesTitle"/></h2>
            <p class="panel-note"><fmt:message key="results.averagesNote"/></p>
        </div>
        <a class="btn btn-ghost" href="${ctx}/app/results/averages"><fmt:message key="results.openAverages"/></a>
    </div>
</section>

<section class="panel" aria-labelledby="publications-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="publications-title"><fmt:message key="results.publicationsTitle"/></h2>
            <p class="panel-note"><fmt:message key="results.publicationsNote"/></p>
        </div>
    </div>

    <c:if test="${empty page.publications}">
        <p class="empty"><fmt:message key="results.noPublication"/></p>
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
                    <p class="empty"><fmt:message key="results.noDelivery"/></p>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" tabindex="0" role="region" aria-label="${deliveryHistoryLabel}">
                        <table class="table-stack">
                            <thead>
                            <tr>
                                <th scope="col"><fmt:message key="results.candidate"/></th>
                                <th scope="col"><fmt:message key="results.status"/></th>
                                <th scope="col"><fmt:message key="results.attempted"/></th>
                                <th scope="col"><fmt:message key="results.failureReason"/></th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="delivery" items="${publication.deliveries}">
                                <tr>
                                    <td class="cell-wrap" data-label="${colCandidate}"><c:out value="${delivery.studentName}"/></td>
                                    <td data-label="${colStatus}"><c:out value="${delivery.status}"/></td>
                                    <td class="mono" data-label="${colAttempted}"><c:out value="${delivery.attemptedAt}"/></td>
                                    <td class="cell-wrap" data-label="${colFailure}"><c:out value="${delivery.failureReason}"/></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
            <c:if test="${not publication.published and page.canWrite}">
                <button type="button" class="btn" data-publish-open
                        data-assessment-id="${publication.assessmentId}"
                        data-assessment="<c:out value='${publication.assessment}'/>"
                        data-result-count="${publication.resultCount}"
                        data-candidate-count="${publication.candidateCount}">
                    <fmt:message key="results.publish"/>
                </button>
            </c:if>
            <p><a class="btn btn-ghost" href="${ctx}/app/results?export=csv&amp;assessmentId=${publication.assessmentId}"><fmt:message key="results.exportCsv"/></a></p>
        </div>
    </c:forEach>
</section>

<dialog id="publish-dialog" aria-labelledby="publish-dialog-title">
    <div class="dialog-form">
        <div class="dialog-head"><div>
            <h2 id="publish-dialog-title"><fmt:message key="results.confirmPublishTitle"/></h2>
            <p id="publish-dialog-text"></p>
        </div></div>
        <div class="dialog-foot">
            <button type="button" class="btn btn-ghost" data-publish-close><fmt:message key="results.cancelPublish"/></button>
            <form method="post" action="${ctx}/app/results">
                <input type="hidden" name="csrfToken" value="${csrfToken}"/>
                <input type="hidden" name="action" value="publish"/>
                <input type="hidden" name="assessmentId" id="publish-assessment-id" value=""/>
                <button type="submit" class="btn" data-disable-on-submit><fmt:message key="results.confirmPublishAction"/></button>
            </form>
        </div>
    </div>
</dialog>
<script>
(function () {
    function wire() {
        var dialog = document.getElementById('publish-dialog');
        if (!dialog) return;
        var text = document.getElementById('publish-dialog-text');
        var idField = document.getElementById('publish-assessment-id');
        document.querySelectorAll('[data-publish-open]').forEach(function (button) {
            if (button.dataset.wired) return;
            button.dataset.wired = '1';
            button.addEventListener('click', function () {
                idField.value = button.getAttribute('data-assessment-id');
                text.textContent = '<fmt:message key="results.confirmPublishText"><fmt:param value="__EXAM__"/><fmt:param value="__RESULTS__"/><fmt:param value="__SENDS__"/></fmt:message>'
                    .replace('__EXAM__', button.getAttribute('data-assessment'))
                    .replace('__RESULTS__', button.getAttribute('data-result-count'))
                    .replace('__SENDS__', button.getAttribute('data-candidate-count'));
                dialog.showModal();
            });
        });
        dialog.querySelectorAll('[data-publish-close]').forEach(function (button) {
            if (button.dataset.wired) return;
            button.dataset.wired = '1';
            button.addEventListener('click', function () { dialog.close(); });
        });
        document.querySelectorAll('[data-disable-on-submit]').forEach(function (button) {
            if (button.dataset.wired) return;
            button.dataset.wired = '1';
            if (button.form) button.form.addEventListener('submit', function () { button.disabled = true; });
        });
    }
    wire();
    // Auto-filter swaps the main content without running this script again.
    document.addEventListener('dess:content', wire);
})();
</script>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
