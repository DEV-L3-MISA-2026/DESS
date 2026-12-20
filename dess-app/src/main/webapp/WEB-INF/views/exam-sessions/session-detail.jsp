<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="session-detail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="session-detail-title"><c:out value="${page.assessmentTitle}"/></h2>
            <p class="panel-note"><c:out value="${page.courseLabel}"/></p>
            <p class="panel-note"><fmt:message key="examSessions.localTimeNote"/></p>
        </div>
        <div class="form-actions compact">
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/exam?assessmentId=${page.assessmentId}"><fmt:message key="examSessions.backToExam"/></a>
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/sessions"><fmt:message key="examSessions.backToSessions"/></a>
        </div>
    </div>
    <c:if test="${not empty page.errors.form}">
        <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
    </c:if>
    <c:if test="${page.cancelled}">
        <div class="flash warning" role="status"><fmt:message key="examSessions.readOnlyCancelled"/> <c:out value="${page.cancelledLabel}"/></div>
    </c:if>
    <dl class="detail-grid" data-session-summary>
        <div><dt><fmt:message key="scheduling.rooms"/></dt><dd><c:out value="${page.roomLabel}"/></dd></div>
        <div><dt><fmt:message key="scheduling.starts"/></dt><dd class="mono"><c:out value="${page.startsAtLabel}"/></dd></div>
        <div><dt><fmt:message key="scheduling.ends"/></dt><dd class="mono"><c:out value="${page.endsAtLabel}"/></dd></div>
        <div><dt><fmt:message key="examSessions.candidates"/></dt><dd><c:out value="${page.candidateCount}"/></dd></div>
        <div><dt>Surveillants</dt><dd><c:out value="${page.invigilatorCount}"/></dd></div>
        <div><dt>Pr&eacute;sences</dt><dd><c:out value="${page.presenceCounters}"/></dd></div>
    </dl>
    <c:if test="${page.section == 'hub'}">
    <nav class="menu-grid" data-session-hub aria-label="Session">
        <a class="menu-card" href="${ctx}/app/exam-sessions/detail?sessionId=${page.sessionId}&amp;section=candidates">
            <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="9" cy="8" r="3.5"/><path d="M3 20c.8-3.2 3-5 6-5s5.2 1.8 6 5"/><path d="M16 5.5a3.5 3.5 0 0 1 0 6.5M18.5 15.5c1.4.7 2.3 2.2 2.7 4.5"/></svg>
            <span class="menu-card-title">Candidats</span>
            <span class="menu-card-note"><c:out value="${page.candidateCount}"/> candidats &eacute;ligibles rattach&eacute;s &agrave; cette session.</span>
        </a>
        <a class="menu-card" href="${ctx}/app/exam-sessions/seating?sessionId=${page.sessionId}">
            <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 4h16M4 8h16"/><rect x="5" y="12" width="5" height="5" rx="1"/><rect x="14" y="12" width="5" height="5" rx="1"/><path d="M7.5 17v3M16.5 17v3"/></svg>
            <span class="menu-card-title">Places</span>
            <span class="menu-card-note">Plan de salle en ic&ocirc;nes, <c:out value="${page.candidateCount}"/> candidats, <c:out value="${page.roomLabel}"/>.</span>
        </a>
        <a class="menu-card" href="${ctx}/app/exam-sessions/detail?sessionId=${page.sessionId}&amp;section=invigilators">
            <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3l7 3v5c0 4.5-3 8.5-7 10-4-1.5-7-5.5-7-10V6Z"/><path d="m9 12 2 2 4-4"/></svg>
            <span class="menu-card-title">Surveillants</span>
            <span class="menu-card-note"><c:out value="${page.invigilatorCount}"/> surveillants confirm&eacute;s pour cette session.</span>
        </a>
        <a class="menu-card" href="${ctx}/app/exam-sessions/attendance?sessionId=${page.sessionId}">
            <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 3.5h6M9 12l2 2 4-4"/></svg>
            <span class="menu-card-title">Pr&eacute;sences</span>
            <span class="menu-card-note">Scan, appel et compteurs. <c:out value="${page.presenceCounters}"/></span>
        </a>
        <a class="menu-card" href="${ctx}/app/results/entry?sessionId=${page.sessionId}">
            <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 3v18h18"/><path d="m7 14 4-4 4 4 5-6"/></svg>
            <span class="menu-card-title">R&eacute;sultats</span>
            <span class="menu-card-note">Saisie et publication pour <c:out value="${page.candidateCount}"/> candidats.</span>
        </a>
        <a class="menu-card" href="${ctx}/app/exam-sessions/detail?sessionId=${page.sessionId}&amp;section=reschedule">
            <svg class="menu-card-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 9h18"/><path d="M12 12v4l3 2"/></svg>
            <span class="menu-card-title">Reprogrammer</span>
            <span class="menu-card-note">Date, heure et salle. D&eacute;but actuel : <c:out value="${page.startsAtLabel}"/>.</span>
        </a>
    </nav>
    </c:if>
    <c:if test="${page.section != 'hub'}">
        <p><a href="${ctx}/app/exam-sessions/detail?sessionId=${page.sessionId}">Retour d&eacute;tail session</a></p>
    </c:if>
