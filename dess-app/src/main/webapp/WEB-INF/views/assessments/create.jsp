<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="create-exam-title">
    <h2 class="section-title" id="create-exam-title"><fmt:message key="assessments.createTitle"/></h2>
    <p class="hint"><fmt:message key="assessments.createHint"/></p>
    <c:if test="${not empty errors.form}">
        <div class="flash error" role="alert"><c:out value="${errors.form}"/></div>
    </c:if>

    <form method="post" action="${ctx}/app/assessments/create" class="grid">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="createAssessment">

        <div class="field field-search">
            <c:set var="searchId" value="courseId"/>
            <c:set var="searchName" value="courseId"/>
            <c:set var="searchScope" value="assessment-courses"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="assessments.ecue"/></c:set>
            <c:set var="searchRequired" value="true"/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${form.courseId}"/>
            <c:set var="searchValueLabel" value="${courseLabel}"/>
            <c:set var="searchError" value="${errors.courseId}"/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>

        <div class="field field-search">
            <c:set var="searchId" value="studentGroupId"/>
            <c:set var="searchName" value="studentGroupId"/>
            <c:set var="searchScope" value="groups"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="assessments.classGroup"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${form.studentGroupId}"/>
            <c:set var="searchValueLabel" value="${groupLabel}"/>
            <c:set var="searchError" value="${errors.studentGroupId}"/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>

        <div class="field">
            <label for="title"><fmt:message key="assessments.titleColumn"/> <span class="req" aria-hidden="true">*</span></label>
            <input id="title" name="title" type="text" required maxlength="200"
                   value="<c:out value='${form.title}'/>">
            <c:if test="${not empty errors.title}">
                <p class="field-error" id="title-error"><c:out value="${errors.title}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="type"><fmt:message key="assessments.type"/> <span class="req" aria-hidden="true">*</span></label>
            <select id="type" name="type" required>
                <option value=""><fmt:message key="assessments.chooseType"/></option>
                <c:forEach var="option" items="${typeOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
            <c:if test="${not empty errors.type}">
                <p class="field-error" id="type-error"><c:out value="${errors.type}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="maximumScore"><fmt:message key="assessments.maximumScore"/> <span class="req" aria-hidden="true">*</span></label>
            <input id="maximumScore" name="maximumScore" type="number" required
                   min="0.01" max="9999.99" step="0.01"
                   value="<c:out value='${form.maximumScore}'/>">
            <p class="hint"><fmt:message key="assessments.maximumScoreHint"/></p>
            <c:if test="${not empty errors.maximumScore}">
                <p class="field-error" id="maximumScore-error"><c:out value="${errors.maximumScore}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="durationMinutes"><fmt:message key="assessments.durationMinutes"/> <span class="req" aria-hidden="true">*</span></label>
            <input id="durationMinutes" name="durationMinutes" type="number" required
                   min="1" step="1" value="<c:out value='${form.durationMinutes}'/>">
            <p class="hint"><fmt:message key="assessments.durationHint"/></p>
            <c:if test="${not empty errors.durationMinutes}">
                <p class="field-error" id="durationMinutes-error"><c:out value="${errors.durationMinutes}"/></p>
            </c:if>
        </div>

        <div class="form-actions">
            <button class="btn btn-primary" type="submit" data-disable-on-submit>
                <fmt:message key="assessments.createSubmit"/>
            </button>
            <a class="btn btn-ghost" href="${ctx}/app/exam-sessions"><fmt:message key="common.cancel"/></a>
        </div>
    </form>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
