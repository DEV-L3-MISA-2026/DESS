<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<nav aria-label="Setup steps">
    <ol class="setup-steps">
        <c:forEach var="item" items="${page.steps}">
            <li class="${item.current() ? 'current' : item.done() ? 'done' : ''}">
                <c:choose>
                    <c:when test="${item.current()}">
                        <span aria-current="step"><span class="setup-step-number">${item.number()}</span>
                            <c:out value="${item.label()}"/></span>
                    </c:when>
                    <c:when test="${not empty page.code}">
                        <a href="${ctx}/app/institution/setup?step=${item.number()}">
                            <span class="setup-step-number">${item.number()}</span>
                            <c:out value="${item.label()}"/><c:if test="${item.done()}">
                            <span class="visually-hidden">(visited)</span></c:if>
                        </a>
                    </c:when>
                    <c:otherwise>
                        <span><span class="setup-step-number">${item.number()}</span>
                            <c:out value="${item.label()}"/></span>
                    </c:otherwise>
                </c:choose>
            </li>
        </c:forEach>
    </ol>
</nav>

<c:if test="${not empty page.errors.form}">
    <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
</c:if>
<c:set var="validationErrors" value="${page.errors}"/>
<%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

<c:choose>
    <%-- Step 1: institution details --%>
    <c:when test="${page.step == 1}">
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">1. Institution</h2>
            <p class="panel-note">The name and code identify the institution in the application and in the XML file.</p>
            <form method="post" action="${ctx}/app/institution/setup" class="grid">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="saveInfo">
                <label for="setup-name">Name <span class="req" aria-hidden="true">*</span>
                    <input id="setup-name" name="name" required maxlength="120"
                           value="<c:out value='${empty page.form.name ? page.name : page.form.name}'/>"
                           ${not empty page.errors['setup-name'] ? 'aria-invalid="true" aria-describedby="setup-name-error"' : ''}>
                    <c:if test="${not empty page.errors['setup-name']}">
                        <span class="field-error" id="setup-name-error"><c:out value="${page.errors['setup-name']}"/></span>
                    </c:if>
                </label>
                <label for="setup-code">Code <span class="req" aria-hidden="true">*</span>
                    <input id="setup-code" name="code" required maxlength="64" pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                           value="<c:out value='${empty page.form.code ? page.code : page.form.code}'/>"
                           ${not empty page.errors['setup-code'] ? 'aria-invalid="true" aria-describedby="setup-code-error"' : 'aria-describedby="setup-code-hint"'}>
                    <span class="hint" id="setup-code-hint">Letters, digits, _, . or -. For example UNIV_NORTH.</span>
                    <c:if test="${not empty page.errors['setup-code']}">
                        <span class="field-error" id="setup-code-error"><c:out value="${page.errors['setup-code']}"/></span>
                    </c:if>
                </label>
                <label class="span-2" for="setup-description">Description
                    <input id="setup-description" name="description" maxlength="255" placeholder="Optional"
                           value="<c:out value='${empty page.form.description ? page.description : page.form.description}'/>">
                </label>
                <div class="form-actions span-2">
                    <button class="btn" type="submit">Continue to unit types</button>
                </div>
            </form>
        </section>
    </c:when>

    <%-- Step 2: unit types --%>
    <c:when test="${page.step == 2}">
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">2. Unit types</h2>
            <p class="panel-note">The kinds of unit your institution uses, for example faculty, department or class.</p>

            <c:if test="${not page.editing}">
                <h3 class="form-section-title">Start from a template</h3>
                <p class="hint">A template replaces the types and relations below. You can change them afterwards.</p>
                <form method="post" action="${ctx}/app/institution/setup" class="row">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="useTemplate">
                    <label>Template
                        <select name="template">
                            <c:forEach var="template" items="${page.templates}">
                                <option value="${template.value}"><c:out value="${template.label}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <button class="btn btn-ghost" type="submit">Use this template</button>
                </form>
            </c:if>

            <h3 class="form-section-title">Types (${fn:length(page.types)})</h3>
            <c:choose>
                <c:when test="${empty page.types}">
                    <div class="empty">
                        <p><strong>No unit types yet.</strong></p>
                        <p>Add the types below, or start from a template.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" role="region" aria-label="Unit types" tabindex="0">
                        <table>
                            <thead>
                            <tr>
                                <th scope="col">Type</th>
                                <th scope="col">Attributes</th>
                                <c:if test="${page.editing}"><th scope="col">Units</th></c:if>
                                <th scope="col">Actions</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="type" items="${page.types}">
                                <tr>
                                    <td><strong><c:out value="${type.label()}"/></strong>
                                        <div class="mono muted"><c:out value="${type.code()}"/></div></td>
                                    <td>${type.attributeCount()}</td>
                                    <c:if test="${page.editing}"><td>${type.usedBy()}</td></c:if>
                                    <td>
                                        <c:choose>
                                            <c:when test="${type.usedBy() > 0}">
                                                <span class="hint">In use: move or delete its units first.</span>
                                            </c:when>
                                            <c:otherwise>
                                                <form method="post" action="${ctx}/app/institution/setup" class="inline">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="action" value="removeType">
                                                    <input type="hidden" name="type" value="<c:out value='${type.code()}'/>">
                                                    <button class="btn btn-sm btn-ghost" type="submit"
                                                            aria-label="Remove the type <c:out value='${type.label()}'/>">Remove</button>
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

            <h3 class="form-section-title">Add a type</h3>
            <form method="post" action="${ctx}/app/institution/setup" class="row" id="add-type-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="addType">
                <label for="type-label">Label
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
            <p class="hint">Custom attributes can be added to a type later, in the XML file.</p>

            <div class="form-actions setup-nav">
                <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=1">Back</a>
                <a class="btn" href="${ctx}/app/institution/setup?step=3">Continue to relations</a>
            </div>
        </section>
    </c:when>

    <%-- Step 3: relation matrix --%>
    <c:when test="${page.step == 3}">
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">3. Relations</h2>
            <p class="panel-note">
                Tick a cell when the type of the row may contain the type of the column directly.
                A type can never contain itself.
            </p>
            <c:choose>
                <c:when test="${fn:length(page.types) < 2}">
                    <div class="empty">
                        <p><strong>At least two unit types are needed.</strong></p>
                        <p><a href="${ctx}/app/institution/setup?step=2">Add unit types</a> first.</p>
                    </div>
                    <div class="form-actions setup-nav">
                        <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=2">Back</a>
                        <a class="btn" href="${ctx}/app/institution/setup?step=4">Continue to first units</a>
                    </div>
                </c:when>
                <c:otherwise>
                    <form method="post" action="${ctx}/app/institution/setup">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="savePairs">
                        <div class="table-wrap" role="region" aria-label="Relation matrix" tabindex="0">
                            <table class="setup-matrix">
                                <thead>
                                <tr>
                                    <th scope="col">Parent ↓ / child →</th>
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
                                                        <span class="visually-hidden">Not allowed</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="checkbox" name="pair" value="<c:out value='${cell.value()}'/>"
                                                               ${cell.checked() ? 'checked' : ''}
                                                               aria-label="<c:out value='${row.parentLabel()}'/> can contain <c:out value='${cell.childLabel()}'/>${cell.inUse() ? ' (used by existing units)' : ''}">
                                                        <c:if test="${cell.inUse()}"><span class="hint setup-in-use">in use</span></c:if>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                        </c:forEach>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                        <p class="hint">"in use" marks a relation that existing units rely on; removing it is refused when you apply.</p>
                        <div class="form-actions setup-nav">
                            <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=2">Back</a>
                            <button class="btn" type="submit">Save and continue to first units</button>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </section>
    </c:when>

    <%-- Step 4: first root units --%>
    <c:when test="${page.step == 4}">
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">4. First units</h2>
            <p class="panel-note">
                Add the top-level units, for example the institution itself or its campuses. This step is
                optional: you can add every unit later on the structure page.
            </p>
            <c:choose>
                <c:when test="${empty page.roots}">
                    <p class="muted">No top-level unit yet.</p>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap" role="region" aria-label="Top-level units" tabindex="0">
                        <table>
                            <thead>
                            <tr><th scope="col">Unit</th><th scope="col">Type</th><th scope="col">Actions</th></tr>
                            </thead>
                            <tbody>
                            <c:forEach var="root" items="${page.roots}">
                                <tr>
                                    <td><strong><c:out value="${root.name()}"/></strong>
                                        <div class="mono muted"><c:out value="${root.code()}"/></div></td>
                                    <td><c:out value="${root.typeLabel()}"/></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${root.isNew()}">
                                                <form method="post" action="${ctx}/app/institution/setup" class="inline">
                                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                    <input type="hidden" name="action" value="removeRoot">
                                                    <input type="hidden" name="root" value="<c:out value='${root.id()}'/>">
                                                    <button class="btn btn-sm btn-ghost" type="submit"
                                                            aria-label="Remove <c:out value='${root.name()}'/>">Remove</button>
                                                </form>
                                            </c:when>
                                            <c:otherwise><span class="hint">Existing unit</span></c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>

            <c:if test="${not empty page.typeOptions}">
                <h3 class="form-section-title">Add a top-level unit</h3>
                <form method="post" action="${ctx}/app/institution/setup" class="row">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="addRoot">
                    <label for="root-name">Name
                        <input id="root-name" name="rootName" required maxlength="120"
                               value="<c:out value='${page.form.rootName}'/>"
                               ${not empty page.errors['root-name'] ? 'aria-invalid="true"' : ''}>
                        <c:if test="${not empty page.errors['root-name']}">
                            <span class="field-error"><c:out value="${page.errors['root-name']}"/></span>
                        </c:if>
                    </label>
                    <label for="root-code">Code
                        <input id="root-code" name="rootCode" required maxlength="64" pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                               value="<c:out value='${page.form.rootCode}'/>"
                               ${not empty page.errors['root-code'] ? 'aria-invalid="true"' : ''}>
                        <c:if test="${not empty page.errors['root-code']}">
                            <span class="field-error"><c:out value="${page.errors['root-code']}"/></span>
                        </c:if>
                    </label>
                    <label for="root-type">Type
                        <select id="root-type" name="typeCode" required>
                            <c:forEach var="option" items="${page.typeOptions}">
                                <option value="${option.value}" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <button class="btn btn-ghost" type="submit">Add unit</button>
                </form>
                <p class="hint">A type with required attributes cannot be used here; add such units on the structure page.</p>
            </c:if>

            <div class="form-actions setup-nav">
                <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=3">Back</a>
                <a class="btn" href="${ctx}/app/institution/setup?step=5">Continue to review</a>
            </div>
        </section>
    </c:when>

    <%-- Step 5: review and apply --%>
    <c:otherwise>
        <section class="panel" aria-labelledby="step-title">
            <h2 class="section-title" id="step-title">5. Review</h2>
            <p>
                <strong><c:out value="${page.name}"/></strong> <span class="mono"><c:out value="${page.code}"/></span>
                · ${fn:length(page.types)} unit types
            </p>
            <c:if test="${not empty page.diff}">
                <p>Changes: <c:out value="${page.diff.summary()}"/>.</p>
                <div class="setup-review">
                    <c:if test="${not empty page.diff.addedTypes() or not empty page.diff.removedTypes()}">
                        <div>
                            <h3 class="form-section-title">Unit types</h3>
                            <ul>
                                <c:forEach var="type" items="${page.diff.addedTypes()}">
                                    <li>Added: <c:out value="${type.label()}"/> <span class="mono muted"><c:out value="${type.code()}"/></span></li>
                                </c:forEach>
                                <c:forEach var="type" items="${page.diff.removedTypes()}">
                                    <li>Removed: <c:out value="${type.label()}"/> <span class="mono muted"><c:out value="${type.code()}"/></span></li>
                                </c:forEach>
                            </ul>
                        </div>
                    </c:if>
                    <c:if test="${not empty page.diff.addedPairs() or not empty page.diff.removedPairs()}">
                        <div>
                            <h3 class="form-section-title">Relations</h3>
                            <ul>
                                <c:forEach var="pair" items="${page.diff.addedPairs()}">
                                    <li>Added: <span class="mono"><c:out value="${pair.parent()}"/> → <c:out value="${pair.child()}"/></span></li>
                                </c:forEach>
                                <c:forEach var="pair" items="${page.diff.removedPairs()}">
                                    <li>Removed: <span class="mono"><c:out value="${pair.parent()}"/> → <c:out value="${pair.child()}"/></span></li>
                                </c:forEach>
                            </ul>
                        </div>
                    </c:if>
                    <c:if test="${not empty page.diff.addedUnits()}">
                        <div>
                            <h3 class="form-section-title">New top-level units</h3>
                            <ul>
                                <c:forEach var="unit" items="${page.diff.addedUnits()}">
                                    <li><c:out value="${unit.name()}"/> <span class="mono muted"><c:out value="${unit.code()}"/></span></li>
                                </c:forEach>
                            </ul>
                        </div>
                    </c:if>
                </div>
            </c:if>

            <c:choose>
                <c:when test="${not empty page.problems}">
                    <div class="flash error" role="alert">
                        <strong>Problems to fix before applying:</strong>
                        <ul>
                            <c:forEach var="problem" items="${page.problems}">
                                <li><c:out value="${problem}"/></li>
                            </c:forEach>
                        </ul>
                    </div>
                </c:when>
                <c:when test="${not empty page.diff and page.diff.isEmpty()}">
                    <div class="flash info" role="status">Nothing has changed yet.</div>
                </c:when>
                <c:otherwise>
                    <div class="flash ok" role="status">The architecture is valid.</div>
                </c:otherwise>
            </c:choose>

            <div class="form-actions setup-nav">
                <a class="btn btn-ghost" href="${ctx}/app/institution/setup?step=4">Back</a>
                <form method="post" action="${ctx}/app/institution/setup" class="inline">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="cancel">
                    <button class="btn btn-ghost" type="submit">Discard the draft</button>
                </form>
                <form method="post" action="${ctx}/app/institution/setup" class="inline"
                      data-confirm="${page.editing ? 'Apply these changes to the institution architecture?' : 'Create the institution with this architecture?'}">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="apply">
                    <button class="btn" type="submit"
                            ${not empty page.problems or (not empty page.diff and page.diff.isEmpty()) ? 'disabled' : ''}>
                        <c:out value="${page.applyLabel}"/>
                    </button>
                </form>
            </div>
        </section>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