</section>

<c:if test="${page.section == 'candidates'}">
<section class="panel" id="candidates" aria-labelledby="session-candidates-title">
    <h2 class="section-title" id="session-candidates-title"><fmt:message key="examSessions.candidatesTitle"/></h2>
    <p class="panel-note"><fmt:message key="examSessions.candidatesDescription"/></p>
    <c:choose>
        <c:when test="${empty page.candidateOptions}">
            <p class="hint"><fmt:message key="examSessions.noEligibleCandidates"/></p>
        </c:when>
        <c:otherwise>
            <form method="post" action="${ctx}/app/exam-sessions/detail">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="updateCandidates">
                <input type="hidden" name="sessionId" value="${page.sessionId}">
                <div class="checkbox-toolbar">
                    <div class="field">
                        <label for="detail-candidate-search"><fmt:message key="examSessions.searchPeople"/></label>
                        <input id="detail-candidate-search" type="search" data-checkbox-search="candidateId">
                    </div>
                    <p role="status" data-checkbox-count="candidateId"></p>
                    <c:if test="${canWrite}">
                        <button type="button" class="btn btn-ghost btn-sm" data-check-all="candidateId"><fmt:message key="examSessions.selectAll"/></button>
                        <button type="button" class="btn btn-ghost btn-sm" data-check-none="candidateId"><fmt:message key="examSessions.selectNone"/></button>
                    </c:if>
                </div>
                <ul class="checkbox-list">
                    <c:forEach var="candidate" items="${page.candidateOptions}">
                        <li><label class="checkbox">
                            <input type="checkbox" name="candidateId" value="${candidate.value}"
                                   ${candidate.selected ? 'checked' : ''} ${canWrite ? '' : 'disabled'}>
                            <span><c:out value="${candidate.label}"/></span>
                        </label></li>
                    </c:forEach>
                </ul>
                <c:if test="${canWrite}">
                    <button class="btn" type="submit" data-disable-on-submit><fmt:message key="examSessions.updateCandidates"/></button>
                </c:if>
            </form>
        </c:otherwise>
    </c:choose>
</section>
</c:if>

