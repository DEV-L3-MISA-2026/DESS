<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:if test="${page.section == 'menu'}">
    <section class="panel" aria-labelledby="scheduling-menu-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="scheduling-menu-title"><fmt:message key="scheduling.menu"/></h2>
            </div>
        </div>
        <nav aria-label="<fmt:message key='scheduling.menu'/>">
            <div class="menu-grid">
                <a class="menu-card" href="${ctx}/app/scheduling?section=rooms">
                    <span class="menu-card-title"><fmt:message key="scheduling.menuRoomsTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="scheduling.menuRoomsNote"/></span>
                </a>
                <c:if test="${canWrite}">
                    <a class="menu-card" href="${ctx}/app/scheduling?section=add">
                        <span class="menu-card-title"><fmt:message key="scheduling.addRoom"/></span>
                        <span class="menu-card-note"><fmt:message key="scheduling.menuAddRoomNote"/></span>
                    </a>
                </c:if>
                <a class="menu-card" href="${ctx}/app/scheduling?section=availability">
                    <span class="menu-card-title"><fmt:message key="scheduling.menuAvailabilityTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="scheduling.menuAvailabilityNote"/></span>
                </a>
                <a class="menu-card" href="${ctx}/app/scheduling?section=timetable">
                    <span class="menu-card-title"><fmt:message key="scheduling.menuTimetableTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="scheduling.menuTimetableNote"/></span>
                </a>
            </div>
        </nav>
    </section>
</c:if>

<c:if test="${page.section != 'menu'}">
    <p><a href="${ctx}/app/scheduling"><fmt:message key="scheduling.backToMenu"/></a></p>
</c:if>

<c:if test="${page.section == 'rooms'}">
    <section class="panel" aria-labelledby="rooms-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="rooms-title"><fmt:message key="scheduling.rooms"/></h2>
                <p class="panel-note">
                    <c:out value="${page.roomCountLabel}" />
                </p>
            </div>
        </div>

        <c:choose>
            <c:when test="${empty page.rooms}">
                <c:set var="emptyState" value="${page.roomsEmpty}" />
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='scheduling.roomsLabel'/>">
                    <table>
                        <thead>
                            <tr>
                                <th scope="col"><fmt:message key="scheduling.code"/></th>
                                <th scope="col"><fmt:message key="scheduling.name"/></th>
                                <th scope="col"><fmt:message key="scheduling.capacity"/></th>
                                <th scope="col"><fmt:message key="scheduling.status"/></th>
                                <c:if test="${canWrite}">
                                    <th scope="col"><fmt:message key="scheduling.actions"/></th>
                                </c:if>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="room" items="${page.rooms}">
                                <tr>
                                    <td class="mono">
                                        <c:out value="${room.code}" />
                                    </td>
                                    <td>
                                        <c:out value="${room.name}" />
                                    </td>
                                    <td>
                                        <c:out value="${room.capacity}" />
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${room.active}">
                                                <span class="badge ok"><fmt:message key="badge.active"/></span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge off"><fmt:message key="badge.inactive"/></span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <c:if test="${canWrite}">
                                        <td>
                                            <c:if test="${room.active}">
                                                <form method="post" action="${ctx}/app/scheduling"
                                                    class="inline-form">
                                                    <input type="hidden" name="csrfToken"
                                                        value="${csrfToken}">
                                                    <input type="hidden" name="action" value="updateRoom">
                                                    <input type="hidden" name="roomId" value="${room.id}">
                                                    <input type="text" name="name"
                                                        value="<c:out value='${room.name}'/>"
                                                        aria-label="<fmt:message key='scheduling.roomNameLabel'/>">
                                                    <input type="number" name="capacity"
                                                        value="${room.capacity}" min="1"
                                                        aria-label="<fmt:message key='scheduling.roomCapacityLabel'/>">
                                                    <button type="submit" class="btn btn-sm"><fmt:message key="scheduling.update"/></button>
                                                </form>
                                                <form method="post" action="${ctx}/app/scheduling"
                                                    class="inline-form">
                                                    <input type="hidden" name="csrfToken"
                                                        value="${csrfToken}">
                                                    <input type="hidden" name="action"
                                                        value="deactivateRoom">
                                                    <input type="hidden" name="roomId" value="${room.id}">
                                                    <button type="submit" class="btn btn-danger btn-sm"><fmt:message key="scheduling.deactivate"/></button>
                                                </form>
                                            </c:if>
                                        </td>
                                    </c:if>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</c:if>

