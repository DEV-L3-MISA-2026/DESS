<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="result-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="result-title"><fmt:message key="results.detail.stored"/></h2>
            <p class="panel-note"><fmt:message key="results.detail.storedNote"/></p>
        </div>
    </div>

    <fmt:message key="results.detail.stored" var="storedLabel"/>
    <div class="table-wrap" tabindex="0" role="region" aria-label="${storedLabel}">
        <table>
            <tbody>
            <tr>
                <th scope="row"><fmt:message key="assessments.listTitle"/></th>
                <td><c:out value="${page.assessmentTitle}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="results.candidate"/></th>
                <td>
                    <span class="identity">
                        <strong><c:out value="${page.studentName}"/></strong>
                        <c:if test="${not empty page.registrationNumber}">
                            <span class="mono"><c:out value="${page.registrationNumber}"/></span>
                        </c:if>
                    </span>
                </td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="results.status"/></th>
                <td>
                    <c:set var="badge" value="${page.status}"/>
                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                </td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="results.detail.score"/></th>
                <td><c:out value="${page.scoreLabel}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="results.detail.entered"/></th>
                <td><span class="mono"><c:out value="${page.enteredAt}"/></span> <fmt:message key="results.detail.utcBy"/>
                    <c:out value="${page.enteredBy}"/></td>
            </tr>
            <tr>
                <th scope="row"><fmt:message key="results.detail.lastUpdated"/></th>
                <td><span class="mono"><c:out value="${page.updatedAt}"/></span> UTC</td>
            </tr>
            </tbody>
        </table>
    </div>
</section>

<section class="panel" aria-labelledby="trail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="trail-title"><fmt:message key="results.detail.trail"/></h2>
            <p class="panel-note"><fmt:message key="results.detail.trailNote"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.corrections}">
            <p class="empty"><fmt:message key="results.detail.noCorrection"/></p>
        </c:when>
        <c:otherwise>
            <fmt:message key="results.detail.trail" var="trailLabel"/>
            <fmt:message key="results.detail.correctedAt" var="colCorrectedAt"/>
            <fmt:message key="results.detail.correctedBy" var="colCorrectedBy"/>
            <fmt:message key="results.detail.previous" var="colPrevious"/>
            <fmt:message key="results.detail.new" var="colNew"/>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${trailLabel}">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="results.detail.correctedAt"/></th>
                        <th scope="col"><fmt:message key="results.detail.correctedBy"/></th>
                        <th scope="col"><fmt:message key="results.detail.previous"/></th>
                        <th scope="col"><fmt:message key="results.detail.new"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="correction" items="${page.corrections}">
                        <tr>
                            <td class="mono" data-label="${colCorrectedAt}"><c:out value="${correction.correctedAt}"/></td>
                            <td class="cell-wrap" data-label="${colCorrectedBy}"><c:out value="${correction.correctedBy}"/></td>
                            <td data-label="${colPrevious}"><c:out value="${correction.previousLabel}"/></td>
                            <td data-label="${colNew}"><c:out value="${correction.newLabel}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
