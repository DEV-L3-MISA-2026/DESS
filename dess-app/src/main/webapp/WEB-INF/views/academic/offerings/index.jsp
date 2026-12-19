<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="offerings-filter-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="offerings-filter-title"><fmt:message key="academic.offeringsFilterTitle"/></h2>
            <p class="panel-note"><fmt:message key="academic.offeringsFilterNote"/></p>
        </div>
    </div>

    <form method="get" action="${ctx}/app/academic/offerings" class="form-row" autocomplete="off">
        <div class="field grow">
            <label for="periodId"><fmt:message key="academic.period"/></label>
            <select id="periodId" name="periodId">
                <c:forEach var="option" items="${page.periodOptions}">
                    <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="form-actions compact">
            <button class="btn" type="submit"><fmt:message key="academic.filter"/></button>
        </div>
    </form>
</section>

<section class="panel" id="offerings" aria-labelledby="offerings-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="offerings-title"><fmt:message key="academic.offeringsPage"/></h2>
            <p class="panel-note"><c:out value="${page.offeringCountLabel}"/></p>
        </div>
        <a class="btn btn-ghost btn-sm" href="${ctx}/app/academic/groups?action=offers<c:if test='${page.selectedPeriodId > 0}'>&periodId=${page.selectedPeriodId}</c:if>">
            <fmt:message key="academic.groupAcademicPage"/>
        </a>
    </div>

    <c:choose>
        <c:when test="${empty page.offerings}">
            <c:set var="emptyState" value="${page.offeringsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='academic.offeringsPage'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="academic.course"/></th>
                        <th scope="col"><fmt:message key="academic.period"/></th>
                        <th scope="col"><fmt:message key="academic.groupsCount"/></th>
                        <th scope="col"><fmt:message key="academic.sessions"/></th>
                        <th scope="col"><fmt:message key="academic.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="offering" items="${page.offerings}">
                        <tr>
                            <td data-label="<fmt:message key='academic.course'/>">
                                <strong class="mono"><c:out value="${offering.courseCode}"/></strong>
                                <span class="hint"><c:out value="${offering.courseTitle}"/></span>
                            </td>
                            <td data-label="<fmt:message key='academic.period'/>">
                                <c:choose>
                                    <c:when test="${not empty page.periodLabels[offering.academicPeriodId]}">
                                        <c:out value="${page.periodLabels[offering.academicPeriodId]}"/>
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td data-label="<fmt:message key='academic.groupsCount'/>"><c:out value="${offering.groupCount}"/></td>
                            <td data-label="<fmt:message key='academic.sessions'/>"><c:out value="${offering.sessionCount}"/></td>
                            <td data-label="<fmt:message key='academic.actions'/>">
                                <a class="btn btn-ghost btn-sm"
                                   href="${ctx}/app/academic/offerings?action=detail&offeringId=<c:out value='${offering.id}'/>">
                                    <fmt:message key="academic.viewOffering"/>
                                </a>
                                <a class="btn btn-ghost btn-sm"
                                   href="${ctx}/app/academic/groups?action=offers&periodId=${offering.academicPeriodId}">
                                    <fmt:message key="academic.groupAcademicPage"/>
                                </a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<p class="hint"><a href="${ctx}/app/academic"><fmt:message key="academic.backToAcademic"/></a></p>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