<c:if test="${page.section == 'add'}">
    <section class="panel" aria-labelledby="add-room-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="add-room-title"><fmt:message key="scheduling.addRoom"/></h2>
            </div>
        </div>

        <c:choose>
            <c:when test="${canWrite}">
                <c:if test="${not empty page.roomErrors.form}">
                    <div class="flash error" role="alert">
                        <c:out value="${page.roomErrors.form}" />
                    </div>
                </c:if>
                <c:set var="validationErrors" value="${page.roomErrors}" />
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
                <form method="post" action="${ctx}/app/scheduling" class="form-row">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="createRoom">
                    <div class="field">
                        <label for="roomCode">Code <span class="req" aria-hidden="true">*</span><span
                                class="visually-hidden">
                                (required)</span></label>
                        <input id="roomCode" name="code" type="text" required
                            value="<c:out value='${page.roomForm.code}'/>" <c:if
                            test="${not empty page.roomErrors.roomCode}">aria-invalid="true"
                        aria-describedby="roomCode-error"
                        </c:if>>
                        <c:if test="${not empty page.roomErrors.roomCode}">
                            <p class="field-error" id="roomCode-error">
                                <c:out value="${page.roomErrors.roomCode}" />
                            </p>
                        </c:if>
                    </div>
                    <div class="field grow">
                        <label for="roomName">Name <span class="req" aria-hidden="true">*</span><span
                                class="visually-hidden">
                                (required)</span></label>
                        <input id="roomName" name="name" type="text" required
                            value="<c:out value='${page.roomForm.name}'/>" <c:if
                            test="${not empty page.roomErrors.roomName}">aria-invalid="true"
                        aria-describedby="roomName-error"</c:if>>
                        <c:if test="${not empty page.roomErrors.roomName}">
                            <p class="field-error" id="roomName-error">
                                <c:out value="${page.roomErrors.roomName}" />
                            </p>
                        </c:if>
                    </div>
                    <div class="field field-small">
                        <label for="roomCapacity">Capacity <span class="req" aria-hidden="true">*</span><span
                                class="visually-hidden"> (required)</span></label>
                        <input id="roomCapacity" name="capacity" type="number" min="1" step="1" required
                            value="<c:out value='${page.roomForm.capacity}'/>" <c:if
                            test="${not empty page.roomErrors.roomCapacity}">aria-invalid="true"
                        aria-describedby="roomCapacity-error"</c:if>>
                        <c:if test="${not empty page.roomErrors.roomCapacity}">
                            <p class="field-error" id="roomCapacity-error">
                                <c:out value="${page.roomErrors.roomCapacity}" />
                            </p>
                        </c:if>
                    </div>
                    <div class="form-actions compact">
                        <button class="btn" type="submit"><fmt:message key="scheduling.addRoomAction"/></button>
                    </div>
                </form>
            </c:when>
            <c:otherwise>
                <p class="empty"><fmt:message key="scheduling.cannotAddRoom"/></p>
            </c:otherwise>
        </c:choose>
    </section>
</c:if>

