<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="result-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="result-title">Stored result</h2>
            <p class="panel-note">This is the value the server saved. A correction never
            rewrites the earlier value; it adds an entry to the trail below.</p>
        </div>
    </div>

    <div class="table-wrap" tabindex="0" role="region" aria-label="Stored result">
        <table>
            <tbody>
            <tr>
                <th scope="row">Assessment</th>
                <td><c:out value="${page.assessmentTitle}"/></td>
            </tr>
            <tr>
                <th scope="row">Candidate</th>
                <td>
                    <span class="identity">
                        <strong><c:out value="${page.studentName}"/></strong>
                        <span>Person <c:out value="${page.studentPersonId}"/></span>
                    </span>
                </td>
            </tr>
            <tr>
                <th scope="row">Status</th>
                <td>
                    <c:set var="badge" value="${page.status}"/>
                    <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                </td>
            </tr>
            <tr>
                <th scope="row">Score</th>
                <td><c:out value="${page.scoreLabel}"/></td>
            </tr>
            <tr>
                <th scope="row">Entered</th>
                <td><span class="mono"><c:out value="${page.enteredAt}"/></span> UTC by
                    <c:out value="${page.enteredBy}"/></td>
            </tr>
            <tr>
                <th scope="row">Last updated</th>
                <td><span class="mono"><c:out value="${page.updatedAt}"/></span> UTC</td>
            </tr>
            </tbody>
        </table>
    </div>
</section>

<section class="panel" aria-labelledby="trail-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="trail-title">Correction trail</h2>
            <p class="panel-note">Oldest first. The first previous value is the mark
            that was entered before any correction.</p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.corrections}">
            <p class="empty">No correction has been recorded for this result.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Correction trail">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Corrected (UTC)</th>
                        <th scope="col">Corrected by</th>
                        <th scope="col">Previous result</th>
                        <th scope="col">New result</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="correction" items="${page.corrections}">
                        <tr>
                            <td class="mono"><c:out value="${correction.correctedAt}"/></td>
                            <td><c:out value="${correction.correctedBy}"/></td>
                            <td><c:out value="${correction.previousLabel}"/></td>
                            <td><c:out value="${correction.newLabel}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
