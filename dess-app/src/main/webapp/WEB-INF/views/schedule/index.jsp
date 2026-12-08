<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<nav aria-label="Scheduling steps">
    <ol class="setup-steps">
        <c:forEach var="item" items="${[1, 2, 3, 4, 5]}">
            <li class="${item == page.step ? 'current' : item < page.step ? 'done' : ''}">
                <c:choose>
                    <c:when test="${item < page.step}">
                        <a href="${ctx}/app/exam-sessions/schedule?step=${item}">
                            <span class="setup-step-number">${item}</span>
                        </a>
                    </c:when>
                    <c:otherwise>
                        <span <c:if test="${item == page.step}">aria-current="step"</c:if>>
                            <span class="setup-step-number">${item}</span>
                        </span>
                    </c:otherwise>
                </c:choose>
            </li>
        </c:forEach>
    </ol>
</nav>

<section class="panel" aria-labelledby="wizard-title">
    <h2 class="section-title" id="wizard-title"><c:out value="${page.stepTitle}"/></h2>
    <p class="panel-note"><c:out value="${page.countLabel}"/></p>

    <c:if test="${not empty page.recap}">
        <ul class="import-list">
            <c:forEach var="line" items="${page.recap}">
                <li><c:out value="${line}"/></li>
            </c:forEach>
        </ul>
    </c:if>

    <c:if test="${not empty page.errors.form}">
        <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
    </c:if>
    <c:set var="validationErrors" value="${page.errors}"/>
    <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

    <c:choose>
        <%-- Step 1: assessment --%>
        <c:when test="${page.step == 1}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="next1">
                <div class="field">
                    <label for="wizardAssessmentFilter">Filter assessments</label>
                    <input id="wizardAssessmentFilter" type="text" data-filters="wizardAssessmentId"
                           autocomplete="off" placeholder="Type to narrow the list">
                    <p class="hint" data-filter-count-for="wizardAssessmentId"></p>
                    <label for="wizardAssessmentId">Assessment <span class="req" aria-hidden="true">*</span></label>
                    <select id="wizardAssessmentId" name="assessmentId" required
                            <c:if test="${not empty page.errors.assessmentId}">aria-invalid="true" aria-describedby="wizardAssessmentId-error"</c:if>>
                        <option value="">Choose an assessment</option>
                        <c:forEach var="assessment" items="${page.options}">
                            <option value="${assessment.value}" ${assessment.selectedAttribute}><c:out value="${assessment.label}"/></option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty page.errors.assessmentId}">
                        <p class="field-error" id="wizardAssessmentId-error"><c:out value="${page.errors.assessmentId}"/></p>
                    </c:if>
                </div>
                <div class="form-actions span-2">
                    <button class="btn" type="submit">Continue to room and time</button>
                </div>
            </form>
        </c:when>

        <%-- Step 2: room and time --%>
        <c:when test="${page.step == 2}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="next2">
                <div class="field">
                    <label for="wizardRoomFilter">Filter rooms</label>
                    <input id="wizardRoomFilter" type="text" data-filters="wizardRoomId"
                           autocomplete="off" placeholder="Type to narrow the list">
                    <p class="hint" data-filter-count-for="wizardRoomId"></p>
                    <label for="wizardRoomId">Room <span class="req" aria-hidden="true">*</span></label>
                    <select id="wizardRoomId" name="roomId" required
                            <c:if test="${not empty page.errors.roomId}">aria-invalid="true" aria-describedby="wizardRoomId-error"</c:if>>
                        <option value="">Choose a room</option>
                        <c:forEach var="room" items="${page.options}">
                            <option value="${room.value}" ${room.selectedAttribute}><c:out value="${room.label}"/></option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty page.errors.roomId}">
                        <p class="field-error" id="wizardRoomId-error"><c:out value="${page.errors.roomId}"/></p>
                    </c:if>
                </div>
                <div class="field">
                    <label for="wizardStartsAt">Starts (UTC) <span class="req" aria-hidden="true">*</span></label>
                    <input id="wizardStartsAt" name="startsAt" type="datetime-local" required
                           value="<c:out value='${page.form.startsAt}'/>"
                           <c:if test="${not empty page.errors.startsAt}">aria-invalid="true" aria-describedby="wizardStartsAt-error"</c:if>>
                    <c:if test="${not empty page.errors.startsAt}">
                        <p class="field-error" id="wizardStartsAt-error"><c:out value="${page.errors.startsAt}"/></p>
                    </c:if>
                </div>
                <div class="field">
                    <label for="wizardEndsAt">Ends (UTC) <span class="req" aria-hidden="true">*</span></label>
                    <input id="wizardEndsAt" name="endsAt" type="datetime-local" required
                           value="<c:out value='${page.form.endsAt}'/>"
                           <c:if test="${not empty page.errors.endsAt}">aria-invalid="true" aria-describedby="wizardEndsAt-error"</c:if>>
                    <c:if test="${not empty page.errors.endsAt}">
                        <p class="field-error" id="wizardEndsAt-error"><c:out value="${page.errors.endsAt}"/></p>
                    </c:if>
                </div>
                <div class="form-actions span-2">
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/schedule?step=1">Back</a>
                    <button class="btn" type="submit">Continue to candidates</button>
                </div>
            </form>
        </c:when>

        <%-- Step 3: candidates --%>
        <c:when test="${page.step == 3}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="stack">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="next3">
                <p class="hint">Only eligible students are listed. Tick everyone who sits
                this session, or nobody for a session without candidates yet.</p>
                <c:if test="${not empty page.errors.candidates}">
                    <p class="field-error"><c:out value="${page.errors.candidates}"/></p>
                </c:if>
                <c:choose>
                    <c:when test="${empty page.options}">
                        <p class="hint">No eligible student for this assessment.</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="checkbox-list">
                            <c:forEach var="candidate" items="${page.options}">
                                <li>
                                    <label>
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
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/schedule?step=2">Back</a>
                    <button class="btn" type="submit">Continue to invigilators</button>
                </div>
            </form>
        </c:when>

        <%-- Step 4: invigilators --%>
        <c:when test="${page.step == 4}">
            <form method="post" action="${ctx}/app/exam-sessions/schedule" class="stack">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="next4">
                <p class="hint">Only teachers can invigilate.</p>
                <c:if test="${not empty page.errors.invigilators}">
                    <p class="field-error"><c:out value="${page.errors.invigilators}"/></p>
                </c:if>
                <ul class="checkbox-list">
                    <c:forEach var="teacher" items="${page.options}">
                        <li>
                            <label>
                                <input type="checkbox" name="invigilatorId"
                                       value="${teacher.value}" ${teacher.selected ? 'checked' : ''}>
                                <c:out value="${teacher.label}"/>
                            </label>
                        </li>
                    </c:forEach>
                </ul>
                <div class="form-actions">
                    <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/schedule?step=3">Back</a>
                    <button class="btn" type="submit">Continue to review</button>
                </div>
            </form>
        </c:when>

        <%-- Step 5: review --%>
        <c:otherwise>
            <ul class="import-list">
                <c:forEach var="line" items="${page.review}">
                    <li><c:out value="${line}"/></li>
                </c:forEach>
            </ul>
            <div class="form-actions">
                <a class="btn btn-ghost" href="${ctx}/app/exam-sessions/schedule?step=4">Back</a>
                <form method="post" action="${ctx}/app/exam-sessions/schedule" class="inline">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="cancel">
                    <button class="btn btn-ghost" type="submit">Discard</button>
                </form>
                <form method="post" action="${ctx}/app/exam-sessions/schedule" class="inline">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="create">
                    <button class="btn" type="submit">Schedule session</button>
                </form>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/filter-select.jspf" %>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
