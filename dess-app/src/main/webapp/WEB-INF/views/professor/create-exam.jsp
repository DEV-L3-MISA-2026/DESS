<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="professor-create-exam-title">
    <h2 class="section-title" id="professor-create-exam-title">
        <c:choose>
            <c:when test="${page.retake}"><fmt:message key="professor.createRetake.title"/></c:when>
            <c:otherwise><fmt:message key="professor.createExam.title"/></c:otherwise>
        </c:choose>
    </h2>
    <c:if test="${not empty page.course}"><p class="panel-note"><strong><c:out value="${page.course}"/></strong></p></c:if>
    <p class="panel-note"><c:out value="${page.hierarchy}"/></p>
    <c:if test="${page.retake}">
        <p class="panel-note"><fmt:message key="professor.createRetake.original"/> : <c:out value="${page.originalTitle}"/></p>
        <p class="hint"><fmt:message key="professor.createRetake.hint"/></p>
    </c:if>
    <c:if test="${not page.retake}">
        <p class="hint"><fmt:message key="professor.createExam.hint"/></p>
    </c:if>
    <c:if test="${not empty page.errors.form}">
        <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
    </c:if>
    <c:set var="validationErrors" value="${page.errors}"/>
    <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

    <form method="post" action="${ctx}/app/professor/create-exam" class="grid">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="offeringId" id="offeringId" value="${page.offeringId}">
        <div class="field span-2">
            <label for="taughtCourseSearch">Cours enseign&eacute; <span class="req" aria-hidden="true">*</span></label>
            <input id="taughtCourseSearch" type="search" list="taughtCourses" autocomplete="off"
                   placeholder="Saisissez pour rechercher un cours enseign&eacute;"
                   value="<c:out value='${page.course}'/>" required>
            <datalist id="taughtCourses">
                <c:forEach var="course" items="${page.courseOptions}">
                    <option value="<c:out value='${course.label}'/>" data-offering-id="${course.value}"></option>
                </c:forEach>
            </datalist>
            <p class="hint">Seuls les cours que vous enseignez sont propos&eacute;s.</p>
        </div>
        <c:if test="${page.retake}">
            <input type="hidden" name="retakeOf" value="${page.retakeOfId}">
        </c:if>

        <c:if test="${not page.retake}">
            <div class="field">
                <label for="studentGroupId"><fmt:message key="professor.createExam.group"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <select id="studentGroupId" name="studentGroupId" required
                        <c:if test="${not empty page.errors.studentGroupId}">aria-invalid="true" aria-describedby="studentGroupId-error"</c:if>>
                    <option value=""><fmt:message key="professor.createExam.chooseGroup"/></option>
                    <c:forEach var="group" items="${page.groupOptions}">
                        <option value="${group.value}" ${group.selectedAttribute}><c:out value="${group.label}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty page.errors.studentGroupId}">
                    <p class="field-error" id="studentGroupId-error"><c:out value="${page.errors.studentGroupId}"/></p>
                </c:if>
            </div>
        </c:if>

        <div class="field">
            <label for="title"><fmt:message key="assessments.titleColumn"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
            <input id="title" name="title" type="text" required maxlength="200"
                   value="<c:out value='${page.form.title}'/>"
                   <c:if test="${not empty page.errors.title}">aria-invalid="true" aria-describedby="title-error"</c:if>>
            <c:if test="${not empty page.errors.title}">
                <p class="field-error" id="title-error"><c:out value="${page.errors.title}"/></p>
            </c:if>
        </div>

        <c:choose>
            <c:when test="${page.retake}">
                <div class="field">
                    <label for="type"><fmt:message key="assessments.type"/></label>
                    <input id="type" name="type" type="text" readonly
                           value="<c:out value='${page.form.typeLabel}'/>">
                </div>
            </c:when>
            <c:otherwise>
                <div class="field">
                    <label for="type"><fmt:message key="assessments.type"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                    <select id="type" name="type" required
                            <c:if test="${not empty page.errors.type}">aria-invalid="true" aria-describedby="type-error"</c:if>>
                        <option value=""><fmt:message key="assessments.chooseType"/></option>
                        <c:forEach var="option" items="${page.typeOptions}">
                            <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty page.errors.type}">
                        <p class="field-error" id="type-error"><c:out value="${page.errors.type}"/></p>
                    </c:if>
                </div>
            </c:otherwise>
        </c:choose>

        <div class="field">
            <label for="maximumScore"><fmt:message key="assessments.maximumScore"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
            <input id="maximumScore" name="maximumScore" type="number" required
                   min="0.01" max="9999.99" step="0.01"
                   value="<c:out value='${page.form.maximumScore}'/>"
                   <c:if test="${not empty page.errors.maximumScore}">aria-invalid="true" aria-describedby="maximumScore-error"</c:if>>
            <p class="hint"><fmt:message key="assessments.maximumScoreHint"/></p>
            <c:if test="${not empty page.errors.maximumScore}">
                <p class="field-error" id="maximumScore-error"><c:out value="${page.errors.maximumScore}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="durationMinutes"><fmt:message key="assessments.durationMinutes"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
            <input id="durationMinutes" name="durationMinutes" type="number" required
                   min="1" step="1"
                   value="<c:out value='${page.form.durationMinutes}'/>"
                   <c:if test="${not empty page.errors.durationMinutes}">aria-invalid="true" aria-describedby="durationMinutes-error"</c:if>>
            <p class="hint"><fmt:message key="assessments.durationHint"/></p>
            <c:if test="${not empty page.errors.durationMinutes}">
                <p class="field-error" id="durationMinutes-error"><c:out value="${page.errors.durationMinutes}"/></p>
            </c:if>
        </div>

        <div class="form-actions">
            <button class="btn btn-primary" type="submit" data-disable-on-submit>
                <c:choose>
                    <c:when test="${page.retake}"><fmt:message key="assessments.createRetakeAction"/></c:when>
                    <c:otherwise><fmt:message key="professor.createExam.submit"/></c:otherwise>
                </c:choose>
            </button>
            <a class="btn btn-ghost" href="${ctx}/app/professor/courses"><fmt:message key="common.cancel"/></a>
            <script>
            (function(){var input=document.getElementById('taughtCourseSearch');var hidden=document.getElementById('offeringId');var options=Array.from(document.querySelectorAll('#taughtCourses option'));function sync(){var match=options.find(function(o){return o.value===input.value;});hidden.value=match?match.dataset.offeringId:'';if(match&&match.dataset.offeringId!=='${page.offeringId}'){window.location.href='${ctx}/app/professor/create-exam?offeringId='+encodeURIComponent(match.dataset.offeringId);}}input.addEventListener('change',sync);input.addEventListener('input',function(){var match=options.find(function(o){return o.value===input.value;});hidden.value=match?match.dataset.offeringId:'';});})();
            </script>
        </div>
    </form>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
