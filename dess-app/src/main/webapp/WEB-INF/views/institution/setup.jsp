<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>
<c:set var="setupPath" value="${ctx}/app/institution/setup"/>

<nav aria-label="<fmt:message key='setup.stepsLabel'/>">
    <ol class="setup-steps">
        <c:forEach var="item" items="${page.steps}">
            <li class="${item.current() ? 'current' : ''}">
                <c:choose>
                    <c:when test="${item.current()}">
                        <span aria-current="step">${item.number()}. <c:out value="${item.label()}"/></span>
                    </c:when>
                    <c:when test="${not empty page.code}">
                        <a href="${setupPath}?step=${item.number()}">${item.number()}. <c:out value="${item.label()}"/></a>
                    </c:when>
                    <c:otherwise>
                        <span>${item.number()}. <c:out value="${item.label()}"/></span>
                    </c:otherwise>
                </c:choose>
            </li>
        </c:forEach>
    </ol>
</nav>

<c:if test="${not empty page.errors.form}">
    <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
</c:if>
<c:if test="${not empty page.problems}">
    <div class="flash error" role="alert">
        <strong><fmt:message key="setup.notSaved"/></strong>
        <ul>
            <c:forEach var="problem" items="${page.problems}">
                <li><c:out value="${problem}"/></li>
            </c:forEach>
        </ul>
    </div>
</c:if>
<c:set var="validationErrors" value="${page.errors}"/>
<%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

