<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="professor-requests" aria-labelledby="professor-requests-title">
    <div class="professor-requests-head">
        <h2 class="section-title" id="professor-requests-title"><fmt:message key="professor.requests.title"/></h2>
        <p class="panel-note"><fmt:message key="professor.requests.hint"/></p>
    </div>
    <c:choose>
        <c:when test="${empty page.requests}">
            <p class="flash info" role="status"><fmt:message key="professor.requests.empty"/></p>
        </c:when>
        <c:otherwise>
            <ul class="professor-request-list">
            <c:forEach var="item" items="${page.requests}">
                <li class="professor-request-card">
                    <div class="professor-request-main">
                        <div class="professor-request-title-row">
                            <h3><c:out value="${item.assessment}"/></h3>
                            <c:set var="badge" value="${item.status}"/>
                            <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                        </div>
                        <p class="professor-request-course"><c:out value="${item.course}"/></p>
                        <p class="professor-request-hierarchy"><c:out value="${item.hierarchy}"/></p>
                        <dl class="professor-request-meta">
                            <div>
                                <dt><fmt:message key="professor.column.schedule"/></dt>
                                <dd><c:out value="${item.startsAt}"/> <span aria-hidden="true">→</span> <c:out value="${item.endsAt}"/></dd>
                            </div>
                            <div>
                                <dt><fmt:message key="student.column.room"/></dt>
                                <dd><c:out value="${item.room}"/></dd>
                            </div>
                            <div>
                                <dt><fmt:message key="professor.requests.reason"/></dt>
                                <dd>
                                    <c:choose>
                                        <c:when test="${not empty item.reason}"><c:out value="${item.reason}"/></c:when>
                                        <c:otherwise><fmt:message key="professor.requests.noReason"/></c:otherwise>
                                    </c:choose>
                                </dd>
                            </div>
                        </dl>
                    </div>
                    <c:if test="${not empty item.createdSessionId}">
                        <a class="btn" href="${ctx}/app/professor/session?sessionId=${item.createdSessionId}">
                            <fmt:message key="professor.requests.openSession"/>
                        </a>
                    </c:if>
                </li>
            </c:forEach>
            </ul>
            <nav class="dess-pagination professor-request-pagination" aria-label="Pagination demandes" data-request-pagination></nav>
        </c:otherwise>
    </c:choose>
</section>

<script>
(function () {
    var cards = Array.prototype.slice.call(document.querySelectorAll('.professor-request-card'));
    var pagination = document.querySelector('[data-request-pagination]');
    if (!pagination || !cards.length) { return; }
    var pageSize = 6;
    var currentPage = 1;
    function render() {
        var pages = Math.max(1, Math.ceil(cards.length / pageSize));
        currentPage = Math.min(currentPage, pages);
        var start = (currentPage - 1) * pageSize;
        cards.forEach(function (card, index) {
            card.hidden = index < start || index >= start + pageSize;
        });
        pagination.innerHTML = '';
        function button(label, page, disabled, current) {
            var item = document.createElement('button');
            item.type = 'button';
            item.className = 'btn btn-ghost btn-sm' + (current ? ' is-current' : '');
            item.textContent = label;
            item.disabled = disabled;
            if (current) { item.setAttribute('aria-current', 'page'); }
            item.addEventListener('click', function () { currentPage = page; render(); });
            pagination.appendChild(item);
        }
        if (cards.length > pageSize) {
            button('Précédent', currentPage - 1, currentPage === 1, false);
            for (var page = 1; page <= pages; page++) {
                button(String(page), page, false, page === currentPage);
            }
            button('Suivant', currentPage + 1, currentPage === pages, false);
        }
        var status = document.createElement('span');
        status.textContent = 'Page ' + currentPage + ' sur ' + pages + ' · ' + cards.length + ' demandes';
        pagination.appendChild(status);
    }
    render();
}());
</script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
