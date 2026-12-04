<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="session-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="session-title">Exam session</h2>
            <p class="panel-note"><c:out value="${page.sessionLabel}"/></p>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>
</section>

<section class="panel" aria-labelledby="entry-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="entry-title">Candidates</h2>
            <p class="panel-note">Rows left as "Not entered" are skipped. Leave the score
            empty for an absent or excused result.</p>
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
                    <p>Rows that were saved keep their stored value.</p>
                </div>
            </c:if>

            <form method="post" action="${ctx}/app/results/entry" id="result-entry-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="sessionId" value="${page.sessionId}">

                <div class="table-wrap" tabindex="0" role="region" aria-label="Candidate results">
                    <table class="result-entry-table">
                        <thead>
                        <tr>
                            <th scope="col">Candidate</th>
                            <th scope="col">Status</th>
                            <th scope="col">Score (max <c:out value="${page.maximumScore}"/>)</th>
                            <th scope="col">Outcome</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="row" items="${page.rows}">
                            <tr id="row-${row.studentPersonId}"<c:if test="${row.invalid}"> class="row-invalid"</c:if>>
                                <td data-label="Candidate">
                                    <span class="identity">
                                        <strong><c:out value="${row.studentName}"/></strong>
                                        <span>Person <c:out value="${row.studentPersonId}"/></span>
                                    </span>
                                </td>
                                <c:choose>
                                    <c:when test="${row.eligible}">
                                        <td data-label="Status">
                                            <div class="field">
                                                <label class="visually-hidden"
                                                       for="status-${row.studentPersonId}">Status for <c:out value="${row.studentName}"/></label>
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
                                        <td data-label="Score">
                                            <div class="field">
                                                <label class="visually-hidden"
                                                       for="score-${row.studentPersonId}">Score for <c:out value="${row.studentName}"/></label>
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
                                        <td data-label="Status">Not eligible</td>
                                        <td data-label="Score">&mdash;</td>
                                    </c:otherwise>
                                </c:choose>
                                <td data-label="Outcome">
                                    <c:if test="${not empty row.error}">
                                        <p class="field-error"><c:out value="${row.error}"/></p>
                                    </c:if>
                                    <c:if test="${not empty row.note}">
                                        <span class="hint"><c:out value="${row.note}"/></span>
                                    </c:if>
                                    <c:if test="${not empty row.resultId}">
                                        <p class="hint"><a href="${ctx}/app/results/detail?id=${row.resultId}">View
                                            stored result for <c:out value="${row.studentName}"/></a></p>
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
                    <button class="btn" type="submit">Save results</button>
                    <a class="btn btn-ghost" href="${ctx}/app/results">Cancel</a>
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
