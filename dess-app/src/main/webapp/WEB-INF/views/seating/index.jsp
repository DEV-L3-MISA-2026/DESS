<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="seating-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="seating-title">Seating list</h2>
            <p class="panel-note"><c:out value="${page.sessionLabel}"/></p>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
        <div class="form-actions compact">
            <button type="button" class="btn btn-ghost" id="print-seating">Print</button>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.seats}">
            <c:set var="emptyState" value="${page.seatsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Seating list">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Seat</th>
                        <th scope="col">Candidate</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="seat" items="${page.seats}">
                        <tr>
                            <td><c:out value="${seat.seatNumber}"/></td>
                            <td><c:out value="${seat.personId}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${canWrite}">
        <h3 class="form-section-title">Assign a seat</h3>
        <c:if test="${not empty page.seatErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.seatErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.seatErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <c:choose>
            <c:when test="${empty page.candidates}">
                <p class="hint">No candidate is linked to this session yet. Link candidates
                first; seats are assigned to candidates only.</p>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/app/exam-sessions/seating" class="grid">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="assignSeat">
                    <input type="hidden" name="sessionId" value="<c:out value='${page.sessionId}'/>">
                    <div class="field">
                        <label for="personId">Candidate <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <select id="personId" name="personId" required
                                <c:if test="${not empty page.seatErrors.personId}">aria-invalid="true" aria-describedby="personId-error"</c:if>>
                            <option value="">Choose a candidate</option>
                            <c:forEach var="candidate" items="${page.candidates}">
                                <option value="${candidate.value}" ${candidate.selectedAttribute}><c:out value="${candidate.label}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty page.seatErrors.personId}">
                            <p class="field-error" id="personId-error"><c:out value="${page.seatErrors.personId}"/></p>
                        </c:if>
                    </div>
                    <div class="field">
                        <label for="seatNumber">Seat number <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> (required)</span></label>
                        <input id="seatNumber" name="seatNumber" type="number" min="1" required
                               value="<c:out value='${page.seatForm.seatNumber}'/>"
                               <c:if test="${not empty page.seatErrors.seatNumber}">aria-invalid="true" aria-describedby="seatNumber-error"</c:if>>
                        <c:if test="${not empty page.seatErrors.seatNumber}">
                            <p class="field-error" id="seatNumber-error"><c:out value="${page.seatErrors.seatNumber}"/></p>
                        </c:if>
                    </div>
                    <div class="form-actions span-2">
                        <button class="btn" type="submit">Assign seat</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </c:if>
</section>

<script>
(function () {
    var button = document.getElementById('print-seating');
    if (!button) return;
    button.addEventListener('click', function () { window.print(); });
})();
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