<c:if test="${page.section == 'availability'}">
    <section class="panel" aria-labelledby="availability-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="availability-title"><fmt:message key="scheduling.menuAvailabilityTitle"/></h2>
                <p class="panel-note">
                    <c:choose>
                        <c:when test="${not empty page.availabilityRange}">
                            Rooms available for
                            <c:out value="${page.availabilityRange}" /> (UTC).
                            <a href="${ctx}/app/scheduling?section=availability"><fmt:message key="scheduling.showAllRooms"/></a>
                        </c:when>
                        <c:otherwise>
                            Current week, Monday to Saturday. Times are in UTC.
                        </c:otherwise>
                    </c:choose>
                </p>
            </div>
        </div>

        <c:if test="${page.noRoomAvailable}">
            <p class="empty"><fmt:message key="scheduling.noRoomAvailable"/></p>
        </c:if>

        <div class="cal-scroll">
            <div class="room-calendar">
                <div class="cal-hours" aria-hidden="true">
                    <span class="cal-hour-spacer"></span>
                    <c:forEach var="h" begin="7" end="18">
                        <span class="cal-hour">${h}:00</span>
                    </c:forEach>
                </div>
                <c:forEach var="day" items="${page.roomCalendar}">
                    <div class="cal-day">
                        <h3 class="cal-day-title">
                            <c:out value="${day.label}" />
                        </h3>
                        <div class="cal-day-body">
                            <c:forEach var="block" items="${day.blocks}">
                                <div class="cal-block"
                                    style="top:${block.topPercent}%;height:${block.heightPercent}%">
                                    <span class="cal-room">
                                        <c:out value="${block.roomLabel}" />
                                    </span>
                                    <span class="cal-time">
                                        <c:out value="${block.timeLabel}" />
                                    </span>
                                    <span class="cal-class">
                                        <c:out value="${block.occupantLabel}" />
                                    </span>
                                </div>
                            </c:forEach>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </div>

        <form method="post" action="${ctx}/app/scheduling" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="checkAvailability">
            <div class="field">
                <label for="availabilityStarts"><fmt:message key="scheduling.startsAt"/></label>
                <input id="availabilityStarts" name="startsAt" type="datetime-local" required>
            </div>
            <div class="field">
                <label for="availabilityEnds"><fmt:message key="scheduling.endsAt"/></label>
                <input id="availabilityEnds" name="endsAt" type="datetime-local" required>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit"><fmt:message key="scheduling.check"/></button>
            </div>
        </form>
    </section>
</c:if>

<c:if test="${page.section == 'timetable'}">
    <c:if test="${not empty page.selectedGroup}">
        <section class="panel" aria-labelledby="timetable-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="timetable-title">Timetable -
                        <c:out value="${page.selectedGroup}" />
                    </h2>
                    <p class="panel-note"><fmt:message key="scheduling.currentWeek"/></p>
                </div>
            </div>
            <p><a href="${ctx}/app/scheduling?section=timetable"><fmt:message key="scheduling.backToClasses"/></a></p>
            <div class="timetable-grid">
                <c:forEach var="day" items="${page.timetableDays}">
                    <div class="timetable-day">
                        <h3 class="timetable-day-title">
                            <c:out value="${day.label}" />
                        </h3>
                        <c:choose>
                            <c:when test="${empty day.blocks}">
                                <p class="timetable-empty"><fmt:message key="scheduling.noSession"/></p>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="block" items="${day.blocks}">
                                    <div class="timetable-block">
                                        <p class="timetable-time">
                                            <c:out value="${block.timeLabel}" />
                                        </p>
                                        <p class="timetable-label">
                                            <c:out value="${block.label}" />
                                        </p>
                                        <c:if test="${not block.active}">
                                            <p class="timetable-cancelled"><fmt:message key="scheduling.cancelled"/></p>
                                        </c:if>
                                    </div>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:forEach>
            </div>
        </section>
    </c:if>

    <c:if test="${empty page.selectedGroup and not empty page.selection}">
        <section class="panel" aria-labelledby="select-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="select-title">
                        <c:out value="${page.selectionTitle}" />
                    </h2>
                    <p class="panel-note">Select a level to continue. The last level opens the timetable.
                    </p>
                </div>
            </div>
            <p><a href="${ctx}/app/scheduling?section=timetable"><fmt:message key="scheduling.backToClasses"/></a></p>
            <nav aria-label="<fmt:message key='scheduling.levels'/>">
                <div class="menu-grid">
                    <c:forEach var="node" items="${page.selection}">
                        <a class="menu-card"
                            href="${ctx}/app/scheduling?section=timetable&amp;${node.link}">
                            <span class="menu-card-title">
                                <c:out value="${node.label}" />
                            </span>
                            <span class="menu-card-note">
                                <c:out value="${node.sublabel}" />
                            </span>
                        </a>
                    </c:forEach>
                </div>
            </nav>
        </section>
    </c:if>

    <c:if test="${empty page.selectedGroup and empty page.selection}">
        <section class="panel" aria-labelledby="classes-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="classes-title"><fmt:message key="scheduling.classes"/></h2>
                    <p class="panel-note"><fmt:message key="scheduling.selectLevel"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.tree}">
                    <p class="empty">No class yet. Classes appear here once the institution structure and its
                        classes exist.</p>
                </c:when>
                <c:otherwise>
                    <div>${page.treeHtml}</div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>