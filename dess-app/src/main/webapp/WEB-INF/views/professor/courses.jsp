<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="professor-courses" aria-label="<fmt:message key='professor.courses.title'/>">
    <div class="professor-courses-head">
        <div>
            <p class="panel-note"><c:out value="${page.professorName}"/></p>
            <p class="panel-note"><fmt:message key="professor.courses.hint"/></p>
        </div>
    </div>

    <ul class="professor-course-summary" aria-label="<fmt:message key='professor.courses.title'/>">
        <li>
            <strong><c:out value="${page.courseCount}"/></strong>
            <span><fmt:message key="professor.courses.summaryCourses"/></span>
        </li>
        <li>
            <strong><c:out value="${page.assessmentCount}"/></strong>
            <span><fmt:message key="professor.courses.summaryAssessments"/></span>
        </li>
        <li>
            <a href="${ctx}/app/professor/requests">
                <strong><c:out value="${page.pendingRequestCount}"/></strong>
                <span><fmt:message key="professor.courses.summaryPending"/></span>
            </a>
        </li>
    </ul>

    <c:choose>
        <c:when test="${empty page.courses}">
            <p class="flash info" role="status"><fmt:message key="professor.courses.empty"/></p>
        </c:when>
        <c:otherwise>
            <div class="professor-course-toolbar">
                <label class="professor-course-search">
                    <span><fmt:message key="professor.courses.search"/></span>
                    <input type="search" id="professor-course-search"
                           placeholder="<fmt:message key='professor.courses.searchPlaceholder'/>"
                           autocomplete="off">
                </label>
                <label>
                    <span><fmt:message key="professor.courses.filterFaculty"/></span>
                    <select id="professor-filter-faculty" data-course-filter="faculty">
                        <option value=""><fmt:message key="professor.courses.filterAll"/></option>
                        <c:forEach var="value" items="${page.faculties}">
                            <option value="${fn:escapeXml(value)}"><c:out value="${value}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label>
                    <span><fmt:message key="professor.courses.filterMention"/></span>
                    <select id="professor-filter-mention" data-course-filter="mention">
                        <option value=""><fmt:message key="professor.courses.filterAll"/></option>
                        <c:forEach var="value" items="${page.mentions}">
                            <option value="${fn:escapeXml(value)}"><c:out value="${value}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label>
                    <span><fmt:message key="professor.courses.filterLevel"/></span>
                    <select id="professor-filter-level" data-course-filter="level">
                        <option value=""><fmt:message key="professor.courses.filterAll"/></option>
                        <c:forEach var="value" items="${page.levels}">
                            <option value="${fn:escapeXml(value)}"><c:out value="${value}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label>
                    <span><fmt:message key="professor.courses.filterParcours"/></span>
                    <select id="professor-filter-parcours" data-course-filter="parcours">
                        <option value=""><fmt:message key="professor.courses.filterAll"/></option>
                        <c:forEach var="value" items="${page.parcoursList}">
                            <option value="${fn:escapeXml(value)}"><c:out value="${value}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <button type="button" class="btn btn-ghost" id="professor-course-reset">
                    <fmt:message key="professor.courses.resetFilters"/>
                </button>
            </div>
            <p class="professor-course-results" id="professor-course-results" aria-live="polite"
               data-template="<fmt:message key='professor.courses.results'><fmt:param value='{0}'/></fmt:message>">
                <fmt:message key="professor.courses.results"><fmt:param value="${page.courseCount}"/></fmt:message>
            </p>
            <p class="flash info" id="professor-course-empty" role="status" hidden>
                <fmt:message key="professor.courses.noResult"/>
            </p>

            <div id="professor-course-groups">
            <c:forEach var="group" items="${page.courseGroups}" varStatus="groupStatus">
                <section class="professor-course-group" data-course-group
                         aria-labelledby="professor-course-group-${groupStatus.index}">
                    <header class="professor-course-group-head">
                        <div>
                            <h3 id="professor-course-group-${groupStatus.index}">
                                <c:forEach var="part" items="${group.hierarchyParts}" varStatus="partStatus">
                                    <c:if test="${partStatus.index > 0}"><span class="professor-hierarchy-separator" aria-hidden="true">/</span></c:if>
                                    <span><c:out value="${part}"/></span>
                                </c:forEach>
                            </h3>
                        </div>
                        <span class="professor-course-group-count">
                            <fmt:message key="professor.courses.groupCount"><fmt:param value="${group.courseCount}"/></fmt:message>
                        </span>
                    </header>

                    <div class="professor-course-grid">
                    <c:forEach var="course" items="${group.courses}">
                        <article class="professor-course-card" data-course-card
                                 data-search="${fn:escapeXml(course.searchText)}"
                                 data-faculty="${fn:escapeXml(course.faculty)}"
                                 data-mention="${fn:escapeXml(course.mention)}"
                                 data-parcours="${fn:escapeXml(course.parcours)}"
                                 data-level="${fn:escapeXml(course.level)}">
                            <header class="professor-course-card-head">
                                <span class="professor-course-code"><c:out value="${course.code}"/></span>
                                <span class="professor-course-exam-count">
                                    <fmt:message key="professor.courses.examCount"><fmt:param value="${course.assessmentCount}"/></fmt:message>
                                </span>
                            </header>
                            <h4><c:out value="${course.title}"/></h4>
                            <dl class="professor-course-meta">
                                <c:if test="${not empty course.teachingUnit}">
                                <div>
                                    <dt><fmt:message key="professor.courses.teachingUnit"/></dt>
                                    <dd><c:out value="${course.teachingUnit}"/></dd>
                                </div>
                                </c:if>
                                <div>
                                    <dt><fmt:message key="professor.courses.period"/></dt>
                                    <dd><c:out value="${course.period}"/></dd>
                                </div>
                                <div>
                                    <dt><fmt:message key="professor.courses.teachers"/></dt>
                                    <dd><c:out value="${course.teachers}"/></dd>
                                </div>
                            </dl>
                            <div class="professor-course-groups-row">
                                <span class="professor-course-label"><fmt:message key="professor.courses.groups"/></span>
                                <ul class="professor-course-chips">
                                    <c:forEach var="groupLabel" items="${course.groupLabels}">
                                        <li><c:out value="${groupLabel}"/></li>
                                    </c:forEach>
                                </ul>
                            </div>

                            <div class="professor-course-exams">
                                <h5><fmt:message key="professor.courses.assessments"/></h5>
                                <c:choose>
                                    <c:when test="${empty course.assessments}">
                                        <p class="professor-course-no-exam"><fmt:message key="professor.courses.noAssessment"/></p>
                                    </c:when>
                                    <c:otherwise>
                                        <ul>
                                        <c:forEach var="assessment" items="${course.assessments}">
                                            <li>
                                                <div class="professor-course-exam-main">
                                                    <strong><c:out value="${assessment.title}"/></strong>
                                                    <span>
                                                        <c:choose>
                                                            <c:when test="${assessment.retake}"><fmt:message key="professor.courses.retakeExam"/></c:when>
                                                            <c:otherwise><fmt:message key="professor.courses.activeExam"/></c:otherwise>
                                                        </c:choose>
                                                        <span aria-hidden="true">·</span>
                                                        <fmt:message key="professor.courses.duration"><fmt:param value="${assessment.durationMinutes}"/></fmt:message>
                                                    </span>
                                                </div>
                                                <div class="professor-course-exam-actions">
                                                    <a class="btn" href="${ctx}/app/professor/request-session?offeringId=${course.offeringId}&amp;assessmentId=${assessment.id}">
                                                        <fmt:message key="professor.request.action"/>
                                                    </a>
                                                    <c:if test="${not assessment.retake}">
                                                        <a class="btn btn-ghost" href="${ctx}/app/professor/create-exam?offeringId=${course.offeringId}&amp;retakeOf=${assessment.id}">
                                                            <fmt:message key="assessments.createRetake"/>
                                                        </a>
                                                    </c:if>
                                                </div>
                                            </li>
                                        </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>
                            </div>

                            <footer class="professor-course-card-actions">
                                <a class="btn btn-ghost" href="${ctx}/app/professor/create-exam?offeringId=${course.offeringId}">
                                    <fmt:message key="professor.createExam.action"/>
                                </a>
                            </footer>
                        </article>
                    </c:forEach>
                    </div>
                </section>
            </c:forEach>
            </div>
            <nav class="dess-pagination professor-course-pagination" aria-label="Pagination Mes cours" data-course-pagination></nav>
        </c:otherwise>
    </c:choose>
