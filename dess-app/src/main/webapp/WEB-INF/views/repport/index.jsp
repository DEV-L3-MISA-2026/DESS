<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<fmt:message key="repport.contentLabel" var="contentLabel"/>

<c:if test="${not empty page.error}">
    <div class="flash error" role="alert">${page.error}</div>
</c:if>

<c:if test="${page.writable}">
    <section class="panel" aria-labelledby="repport-form-title">
        <div class="panel-head">
            <h2 class="section-title" id="repport-form-title"><fmt:message key="repport.formTitle"/></h2>
        </div>
        <form method="post" action="${page.contextPath}/app/repport" class="stack">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createRepport">
            <label for="repport-content"><c:out value="${contentLabel}"/></label>
            <textarea id="repport-content" name="content" required>${page.contentDraft}</textarea>
            <button type="submit" class="btn"><fmt:message key="repport.submit"/></button>
        </form>
    </section>
</c:if>

<section class="panel" aria-labelledby="repport-list-title">
    <div class="panel-head">
        <h2 class="section-title" id="repport-list-title"><fmt:message key="repport.listTitle"/></h2>
    </div>
    <c:choose>
        <c:when test="${empty page.repports}">
            <p class="empty"><fmt:message key="repport.empty"/></p>
        </c:when>
        <c:otherwise>
            <ul>
                <c:forEach var="item" items="${page.repports}">
                    <li>
                        <strong><fmt:message key="repport.user"/> ${item.userId()} :</strong> ${item.content()}
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