<c:choose>
    <%-- Step 1: institution details --%>
    <c:when test="${page.step == 1}">
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title"><fmt:message key="setup.step.institution"/></h2>
            <form method="post" action="${setupPath}" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="saveInfo">
                <label for="setup-name"><fmt:message key="setup.name"/>
                    <input id="setup-name" name="name" required maxlength="120"
                           value="<c:out value='${empty page.form.name ? page.name : page.form.name}'/>"
                           ${not empty page.errors['setup-name'] ? 'aria-invalid="true" aria-describedby="setup-name-error"' : ''}>
                    <c:if test="${not empty page.errors['setup-name']}">
                        <span class="field-error" id="setup-name-error"><c:out value="${page.errors['setup-name']}"/></span>
                    </c:if>
                </label>
                <label for="setup-code"><fmt:message key="setup.code"/>
                    <input id="setup-code" name="code" required maxlength="64" pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                           placeholder="UNIV_NORTH"
                           value="<c:out value='${empty page.form.code ? page.code : page.form.code}'/>"
                           ${not empty page.errors['setup-code'] ? 'aria-invalid="true" aria-describedby="setup-code-error"' : ''}>
                    <c:if test="${not empty page.errors['setup-code']}">
                        <span class="field-error" id="setup-code-error"><c:out value="${page.errors['setup-code']}"/></span>
                    </c:if>
                </label>
                <label class="span-2" for="setup-description"><fmt:message key="setup.descriptionOptional"/>
                    <input id="setup-description" name="description" maxlength="255"
                           value="<c:out value='${empty page.form.description ? page.description : page.form.description}'/>">
                </label>
                <div class="form-actions span-2">
                    <button class="btn" type="submit"><fmt:message key="setup.next"/></button>
                </div>
            </form>
        </section>

        <c:choose>
            <c:when test="${page.editing}">
                <p><a href="${ctx}/export.jsp"><fmt:message key="setup.downloadXml"/></a></p>
            </c:when>
            <c:otherwise>
                <section class="panel" aria-labelledby="import-title">
                    <h2 class="section-title" id="import-title"><fmt:message key="setup.import.title"/></h2>
                    <form method="post" action="${setupPath}" enctype="multipart/form-data" class="row">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="importXml">
                        <label for="import-file"><fmt:message key="setup.import.file"/>
                            <input id="import-file" name="file" type="file" accept=".xml,application/xml,text/xml" required>
                        </label>
                        <button class="btn btn-ghost" type="submit"><fmt:message key="setup.import.action"/></button>
                    </form>
                </section>
            </c:otherwise>
        </c:choose>
    </c:when>

    <%-- Step 2: the structure as a graph of unit types --%>
    <c:otherwise>
        <c:set var="hasSide" value="${not empty page.addParent or not empty page.type}"/>
        <div class="inst-layout${hasSide ? ' with-side' : ''}">
            <section class="panel" aria-labelledby="step-title">
                <h2 class="section-title" id="step-title"><fmt:message key="setup.step.structure"/></h2>
                <c:if test="${page.showTemplates}">
                        <fmt:message key="setup.template.confirm" var="templateConfirm"/>
                        <form method="post" action="${setupPath}" class="row setup-template"
                              ${page.typeCount > 0 ? 'data-confirm="'.concat(fn:escapeXml(templateConfirm)).concat('"') : ''}>
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="useTemplate">
                            <label for="setup-template"><fmt:message key="setup.template.title"/>
                                <select id="setup-template" name="template">
                                    <c:forEach var="template" items="${page.templates}">
                                        <option value="${template.value}"><c:out value="${template.label}"/></option>
                                    </c:forEach>
                                </select>
                            </label>
                            <button class="btn btn-ghost" type="submit"><fmt:message key="setup.template.use"/></button>
                        </form>
                </c:if>
                <c:set var="graph" value="${page.graph}"/>
                <fmt:message key="setup.graphLabel" var="graphLabel"/>
                <c:set var="graphAddHref" value="${setupPath}?step=2&add=root#panel"/>
                <fmt:message key="setup.addType" var="graphAddText"/>
                <%@ include file="/WEB-INF/views/institution/graph.jspf" %>
            </section>

            <c:if test="${hasSide}">
            <aside class="panel inst-side" id="panel" aria-labelledby="side-title">
                <c:choose>
                    <%-- New type, under a parent type or at the top --%>
                    <c:when test="${not empty page.addParent}">
                        <div class="panel-head">
                            <h2 class="section-title" id="side-title">
                                <fmt:message key="setup.newType"/>
                                <c:if test="${not empty page.addParentLabel}">
                                    <fmt:message key="setup.under"/> <c:out value="${page.addParentLabel}"/>
                                </c:if>
                            </h2>
                        </div>
                        <form method="post" action="${setupPath}" class="stack">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="addType">
                            <input type="hidden" name="add" value="<c:out value='${page.addParent}'/>">
                            <label for="type-label"><fmt:message key="setup.name"/>
                                <input id="type-label" name="typeLabel" required maxlength="120" placeholder="Department"
                                       value="<c:out value='${page.form.typeLabel}'/>"
                                       ${not empty page.errors['type-label'] ? 'aria-invalid="true"' : ''}>
                                <c:if test="${not empty page.errors['type-label']}">
                                    <span class="field-error"><c:out value="${page.errors['type-label']}"/></span>
                                </c:if>
                            </label>
                            <label for="type-code"><fmt:message key="setup.code"/>
                                <input id="type-code" name="typeCode" required maxlength="64" pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                                       placeholder="DEPARTMENT" value="<c:out value='${page.form.typeCode}'/>"
                                       ${not empty page.errors['type-code'] ? 'aria-invalid="true"' : ''}>
                                <c:if test="${not empty page.errors['type-code']}">
                                    <span class="field-error"><c:out value="${page.errors['type-code']}"/></span>
                                </c:if>
                            </label>
                            <div class="form-actions">
                                <button class="btn" type="submit"><fmt:message key="setup.add"/></button>
                                <a class="btn btn-ghost" href="${setupPath}?step=2"><fmt:message key="setup.cancel"/></a>
                            </div>
                        </form>
                    </c:when>

                    <%-- Selected type --%>
                    <c:when test="${not empty page.type}">
                        <c:set var="type" value="${page.type}"/>
                        <div class="panel-head">
                            <h2 class="section-title" id="side-title"><c:out value="${type.label()}"/></h2>
                            <a href="${setupPath}?step=2"><fmt:message key="setup.close"/></a>
                        </div>
                        <p class="muted mono flush-top"><c:out value="${type.code()}"/></p>

                        <form method="post" action="${setupPath}" class="row">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="renameType">
                            <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                            <label for="type-label"><fmt:message key="setup.name"/>
                                <input id="type-label" name="typeLabel" required maxlength="120"
                                       value="<c:out value='${empty page.form.typeLabel ? type.label() : page.form.typeLabel}'/>">
                            </label>
                            <button class="btn btn-ghost" type="submit"><fmt:message key="setup.rename"/></button>
                        </form>

                        <h3 class="form-section-title"><fmt:message key="setup.canContain"/></h3>
                        <c:choose>
                            <c:when test="${empty type.children()}">
                                <p class="muted"><fmt:message key="setup.noOtherType"/></p>
                            </c:when>
                            <c:otherwise>
                                <form method="post" action="${setupPath}" class="stack">
                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                    <input type="hidden" name="action" value="setChildren">
                                    <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                                    <c:forEach var="child" items="${type.children()}" varStatus="status">
                                        <label class="checkbox" for="child-${status.index}">
                                            <input id="child-${status.index}" type="checkbox" name="child"
                                                   value="<c:out value='${child.code()}'/>"
                                                   ${child.checked() ? 'checked' : ''} ${child.locked() ? 'disabled' : ''}>
                                            <span><c:out value="${child.label()}"/></span>
                                            <c:if test="${not empty child.reason()}">
                                                <span class="hint"><c:out value="${child.reason()}"/></span>
                                            </c:if>
                                        </label>
                                        <c:if test="${child.locked() and child.checked()}">
                                            <input type="hidden" name="child" value="<c:out value='${child.code()}'/>">
                                        </c:if>
                                    </c:forEach>
                                    <div>
                                        <button class="btn btn-ghost" type="submit"><fmt:message key="setup.saveRelations"/></button>
                                    </div>
                                </form>
                            </c:otherwise>
                        </c:choose>

                        <h3 class="form-section-title"><fmt:message key="setup.attributes"/></h3>
                        <c:if test="${not empty type.attributes()}">
                            <ul class="setup-attributes">
                                <c:forEach var="attribute" items="${type.attributes()}">
                                    <li>
                                        <span>
                                            <c:out value="${attribute.label()}"/>
                                            <span class="muted mono"><c:out value="${attribute.key()}"/> · <c:out value="${attribute.valueType()}"/><c:if test="${attribute.required()}"> · <fmt:message key="setup.required"/></c:if></span>
                                        </span>
                                        <form method="post" action="${setupPath}" class="inline">
                                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                                            <input type="hidden" name="action" value="removeAttribute">
                                            <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                                            <input type="hidden" name="key" value="<c:out value='${attribute.key()}'/>">
                                            <button class="btn btn-sm btn-ghost" type="submit"
                                                    aria-label="<fmt:message key='setup.remove'/> <c:out value='${attribute.label()}'/>"><fmt:message key="setup.remove"/></button>
                                        </form>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:if>
                        <form method="post" action="${setupPath}" class="stack">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="addAttribute">
                            <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                            <label for="attr-label"><fmt:message key="setup.name"/>
                                <input id="attr-label" name="attrLabel" required maxlength="120" placeholder="Capacity"
                                       value="<c:out value='${page.form.attrLabel}'/>"
                                       ${not empty page.errors['attr-label'] ? 'aria-invalid="true"' : ''}>
                                <c:if test="${not empty page.errors['attr-label']}">
                                    <span class="field-error"><c:out value="${page.errors['attr-label']}"/></span>
                                </c:if>
                            </label>
                            <label for="attr-key"><fmt:message key="setup.key"/>
                                <input id="attr-key" name="attrKey" required maxlength="100" pattern="[A-Za-z][A-Za-z0-9_]*"
                                       placeholder="capacity" value="<c:out value='${page.form.attrKey}'/>"
                                       ${not empty page.errors['attr-key'] ? 'aria-invalid="true"' : ''}>
                                <c:if test="${not empty page.errors['attr-key']}">
                                    <span class="field-error"><c:out value="${page.errors['attr-key']}"/></span>
                                </c:if>
                            </label>
                            <label for="attr-type"><fmt:message key="setup.valueType"/>
                                <select id="attr-type" name="attrType">
                                    <c:forEach var="option" items="${page.valueTypes}">
                                        <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                            </label>
                            <label class="checkbox" for="attr-required">
                                <input id="attr-required" name="attrRequired" type="checkbox">
                                <span><fmt:message key="setup.required"/></span>
                            </label>
                            <div>
                                <button class="btn btn-ghost" type="submit"><fmt:message key="setup.addAttribute"/></button>
                            </div>
                        </form>

                        <div class="inst-delete">
                            <c:choose>
                                <c:when test="${type.usedBy() > 0}">
                                    <p class="hint"><fmt:message key="setup.typeInUse"/></p>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="${setupPath}">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="removeType">
                                        <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                                        <button class="btn btn-sm btn-danger" type="submit"><fmt:message key="setup.removeType"/></button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </c:when>

                </c:choose>
            </aside>
            </c:if>
        </div>

        <form method="post" action="${setupPath}" class="form-actions setup-nav">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="save">
            <a class="btn btn-ghost" href="${setupPath}?step=1"><fmt:message key="setup.back"/></a>
            <button class="btn" type="submit"><c:out value="${page.applyLabel}"/></button>
        </form>
    </c:otherwise>
</c:choose>

<form method="post" action="${setupPath}" class="setup-cancel">
    <input type="hidden" name="csrfToken" value="${csrfToken}">
    <input type="hidden" name="action" value="cancel">
    <button class="btn btn-sm btn-ghost" type="submit"><fmt:message key="setup.cancel"/></button>
</form>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
