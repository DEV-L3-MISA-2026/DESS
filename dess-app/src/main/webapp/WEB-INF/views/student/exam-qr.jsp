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
    <p class="hint"><fmt:message key="attendance.student.hint"/></p>
    ${page.qrSvg}
    <p class="hint" style="text-align:center"><fmt:message key="attendance.student.code"/></p>
    <p class="attendance-code mono"><c:out value="${page.manualCode}"/></p>
    <p class="hint" style="text-align:center"><c:out value="${page.expiresLabel}"/></p>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
