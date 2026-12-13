<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<nav aria-label="Steps">
    <ol class="setup-steps">
        <c:forEach var="item" items="${page.steps}">
            <li class="${item.current() ? 'current' : ''}">
                <c:choose>
                    <c:when test="${item.current()}">
                        <span aria-current="step">${item.number()}. <c:out value="${item.label()}"/></span>
                    </c:when>
                    <c:when test="${not empty page.code}">
                        <a href="${ctx}/app/institution/setup?step=${item.number()}">${item.number()}. <c:out value="${item.label()}"/></a>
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
        <strong>Not saved:</strong>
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
            <h2 class="section-title" id="step-title">Institution</h2>
            <form method="post" action="${ctx}/app/institution/setup" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="saveInfo">
                <label for="setup-name">Name
                    <input id="setup-name" name="name" required maxlength="120"
                           value="<c:out value='${empty page.form.name ? page.name : page.form.name}'/>"
                           ${not empty page.errors['setup-name'] ? 'aria-invalid="true" aria-describedby="setup-name-error"' : ''}>
                    <c:if test="${not empty page.errors['setup-name']}">
                        <span class="field-error" id="setup-name-error"><c:out value="${page.errors['setup-name']}"/></span>
                    </c:if>
                </label>
                <label for="setup-code">Code
                    <input id="setup-code" name="code" required maxlength="64" pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                           placeholder="UNIV_NORTH"
                           value="<c:out value='${empty page.form.code ? page.code : page.form.code}'/>"
                           ${not empty page.errors['setup-code'] ? 'aria-invalid="true" aria-describedby="setup-code-error"' : ''}>
                    <c:if test="${not empty page.errors['setup-code']}">
                        <span class="field-error" id="setup-code-error"><c:out value="${page.errors['setup-code']}"/></span>
                    </c:if>
                </label>
                <label class="span-2" for="setup-description">Description (optional)
                    <input id="setup-description" name="description" maxlength="255"
                           value="<c:out value='${empty page.form.description ? page.description : page.form.description}'/>">
                </label>
                <div class="form-actions span-2">
                    <button class="btn" type="submit">Next</button>
                </div>
            </form>
        </section>

        <c:choose>
            <c:when test="${page.editing}">
                <p><a href="${ctx}/export.jsp">Download XML</a></p>
            </c:when>
            <c:otherwise>
                <section class="panel" aria-labelledby="import-title">
                    <h2 class="section-title" id="import-title">Or import an XML file</h2>
                    <form method="post" action="${ctx}/app/institution/setup" enctype="multipart/form-data" class="row">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="importXml">
                        <label for="import-file">File
                            <input id="import-file" name="file" type="file" accept=".xml,application/xml,text/xml" required>
                        </label>
                        <button class="btn btn-ghost" type="submit">Import</button>
                    </form>
                </section>
            </c:otherwise>
        </c:choose>
    </c:when>

    <%-- Step 2: unit types and their attributes --%>
    <c:when test="${page.step == 2}">
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">Unit types</h2>

            <c:if test="${not page.editing}">
                <form method="post" action="${ctx}/app/institution/setup" class="row setup-template">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="useTemplate">
                    <label for="setup-template">Start from a template
                        <select id="setup-template" name="template">
                            <c:forEach var="template" items="${page.templates}">
                                <option value="${template.value}"><c:out value="${template.label}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <button class="btn btn-ghost" type="submit">Use</button>
                </form>
            </c:if>

            <c:choose>
                <c:when test="${empty page.types}">
                    <p class="muted">No unit types yet.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" role="region" aria-label="Unit types" tabindex="0">
                        <table>
                            <thead>
                            <tr>
                                <th scope="col">Name</th>
                                <th scope="col">Code</th>
                                <th scope="col">Attributes</th>
                                <th scope="col"><span class="visually-hidden">Actions</span></th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="type" items="${page.types}">
                                <tr ${type.selected() ? 'aria-current="true" class="selected"' : ''}>
                                    <td><c:out value="${type.label()}"/></td>
                                    <td class="mono"><c:out value="${type.code()}"/></td>
                                    <td>
                                        <c:out value="${empty type.attributes() ? '—' : type.attributes()}"/>
                                    </td>
                                    <td class="actions">
                                        <a class="btn btn-sm btn-ghost"
                                           href="${ctx}/app/institution/setup?step=2&amp;type=${fn:escapeXml(type.code())}#attributes"
                                           aria-label="Edit the attributes of <c:out value='${type.label()}'/>">Attributes</a>
                                        <c:choose>
                                            <c:when test="${type.usedBy() > 0}">
                                                <span class="hint">Used by ${type.usedBy()} unit(s)</span>
                                            </c:when>
                                            <c:otherwise>
                                                <form method="post" action="${ctx}/app/institution/setup" class="inline">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="action" value="removeType">
                                                    <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                                                    <button class="btn btn-sm btn-ghost" type="submit"
                                                            aria-label="Remove <c:out value='${type.label()}'/>">Remove</button>
                                                </form>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>

            <form method="post" action="${ctx}/app/institution/setup" class="row setup-add">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="addType">
                <label for="type-label">Name
                    <input id="type-label" name="typeLabel" required maxlength="120" placeholder="Department"
                           value="<c:out value='${page.form.typeLabel}'/>"
                           ${not empty page.errors['type-label'] ? 'aria-invalid="true"' : ''}>
                    <c:if test="${not empty page.errors['type-label']}">
                        <span class="field-error"><c:out value="${page.errors['type-label']}"/></span>
                    </c:if>
                </label>
                <label for="type-code">Code
                    <input id="type-code" name="typeCode" required maxlength="64" pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                           placeholder="DEPARTMENT" value="<c:out value='${page.form.typeCode}'/>"
                           ${not empty page.errors['type-code'] ? 'aria-invalid="true"' : ''}>
                    <c:if test="${not empty page.errors['type-code']}">
                        <span class="field-error"><c:out value="${page.errors['type-code']}"/></span>
                    </c:if>
                </label>
                <button class="btn btn-ghost" type="submit">Add type</button>
            </form>
        </section>

        <c:if test="${not empty page.selectedType}">
            <section class="panel" id="attributes" aria-labelledby="attributes-title">
                <div class="panel-head">
                    <h2 class="section-title" id="attributes-title">Attributes of <c:out value="${page.selectedTypeLabel}"/></h2>
                    <a href="${ctx}/app/institution/setup?step=2">Close</a>
                </div>
                <c:choose>
                    <c:when test="${empty page.attributes}">
                        <p class="muted">No attributes.</p>
                    </c:when>
                    <c:otherwise>
                        <div class="table-wrap" role="region" aria-label="Attributes" tabindex="0">
                            <table>
                                <thead>
                                <tr>
                                    <th scope="col">Name</th>
                                    <th scope="col">Key</th>
                                    <th scope="col">Type</th>
                                    <th scope="col">Required</th>
                                    <th scope="col"><span class="visually-hidden">Actions</span></th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="attribute" items="${page.attributes}">
                                    <tr>
                                        <td><c:out value="${attribute.label()}"/></td>
                                        <td class="mono"><c:out value="${attribute.key()}"/></td>
                                        <td><c:out value="${attribute.valueType()}"/></td>
                                        <td>${attribute.required() ? 'Yes' : 'No'}</td>
                                        <td class="actions">
                                            <form method="post" action="${ctx}/app/institution/setup" class="inline">
                                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                <input type="hidden" name="action" value="removeAttribute">
                                                <input type="hidden" name="type" value="<c:out value='${page.selectedType}'/>">
                                                <input type="hidden" name="key" value="<c:out value='${attribute.key()}'/>">
                                                <button class="btn btn-sm btn-ghost" type="submit"
                                                        aria-label="Remove <c:out value='${attribute.label()}'/>">Remove</button>
                                            </form>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>

                <form method="post" action="${ctx}/app/institution/setup#attributes" class="row setup-add">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="addAttribute">
                    <input type="hidden" name="type" value="<c:out value='${page.selectedType}'/>">
                    <label for="attr-label">Name
                        <input id="attr-label" name="attrLabel" required maxlength="120" placeholder="Capacity"
                               value="<c:out value='${page.form.attrLabel}'/>"
                               ${not empty page.errors['attr-label'] ? 'aria-invalid="true"' : ''}>
                        <c:if test="${not empty page.errors['attr-label']}">
                            <span class="field-error"><c:out value="${page.errors['attr-label']}"/></span>
                        </c:if>
                    </label>
                    <label for="attr-key">Key
                        <input id="attr-key" name="attrKey" required maxlength="100" pattern="[A-Za-z][A-Za-z0-9_]*"
                               placeholder="capacity" value="<c:out value='${page.form.attrKey}'/>"
                               ${not empty page.errors['attr-key'] ? 'aria-invalid="true"' : ''}>
                        <c:if test="${not empty page.errors['attr-key']}">
                            <span class="field-error"><c:out value="${page.errors['attr-key']}"/></span>
                        </c:if>
                    </label>
                    <label for="attr-type">Type
                        <select id="attr-type" name="attrType">
                            <c:forEach var="option" items="${page.valueTypes}">
                                <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <label class="checkbox setup-required" for="attr-required">
                        <input id="attr-required" name="attrRequired" type="checkbox">
                        <span>Required</span>
                    </label>
                    <button class="btn btn-ghost" type="submit">Add attribute</button>
                </form>
            </section>
        </c:if>

        <div class="form-actions setup-nav">
            <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=1">Back</a>
            <a class="btn" href="${ctx}/app/institution/setup?step=3">Next</a>
        </div>
    </c:when>

    <%-- Step 3: relations --%>
    <c:otherwise>
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">Relations</h2>
            <form method="post" action="${ctx}/app/institution/setup" id="relations-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="save">
                <c:choose>
                    <c:when test="${fn:length(page.types) < 2}">
                        <p class="muted">Add at least two unit types to define relations.</p>
                    </c:when>
                    <c:otherwise>
                        <p class="muted">Tick a box when the row type can contain the column type.</p>
                        <div class="table-wrap" role="region" aria-label="Relations" tabindex="0">
                            <table class="setup-matrix">
                                <thead>
                                <tr>
                                    <th scope="col"><span class="visually-hidden">Parent type</span></th>
                                    <c:forEach var="type" items="${page.types}">
                                        <th scope="col"><c:out value="${type.label()}"/></th>
                                    </c:forEach>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="row" items="${page.matrix}">
                                    <tr>
                                        <th scope="row"><c:out value="${row.parentLabel()}"/></th>
                                        <c:forEach var="cell" items="${row.cells()}">
                                            <td>
                                                <c:choose>
                                                    <c:when test="${cell.self()}">
                                                        <span aria-hidden="true">—</span>
                                                    </c:when>
                                                    <c:when test="${cell.inUse()}">
                                                        <input type="hidden" name="pair" value="<c:out value='${cell.value()}'/>">
                                                        <input type="checkbox" checked disabled
                                                               title="Used by existing units"
                                                               aria-label="<c:out value='${row.parentLabel()}'/> contains <c:out value='${cell.childLabel()}'/> (used by existing units)">
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="checkbox" name="pair" value="<c:out value='${cell.value()}'/>"
                                                               data-reverse="<c:out value='${cell.reverseValue()}'/>"
                                                               ${cell.checked() ? 'checked' : ''}
                                                               ${cell.reverse() ? 'disabled title="The opposite relation is ticked"' : ''}
                                                               aria-label="<c:out value='${row.parentLabel()}'/> contains <c:out value='${cell.childLabel()}'/>">
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                        </c:forEach>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
                <div class="form-actions setup-nav">
                    <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=2">Back</a>
                    <button class="btn" type="submit"><c:out value="${page.applyLabel}"/></button>
                </div>
            </form>
        </section>
        <script>
            (function () {
                // A type cannot contain its own parent type: ticking one direction locks the other.
                var form = document.getElementById('relations-form');
                if (!form) {
                    return;
                }
                form.addEventListener('change', function (event) {
                    var box = event.target;
                    var reverse = box.getAttribute('data-reverse');
                    if (!reverse) {
                        return;
                    }
                    var boxes = form.querySelectorAll('input[type="checkbox"][data-reverse]');
                    for (var i = 0; i < boxes.length; i++) {
                        if (boxes[i].value === reverse) {
                            boxes[i].disabled = box.checked;
                            boxes[i].title = box.checked ? 'The opposite relation is ticked' : '';
                        }
                    }
                });
            })();
        </script>
    </c:otherwise>
</c:choose>

<form method="post" action="${ctx}/app/institution/setup" class="setup-cancel">
    <input type="hidden" name="csrfToken" value="${csrfToken}">
    <input type="hidden" name="action" value="cancel">
    <button class="btn btn-sm btn-ghost" type="submit">Cancel</button>
</form>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
