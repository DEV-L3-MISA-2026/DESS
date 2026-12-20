<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<nav aria-label="<fmt:message key='examSessions.wizardSteps'/>">
    <ol class="setup-steps">
        <c:forEach var="item" items="${[1, 2, 3, 4, 5, 6, 7]}">
            <li class="${item == page.step ? 'current' : item < page.step ? 'done' : ''}">
                <c:choose>
                    <c:when test="${item < page.step}">
                        <a href="${ctx}/app/exam-sessions/schedule?step=${item}">
                            <span class="setup-step-number">${page.stepLabels[item - 1]}</span>
                        </a>
                    </c:when>
                    <c:otherwise>
                        <span <c:if test="${item == page.step}">aria-current="step"</c:if>>
                            <span class="setup-step-number">${page.stepLabels[item - 1]}</span>
                        </span>
                    </c:otherwise>
                </c:choose>
            </li>
        </c:forEach>
    </ol>
</nav>

<section class="panel" aria-labelledby="wizard-title">
    <h2 class="section-title" id="wizard-title"><c:out value="${page.stepTitle}"/></h2>
    <p class="panel-note"><c:out value="${page.countLabel}"/> - <fmt:message key="examSessions.localTimeNote"/></p>
    <c:if test="${page.roomCapacity gt 0 and page.step == 4}">
        <p class="hint"><fmt:message key="examSessions.roomCapacityLine">
            <fmt:param value="${page.roomCapacity}"/><fmt:param value="${page.roomUsedCapacity}"/><fmt:param value="${page.roomFreeCapacity}"/>
        </fmt:message> <fmt:message key="examSessions.roomSharedNote"/></p>
    </c:if>
    <c:if test="${not empty page.durationWarning}">
        <div class="flash warning" role="status"><c:out value="${page.durationWarning}"/></div>
    </c:if>

    <c:if test="${not empty page.errors.form}">
        <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
    </c:if>
    <c:set var="validationErrors" value="${page.errors}"/>
    <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

    <c:choose>
        <%-- Step 1: course first, then only exams attached to that course --%>
        <c:when test="${page.step == 1}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="grid" data-wizard-form data-course-exam-form>
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="currentStep" value="1">
                <input type="hidden" name="action" value="next1">
                <div class="field span-2">
                    <label for="wizardCourseSearch">1. Cours</label>
                    <input id="wizardCourseSearch" type="search" list="wizardCourses" autocomplete="off"
                           value="<c:out value='${page.selectedCourseLabel}'/>"
                           placeholder="Saisissez pour rechercher un cours" required>
                    <datalist id="wizardCourses"><c:forEach var="course" items="${page.courseOptions}"><option value="<c:out value='${course.label}'/>" data-course-id="${course.value}"></option></c:forEach></datalist>
                    <p class="hint">Choisissez d&rsquo;abord le cours. Seuls les examens rattach&eacute;s &agrave; ce cours seront propos&eacute;s.</p>
                    <c:if test="${not empty page.errors.courseId}"><p class="field-error"><c:out value="${page.errors.courseId}"/></p></c:if>
                </div>
                <div class="field span-2">
                    <label for="wizardExamSearch">2. Examen de ce cours</label>
                    <input id="wizardExamSearch" type="search" list="wizardExams" autocomplete="off"
                           value="<c:out value='${page.selectedExamOptionLabel}'/>"
                           placeholder="Choisissez d&rsquo;abord un cours" required disabled>
                    <datalist id="wizardExams"><c:forEach var="exam" items="${page.examOptions}"><option value="<c:out value='${exam.label}'/>" data-value="${exam.value}"></option></c:forEach></datalist>
                    <p class="hint" data-wizard-exam-hint>Choisissez d&rsquo;abord le cours, puis un examen rattach&eacute; &agrave; ce cours.</p>
                    <c:if test="${not empty page.errors.assessmentId}"><p class="field-error"><c:out value="${page.errors.assessmentId}"/></p></c:if>
                </div>
                <input type="hidden" name="courseId" id="wizardCourseId" value="${page.form.courseId}">
                <input type="hidden" name="assessmentId" id="wizardAssessmentId" value="${page.form.assessmentId}">
                <div class="form-actions span-2">
                    <button class="btn" type="submit" data-wizard-continue disabled>Continuer vers le type de session</button>
                </div>
            </form>
            <script>
            (function(){
              var course=document.getElementById('wizardCourseSearch');
              var exam=document.getElementById('wizardExamSearch');
              var courseId=document.getElementById('wizardCourseId');
              var assessmentId=document.getElementById('wizardAssessmentId');
              var examList=document.getElementById('wizardExams');
              var button=document.querySelector('[data-wizard-continue]');
              var hint=document.querySelector('[data-wizard-exam-hint]');
              var allExams=Array.from(examList.querySelectorAll('option')).map(function(o){
                var parts=o.dataset.value.split('|');
                return {label:o.value,courseId:parts[0],assessmentId:parts[1]};
              });
              var currentCourseId=courseId.value||'';
              function selectedCourse(){
                return Array.from(document.querySelectorAll('#wizardCourses option'))
                  .find(function(o){return o.value===course.value;});
              }
              function syncExam(){
                var chosen=Array.from(examList.querySelectorAll('option'))
                  .find(function(o){return o.value===exam.value;});
                assessmentId.value=chosen?chosen.dataset.value.split('|')[1]:'';
                button.disabled=!(courseId.value && assessmentId.value);
              }
              function refreshExams(clearExam){
                var chosen=selectedCourse();
                var id=chosen?chosen.dataset.courseId:'';
                if(clearExam || id!==currentCourseId){
                  exam.value='';
                  assessmentId.value='';
                }
                currentCourseId=id;
                courseId.value=id;
                examList.innerHTML='';
                var exams=allExams.filter(function(item){return item.courseId===id;});
                exams.forEach(function(item){
                  var option=document.createElement('option');
                  option.value=item.label;
                  option.dataset.value=item.courseId+'|'+item.assessmentId;
                  examList.appendChild(option);
                });
                exam.disabled=!id || exams.length===0;
                exam.placeholder=!id?'Choisissez d\u2019abord un cours'
                  :exams.length===0?'Aucun examen pour ce cours'
                  :'Saisissez pour rechercher un examen de ce cours';
                hint.textContent=!id
                  ?'Choisissez d\u2019abord le cours, puis un examen rattach\u00e9 \u00e0 ce cours.'
                  :exams.length===0?'Aucun examen existant pour ce cours.'
                  :exams.length+' examen(s) rattach\u00e9(s) \u00e0 ce cours.';
                syncExam();
              }
              course.addEventListener('input',function(){refreshExams(true);});
              course.addEventListener('change',function(){refreshExams(true);});
              exam.addEventListener('input',syncExam);
              exam.addEventListener('change',syncExam);
              refreshExams(false);
            })();
            </script>
        </c:when>

        <%-- Step 2: session type, exam known first, retake gate checked here --%>
        <c:when test="${page.step == 2}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="grid" data-wizard-form>
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="currentStep" value="2">
                <input type="hidden" name="action" value="next2">
                <p class="hint">Examen : <strong><c:out value="${page.selectedAssessmentLabel}"/></strong></p>
                <fieldset class="field span-2">
                    <legend>Type de session</legend>
                    <label class="checkbox"><input type="radio" name="sessionKind" value="NORMAL" ${page.form.sessionKind == 'RETAKE' ? '' : 'checked'}> Session normale</label>
                    <label class="checkbox"><input type="radio" name="sessionKind" value="RETAKE" ${page.form.sessionKind == 'RETAKE' ? 'checked' : ''}> Session rattrapage</label>
                    <p class="hint">Rattrapage : même examen, seulement après la session normale finie et les notes saisies, candidats en échec ou absents. La vérification se fait ici, avant les candidats.</p>
                </fieldset>
                <div class="form-actions span-2">
                    <button class="btn btn-ghost" type="submit" name="action" value="back2" formnovalidate><fmt:message key="examSessions.wizardBack"/></button>
                    <button class="btn" type="submit"><fmt:message key="examSessions.wizardContinueCandidates"/></button>
                </div>
            </form>
        </c:when>

        <%-- Step 3: candidates, exact count before room choice --%>
        <c:when test="${page.step == 3}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="stack" data-wizard-form>
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="currentStep" value="3">
                <input type="hidden" name="action" value="next3">
                <p class="hint"><fmt:message key="examSessions.wizardCandidatesHint"/></p>
                <c:if test="${not empty page.errors.candidates}">
                    <p class="field-error"><c:out value="${page.errors.candidates}"/></p>
                </c:if>
                <c:choose>
                    <c:when test="${empty page.options}">
                        <p role="status" data-checkbox-count="candidateId">0 / 0</p>
                        <p class="hint"><fmt:message key="examSessions.wizardNoEligible"/></p>
                    </c:when>
                    <c:otherwise>
                        <div class="checkbox-toolbar">
                            <div class="field">
                                <label for="candidate-search"><fmt:message key="examSessions.searchPeople"/></label>
                                <input id="candidate-search" type="search" data-checkbox-search="candidateId">
                            </div>
                            <c:set var="selectedCandidates" value="0"/>
                            <c:forEach var="candidate" items="${page.options}"><c:if test="${candidate.selected}"><c:set var="selectedCandidates" value="${selectedCandidates + 1}"/></c:if></c:forEach>
                            <p role="status" data-checkbox-count="candidateId">${selectedCandidates} / ${fn:length(page.options)}</p>
                            <button type="button" class="btn btn-ghost btn-sm" data-check-all="candidateId"><fmt:message key="examSessions.selectAll"/></button>
                            <button type="button" class="btn btn-ghost btn-sm" data-check-none="candidateId"><fmt:message key="examSessions.selectNone"/></button>
                        </div>
                        <ul class="checkbox-list">
                            <c:forEach var="candidate" items="${page.options}">
                                <li>
                                    <label class="checkbox">
                                        <input type="checkbox" name="candidateId"
                                               value="${candidate.value}" ${candidate.selected ? 'checked' : ''}>
                                        <c:out value="${candidate.label}"/>
                                    </label>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
                <div class="form-actions">
                    <button class="btn btn-ghost" type="submit" name="action" value="back3" formnovalidate><fmt:message key="examSessions.wizardBack"/></button>
                    <button class="btn" type="submit"><fmt:message key="examSessions.wizardContinueRoom"/></button>
                </div>
            </form>
        </c:when>

        <%-- Step 4: date first, then ranked rooms for the exact candidate count --%>
        <c:when test="${page.step == 4}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="grid"
                  data-wizard-form data-wizard-slot data-duration-minutes="${page.durationMinutes}"
                  data-end-before-start="<fmt:message key='examSessions.endAfterStart'/>">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="currentStep" value="4">
                <c:set var="slotStartsAt" value="${page.form.startsAt}"/>
                <c:set var="slotEndsAt" value="${page.form.endsAt}"/>
                <c:set var="slotEndManual" value="${page.form.endManual}"/>
                <c:set var="slotDurationMinutes" value="${page.durationMinutes}"/>
                <c:set var="slotStartsError" value="${page.errors.startsAt}"/>
                <c:set var="slotEndsError" value="${page.errors.endsAt}"/>
                <%@ include file="/WEB-INF/views/components/session-date-time.jspf" %>
                <p class="hint span-2"><fmt:message key="roomAvailability.candidatesExact"><fmt:param value="${page.roomAvailability.candidateCount}"/></fmt:message><c:if test="${page.durationMinutes gt 0}"> <fmt:message key="examSessions.durationLine"><fmt:param value="${page.durationMinutes}"/></fmt:message></c:if></p>
                <c:set var="availabilityPanel" value="${page.roomAvailability}"/>
                <c:set var="availabilityCheckAction" value="checkRooms"/>
                <c:set var="availabilityProposeAction" value="proposeSlots"/>
                <c:set var="availabilityProposalAction" value="applyProposal"/>
                <%@ include file="/WEB-INF/views/components/room-availability.jspf" %>
                <c:if test="${not empty page.errors.roomId}">
                    <p class="field-error span-2"><c:out value="${page.errors.roomId}"/></p>
                </c:if>
                <div class="form-actions span-2">
                    <button class="btn btn-ghost" type="submit" name="action" value="back4" formnovalidate><fmt:message key="examSessions.wizardBack"/></button>
                    <button class="btn" type="submit" name="action" value="next4" data-room-confirm>Continuer vers les places</button>
                </div>
            </form>
        </c:when>

        <%-- Step 5: places, after room and time, already seated locked --%>
        <c:when test="${page.step == 5}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="stack" data-wizard-form>
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="currentStep" value="5">
                <input type="hidden" name="action" value="next5">
                <c:if test="${not empty page.errors.form}">
                    <p class="field-error"><c:out value="${page.errors.form}"/></p>
                </c:if>
                <c:set var="placementCandidates" value="${page.placementCandidates}"/>
                <c:set var="placementOccupied" value="${page.placementOccupied}"/>
                <c:set var="placementRemaining" value="${page.placementRemaining}"/>
                <c:set var="placementModeValue" value="${page.placementMode}"/>
                <c:set var="placementBlockedValue" value="${page.placementBlocked}"/>
                <c:set var="placementSeats" value="${page.placementSeats}"/>
                <c:set var="placementCapacity" value="${page.roomCapacity}"/>
                <%@ include file="/WEB-INF/views/components/placement.jspf" %>
                <div class="form-actions">
                    <button class="btn btn-ghost" type="submit" name="action" value="back5" formnovalidate><fmt:message key="examSessions.wizardBack"/></button>
                    <button class="btn" type="submit"><fmt:message key="examSessions.wizardContinueInvigilators"/></button>
                </div>
            </form>
        </c:when>

        <%-- Step 6: invigilators ranked for the chosen room and time --%>
        <c:when test="${page.step == 6}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="stack" data-wizard-form>
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="currentStep" value="6">
                <input type="hidden" name="action" value="next6">
                <c:if test="${not empty page.contextLine}">
                    <p class="hint"><c:out value="${page.contextLine}"/></p>
                </c:if>
                <p class="hint"><fmt:message key="examSessions.wizardInvigilatorsHint"/></p>
                <c:if test="${not empty page.errors.invigilators}">
                    <p class="field-error"><c:out value="${page.errors.invigilators}"/></p>
                </c:if>
                <div class="checkbox-toolbar">
                    <div class="field">
                        <label for="invigilator-search"><fmt:message key="examSessions.searchPeople"/></label>
                        <input id="invigilator-search" type="search" data-checkbox-search="invigilatorId">
                    </div>
                    <c:set var="selectedInvigilators" value="0"/>
                    <c:forEach var="teacher" items="${page.invigilatorChoices}"><c:if test="${teacher.selected}"><c:set var="selectedInvigilators" value="${selectedInvigilators + 1}"/></c:if></c:forEach>
                    <p role="status" data-checkbox-count="invigilatorId">${selectedInvigilators} / ${fn:length(page.invigilatorChoices)}</p>
                    <button type="button" class="btn btn-ghost btn-sm" data-check-all="invigilatorId"><fmt:message key="examSessions.selectAll"/></button>
                    <button type="button" class="btn btn-ghost btn-sm" data-check-none="invigilatorId"><fmt:message key="examSessions.selectNone"/></button>
                </div>
                <ul class="invigilator-choice-list">
                    <c:forEach var="teacher" items="${page.invigilatorChoices}">
                        <li>
                            <label class="invigilator-choice state-${teacher.state} ${teacher.selected ? 'is-selected' : ''} ${teacher.selectable ? '' : 'is-blocked'}">
                                <span class="invigilator-choice-head">
                                    <input type="checkbox" name="invigilatorId"
                                           value="${teacher.value}" ${teacher.selected ? 'checked' : ''}
                                           ${teacher.checkboxDisabled ? 'disabled' : ''}>
                                    <span class="invigilator-choice-name"><c:out value="${teacher.name}"/></span>
                                    <span class="invigilator-state-badge state-${teacher.state}"><c:out value="${teacher.stateLabel}"/></span>
                                </span>
                                <span class="invigilator-choice-detail"><c:out value="${teacher.detail}"/></span>
                                <span class="invigilator-choice-load"><c:out value="${teacher.loadLabel}"/></span>
                            </label>
                        </li>
                    </c:forEach>
                </ul>
                <div class="form-actions">
                    <button class="btn btn-ghost" type="submit" name="action" value="back6" formnovalidate><fmt:message key="examSessions.wizardBack"/></button>
                    <button class="btn" type="submit"><fmt:message key="examSessions.wizardContinueReview"/></button>
                </div>
            </form>
        </c:when>

        <%-- Step 7: summary and review --%>
        <c:otherwise>
            <div class="flash info" role="status"><fmt:message key="examSessions.wizardNoHold"/></div>
            <ul class="import-list">
                <c:forEach var="line" items="${page.review}">
                    <li><c:out value="${line}"/></li>
                </c:forEach>
            </ul>
            <div class="form-actions">
                <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/schedule?step=6"><fmt:message key="examSessions.wizardBack"/></a>
                <form method="post" action="${ctx}/app/exam-sessions/schedule" class="inline"
                      onsubmit="return confirm('<fmt:message key="examSessions.confirmDiscard"/>');">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="cancel">
                    <button class="btn btn-ghost" type="submit"><fmt:message key="examSessions.wizardDiscard"/></button>
                </form>
                <form method="post" action="${ctx}/app/exam-sessions/schedule">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="create">
                    <button class="btn" type="submit" data-disable-on-submit><fmt:message key="examSessions.wizardSchedule"/></button>
                </form>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/filter-select.jspf" %>
