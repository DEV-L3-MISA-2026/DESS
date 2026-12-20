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
    <ol class="setup-steps" data-request-steps>
        <li data-step-label="1"><span class="setup-step-number">1</span> Examen</li><li data-step-label="2"><span class="setup-step-number">2</span> Type de session</li>
        <li data-step-label="3"><span class="setup-step-number">3</span> Candidats</li><li data-step-label="4"><span class="setup-step-number">4</span> Salle et heure</li>
        <li data-step-label="5"><span class="setup-step-number">5</span> Places</li><li data-step-label="6"><span class="setup-step-number">6</span> Surveillants</li>
        <li data-step-label="7"><span class="setup-step-number">7</span> Résumé et vérification</li>
    </ol>
    <c:if test="${page.selectionOnly}">
        <form method="get" action="${ctx}/app/professor/request-session" class="grid" data-request-selection>
            <div class="field span-2">
                <label for="requestCourseSearch">1. Cours enseign&eacute;</label>
                <input id="requestCourseSearch" type="search" list="requestCourses" autocomplete="off"
                       value="<c:out value='${page.selectedCourseLabel}'/>"
                       placeholder="Saisissez pour rechercher un cours enseign&eacute;" required>
                <datalist id="requestCourses"><c:forEach var="course" items="${page.courseOptions}"><option value="<c:out value='${course.label}'/>" data-offering-id="${course.value}"></option></c:forEach></datalist>
                <p class="hint">Choisissez d&rsquo;abord le cours. Seuls les examens rattach&eacute;s &agrave; ce cours seront propos&eacute;s.</p>
            </div>
            <div class="field span-2">
                <label for="requestExamSearch">2. Examen de ce cours</label>
                <input id="requestExamSearch" type="search" list="requestExams" autocomplete="off"
                       placeholder="Choisissez d&rsquo;abord un cours" required disabled>
                <datalist id="requestExams"><c:forEach var="exam" items="${page.examOptions}"><option value="<c:out value='${exam.label}'/>" data-value="${exam.value}"></option></c:forEach></datalist>
                <p class="hint" data-request-exam-hint>Une session se demande seulement pour un examen d&eacute;j&agrave; cr&eacute;&eacute; dans le cours choisi. Si l&rsquo;examen n&rsquo;existe pas, cr&eacute;ez-le d&rsquo;abord depuis Cr&eacute;er un examen dans la sidebar.</p>
            </div>
            <input type="hidden" name="offeringId" id="requestOfferingId" value="${page.offeringId}">
            <input type="hidden" name="assessmentId" id="requestAssessmentId">
            <div class="form-actions span-2"><button class="btn btn-primary" type="submit" data-request-continue disabled>Continuer vers le type de session</button></div>
        </form>
        <script>
        (function(){
          var course=document.getElementById('requestCourseSearch');
          var exam=document.getElementById('requestExamSearch');
          var offering=document.getElementById('requestOfferingId');
          var assessment=document.getElementById('requestAssessmentId');
          var examList=document.getElementById('requestExams');
          var continueButton=document.querySelector('[data-request-continue]');
          var hint=document.querySelector('[data-request-exam-hint]');
          var allExams=Array.from(examList.querySelectorAll('option')).map(function(o){
            var parts=o.dataset.value.split('|');
            return {label:o.value, offeringId:parts[0], assessmentId:parts[1]};
          });
          var currentOfferingId=offering.value||'';
          function selectedCourse(){
            return Array.from(document.querySelectorAll('#requestCourses option'))
              .find(function(o){return o.value===course.value;});
          }
          function refreshExams(clearExam){
            var chosen=selectedCourse();
            var offeringId=chosen?chosen.dataset.offeringId:'';
            if(clearExam || offeringId!==currentOfferingId){
              exam.value='';
              assessment.value='';
            }
            currentOfferingId=offeringId;
            offering.value=offeringId;
            examList.innerHTML='';
            var exams=allExams.filter(function(item){return item.offeringId===offeringId;});
            exams.forEach(function(item){
              var option=document.createElement('option');
              option.value=item.label;
              option.dataset.value=item.offeringId+'|'+item.assessmentId;
              examList.appendChild(option);
            });
            exam.disabled=!offeringId || exams.length===0;
            exam.placeholder=!offeringId
              ? 'Choisissez d\u2019abord un cours'
              : exams.length===0
                ? 'Aucun examen pour ce cours'
                : 'Saisissez pour rechercher un examen de ce cours';
            hint.textContent=!offeringId
              ? 'Choisissez d\u2019abord le cours, puis un examen rattach\u00e9 \u00e0 ce cours.'
              : exams.length===0
                ? 'Aucun examen existant pour ce cours. Cr\u00e9ez d\u2019abord un examen pour ce cours depuis Cr\u00e9er un examen dans la sidebar.'
                : exams.length+' examen(s) rattach\u00e9(s) \u00e0 ce cours.';
            syncExam();
          }
          function syncExam(){
            var chosen=Array.from(examList.querySelectorAll('option'))
              .find(function(o){return o.value===exam.value;});
            assessment.value=chosen?chosen.dataset.value.split('|')[1]:'';
            continueButton.disabled=!(offering.value && assessment.value);
          }
          course.addEventListener('input',function(){refreshExams(true);});
          course.addEventListener('change',function(){refreshExams(true);});
          exam.addEventListener('input',syncExam);
          exam.addEventListener('change',syncExam);
          refreshExams(false);
        })();
        </script>
    </c:if>
    <c:if test="${not page.selectionOnly}">
    <form method="post" action="${ctx}/app/professor/request-session" class="grid" data-request-wizard
          data-retake-blocked="<c:out value='${page.retakeBlockedReason}'/>"
          data-retake-candidates="${page.retakeCandidateIds}">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="offeringId" value="${page.offeringId}">
        <input type="hidden" name="assessmentId" value="${page.assessmentId}">

        <section class="span-2" data-request-step="1">
            <h3>1. Examen</h3>
            <p><strong data-summary-exam><c:out value="${page.assessment}"/></strong></p>
            <p class="hint"><c:out value="${page.course}"/> · <c:out value="${page.hierarchy}"/></p>
        </section>

        <section class="span-2" data-request-step="2">
            <h3>2. Type de session</h3>
            <fieldset class="field"><legend>Type de session</legend>
                <label class="checkbox"><input type="radio" name="sessionKind" value="NORMAL" ${page.retake ? '' : 'checked'}> Session normale</label>
                <label class="checkbox"><input type="radio" name="sessionKind" value="RETAKE" ${page.retake ? 'checked' : ''}> Session rattrapage</label>
                <p class="hint">Rattrapage : même examen, seulement après la session normale finie et les notes saisies, candidats en échec ou absents. Vérifié ici, avant les candidats.</p>
                <p class="flash warning" role="alert" data-retake-blocked-note hidden></p>
            </fieldset>
        </section>

        <fieldset class="span-2" data-request-step="3">
            <legend>3. <fmt:message key="professor.request.candidates"/></legend>
            <p class="hint"><fmt:message key="professor.request.candidatesHint"/></p>
            <c:choose>
                <c:when test="${empty page.candidates}">
                    <p class="flash warning" role="status"><fmt:message key="professor.request.noCandidate"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="checkbox-list">
                    <c:forEach var="candidate" items="${page.candidates}">
                        <li data-candidate-row="${candidate.id}"><label class="checkbox">
                            <input type="checkbox" name="candidateIds" value="${candidate.id}" ${candidate.checkedAttribute}>
                            <c:out value="${candidate.name}"/>
                            <c:if test="${not empty candidate.detail}"><small><c:out value="${candidate.detail}"/></small></c:if>
                        </label></li>
                    </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </fieldset>

        <section class="span-2" data-request-step="4">
            <h3>4. Salle et heure</h3>
            <c:set var="slotStartsAt" value="${page.startsAtInput}"/>
            <c:set var="slotEndsAt" value="${page.endsAtInput}"/>
            <c:set var="slotEndManual" value=""/>
            <c:set var="slotDurationMinutes" value="${page.durationMinutes}"/>
            <c:set var="slotStartsError" value=""/>
            <c:set var="slotEndsError" value=""/>
            <%@ include file="/WEB-INF/views/components/session-date-time.jspf" %>
            <p class="hint span-2"><fmt:message key="professor.request.durationHint">
                <fmt:param value="${page.durationMinutes}"/>
            </fmt:message></p>
            <c:set var="availabilityPanel" value="${page.roomAvailability}"/>
            <c:set var="availabilityCheckAction" value="checkRequest"/>
            <c:set var="availabilityProposeAction" value="proposeRequest"/>
            <c:set var="availabilityProposalAction" value="applyRequestProposal"/>
            <%@ include file="/WEB-INF/views/components/room-availability.jspf" %>
        </section>

        <section class="span-2" data-request-step="5"><h3>5. Places</h3>
            <c:set var="placementCandidates" value="${page.candidates}"/>
            <%@ include file="/WEB-INF/views/components/placement.jspf" %>
        </section>

        <fieldset class="span-2" data-request-step="6">
            <legend>6. <fmt:message key="professor.request.invigilators"/></legend>
            <ul class="checkbox-list">
            <c:forEach var="invigilator" items="${page.invigilators}">
                <li><label class="checkbox">
                    <input type="checkbox" name="invigilatorIds" value="${invigilator.id}" ${invigilator.checkedAttribute}>
                    <c:out value="${invigilator.name}"/>
                </label></li>
            </c:forEach>
            </ul>
        </fieldset>

        <section class="span-2" data-request-step="7">
            <h3>7. Résumé et vérification</h3>
            <ul class="import-list" data-request-summary></ul>
            <p class="hint">La demande part à l’administration, qui approuve ou désapprouve dans le détail de la session demandée. Rien n’est réservé avant approbation. Conflits salle et surveillants revérifiés à l’envoi et à l’approbation.</p>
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
    </c:if>
