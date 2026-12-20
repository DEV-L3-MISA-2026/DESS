<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="student.table.results" var="resultsLabel"/>

<section class="panel" aria-labelledby="student-results-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-results-title"><fmt:message key="student.results.title"/></h2>
            <p class="panel-note"><c:out value="${page.countLabel}"/></p>
        </div>
    </div>
    <c:choose>
        <c:when test="${empty page.results}">
            <c:set var="emptyState" value="${page.resultsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${resultsLabel}">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="student.column.assessment"/></th>
                        <th scope="col"><fmt:message key="student.column.course"/></th>
                        <th scope="col"><fmt:message key="student.column.type"/></th>
                        <th scope="col"><fmt:message key="student.column.score"/></th>
                        <th scope="col"><fmt:message key="student.column.status"/></th>
                        <th scope="col"><fmt:message key="student.column.validity"/></th>
                        <th scope="col"><fmt:message key="student.column.updated"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="result" items="${page.results}">
                        <tr>
                            <td data-label="<fmt:message key='student.column.assessment'/>"><c:out value="${result.assessment}"/></td>
                            <td data-label="<fmt:message key='student.column.course'/>"><c:out value="${result.course}"/></td>
                            <td data-label="<fmt:message key='student.column.type'/>"><c:out value="${result.type}"/></td>
                            <td class="mono" data-label="<fmt:message key='student.column.score'/>"><c:out value="${result.score}"/></td>
                            <td data-label="<fmt:message key='student.column.status'/>"><c:out value="${result.status.label}"/></td>
                            <td class="mono" data-label="<fmt:message key='student.column.validity'/>"><c:out value="${result.validity}"/></td>
                            <td class="mono" data-label="<fmt:message key='student.column.updated'/>"><c:out value="${result.updatedAt}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
