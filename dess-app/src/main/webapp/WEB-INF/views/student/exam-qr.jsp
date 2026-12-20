<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel" aria-labelledby="student-qr-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="student-qr-title"><c:out value="${page.assessment}"/></h2>
            <p class="panel-note"><c:out value="${page.course}"/> · <c:out value="${page.room}"/></p>
            <p class="panel-note mono"><c:out value="${page.startsAt}"/> - <c:out value="${page.endsAt}"/></p>
            <p class="panel-note"><strong><c:out value="${page.seatLabel}"/></strong></p>
        </div>
        <div class="form-actions compact">
            <a class="btn btn-ghost" href="${ctx}/app/student/exams"><fmt:message key="student.exams.title"/></a>
        </div>
    </div>
    <section aria-labelledby="student-seat-plan-title">
        <h3 class="section-title" id="student-seat-plan-title">Ma place dans la salle</h3>
        <c:choose>
            <c:when test="${page.freePlacement}">
                <p class="hint">Placement libre : asseyez-vous où vous voulez dans la salle. Aucune place ne vous est imposée.</p>
            </c:when>
            <c:otherwise>
                <p class="hint">Votre place est surlignée. Les autres places sont anonymes, sans nom ni niveau.</p>
            </c:otherwise>
        </c:choose>
        <div class="dess-room-board"><span>Tableau</span><span class="dess-room-door">Porte</span></div>
        <div class="student-seat-plan" aria-label="Plan de salle anonymisé">
            <c:forEach var="seat" items="${page.seats}">
                <span class="student-seat ${seat.mine ? 'is-mine' : ''} ${seat.blocked ? 'is-blocked' : ''}"
                      style="grid-row:${seat.row};grid-column:${seat.displayColumn}"
                      ${seat.mine ? 'aria-current="true"' : ''}>
                    ${seat.number}<c:if test="${seat.mine}"><small>Vous</small></c:if>
                </span>
            </c:forEach>
        </div>
    </section>
    <p class="hint"><fmt:message key="attendance.student.hint"/></p>
    ${page.qrSvg}
    <p class="hint" style="text-align:center"><fmt:message key="attendance.student.code"/></p>
    <p class="attendance-code mono"><c:out value="${page.manualCode}"/></p>
    <p class="hint" style="text-align:center"><c:out value="${page.expiresLabel}"/></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
