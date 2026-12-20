<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="assessments-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="assessments-title"><fmt:message key="assessments.listTitle"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
            <p class="panel-note"><fmt:message key="assessments.professorCreationNote"/></p>
        </div>
    </div>


    <form method="get" action="${ctx}/app/assessments" class="compact-filters assessments-filters" role="search" data-auto-filter
          aria-label="<fmt:message key='assessments.filterLabel'/>">
        <div class="field">
            <label for="filterType"><fmt:message key="assessments.type"/></label>
            <select id="filterType" name="type">
                <option value=""><fmt:message key="assessments.allTypes"/></option>
                <c:forEach var="option" items="${page.typeFilterOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="filterCourse"/>
            <c:set var="searchName" value="course"/>
            <c:set var="searchScope" value="courses"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="assessments.course"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterCourse}"/>
            <c:set var="searchValueLabel" value="${page.filterCourseLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
            <c:remove var="searchId"/>
            <c:remove var="searchName"/>
            <c:remove var="searchScope"/>
            <c:remove var="searchBase"/>
            <c:remove var="searchLabel"/>
            <c:remove var="searchRequired"/>
            <c:remove var="searchPlaceholder"/>
            <c:remove var="searchValue"/>
            <c:remove var="searchValueLabel"/>
            <c:remove var="searchError"/>
            <c:remove var="searchHint"/>
            <c:remove var="searchClearLabel"/>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="filterGroup"/>
            <c:set var="searchName" value="group"/>
            <c:set var="searchScope" value="groups"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="assessments.classGroup"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterGroup}"/>
            <c:set var="searchValueLabel" value="${page.filterGroupLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <c:set var="searchClass" value=""/>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
            <c:remove var="searchId"/><c:remove var="searchName"/>
            <c:remove var="searchScope"/><c:remove var="searchBase"/>
            <c:remove var="searchLabel"/><c:remove var="searchRequired"/>
            <c:remove var="searchPlaceholder"/><c:remove var="searchValue"/>
            <c:remove var="searchValueLabel"/><c:remove var="searchError"/>
            <c:remove var="searchHint"/><c:remove var="searchClearLabel"/>
            <c:remove var="searchClass"/>
        </div>
        <div class="field">
            <label for="filterLevel"><fmt:message key="filters.level"/></label>
            <select id="filterLevel" name="level">
                <option value=""></option>
                <c:forEach var="level" items="${['L1','L2','L3','M1','M2','A1','A2','A3','A4','A5']}">
                    <option value="${level}" ${page.filterLevel == level ? 'selected' : ''}>${level}</option>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <label for="filterSemester"><c:out value="${page.periodLabel}"/></label>
            <select id="filterSemester" name="semester">
                <option value=""></option>
                <c:forEach var="semester" begin="1" end="12">
                    <option value="${semester}" ${page.filterSemester == semester ? 'selected' : ''}>${semester}</option>
                </c:forEach>
            </select>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="filterTeachingUnit"/>
            <c:set var="searchName" value="teachingUnit"/>
            <c:set var="searchScope" value="teaching-units"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="filters.teachingUnit"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterTeachingUnit}"/>
            <c:set var="searchValueLabel" value="${page.filterTeachingUnitLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>
        <div class="field field-search">
            <c:set var="searchId" value="filterUnit"/>
            <c:set var="searchName" value="unit"/>
            <c:set var="searchScope" value="units"/>
            <c:set var="searchBase" value="${ctx}/api/search"/>
            <c:set var="searchLabel"><fmt:message key="filters.hierarchy"/></c:set>
            <c:set var="searchRequired" value=""/>
            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
            <c:set var="searchValue" value="${page.filterUnit}"/>
            <c:set var="searchValueLabel" value="${page.filterUnitLabel}"/>
            <c:set var="searchError" value=""/>
            <c:set var="searchHint" value=""/>
            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
        </div>
        <div class="form-actions">
            <button class="btn" type="submit"><fmt:message key="assessments.filter"/></button>
            <c:if test="${page.filtersActive}">
                <a class="btn btn-ghost" href="${ctx}/app/assessments"><fmt:message key="assessments.clearFilters"/></a>
            </c:if>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty page.assessments}">
            <c:set var="emptyState" value="${page.assessmentsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <%-- Consult, filter, open only. Sessions, éligibilité, modifier
                 et désactiver se font dans le détail de l'examen. La
                 hiérarchie est affichée une fois par groupe. --%>
            <c:set var="currentGroup" value="__none__"/>
            <c:forEach var="assessment" items="${page.assessments}">
                <c:if test="${assessment.hierarchyLabel ne currentGroup}">
                    <c:if test="${currentGroup ne '__none__'}"></ul></c:if>
                    <c:set var="currentGroup" value="${assessment.hierarchyLabel}"/>
                    <c:if test="${not empty currentGroup}">
                        <h3 class="exam-group-title" title="<c:out value='${currentGroup}'/>">
                            <c:out value="${currentGroup}"/>
                        </h3>
                    </c:if>
                    <ul class="exam-card-list">
                </c:if>
                <li class="exam-card exam-tile type-${assessment.typeValue} ${assessment.active ? 'is-active' : 'is-inactive'}">
                    <a class="exam-tile-link" href="${ctx}/app/exam-sessions/exam?assessmentId=${assessment.id}"
                       title="<c:out value='${assessment.title}'/>"
                       aria-label="<fmt:message key='assessments.openExam'/> : <c:out value='${assessment.title}'/>">
                        <span class="exam-tile-top">
                            <span class="exam-card-code"><c:out value="${assessment.courseCode}"/></span>
                            <span class="badge ${assessment.status.tone}"
                                  title="<fmt:message key='${assessment.active ? "assessments.availableHelp" : "assessments.archivedHelp"}'/>"><c:out value="${assessment.status.label}"/></span>
                        </span>
                        <span class="exam-card-title"><c:out value="${assessment.title}"/></span>
                        <span class="exam-tile-course" title="<c:out value='${assessment.course}'/>"><c:out value="${assessment.course}"/></span>
                        <c:if test="${not empty assessment.teachingUnit}">
                            <span class="exam-tile-ue"><fmt:message key="assessments.teachingUnit"/> <c:out value="${assessment.teachingUnit}"/></span>
                        </c:if>
                        <span class="exam-tile-meta">
                            <span class="exam-type-badge type-${assessment.typeValue}">
                                <span class="exam-type-icon" aria-hidden="true"></span>
                                <c:out value="${assessment.type}"/>
                            </span>
                            <span><c:out value="${assessment.duration}"/></span>
                            <span><fmt:message key="assessments.maximumScore"/> : <c:out value="${assessment.maximumScore}"/></span>
                        </span>
                        <c:if test="${assessment.retake}">
                            <span class="exam-tile-retake"><fmt:message key="assessments.retakeOf"><fmt:param><c:out value="${assessment.retakeOfTitle}"/></fmt:param></fmt:message></span>
                        </c:if>
                    </a>
                </li>
            </c:forEach>
            </ul>
            <nav class="pagination" aria-label="<fmt:message key='assessments.listLabel'/>">
                <c:if test="${page.hasPreviousPage}">
                    <a class="btn btn-ghost" href="${ctx}/app/assessments?type=${page.filterType}&amp;course=${page.filterCourse}&amp;group=${page.filterGroup}&amp;page=${page.pageNumber - 1}"><fmt:message key="assessments.previousPage"/></a>
                </c:if>
                <span><fmt:message key="assessments.pageOf"><fmt:param value="${page.pageNumber}"/><fmt:param value="${page.pageCount}"/></fmt:message></span>
                <c:if test="${page.hasNextPage}">
                    <a class="btn btn-ghost" href="${ctx}/app/assessments?type=${page.filterType}&amp;course=${page.filterCourse}&amp;group=${page.filterGroup}&amp;page=${page.pageNumber + 1}"><fmt:message key="assessments.nextPage"/></a>
                </c:if>
            </nav>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/filter-select.jspf" %>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