</section>
<script src="${ctx}/assets/js/time-range.js?v=${applicationScope.assetVersion}"></script>
<script src="${ctx}/assets/js/session-date-time.js?v=${applicationScope.assetVersion}"></script>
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
    var blockedReason = form.getAttribute('data-retake-blocked') || '';
    var retakeIds = new Set((form.getAttribute('data-retake-candidates') || '')
        .split(',').filter(Boolean));
    function kind() {
        var checked = form.querySelector('[name="sessionKind"]:checked');
        return checked ? checked.value : 'NORMAL';
    }
    function names(selector) {
        return Array.from(form.querySelectorAll(selector + ':checked')).map(function (input) {
            var label = input.closest('label');
            return label ? label.textContent.trim().replace(/\s+/g, ' ') : input.value;
        });
    }
    function applyKind() {
        var retake = kind() === 'RETAKE';
        var note = form.querySelector('[data-retake-blocked-note]');
        if (note) {
            note.hidden = !(retake && blockedReason);
            note.textContent = blockedReason;
        }
        form.querySelectorAll('[data-candidate-row]').forEach(function (row) {
            var eligible = !retake || retakeIds.has(row.getAttribute('data-candidate-row'));
            row.hidden = !eligible;
            if (!eligible) {
                var box = row.querySelector('input[type="checkbox"]');
                if (box) { box.checked = false; }
            }
        });
    }
    function summary() {
        var room = form.querySelector('[name="roomId"]:checked');
        var roomLabel = 'salle pas encore choisie';
        if (room) {
            var tile = room.closest('li');
            var code = tile ? tile.querySelector('.room-choice-code') : null;
            var name = tile ? tile.querySelector('.room-choice-name') : null;
            roomLabel = ((code ? code.textContent.trim() : '') + ' '
                + (name ? name.textContent.trim() : '')).trim() || 'salle choisie';
        }
        var starts = form.querySelector('[name="startsAt"]');
        var ends = form.querySelector('[name="endsAt"]');
        var mode = form.querySelector('[name="placementMode"]:checked');
        var placed = Array.from(form.querySelectorAll('[data-placement-seat]'))
            .filter(function (input) { return input.value; }).length;
        var candidates = names('[name="candidateIds"]');
        var invigilators = names('[name="invigilatorIds"]');
        var exam = form.querySelector('[data-summary-exam]');
        var lines = [
            'Examen : ' + (exam ? exam.textContent.trim() : ''),
            'Type de session : ' + (kind() === 'RETAKE' ? 'Session rattrapage' : 'Session normale'),
            'Candidats (' + candidates.length + ') : ' + (candidates.join(', ') || 'aucun'),
            'Salle : ' + roomLabel,
            'Horaire : ' + (starts && starts.value ? starts.value.replace('T', ' ') : '?')
                + ' à ' + (ends && ends.value ? ends.value.replace('T', ' ') : '?') + ' heure locale',
            'Places : ' + (mode && mode.value === 'FREE' ? 'placement libre' : placed + ' placés'),
            'Surveillants (' + invigilators.length + ') : ' + (invigilators.join(', ') || 'aucun'),
            'Conflits : revérifiés à l’envoi et à l’approbation admin'
        ];
        var list = form.querySelector('[data-request-summary]');
        list.innerHTML = '';
        lines.forEach(function (line) {
            var item = document.createElement('li');
            item.textContent = line;
            list.appendChild(item);
        });
    }
    function show() {
        applyKind();
        sections.forEach(function (section) {
            section.hidden = Number(section.dataset.requestStep) !== step;
        });
        labels.forEach(function (label) {
            label.classList.toggle('is-current', Number(label.dataset.stepLabel) === step);
            if (Number(label.dataset.stepLabel) === step) { label.setAttribute('aria-current', 'step'); }
            else { label.removeAttribute('aria-current'); }
        });
        prev.disabled = step === 1;
        next.hidden = step === 7;
        next.disabled = step === 2 && kind() === 'RETAKE' && !!blockedReason;
        submit.hidden = step !== 7;
        summary();
    }
    prev.addEventListener('click', function () { step = Math.max(1, step - 1); show(); });
    next.addEventListener('click', function () { step = Math.min(7, step + 1); show(); });
    form.addEventListener('change', show);
    form.addEventListener('input', summary);
    show();
}());
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