<script src="${ctx}/assets/js/time-range.js?v=${applicationScope.assetVersion}"></script>
<script src="${ctx}/assets/js/session-date-time.js?v=${applicationScope.assetVersion}"></script>

<script>
(function () {
    var confirm = document.querySelector("[data-room-confirm]");
    if (!confirm) return;
    var hint = document.querySelector("[data-room-choice-hint]");
    function refresh() {
        var radios = Array.prototype.slice.call(
            document.querySelectorAll('input[type="radio"][name="roomId"]'));
        var chosen = radios.some(function (radio) { return radio.checked && !radio.disabled; });
        confirm.disabled = !chosen;
        if (hint) hint.hidden = chosen;
        radios.forEach(function (radio) {
            var card = radio.closest(".room-choice");
            if (card) card.classList.toggle("is-selected", radio.checked);
        });
    }
    document.addEventListener("change", refresh);
    refresh();
})();
</script>

<script>
(function () {
    document.querySelectorAll("[data-disable-on-submit]").forEach(function (button) {
        if (button.form) button.form.addEventListener("submit", function () { button.disabled = true; });
    });
    ["candidateId", "invigilatorId"].forEach(function (name) {
        var boxes = Array.prototype.slice.call(document.querySelectorAll('input[name="' + name + '"]'));
        if (!boxes.length) return;
        var count = document.querySelector('[data-checkbox-count="' + name + '"]');
        function refresh() {
            var selected = boxes.filter(function (box) { return box.checked; }).length;
            if (count) count.textContent = selected + " / " + boxes.length;
        }
        boxes.forEach(function (box) { box.addEventListener("change", function () {
            var card = box.closest(".invigilator-choice");
            if (card) card.classList.toggle("is-selected", box.checked);
            refresh();
        }); });
        refresh();
        var search = document.querySelector('[data-checkbox-search="' + name + '"]');
        if (search) search.addEventListener("input", function () {
            var query = search.value.trim().toLocaleLowerCase();
            boxes.forEach(function (box) {
                var item = box.closest("li");
                if (item) item.hidden = !!query && item.textContent.toLocaleLowerCase().indexOf(query) < 0;
            });
        });
        var all = document.querySelector('[data-check-all="' + name + '"]');
        var none = document.querySelector('[data-check-none="' + name + '"]');
        if (all) all.addEventListener("click", function () {
            boxes.forEach(function (box) { if (!box.disabled && !box.closest("li").hidden) box.checked = true; }); refresh();
        });
        if (none) none.addEventListener("click", function () {
            boxes.forEach(function (box) { box.checked = false; }); refresh();
        });
    });
})();
</script>

<script>
(function () {
    var form = document.querySelector("[data-wizard-form]");
    if (!form) return;
    document.querySelectorAll(".setup-steps a[href*='step=']").forEach(function (link) {
        link.addEventListener("click", function (event) {
            var match = /step=(\d)/.exec(link.getAttribute("href") || "");
            if (!match) return;
            event.preventDefault();
            var action = document.createElement("input");
            action.type = "hidden";
            action.name = "action";
            action.value = "goto:" + match[1];
            form.appendChild(action);
            form.noValidate = true;
            form.submit();
        });
    });
})();
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
