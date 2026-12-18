<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<section class="panel">
    <c:set var="emptyState" value="${page.state}"/>
    <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
</section>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
