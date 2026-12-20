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

<c:if test="${page.hasSheetReport}">
    <section class="panel" aria-labelledby="sheet-report-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="sheet-report-title"><fmt:message key="resultSheet.reportTitle"/></h2>
                <c:if test="${not empty page.sheetSummary}">
                    <p class="panel-note"><c:out value="${page.sheetSummary}"/></p>
                </c:if>
            </div>
        </div>

        <c:choose>
            <c:when test="${not empty page.sheetFileProblems}">
                <div class="flash error" role="alert">
                    <strong><fmt:message key="resultSheet.fileProblemsTitle"/></strong>
                    <ul>
                        <c:forEach var="problem" items="${page.sheetFileProblems}">
                            <li><c:out value="${problem}"/></li>
                        </c:forEach>
                    </ul>
                </div>
            </c:when>
            <c:when test="${page.sheetImported}">
                <div class="flash success" role="status"><c:out value="${page.sheetSummary}"/></div>
            </c:when>
        </c:choose>
        <c:forEach var="note" items="${page.sheetNotes}">
            <div class="flash ${page.sheetValid or page.sheetImported ? 'info' : 'error'}" role="${page.sheetValid or page.sheetImported ? 'status' : 'alert'}"><c:out value="${note}"/></div>
        </c:forEach>

        <c:if test="${not empty page.sheetRows}">
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='resultSheet.reportLabel'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="resultSheet.col.line"/></th>
                        <th scope="col"><fmt:message key="resultSheet.col.registration"/></th>
                        <th scope="col"><fmt:message key="resultSheet.col.student"/></th>
                        <th scope="col"><fmt:message key="resultSheet.col.note"/></th>
                        <th scope="col"><fmt:message key="resultSheet.col.status"/></th>
                        <th scope="col"><fmt:message key="resultSheet.col.reasons"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="line" items="${page.sheetRows}">
                        <tr>
                            <td data-label="<fmt:message key='resultSheet.col.line'/>"><c:out value="${line.lineNumber}"/></td>
                            <td class="mono" data-label="<fmt:message key='resultSheet.col.registration'/>"><c:out value="${line.registrationNumber}"/></td>
                            <td data-label="<fmt:message key='resultSheet.col.student'/>"><c:out value="${line.studentName}"/></td>
                            <td data-label="<fmt:message key='resultSheet.col.note'/>"><c:out value="${line.note}"/></td>
                            <td data-label="<fmt:message key='resultSheet.col.status'/>"><span class="badge ${line.tone}"><c:out value="${line.statusLabel}"/></span></td>
                            <td data-label="<fmt:message key='resultSheet.col.reasons'/>">
                                <c:choose>
                                    <c:when test="${empty line.problems}">&mdash;</c:when>
                                    <c:otherwise>
                                        <ul class="import-problems">
                                            <c:forEach var="problem" items="${line.problems}">
                                                <li><c:out value="${problem}"/></li>
                                            </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:if>
    </section>
</c:if>

<c:if test="${not empty page.rows}">
    <section class="panel" aria-labelledby="sheet-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="sheet-title"><fmt:message key="resultSheet.title"/></h2>
                <p class="panel-note"><fmt:message key="resultSheet.note"/></p>
            </div>
        </div>
        <c:if test="${not empty page.sheetError}">
            <div class="flash error" role="alert"><c:out value="${page.sheetError}"/></div>
        </c:if>
        <p><a class="btn btn-ghost" href="${ctx}/app/results/entry?sessionId=${page.sessionId}&amp;action=template"><fmt:message key="resultSheet.template"/></a></p>
        <form method="post" action="${ctx}/app/results/entry" enctype="multipart/form-data" class="stack">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="sessionId" value="${page.sessionId}">
            <input type="hidden" name="action" value="importSheet">
            <div class="field">
                <label for="result-sheet"><fmt:message key="resultSheet.fileLabel"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="result-sheet" name="sheet" type="file" accept=".csv,.xlsx,text/csv,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" required
                       aria-describedby="result-sheet-hint"
                       <c:if test="${not empty page.sheetError}">aria-invalid="true"</c:if>>
                <p class="hint" id="result-sheet-hint"><fmt:message key="resultSheet.fileHint"/></p>
            </div>
            <div class="form-actions">
                <button class="btn" type="submit" name="mode" value="import"><fmt:message key="resultSheet.submit"/></button>
                <button class="btn btn-ghost" type="submit" name="mode" value="check"><fmt:message key="resultSheet.check"/></button>
            </div>
        </form>
    </section>
</c:if>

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
