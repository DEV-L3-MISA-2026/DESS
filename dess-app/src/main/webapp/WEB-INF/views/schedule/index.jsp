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
                <div class="field">
                    <label for="wizardDateText" id="wizardDateLabel"><fmt:message key="examSessions.wizardDate"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                    <div class="date-picker" data-date-picker hidden>
                        <input id="wizardDateText" type="text" readonly autocomplete="off"
                               placeholder="<fmt:message key='examSessions.wizardPickDate'/>">
                        <button type="button" class="btn btn-ghost btn-sm" data-open-calendar
                                aria-label="<fmt:message key='examSessions.wizardPickDate'/>"
                                aria-expanded="false" aria-controls="wizardCalendar">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="4" width="18" height="17" rx="2"/>
                                <path d="M8 2v4M16 2v4M3 9h18"/>
                            </svg>
                        </button>
                        <button type="button" class="btn btn-ghost btn-sm" data-clear-date hidden><fmt:message key="examSessions.wizardClearDate"/></button>
                        <div class="calendar-pop" id="wizardCalendar" hidden>
                            <div class="calendar-nav">
                                <button type="button" class="btn btn-ghost btn-sm" data-prev-month
                                        aria-label="<fmt:message key='examSessions.wizardPrevMonth'/>">&larr;</button>
                                <p class="calendar-title" data-month-label role="status"></p>
                                <button type="button" class="btn btn-ghost btn-sm" data-next-month
                                        aria-label="<fmt:message key='examSessions.wizardNextMonth'/>">&rarr;</button>
                            </div>
                            <div class="cal-grid" data-cal-grid role="group"
                                 aria-label="<fmt:message key='examSessions.wizardDate'/>"></div>
                        </div>
                    </div>
                    <noscript>
                        <p class="hint"><fmt:message key="examSessions.noJsDate"/></p>
                        <label for="wizardStartsAtNoJs"><fmt:message key="examSessions.wizardStartTime"/></label>
                        <input id="wizardStartsAtNoJs" name="startsAt" type="datetime-local" required
                               value="<c:out value='${page.form.startsAt}'/>">
                        <label for="wizardEndsAtNoJs"><fmt:message key="examSessions.wizardEndTime"/></label>
                        <input id="wizardEndsAtNoJs" name="endsAt" type="datetime-local" required
                               value="<c:out value='${page.form.endsAt}'/>">
                    </noscript>
                    <input type="hidden" id="wizardStartsAt" name="startsAt"
                           value="<c:out value='${page.form.startsAt}'/>">
                    <input type="hidden" id="wizardEndsAt" name="endsAt"
                           value="<c:out value='${page.form.endsAt}'/>">
                    <input type="hidden" id="wizardEndManual" name="endManual"
                           value="<c:out value='${page.form.endManual}'/>">
                    <c:if test="${not empty page.errors.startsAt}">
                        <p class="field-error" id="wizardStartsAt-error"><c:out value="${page.errors.startsAt}"/></p>
                    </c:if>
                    <c:if test="${not empty page.errors.endsAt}">
                        <p class="field-error" id="wizardEndsAt-error"><c:out value="${page.errors.endsAt}"/></p>
                    </c:if>
                </div>
                <div class="field">
                    <span id="wizardStartLabel"><fmt:message key="examSessions.wizardStartTime"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></span>
                    <div class="time-row" role="group" aria-labelledby="wizardStartLabel">
                        <label class="visually-hidden" for="wizardStartHour"><fmt:message key="examSessions.wizardHour"/></label>
                        <select id="wizardStartHour" data-start-hour>
                            <c:forEach var="h" begin="0" end="23">
                                <option value="${h < 10 ? '0' : ''}${h}">${h < 10 ? '0' : ''}${h}</option>
                            </c:forEach>
                        </select>
                        <span aria-hidden="true">:</span>
                        <label class="visually-hidden" for="wizardStartMinute"><fmt:message key="examSessions.wizardMinute"/></label>
                        <select id="wizardStartMinute" data-start-minute>
                            <c:forEach var="m" items="${[0, 15, 30, 45]}">
                                <option value="${m < 10 ? '0' : ''}${m}">${m < 10 ? '0' : ''}${m}</option>
                            </c:forEach>
                        </select>
                    </div>
                </div>
                <div class="field">
                    <span id="wizardEndLabel"><fmt:message key="examSessions.wizardEndTime"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></span>
                    <div class="time-row" role="group" aria-labelledby="wizardEndLabel">
                        <label class="visually-hidden" for="wizardEndHour"><fmt:message key="examSessions.wizardHour"/></label>
                        <select id="wizardEndHour" data-end-hour>
                            <c:forEach var="h" begin="0" end="23">
                                <option value="${h < 10 ? '0' : ''}${h}">${h < 10 ? '0' : ''}${h}</option>
                            </c:forEach>
                        </select>
                        <span aria-hidden="true">:</span>
                        <label class="visually-hidden" for="wizardEndMinute"><fmt:message key="examSessions.wizardMinute"/></label>
                        <select id="wizardEndMinute" data-end-minute>
                            <c:forEach var="m" items="${[0, 15, 30, 45]}">
                                <option value="${m < 10 ? '0' : ''}${m}">${m < 10 ? '0' : ''}${m}</option>
                            </c:forEach>
                        </select>
                    </div>
                </div>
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

