<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="professor.table.candidates" var="candidatesLabel"/>

<section class="panel" aria-labelledby="professor-session-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="professor-session-title"><c:out value="${page.assessment}"/></h2>
            <p class="panel-note"><fmt:message key="professor.gradeEntryNote"/></p>
        </div>
        <div class="form-actions compact no-print">
            <a class="btn" href="${ctx}/app/results/entry?sessionId=${page.sessionId}"><fmt:message key="professor.gradeEntry"/></a>
            <a class="btn btn-ghost" href="${ctx}/app/professor/attendance?sessionId=${page.sessionId}"><fmt:message key="attendance.scanButton"/></a>
            <button type="button" class="btn btn-ghost" id="print-seating"><fmt:message key="seating.print"/></button>
            <a class="btn btn-ghost" href="${ctx}/app/professor"><fmt:message key="professor.backToSessions"/></a>
        </div>
    </div>

    <dl class="detail-grid">
        <div>
            <dt><fmt:message key="student.column.course"/></dt>
            <dd><c:out value="${page.course}"/></dd>
        </div>
        <div>
            <dt><fmt:message key="student.column.room"/></dt>
            <dd><c:out value="${page.room}"/></dd>
        </div>
        <div>
            <dt><fmt:message key="student.column.starts"/></dt>
            <dd class="mono"><c:out value="${page.startsAt}"/></dd>
        </div>
        <div>
            <dt><fmt:message key="student.column.ends"/></dt>
            <dd class="mono"><c:out value="${page.endsAt}"/></dd>
        </div>
        <div>
            <dt><fmt:message key="student.column.status"/></dt>
            <dd>
                <c:set var="badge" value="${page.status}"/>
                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
            </dd>
        </div>
        <div>
            <dt><fmt:message key="professor.column.publication"/></dt>
            <dd>
                <c:set var="badge" value="${page.publication}"/>
                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                <c:if test="${not empty page.publicationNote}">
                    <span><c:out value="${page.publicationNote}"/></span>
                </c:if>
            </dd>
        </div>
    </dl>

    <h3 class="section-title"><fmt:message key="professor.invigilators"/></h3>
    <ul>
        <c:forEach var="invigilator" items="${page.invigilators}">
            <li><c:out value="${invigilator}"/></li>
        </c:forEach>
    </ul>

    <h3 class="section-title"><fmt:message key="professor.candidates"/></h3>
    <c:choose>
        <c:when test="${empty page.candidates}">
            <c:set var="emptyState" value="${page.candidatesEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="${candidatesLabel}">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="results.candidate"/></th>
                        <th scope="col"><fmt:message key="seating.group"/></th>
                        <th scope="col"><fmt:message key="student.column.seat"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="candidate" items="${page.candidates}">
                        <tr>
                            <td data-label="<fmt:message key='results.candidate'/>"><c:out value="${candidate.name}"/></td>
                            <td data-label="<fmt:message key='seating.group'/>">
                                <c:choose><c:when test="${empty candidate.groupLabel}"><fmt:message key="seating.noGroup"/></c:when>
                                <c:otherwise><c:out value="${candidate.groupLabel}"/></c:otherwise></c:choose>
                            </td>
                            <td data-label="<fmt:message key='student.column.seat'/>"><c:out value="${candidate.seat}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel seating-panel" aria-labelledby="seating-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="seating-title"><fmt:message key="seating.planTitle"/></h2>
            <p class="panel-note">
                <c:choose>
                    <c:when test="${page.multiSession}">
                        <fmt:message key="seating.sharedRoom"><fmt:param value="${page.sharedSessionCount}"/></fmt:message>
                    </c:when>
                    <c:otherwise><fmt:message key="seating.singleRoom"/></c:otherwise>
                </c:choose>
            </p>
        </div>
    </div>

    <c:if test="${not page.layoutConfigured}">
        <p class="hint seating-default-note"><fmt:message key="seating.defaultLayout"/></p>
    </c:if>

    <c:set var="planReadOnly" value="${true}"/>
    <%@ include file="/WEB-INF/views/components/seating-plan.jspf" %>

    <%@ include file="/WEB-INF/views/components/seating-list.jspf" %>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