<c:if test="${page.section == 'invigilators'}">
<section class="panel" aria-labelledby="session-invigilators-title">
    <h2 class="section-title" id="session-invigilators-title"><fmt:message key="examSessions.invigilators"/></h2>
    <form method="post" action="${ctx}/app/exam-sessions/detail">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="updateInvigilators">
        <input type="hidden" name="sessionId" value="${page.sessionId}">
        <div class="checkbox-toolbar">
            <div class="field">
                <label for="detail-invigilator-search"><fmt:message key="examSessions.searchPeople"/></label>
                <input id="detail-invigilator-search" type="search" data-checkbox-search="invigilatorId">
            </div>
            <p role="status" data-checkbox-count="invigilatorId"></p>
        </div>
        <ul class="invigilator-choice-list">
            <c:forEach var="teacher" items="${page.invigilatorOptions}">
                <li>
                    <label class="invigilator-choice state-${teacher.state} ${teacher.selected ? 'is-selected' : ''} ${teacher.selectable ? '' : 'is-blocked'}">
                        <span class="invigilator-choice-head">
                            <input type="checkbox" name="invigilatorId" value="${teacher.value}"
                                   ${teacher.selected ? 'checked' : ''}
                                   ${(canWrite and not teacher.checkboxDisabled) ? '' : 'disabled'}>
                            <span class="invigilator-choice-name"><c:out value="${teacher.name}"/></span>
                            <span class="invigilator-state-badge state-${teacher.state}"><c:out value="${teacher.stateLabel}"/></span>
                        </span>
                        <span class="invigilator-choice-detail"><c:out value="${teacher.detail}"/></span>
                        <span class="invigilator-choice-load"><c:out value="${teacher.loadLabel}"/></span>
                    </label>
                </li>
            </c:forEach>
        </ul>
        <c:if test="${canWrite}">
            <button class="btn" type="submit" data-disable-on-submit><fmt:message key="examSessions.updateInvigilators"/></button>
        </c:if>
    </form>
</section>
</c:if>

<c:if test="${page.section == 'presences'}">
<section class="panel" aria-labelledby="session-presences-title">
    <h2 class="section-title" id="session-presences-title">Présences</h2>
    <c:if test="${page.presenceFinal}"><p class="flash info">Bilan final</p></c:if>
    <p role="status"><c:out value="${page.presenceCounters}"/></p>
    <form method="get" action="${ctx}/app/exam-sessions/detail" class="dess-exam-filters" data-auto-filter>
        <input type="hidden" name="sessionId" value="${page.sessionId}">
        <input type="hidden" name="section" value="presences">
        <div class="field"><label for="presence-q">Recherche</label>
            <input id="presence-q" name="q" type="search"></div>
        <div class="field"><label for="presence-status">Statut</label>
            <select id="presence-status" name="status">
                <option value="">Tous</option><option>PRESENT</option>
                <option>LATE</option><option>ABSENT</option>
            </select></div>
        <button class="btn btn-sm" type="submit">Filtrer</button>
    </form>
    <ul class="checkbox-list">
        <c:forEach var="row" items="${page.presenceRows}"><li><c:out value="${row}"/></li></c:forEach>
    </ul>
    <p><a class="btn btn-ghost" href="${ctx}/app/exam-sessions/attendance?sessionId=${page.sessionId}">Scan, appel et compteurs</a></p>
</section>
</c:if>

<c:if test="${canWrite and page.section == 'reschedule'}">
<section class="panel" aria-labelledby="session-reschedule-title">
    <h2 class="section-title" id="session-reschedule-title"><fmt:message key="examSessions.rescheduleTitle"/></h2>
    <form method="post" action="${ctx}/app/exam-sessions/detail" class="grid">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="sessionId" value="${page.sessionId}">
        <div class="field">
            <label for="rescheduleStart"><fmt:message key="examSessions.newStart"/></label>
            <input id="rescheduleStart" name="startsAt" type="datetime-local" step="900" required value="${page.startsAtInput}">
        </div>
        <div class="field">
            <label for="rescheduleEnd"><fmt:message key="examSessions.newEnd"/></label>
            <input id="rescheduleEnd" name="endsAt" type="datetime-local" step="900" required value="${page.endsAtInput}">
        </div>
        <c:set var="availabilityPanel" value="${page.roomAvailability}"/>
        <c:set var="availabilityCheckAction" value="checkReschedule"/>
        <c:set var="availabilityProposeAction" value="proposeReschedule"/>
        <c:set var="availabilityProposalAction" value="applyRescheduleProposal"/>
        <%@ include file="/WEB-INF/views/components/room-availability.jspf" %>
        <div class="form-actions">
            <button class="btn" type="submit" name="action" value="reschedule"
                    data-room-confirm data-disable-on-submit><fmt:message key="examSessions.reschedule"/></button>
        </div>
    </form>
    <form method="post" action="${ctx}/app/exam-sessions/detail"
          onsubmit="return confirm('<fmt:message key="examSessions.confirmCancel"/>');">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="cancelSession">
        <input type="hidden" name="sessionId" value="${page.sessionId}">
        <button class="btn btn-danger" type="submit" data-disable-on-submit><fmt:message key="examSessions.cancelSession"/></button>
    </form>
