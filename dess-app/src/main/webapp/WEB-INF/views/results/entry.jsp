<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="results.entry.tableLabel" var="entryTableLabel"/>
<fmt:message key="results.candidate" var="candidateLabel"/>
<fmt:message key="results.status" var="statusLabel"/>
<fmt:message key="results.entry.score" var="scoreLabel"/>
<fmt:message key="results.entry.outcome" var="outcomeLabel"/>

<section class="panel" aria-labelledby="session-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="session-title"><fmt:message key="results.entry.sessionTitle"/></h2>
            <p class="panel-note"><c:out value="${page.sessionLabel}"/></p>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>
</section>

<section class="panel" aria-labelledby="entry-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="entry-title"><fmt:message key="examSessions.candidates"/></h2>
            <p class="panel-note"><fmt:message key="results.entry.candidatesNote"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.rows}">
            <c:set var="emptyState" value="${page.rowsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <c:if test="${page.errorCount > 0}">
                <div class="flash error" role="alert">
                    <strong><c:out value="${page.errorSummary}"/></strong>
                    <p><fmt:message key="results.entry.savedRowsNote"/></p>
                </div>
            </c:if>

            <form method="post" action="${ctx}/app/results/entry" id="result-entry-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="sessionId" value="${page.sessionId}">

                <div class="table-wrap" tabindex="0" role="region" aria-label="${entryTableLabel}">
                    <table class="result-entry-table">
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="results.candidate"/></th>
                            <th scope="col"><fmt:message key="results.status"/></th>
                            <th scope="col"><fmt:message key="results.entry.scoreMax"><fmt:param value="${page.maximumScore}"/></fmt:message></th>
                            <th scope="col"><fmt:message key="results.entry.outcome"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="row" items="${page.rows}">
                            <tr id="row-${row.studentPersonId}"<c:if test="${row.invalid}"> class="row-invalid"</c:if>>
                                <td data-label="${candidateLabel}">
                                    <span class="identity">
                                        <strong><c:out value="${row.studentName}"/></strong>
                                        <c:if test="${not empty row.registrationNumber}">
                                            <span class="mono"><c:out value="${row.registrationNumber}"/></span>
                                        </c:if>
                                    </span>
                                </td>
                                <c:choose>
                                    <c:when test="${row.eligible}">
                                        <td data-label="${statusLabel}">
                                            <div class="field">
                                                <label class="visually-hidden"
                                                       for="status-${row.studentPersonId}"><fmt:message key="results.entry.statusFor"/> <c:out value="${row.studentName}"/></label>
                                                <select id="status-${row.studentPersonId}"
                                                        name="status-${row.studentPersonId}"
                                                        data-result-status
                                                        <c:if test="${not empty row.statusError}">aria-invalid="true" aria-describedby="status-${row.studentPersonId}-error"</c:if>>
                                                    <c:forEach var="option" items="${row.statusOptions}">
                                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                                    </c:forEach>
                                                </select>
                                                <c:if test="${not empty row.statusError}">
                                                    <p class="field-error" id="status-${row.studentPersonId}-error"><c:out value="${row.statusError}"/></p>
                                                </c:if>
                                            </div>
                                        </td>
                                        <td data-label="${scoreLabel}">
                                            <div class="field">
                                                <label class="visually-hidden"
                                                       for="score-${row.studentPersonId}"><fmt:message key="results.entry.scoreFor"/> <c:out value="${row.studentName}"/></label>
                                                <input id="score-${row.studentPersonId}"
                                                       name="score-${row.studentPersonId}"
                                                       data-result-score
                                                       type="number" inputmode="decimal"
                                                       step="0.01" min="0"
                                                       max="<c:out value='${page.maximumScore}'/>"
                                                       value="<c:out value='${row.score}'/>"
                                                       <c:if test="${not empty row.scoreError}">aria-invalid="true" aria-describedby="score-${row.studentPersonId}-error"</c:if>>
                                                <c:if test="${not empty row.scoreError}">
                                                    <p class="field-error" id="score-${row.studentPersonId}-error"><c:out value="${row.scoreError}"/></p>
                                                </c:if>
                                            </div>
                                        </td>
                                    </c:when>
                                    <c:otherwise>
                                        <td data-label="${statusLabel}"><fmt:message key="results.entry.notEligibleShort"/></td>
                                        <td data-label="${scoreLabel}">&mdash;</td>
                                    </c:otherwise>
                                </c:choose>
                                <td data-label="${outcomeLabel}">
                                    <c:if test="${not empty row.error}">
                                        <p class="field-error"><c:out value="${row.error}"/></p>
                                    </c:if>
                                    <c:if test="${not empty row.note}">
                                        <span class="hint"><c:out value="${row.note}"/></span>
                                    </c:if>
                                    <c:if test="${not empty row.resultId}">
                                        <p class="hint"><a href="${ctx}/app/results/detail?id=${row.resultId}"><fmt:message key="results.entry.viewStored"/> <c:out value="${row.studentName}"/></a></p>
                                    </c:if>
                                    <c:if test="${not row.eligible}">
                                        <span class="hint"><c:out value="${row.ineligibilityReason}"/></span>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>

                <div class="form-actions">
                    <button class="btn" type="submit"><fmt:message key="results.entry.save"/></button>
                    <a class="btn btn-ghost" href="${ctx}/app/results"><fmt:message key="common.cancel"/></a>
                </div>
            </form>
        </c:otherwise>
    </c:choose>
</section>

<script>
(function () {
    var form = document.getElementById('result-entry-form');
    if (!form) return;

    function syncScore(select) {
        var row = select.closest('tr');
        if (!row) return;
        var score = row.querySelector('[data-result-score]');
        if (!score) return;
        var scored = select.value === 'SCORED';
        score.disabled = !scored;
        if (!scored) {
            score.value = '';
        }
    }

    form.addEventListener('change', function (event) {
        if (event.target.matches('[data-result-status]')) {
            syncScore(event.target);
        }
    });

    Array.prototype.forEach.call(form.querySelectorAll('[data-result-status]'), syncScore);
})();
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
