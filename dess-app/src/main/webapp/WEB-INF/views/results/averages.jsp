<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="averages.listLabel" var="averagesListLabel"/>
<fmt:message key="averages.col.student" var="colStudent"/>
<fmt:message key="averages.col.average" var="colAverage"/>
<fmt:message key="averages.col.state" var="colState"/>
<fmt:message key="averages.col.calculation" var="colCalculation"/>

<section class="panel" aria-labelledby="version-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="version-title"><fmt:message key="averages.version"/></h2>
            <p class="panel-note"><fmt:message key="averages.rules"/></p>
        </div>
    </div>
    <form method="get" action="${ctx}/app/results/averages" class="form-row" autocomplete="off">
        <div class="field grow">
            <label for="programVersionId"><fmt:message key="averages.version"/></label>
            <select id="programVersionId" name="programVersionId">
                <c:forEach var="option" items="${page.versionOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit"><fmt:message key="averages.show"/></button>
        </div>
    </form>
    <c:if test="${page.canWrite and page.versionChosen}">
        <form method="post" action="${ctx}/app/results/averages" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="programVersionId" value="${page.chosenVersionId}">
            <div class="field grow">
                <label for="retakeRule"><fmt:message key="averages.retakeRule"/></label>
                <select id="retakeRule" name="retakeRule" required>
                    <c:forEach var="option" items="${page.retakeOptions}">
                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                    </c:forEach>
                </select>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="averages.retakeApply"/></button>
            </div>
        </form>
    </c:if>
</section>

<section class="panel" aria-labelledby="averages-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="averages-title"><fmt:message key="averages.listTitle"/></h2>
            <c:if test="${page.versionChosen}">
                <p class="panel-note"><c:out value="${page.countLabel}"/></p>
            </c:if>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.rows}">
            <c:set var="emptyState" value="${page.emptyState}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${averagesListLabel}">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col">${colStudent}</th>
                        <th scope="col">${colAverage}</th>
                        <th scope="col">${colState}</th>
                        <th scope="col">${colCalculation}</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="row" items="${page.rows}">
                        <tr>
                            <td data-label="${colStudent}">
                                <span class="identity">
                                    <strong><c:out value="${row.studentName}"/></strong>
                                    <c:if test="${not empty row.registrationNumber}">
                                        <span class="mono"><c:out value="${row.registrationNumber}"/></span>
                                    </c:if>
                                </span>
                            </td>
                            <td data-label="${colAverage}">
                                <c:choose>
                                    <c:when test="${row.hasAverage}"><strong class="mono"><c:out value="${row.averageLabel}"/></strong></c:when>
                                    <c:otherwise><span class="hint"><c:out value="${row.averageLabel}"/></span></c:otherwise>
                                </c:choose>
                            </td>
                            <td data-label="${colState}">
                                <c:set var="badge" value="${row.state}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td class="cell-wrap" data-label="${colCalculation}">
                                <c:if test="${not empty row.calculation}">
                                    <details>
                                        <summary><fmt:message key="averages.showCalculation"/></summary>
                                        <ul class="import-problems">
                                            <c:forEach var="line" items="${row.calculation}">
                                                <li><c:out value="${line}"/></li>
                                            </c:forEach>
                                        </ul>
                                    </details>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