</section>
</c:if>

<script>
(function () {
    var confirm = document.querySelector('[data-room-confirm]');
    if (confirm) {
        var radios = Array.prototype.slice.call(
            document.querySelectorAll('input[type="radio"][name="roomId"]'));
        var hint = document.querySelector('[data-room-choice-hint]');
        var refreshRoom = function () {
            var chosen = radios.some(function (radio) { return radio.checked && !radio.disabled; });
            confirm.disabled = !chosen;
            if (hint) hint.hidden = chosen;
            radios.forEach(function (radio) {
                var card = radio.closest('.room-choice');
                if (card) card.classList.toggle('is-selected', radio.checked);
            });
        };
        radios.forEach(function (radio) { radio.addEventListener('change', refreshRoom); });
        refreshRoom();
    }
    var startInput = document.getElementById('rescheduleStart');
    var endInput = document.getElementById('rescheduleEnd');
    function shiftLocal(value, minutes) {
        var date = new Date(value);
        if (isNaN(date)) return value;
        date.setMinutes(date.getMinutes() + minutes);
        var pad = function (n) { return (n < 10 ? '0' : '') + n; };
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-'
            + pad(date.getDate()) + 'T' + pad(date.getHours()) + ':'
            + pad(date.getMinutes());
    }
    function enforceReschedule(changed) {
        if (!startInput || !endInput || !startInput.value || !endInput.value) return;
        if (endInput.value <= startInput.value) {
            if (changed === endInput) startInput.value = shiftLocal(endInput.value, -15);
            else endInput.value = shiftLocal(startInput.value, 15);
        }
        endInput.min = shiftLocal(startInput.value, 15);
        startInput.max = shiftLocal(endInput.value, -15);
    }
    if (startInput && endInput) {
        startInput.addEventListener('change', function () { enforceReschedule(startInput); });
        endInput.addEventListener('change', function () { enforceReschedule(endInput); });
        enforceReschedule(null);
    }
    document.querySelectorAll('[data-disable-on-submit]').forEach(function (button) {
        if (button.form) button.form.addEventListener('submit', function () { button.disabled = true; });
    });
    ['candidateId', 'invigilatorId'].forEach(function (name) {
        var boxes = Array.prototype.slice.call(document.querySelectorAll('input[name="' + name + '"]'));
        var count = document.querySelector('[data-checkbox-count="' + name + '"]');
        function refresh() {
            if (count) count.textContent = boxes.filter(function (b) { return b.checked; }).length + ' / ' + boxes.length;
        }
        boxes.forEach(function (box) { box.addEventListener('change', refresh); });
        refresh();
        var search = document.querySelector('[data-checkbox-search="' + name + '"]');
        if (search) search.addEventListener('input', function () {
            var query = search.value.trim().toLocaleLowerCase();
            boxes.forEach(function (box) {
                var item = box.closest('li');
                if (item) item.hidden = !!query && item.textContent.toLocaleLowerCase().indexOf(query) < 0;
            });
        });
        var all = document.querySelector('[data-check-all="' + name + '"]');
        var none = document.querySelector('[data-check-none="' + name + '"]');
        if (all) all.addEventListener('click', function () {
            boxes.forEach(function (box) { if (!box.disabled && !box.closest('li').hidden) box.checked = true; }); refresh();
        });
        if (none) none.addEventListener('click', function () {
            boxes.forEach(function (box) { box.checked = false; }); refresh();
        });
    });
})();
</script>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
