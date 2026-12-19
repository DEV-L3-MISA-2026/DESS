<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:if test="${page.hasReport}">
    <section class="panel" aria-labelledby="import-report-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="import-report-title"><fmt:message key="studentImport.reportTitle"/></h2>
                <c:if test="${not empty page.lines}">
                    <p class="panel-note"><c:out value="${page.summary}"/></p>
                </c:if>
            </div>
            <a class="btn btn-ghost btn-sm" href="${ctx}/app/people?section=students"><fmt:message key="studentImport.back"/></a>
        </div>

        <c:choose>
            <c:when test="${not empty page.fileProblems}">
                <div class="flash error" role="alert">
                    <strong><fmt:message key="studentImport.fileProblemsTitle"/></strong>
                    <ul>
                        <c:forEach var="problem" items="${page.fileProblems}">
                            <li><c:out value="${problem}"/></li>
                        </c:forEach>
                    </ul>
                </div>
            </c:when>
            <c:when test="${page.imported}">
                <div class="flash success" role="status"><c:out value="${page.summary}"/></div>
            </c:when>
            <c:when test="${page.valid}">
                <div class="flash info" role="status"><c:out value="${page.nextStep}"/></div>
            </c:when>
            <c:otherwise>
                <div class="flash error" role="alert"><c:out value="${page.nextStep}"/></div>
            </c:otherwise>
        </c:choose>

        <c:if test="${not empty page.lines}">
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='studentImport.reportLabel'/>">
                <table class="table-stack">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="studentImport.col.line"/></th>
                        <th scope="col"><fmt:message key="studentImport.col.name"/></th>
                        <th scope="col"><fmt:message key="studentImport.col.email"/></th>
                        <th scope="col"><fmt:message key="studentImport.col.registration"/></th>
                        <th scope="col"><fmt:message key="studentImport.col.status"/></th>
                        <th scope="col"><fmt:message key="studentImport.col.reasons"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="line" items="${page.lines}">
                        <tr>
                            <td data-label="<fmt:message key='studentImport.col.line'/>"><c:out value="${line.lineNumber}"/></td>
                            <td data-label="<fmt:message key='studentImport.col.name'/>"><c:out value="${line.displayName}"/></td>
                            <td data-label="<fmt:message key='studentImport.col.email'/>"><c:out value="${line.email}"/></td>
                            <td data-label="<fmt:message key='studentImport.col.registration'/>"><c:out value="${line.registrationNumber}"/></td>
                            <td data-label="<fmt:message key='studentImport.col.status'/>">
                                <c:choose>
                                    <c:when test="${not line.accepted}">
                                        <span class="badge danger"><fmt:message key="studentImport.status.refused"/></span>
                                    </c:when>
                                    <c:when test="${page.imported}">
                                        <span class="badge ok"><fmt:message key="studentImport.status.created"/></span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge info"><fmt:message key="studentImport.status.accepted"/></span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td data-label="<fmt:message key='studentImport.col.reasons'/>">
                                <c:choose>
                                    <c:when test="${empty line.problems}">&mdash;</c:when>
                                    <c:otherwise>
                                        <ul class="import-problems">
                                            <c:forEach var="problem" items="${line.problems}">
                                                <li><c:out value="${problem}"/></li>
                                            </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:if>
    </section>
</c:if>

<c:if test="${not page.imported}">
    <section class="panel" aria-labelledby="import-form-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="import-form-title"><fmt:message key="studentImport.formTitle"/></h2>
                <p class="panel-note"><fmt:message key="studentImport.formatText"/></p>
            </div>
        </div>

        <c:if test="${not empty page.error}">
            <div class="flash error" role="alert"><c:out value="${page.error}"/></div>
        </c:if>

        <form method="post" action="${ctx}/app/people/import"
              enctype="multipart/form-data" class="stack">
            <input type="hidden" name="csrfToken" value="${csrfToken}">

            <div class="field">
                <label for="import-file"><fmt:message key="studentImport.fileLabel"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
                <input id="import-file" name="file" type="file" accept=".csv,.xlsx,.xml,text/csv,text/xml,application/xml,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" required
                       aria-describedby="import-file-hint import-format"
                       <c:if test="${not empty page.error}">aria-invalid="true"</c:if>>
                <p class="hint" id="import-file-hint"><fmt:message key="studentImport.fileHint"/></p>
            </div>

            <div id="import-format">
                <h3 class="form-section-title"><fmt:message key="studentImport.formatTitle"/></h3>
                <p class="hint"><fmt:message key="studentImport.formatColumns"/></p>
                <pre class="import-sample mono">nom;prenom;email;matricule
Rakoto;Hery;hery.rakoto@example.org;2026-0001</pre>
                <p class="hint"><fmt:message key="studentImport.formatXml"/></p>
                <pre class="import-sample mono">&lt;etudiants&gt;
  &lt;etudiant&gt;
    &lt;nom&gt;Rakoto&lt;/nom&gt;
    &lt;prenom&gt;Hery&lt;/prenom&gt;
    &lt;email&gt;hery.rakoto@example.org&lt;/email&gt;
    &lt;matricule&gt;2026-0001&lt;/matricule&gt;
  &lt;/etudiant&gt;
&lt;/etudiants&gt;</pre>
                <p><a href="${ctx}/app/people/import?download=template"><fmt:message key="studentImport.template"/></a></p>
            </div>

            <div class="form-actions">
                <button class="btn" type="submit" name="mode" value="import"><fmt:message key="studentImport.submit"/></button>
                <button class="btn btn-ghost" type="submit" name="mode" value="check"><fmt:message key="studentImport.check"/></button>
                <a class="btn btn-ghost" href="${ctx}/app/people?section=students"><fmt:message key="people.cancel"/></a>
            </div>
        </form>
    </section>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
