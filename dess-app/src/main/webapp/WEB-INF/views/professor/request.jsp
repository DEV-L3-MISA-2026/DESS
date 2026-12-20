<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="professor-request-title">
    <h2 class="section-title" id="professor-request-title"><c:out value="${page.assessment}"/></h2>
    <p class="panel-note"><c:out value="${page.course}"/></p>
    <p class="panel-note"><c:out value="${page.hierarchy}"/></p>
    <p class="hint"><fmt:message key="professor.request.pendingHint"/></p>
    <c:if test="${not empty page.error}">
        <div class="flash error" role="alert"><c:out value="${page.error}"/></div>
    </c:if>
    <ol class="dess-wizard-steps" data-request-steps>
        <li data-step-label="1">1. Examen</li><li data-step-label="2">2. Candidats</li>
        <li data-step-label="3">3. Salle et heure</li><li data-step-label="4">4. Places</li>
        <li data-step-label="5">5. Surveillants</li><li data-step-label="6">6. Vérification</li>
    </ol>
    <form method="post" action="${ctx}/app/professor/request-session" class="grid" data-request-wizard>
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="offeringId" value="${page.offeringId}">
        <input type="hidden" name="assessmentId" value="${page.assessmentId}">
        <section class="span-2" data-request-step="1">
            <h3>1. Examen</h3>
            <p><strong><c:out value="${page.assessment}"/></strong></p>
            <fieldset class="field"><legend>Type de session</legend>
                <label class="checkbox"><input type="radio" name="sessionKind" value="NORMAL" ${page.retake ? '' : 'checked'}> Session normale</label>
                <label class="checkbox"><input type="radio" name="sessionKind" value="RETAKE" ${page.retake ? 'checked' : ''}> Session rattrapage</label>
                <p class="hint">Rattrapage : même examen, seulement après la session normale finie et les notes saisies, candidats en échec ou absents.</p>
            </fieldset>
        </section>
        <section class="span-2" data-request-step="3">
            <h3>3. Salle et heure</h3>
        <div class="field">
            <label for="requestStart"><fmt:message key="examSessions.newStart"/></label>
            <input id="requestStart" name="startsAt" type="datetime-local" step="900" required value="${page.startsAtInput}">
        </div>
        <div class="field">
            <label for="requestEnd"><fmt:message key="examSessions.newEnd"/></label>
            <input id="requestEnd" name="endsAt" type="datetime-local" step="900" required value="${page.endsAtInput}">
            <p class="hint"><fmt:message key="professor.request.durationHint">
                <fmt:param value="${page.durationMinutes}"/>
            </fmt:message></p>
        </div>
        <fieldset class="span-2" data-request-step="2">
            <legend>2. <fmt:message key="professor.request.candidates"/></legend>
            <p class="hint"><fmt:message key="professor.request.candidatesHint"/></p>
            <c:choose>
                <c:when test="${empty page.candidates}">
                    <p class="flash warning" role="status"><fmt:message key="professor.request.noCandidate"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="checkbox-list">
                    <c:forEach var="candidate" items="${page.candidates}">
                        <li><label class="checkbox">
                            <input type="checkbox" name="candidateIds" value="${candidate.id}" ${candidate.checkedAttribute}>
                            <c:out value="${candidate.name}"/>
                            <c:if test="${not empty candidate.detail}"><small><c:out value="${candidate.detail}"/></small></c:if>
                        </label></li>
                    </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </fieldset>
        <c:set var="availabilityPanel" value="${page.roomAvailability}"/>
        <c:set var="availabilityCheckAction" value="checkRequest"/>
        <c:set var="availabilityProposeAction" value="proposeRequest"/>
        <c:set var="availabilityProposalAction" value="applyRequestProposal"/>
        <%@ include file="/WEB-INF/views/components/room-availability.jspf" %>
        </section>
        <section class="span-2" data-request-step="4"><h3>4. Places</h3>
        <c:set var="placementCandidates" value="${page.candidates}"/>
        <%@ include file="/WEB-INF/views/components/placement.jspf" %>
        </section>
        <fieldset class="span-2" data-request-step="5">
            <legend>5. <fmt:message key="professor.request.invigilators"/></legend>
            <ul class="checkbox-list">
            <c:forEach var="invigilator" items="${page.invigilators}">
                <li><label class="checkbox">
                    <input type="checkbox" name="invigilatorIds" value="${invigilator.id}" ${invigilator.checkedAttribute}>
                    <c:out value="${invigilator.name}"/>
                </label></li>
            </c:forEach>
            </ul>
        </fieldset>
        <section class="span-2" data-request-step="6">
            <h3>6. Vérification</h3>
            <p data-request-summary role="status"></p>
            <p class="hint">La demande part à l’administration, qui approuve ou désapprouve dans le détail de la session demandée. Rien n’est réservé avant approbation.</p>
        </section>
        <div class="form-actions span-2">
            <button class="btn btn-ghost" type="button" data-request-prev>Précédent</button>
            <button class="btn" type="button" data-request-next>Suivant</button>
            <button class="btn btn-primary" type="submit" name="action" value="submitRequest" data-disable-on-submit>
                <fmt:message key="professor.request.submit"/>
            </button>
            <a class="btn btn-ghost" href="${ctx}/app/professor/courses"><fmt:message key="common.cancel"/></a>
        </div>
    </form>
</section>
<script>
(function () {
    var form = document.querySelector('[data-request-wizard]');
    if (!form) { return; }
    var step = 1;
    var sections = Array.from(form.querySelectorAll('[data-request-step]'));
    var labels = Array.from(document.querySelectorAll('[data-step-label]'));
    var prev = form.querySelector('[data-request-prev]');
    var next = form.querySelector('[data-request-next]');
    var submit = form.querySelector('[data-disable-on-submit]');
    function summary() {
        var kind = form.querySelector('[name="sessionKind"]:checked');
        var candidates = form.querySelectorAll('[name="candidateIds"]:checked').length;
        var invigilators = form.querySelectorAll('[name="invigilatorIds"]:checked').length;
        var room = form.querySelector('[name="roomId"]:checked');
        var starts = form.querySelector('[name="startsAt"]');
        var ends = form.querySelector('[name="endsAt"]');
        form.querySelector('[data-request-summary]').textContent =
            (kind && kind.value === 'RETAKE' ? 'Session rattrapage' : 'Session normale')
            + ' · ' + candidates + ' candidats · ' + invigilators + ' surveillants'
            + (starts && starts.value ? ' · ' + starts.value.replace('T', ' ') : '')
            + (ends && ends.value ? ' à ' + ends.value.replace('T', ' ') : '')
            + (room ? ' · salle choisie' : ' · salle pas encore choisie');
    }
    function show() {
        sections.forEach(function (section) {
            section.hidden = Number(section.dataset.requestStep) !== step;
        });
        labels.forEach(function (label) {
            label.classList.toggle('is-current', Number(label.dataset.stepLabel) === step);
            if (Number(label.dataset.stepLabel) === step) { label.setAttribute('aria-current', 'step'); }
            else { label.removeAttribute('aria-current'); }
        });
        prev.disabled = step === 1;
        next.hidden = step === 6;
        submit.hidden = step !== 6;
        summary();
    }
    prev.addEventListener('click', function () { step = Math.max(1, step - 1); show(); });
    next.addEventListener('click', function () { step = Math.min(6, step + 1); show(); });
    form.addEventListener('change', summary);
    form.addEventListener('input', summary);
    show();
}());
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