</section>


<script>
(function () {
    var search = document.getElementById('professor-course-search');
    if (!search) { return; }
    var filters = Array.prototype.slice.call(document.querySelectorAll('[data-course-filter]'));
    var cards = Array.prototype.slice.call(document.querySelectorAll('[data-course-card]'));
    var groups = Array.prototype.slice.call(document.querySelectorAll('[data-course-group]'));
    var results = document.getElementById('professor-course-results');
    var empty = document.getElementById('professor-course-empty');
    var reset = document.getElementById('professor-course-reset');
    function normalize(value) {
        return (value || '').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
    }
    var pageSize = 9;
    var currentPage = 1;
    var pagination = document.querySelector('[data-course-pagination]');
    function renderPagination(total) {
        var pages = Math.max(1, Math.ceil(total / pageSize));
        currentPage = Math.min(currentPage, pages);
        pagination.innerHTML = '';
        if (total <= pageSize) {
            pagination.innerHTML = '<span>Page 1 sur 1 · ' + total + ' cours</span>';
            return;
        }
        function button(label, page, disabled, current) {
            var item = document.createElement('button');
            item.type = 'button';
            item.className = 'btn btn-ghost btn-sm' + (current ? ' is-current' : '');
            item.textContent = label;
            item.disabled = disabled;
            if (current) { item.setAttribute('aria-current', 'page'); }
            item.addEventListener('click', function () { currentPage = page; apply(false); });
            pagination.appendChild(item);
        }
        button('Précédent', currentPage - 1, currentPage === 1, false);
        for (var page = 1; page <= pages; page++) {
            button(String(page), page, false, page === currentPage);
        }
        button('Suivant', currentPage + 1, currentPage === pages, false);
        var status = document.createElement('span');
        status.textContent = 'Page ' + currentPage + ' sur ' + pages + ' · ' + total + ' cours';
        pagination.appendChild(status);
    }
    function apply(resetPage) {
        if (resetPage) { currentPage = 1; }
        var query = normalize(search.value.trim());
        var matched = [];
        cards.forEach(function (card) {
            var matches = !query || normalize(card.getAttribute('data-search')).indexOf(query) !== -1;
            filters.forEach(function (filter) {
                var wanted = filter.value;
                if (wanted && card.getAttribute('data-' + filter.getAttribute('data-course-filter')) !== wanted) {
                    matches = false;
                }
            });
            card.dataset.matched = matches ? '1' : '';
            if (matches) { matched.push(card); }
        });
        renderPagination(matched.length);
        var start = (currentPage - 1) * pageSize;
        cards.forEach(function (card) {
            var index = matched.indexOf(card);
            card.hidden = index === -1 || index < start || index >= start + pageSize;
        });
        groups.forEach(function (group) {
            group.hidden = !group.querySelector('[data-course-card]:not([hidden])');
        });
        results.textContent = results.getAttribute('data-template').replace('{0}', matched.length);
        empty.hidden = matched.length !== 0;
    }
    var searchTimer = null;
    search.addEventListener('input', function () {
        if (searchTimer) { clearTimeout(searchTimer); }
        searchTimer = setTimeout(function () {
            searchTimer = null;
            apply(true);
        }, 300);
    });
    filters.forEach(function (filter) { filter.addEventListener('change', function () { apply(true); }); });
    reset.addEventListener('click', function () {
        if (searchTimer) { clearTimeout(searchTimer); searchTimer = null; }
        search.value = '';
        filters.forEach(function (filter) { filter.value = ''; });
        apply(true);
        search.focus();
    });
    apply(true);
}());
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
