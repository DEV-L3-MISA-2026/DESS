<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:choose>
<c:when test="${not page.ready}">
    <c:choose>
        <c:when test="${page.writable}">
            <p><a class="btn" href="${ctx}/app/institution/setup?restart=1">Set up the institution</a></p>
        </c:when>
        <c:otherwise>
            <p class="muted">The institution is not set up yet.</p>
        </c:otherwise>
    </c:choose>
</c:when>
<c:otherwise>
<c:set var="hasSide" value="${not empty page.unit or not empty page.add or page.unitMissing}"/>
<div class="inst-layout${hasSide ? ' with-side' : ''}">
    <section class="panel" aria-labelledby="tree-title">
        <div class="panel-head">
            <h2 class="section-title" id="tree-title">Units</h2>
            <c:if test="${page.writable}">
                <a class="btn btn-sm btn-ghost" href="${ctx}/app/institution?add=root">Add unit</a>
            </c:if>
        </div>
        <c:choose>
            <c:when test="${empty page.tree}">
                <p class="muted">No units yet.</p>
            </c:when>
            <c:otherwise>
                <ul class="inst-tree">
                    <c:forEach var="row" items="${page.tree}">
                        <li style="--depth: ${row.depth()}">
                            <a href="${ctx}/app/institution?unit=${fn:escapeXml(row.id())}"
                               ${row.selected() ? 'aria-current="true"' : ''}>
                                <span class="inst-name"><c:out value="${row.name()}"/></span>
                                <span class="inst-type"><c:out value="${row.typeLabel()}"/></span>
                            </a>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>

    <c:if test="${hasSide}">
    <aside class="panel inst-side" aria-labelledby="side-title">
        <c:if test="${not empty page.error}">
            <div class="flash error" role="alert"><c:out value="${page.error}"/></div>
        </c:if>

        <c:choose>
            <%-- Add a unit --%>
            <c:when test="${not empty page.add}">
                <div class="panel-head">
                    <h2 class="section-title" id="side-title">
                        Add unit<c:if test="${not empty page.add.parentName()}"> under <c:out value="${page.add.parentName()}"/></c:if>
                    </h2>
                </div>
                <c:choose>
                    <c:when test="${empty page.add.types()}">
                        <p class="muted">No unit type can be placed here.</p>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${ctx}/app/institution" class="stack" id="add-form">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="addUnit">
                            <input type="hidden" name="parentId" value="<c:out value='${page.add.parentId()}'/>">
                            <label for="add-type">Type
                                <select id="add-type" name="typeCode">
                                    <c:forEach var="option" items="${page.add.types()}">
                                        <option value="<c:out value='${option.value}'/>" ${option.selectedAttribute}><c:out value="${option.label}"/></option>
                                    </c:forEach>
                                </select>
                            </label>
                            <label for="add-name">Name
                                <input id="add-name" name="name" required maxlength="120"
                                       value="<c:out value='${page.form.name}'/>">
                            </label>
                            <label for="add-code">Code
                                <input id="add-code" name="code" required maxlength="64"
                                       pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*" value="<c:out value='${page.form.code}'/>">
                            </label>
                            <label for="add-description">Description (optional)
                                <input id="add-description" name="description" maxlength="255"
                                       value="<c:out value='${page.form.description}'/>">
                            </label>
                            <c:forEach var="group" items="${page.add.typeFields()}">
                                <c:if test="${not empty group.fields()}">
                                    <div class="stack" data-type="<c:out value='${group.typeCode()}'/>">
                                        <c:set var="fields" value="${group.fields()}"/>
                                        <%@ include file="/WEB-INF/views/institution/attribute-fields.jspf" %>
                                    </div>
                                </c:if>
                            </c:forEach>
                            <div class="form-actions">
                                <button class="btn" type="submit">Add</button>
                                <a class="btn btn-ghost"
                                   href="${ctx}/app/institution${empty page.add.parentId() ? '' : '?unit='}${fn:escapeXml(page.add.parentId())}">Cancel</a>
                            </div>
                        </form>
                        <script>
                            (function () {
                                // Show only the attribute fields of the chosen type. Hidden groups are
                                // disabled so their inputs are not sent or validated.
                                var select = document.getElementById('add-type');
                                var groups = document.querySelectorAll('#add-form [data-type]');
                                function sync() {
                                    for (var i = 0; i < groups.length; i++) {
                                        var match = groups[i].getAttribute('data-type') === select.value;
                                        groups[i].hidden = !match;
                                        var inputs = groups[i].querySelectorAll('input, select');
                                        for (var j = 0; j < inputs.length; j++) {
                                            inputs[j].disabled = !match;
                                        }
                                    }
                                }
                                select.addEventListener('change', sync);
                                sync();
                            })();
                        </script>
                    </c:otherwise>
                </c:choose>
            </c:when>

            <%-- Selected unit --%>
            <c:when test="${not empty page.unit}">
                <c:set var="unit" value="${page.unit}"/>
                <div class="panel-head">
                    <h2 class="section-title" id="side-title"><c:out value="${unit.name()}"/></h2>
                    <a href="${ctx}/app/institution">Close</a>
                </div>
                <p class="muted inst-path"><c:out value="${unit.typeLabel()}"/> · <c:out value="${unit.path()}"/></p>

                <c:choose>
                    <c:when test="${page.writable}">
                        <form method="post" action="${ctx}/app/institution" class="stack">
                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                            <input type="hidden" name="action" value="updateUnit">
                            <input type="hidden" name="id" value="<c:out value='${unit.id()}'/>">
                            <label for="unit-name">Name
                                <input id="unit-name" name="name" required maxlength="120"
                                       value="<c:out value='${empty page.form.name ? unit.name() : page.form.name}'/>">
                            </label>
                            <label for="unit-code">Code
                                <input id="unit-code" name="code" required maxlength="64"
                                       pattern="[A-Za-z0-9][A-Za-z0-9_.\-]*"
                                       value="<c:out value='${empty page.form.code ? unit.code() : page.form.code}'/>">
                            </label>
                            <label for="unit-description">Description (optional)
                                <input id="unit-description" name="description" maxlength="255"
                                       value="<c:out value='${empty page.form.description ? unit.description() : page.form.description}'/>">
                            </label>
                            <c:set var="fields" value="${unit.fields()}"/>
                            <%@ include file="/WEB-INF/views/institution/attribute-fields.jspf" %>
                            <div class="form-actions">
                                <button class="btn" type="submit">Save</button>
                                <c:if test="${unit.canAddChild()}">
                                    <a class="btn btn-ghost" href="${ctx}/app/institution?add=${fn:escapeXml(unit.id())}">Add child unit</a>
                                </c:if>
                            </div>
                        </form>

                        <div class="inst-delete">
                            <c:choose>
                                <c:when test="${unit.hasChildren()}">
                                    <p class="hint">Delete its child units first to delete this unit.</p>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="${ctx}/app/institution"
                                          data-confirm="Delete <c:out value='${unit.name()}'/>?">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="deleteUnit">
                                        <input type="hidden" name="id" value="<c:out value='${unit.id()}'/>">
                                        <button class="btn btn-sm btn-danger" type="submit">Delete unit</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <dl class="inst-details">
                            <dt>Code</dt>
                            <dd class="mono"><c:out value="${unit.code()}"/></dd>
                            <c:if test="${not empty unit.description()}">
                                <dt>Description</dt>
                                <dd><c:out value="${unit.description()}"/></dd>
                            </c:if>
                            <c:forEach var="field" items="${unit.fields()}">
                                <dt><c:out value="${field.label()}"/></dt>
                                <dd><c:out value="${empty field.value() ? '—' : field.value()}"/></dd>
                            </c:forEach>
                        </dl>
                    </c:otherwise>
                </c:choose>
            </c:when>

            <c:otherwise>
                <h2 class="section-title" id="side-title">Unit not found</h2>
                <p><a href="${ctx}/app/institution">Back to the tree</a></p>
            </c:otherwise>
        </c:choose>
    </aside>
    </c:if>
</div>

<c:if test="${page.writable}">
    <form method="post" action="${ctx}/app/institution" class="inst-reset"
          data-confirm="Reset the institution? All unit types and units will be deleted.">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="reset">
        <button class="btn btn-sm btn-danger" type="submit">Reset institution</button>
    </form>
</c:if>
</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