<script>
(function () {
    "use strict";

    var form = document.querySelector("[data-wizard-slot]");

    if (!form) {
        return;
    }

    var picker = form.querySelector("[data-date-picker]");

    if (!picker) {
        return;
    }

    picker.hidden = false;

    var dateText = picker.querySelector("#wizardDateText");
    var openButton = picker.querySelector("[data-open-calendar]");
    var clearButton = picker.querySelector("[data-clear-date]");
    var popup = picker.querySelector("#wizardCalendar");
    var monthLabel = picker.querySelector("[data-month-label]");
    var grid = picker.querySelector("[data-cal-grid]");
    var prevButton = picker.querySelector("[data-prev-month]");
    var nextButton = picker.querySelector("[data-next-month]");
    var startsAt = form.querySelector("#wizardStartsAt");
    var endsAt = form.querySelector("#wizardEndsAt");
    var endManualInput = form.querySelector("#wizardEndManual");
    var endManual = !!endManualInput && endManualInput.value === "1";
    var startHour = form.querySelector("[data-start-hour]");
    var startMinute = form.querySelector("[data-start-minute]");
    var endHour = form.querySelector("[data-end-hour]");
    var endMinute = form.querySelector("[data-end-minute]");
    var lang = document.documentElement.lang || "fr";
    var todayParts = new Intl.DateTimeFormat("en-CA", {
        timeZone: "Indian/Antananarivo", year: "numeric", month: "2-digit", day: "2-digit"
    }).format(new Date()).split("-");
    var todayY = +todayParts[0];
    var todayM = +todayParts[1] - 1;
    var todayD = +todayParts[2];
    var viewY = todayY;
    var viewM = todayM;
    var selected = null;

    function pad(value) {
        return (value < 10 ? "0" : "") + value;
    }

    function isoDay(year, month, day) {
        return year + "-" + pad(month + 1) + "-" + pad(day);
    }

    function parseMoment(text) {
        var match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/.exec(text || "");

        if (!match) {
            return null;
        }

        return {
            date: match[1] + "-" + match[2] + "-" + match[3],
            hour: match[4],
            minute: match[5]
        };
    }

    function setSelect(select, value) {
        if (!select) {
            return;
        }

        for (var i = 0; i < select.options.length; i++) {
            if (select.options[i].value === value) {
                select.selectedIndex = i;
                return;
            }
        }
    }

    function syncHidden() {
        if (!selected) {
            startsAt.value = "";
            endsAt.value = "";
            return;
        }

        startsAt.value = selected + "T" + startHour.value + ":" + startMinute.value;
        endsAt.value = selected + "T" + endHour.value + ":" + endMinute.value;
    }

    function fullDateLabel(iso) {
        var parts = iso.split("-");
        var date = new Date(Date.UTC(+parts[0], +parts[1] - 1, +parts[2]));

        return new Intl.DateTimeFormat(lang, {
            weekday: "long",
            day: "numeric",
            month: "long",
            year: "numeric",
            timeZone: "UTC"
        }).format(date);
    }

    function refreshText() {
        if (selected) {
            dateText.value = fullDateLabel(selected);
            clearButton.hidden = false;
        } else {
            dateText.value = "";
            clearButton.hidden = true;
        }
    }

    function isDisabled(year, month, day) {
        if (year < todayY
                || (year === todayY && month < todayM)
                || (year === todayY && month === todayM && day < todayD)) {
            return true;
        }

        var weekday = new Date(Date.UTC(year, month, day)).getUTCDay();

        return weekday === 0 || weekday === 6;
    }

    function render() {
        monthLabel.textContent = new Intl.DateTimeFormat(lang, {
            month: "long",
            year: "numeric",
            timeZone: "UTC"
        }).format(new Date(Date.UTC(viewY, viewM, 1)));

        prevButton.disabled = viewY < todayY
            || (viewY === todayY && viewM <= todayM);

        while (grid.firstChild) {
            grid.removeChild(grid.firstChild);
        }

        var monday = new Date(Date.UTC(2026, 11, 14));

        for (var d = 0; d < 7; d++) {
            var head = document.createElement("span");
            head.className = "cal-dow";
            head.setAttribute("aria-hidden", "true");
            head.textContent = new Intl.DateTimeFormat(lang, {
                weekday: "short",
                timeZone: "UTC"
            }).format(new Date(monday.getTime() + d * 86400000));
            grid.appendChild(head);
        }

        var first = (new Date(Date.UTC(viewY, viewM, 1)).getUTCDay() + 6) % 7;
        var days = new Date(Date.UTC(viewY, viewM + 1, 0)).getUTCDate();

        for (var blank = 0; blank < first; blank++) {
            grid.appendChild(document.createElement("span"));
        }

        for (var day = 1; day <= days; day++) {
            var button = document.createElement("button");
            button.type = "button";
            button.className = "dp-day";
            button.textContent = String(day);
            button.setAttribute("aria-label", fullDateLabel(isoDay(viewY, viewM, day)));

            if (isDisabled(viewY, viewM, day)) {
                button.disabled = true;
            } else {
                (function (picked) {
                    button.addEventListener("click", function () {
                        selected = picked;
                        refreshText();
                        syncHidden();
                        close();
                        var check = form.querySelector(
                            'button[name="action"][value="checkRooms"]');
                        if (check) check.click();
                    });
                })(isoDay(viewY, viewM, day));
            }

            if (selected === isoDay(viewY, viewM, day)) {
                button.classList.add("selected");
                button.setAttribute("aria-current", "date");
            }

            if (viewY === todayY && viewM === todayM && day === todayD) {
                button.classList.add("today");
            }

            grid.appendChild(button);
        }
    }

    function open() {
        popup.hidden = false;
        openButton.setAttribute("aria-expanded", "true");
        render();
    }

    function close() {
        popup.hidden = true;
        openButton.setAttribute("aria-expanded", "false");
    }

    openButton.addEventListener("click", function () {
        if (popup.hidden) {
            open();
        } else {
            close();
        }
    });

    clearButton.addEventListener("click", function () {
        selected = null;
        refreshText();
        syncHidden();
        dateText.focus();
    });

    prevButton.addEventListener("click", function () {
        viewM -= 1;

        if (viewM < 0) {
            viewM = 11;
            viewY -= 1;
        }

        render();
    });

    nextButton.addEventListener("click", function () {
        viewM += 1;

        if (viewM > 11) {
            viewM = 0;
            viewY += 1;
        }

        render();
    });

    [startHour, startMinute, endHour, endMinute].forEach(function (select) {
        select.addEventListener("change", syncHidden);
    });
    // Initial setting only, never a lock: while the user has not
    // changed the end themselves, the end equals start plus the
    // official exam duration and follows start changes. As soon as
    // the end is changed by hand, it is kept exactly.
    function proposeEndFromDuration() {
        if (endManual) return;
        var duration = parseInt(form.getAttribute("data-duration-minutes") || "0", 10);
        if (!duration) return;
        var start = (+startHour.value) * 60 + (+startMinute.value);
        var end = start + duration;
        if (end >= 24 * 60) return;
        setSelect(endHour, pad(Math.floor(end / 60)));
        if (window.DessTimeRange) {
            window.DessTimeRange.ensureMinute(endMinute, end % 60);
        } else {
            setSelect(endMinute, pad(end % 60));
        }
        syncHidden();
    }
    [startHour, startMinute].forEach(function (select) {
        select.addEventListener("change", proposeEndFromDuration);
    });
    [endHour, endMinute].forEach(function (select) {
        select.addEventListener("change", function () {
            endManual = true;
            if (endManualInput) endManualInput.value = "1";
        });
    });
    function enforceRange(changed) {
        if (!window.DessTimeRange) return false;
        var start = (+startHour.value) * 60 + (+startMinute.value);
        var end = (+endHour.value) * 60 + (+endMinute.value);
        var adjusted = false;
        if (end <= start) {
            if (changed === endHour
                    && Math.floor(end / 60) === Math.floor(start / 60)) {
                var endMinutes = window.DessTimeRange.endMinuteValues(
                    start, Math.floor(end / 60), end % 60);
                if (endMinutes.length) {
                    end = Math.floor(end / 60) * 60 + endMinutes[0];
                } else {
                    start = window.DessTimeRange.adjustStart(start, end);
                }
            } else if (changed === startHour
                    && Math.floor(start / 60) === Math.floor(end / 60)) {
                var startMinutes = window.DessTimeRange.startMinuteValues(
                    end, Math.floor(start / 60), start % 60);
                if (startMinutes.length) {
                    start = Math.floor(start / 60) * 60
                        + startMinutes[startMinutes.length - 1];
                } else {
                    end = window.DessTimeRange.adjustEnd(start, end);
                }
            } else if (changed === endHour || changed === endMinute) {
                start = window.DessTimeRange.adjustStart(start, end);
            } else {
                end = window.DessTimeRange.adjustEnd(start, end);
            }
            adjusted = true;
        }
        var startH = Math.floor(start / 60), startM = start % 60;
        var endH = Math.floor(end / 60), endM = end % 60;
        window.DessTimeRange.rebuild(startHour,
            window.DessTimeRange.startHourValues(end, startM), startH);
        window.DessTimeRange.rebuild(startMinute,
            window.DessTimeRange.startMinuteValues(end, startH, startM), startM);
        window.DessTimeRange.rebuild(endHour,
            window.DessTimeRange.endHourValues(start, endM), endH);
        window.DessTimeRange.rebuild(endMinute,
            window.DessTimeRange.endMinuteValues(start, endH, endM), endM);
        syncHidden();
        return adjusted;
    }
    var reclassifyTimer = null;
    [startHour, startMinute, endHour, endMinute].forEach(function (select) {
        select.addEventListener("change", function () {
            enforceRange(select);
            syncHidden();
            if (!selected || !startsAt.value || !endsAt.value
                    || endsAt.value <= startsAt.value) return;
            window.clearTimeout(reclassifyTimer);
            reclassifyTimer = window.setTimeout(function () {
                var check = form.querySelector(
                    'button[name="action"][value="checkRooms"]');
                if (check) check.click();
            }, 500);
        });
    });

    document.addEventListener("click", function (event) {
        if (!popup.hidden && !picker.contains(event.target)) {
            close();
        }
    });

    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && !popup.hidden) {
            close();
            dateText.focus();
        }
    });

    form.addEventListener("submit", function (event) {
        if (startsAt.value && endsAt.value && endsAt.value <= startsAt.value) {
            event.preventDefault();

            var message = form.getAttribute("data-end-before-start") || "Invalid range.";
            var error = form.querySelector("#wizardEndsAt-error");

            if (!error) {
                error = document.createElement("p");
                error.className = "field-error";
                error.id = "wizardEndsAt-error";
                error.setAttribute("data-generated", "1");
                endsAtFieldParent().appendChild(error);
            }

            error.textContent = message;
            error.scrollIntoView();
        }
    });

    function endsAtFieldParent() {
        var endField = endHour;

        while (endField && !endField.classList.contains("field")) {
            endField = endField.parentNode;
        }

        return endField || form;
    }

    (function init() {
        var start = parseMoment(startsAt.value);
        var end = parseMoment(endsAt.value);

        if (start) {
            selected = start.date;
            setSelect(startHour, start.hour);
            if (window.DessTimeRange) {
                window.DessTimeRange.ensureMinute(startMinute, +start.minute);
            } else {
                setSelect(startMinute, start.minute);
            }
        } else {
            setSelect(startHour, "09");
            setSelect(startMinute, "00");
        }

        if (end) {
            if (!selected) {
                selected = end.date;
            }

            setSelect(endHour, end.hour);
            if (window.DessTimeRange) {
                window.DessTimeRange.ensureMinute(endMinute, +end.minute);
            } else {
                setSelect(endMinute, end.minute);
            }
        } else {
            setSelect(endHour, "11");
            setSelect(endMinute, "00");
        }

        // A fresh draft, a changed exam or an older remembered range
        // starts from the official duration: for example a 60 minute
        // exam at 09:00 ends at 10:00, not 11:00. A manual end and an
        // applied proposal arrive with the flag set and stay untouched.
        proposeEndFromDuration();
        refreshText();
        syncHidden();
        if (enforceRange(null) && selected) {
            var check = form.querySelector(
                'button[name="action"][value="checkRooms"]');
            if (check) check.click();
        }
    })();
})();
</script>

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
