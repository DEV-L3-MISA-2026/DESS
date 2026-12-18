<%-- Shared top bar: drawer toggle (phones), page context, language and account controls. --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<fmt:message key="shell.collapseNavigation" var="collapseNavLabel"/>
<fmt:message key="shell.expandNavigation" var="expandNavLabel"/>
<fmt:message key="shell.openNavigation" var="openNavLabel"/>
<fmt:message key="shell.closeNavigation" var="closeNavLabel"/>
<header class="dess-topbar">
    <div class="dess-topbar-left">
        <c:if test="${not standaloneLayout}">
        <button type="button" class="dess-nav-toggle" data-nav-toggle
                aria-expanded="true" aria-controls="dess-sidebar"
                aria-label="${collapseNavLabel}"
                data-label-collapse="${collapseNavLabel}"
                data-label-expand="${expandNavLabel}"
                data-label-open="${openNavLabel}"
                data-label-close="${closeNavLabel}">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <rect x="3" y="4" width="18" height="16" rx="2"/>
                <path d="M9 4v16"/>
            </svg>
        </button>
        </c:if>
        <div class="dess-topbar-context">
            <span class="dess-topbar-title"><c:out value="${pageTitle}"/></span>
            <c:if test="${not empty topbarContext}">
                <span class="dess-topbar-separator" aria-hidden="true">/</span>
                <span class="dess-topbar-section"><c:out value="${topbarContext}"/></span>
            </c:if>
        </div>
    </div>
    <div class="dess-topbar-right">
        <%@ include file="/WEB-INF/views/components/language-switch.jspf" %>
        <%@ include file="/WEB-INF/views/components/user-menu.jspf" %>
    </div>
</header>
