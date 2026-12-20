<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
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
                <c:if test="${canWrite}">
                    <a class="menu-card" href="${ctx}/app/scheduling?section=plan">
                        <span class="menu-card-title"><fmt:message key="scheduling.planSession"/></span>
                        <span class="menu-card-note"><fmt:message key="scheduling.planSessionNote"/></span>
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
                <a class="menu-card" href="${ctx}/app/scheduling?section=teachers">
                    <span class="menu-card-title"><fmt:message key="scheduling.menuTeachersTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="scheduling.menuTeachersNote"/></span>
                </a>
                <a class="menu-card" href="${ctx}/app/scheduling?section=roomTimetable">
                    <span class="menu-card-title"><fmt:message key="scheduling.menuRoomTimetableTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="scheduling.menuRoomTimetableNote"/></span>
                </a>
                <a class="menu-card" href="${ctx}/app/scheduling/constraints">
                    <span class="menu-card-title"><fmt:message key="scheduling.menuExportTitle"/></span>
                    <span class="menu-card-note"><fmt:message key="scheduling.menuExportNote"/></span>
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
                    <table class="table-stack">
                        <thead>
                            <tr>
                                <th scope="col"><fmt:message key="scheduling.code"/></th>
                                <th scope="col"><fmt:message key="scheduling.name"/></th>
                                <th scope="col"><fmt:message key="scheduling.capacity"/></th>
                                <th scope="col"><fmt:message key="scheduling.roomUnit"/></th>
                                <th scope="col"><fmt:message key="scheduling.nextBookings"/></th>
                                <th scope="col"><fmt:message key="scheduling.status"/></th>
                                <c:if test="${canWrite}">
                                    <th scope="col"><fmt:message key="scheduling.actions"/></th>
                                </c:if>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="room" items="${page.rooms}">
                                <tr>
                                    <td class="mono" data-label="<fmt:message key='scheduling.code'/>">
                                        <c:out value="${room.code}" />
                                    </td>
                                    <td data-label="<fmt:message key='scheduling.name'/>">
                                        <c:out value="${room.name}" />
                                    </td>
                                    <td data-label="<fmt:message key='scheduling.capacity'/>">
                                        <c:out value="${room.capacity}" />
                                        <span class="badge ${room.layoutConfigured ? 'ok' : 'off'}">
                                            <c:choose><c:when test="${room.layoutConfigured}"><fmt:message key="scheduling.layoutConfigured"/></c:when>
                                            <c:otherwise><fmt:message key="scheduling.layoutDefault"/></c:otherwise></c:choose>
                                        </span>
                                    </td>
                                    <td data-label="<fmt:message key='scheduling.roomUnit'/>">
                                        <c:choose>
                                            <c:when test="${not empty room.unitLabel}"><c:out value="${room.unitLabel}"/></c:when>
                                            <c:otherwise><span class="muted"><fmt:message key="scheduling.roomUnitNone"/></span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td data-label="<fmt:message key='scheduling.nextBookings'/>">
                                        <c:choose>
                                            <c:when test="${empty room.upcoming}">
                                                <span class="muted"><fmt:message key="scheduling.noUpcomingBookings"/></span>
                                            </c:when>
                                            <c:otherwise>
                                                <ul class="upcoming-list">
                                                    <c:forEach var="next" items="${room.upcoming}">
                                                        <li>
                                                            <span class="upcoming-time mono"><c:out value="${next.timeLabel}"/></span>
                                                            <span class="upcoming-detail"><c:out value="${next.detailLabel}"/></span>
                                                            <c:if test="${next.inProgress}">
                                                                <span class="badge info"><fmt:message key="scheduling.inProgress"/></span>
                                                            </c:if>
                                                        </li>
                                                    </c:forEach>
                                                </ul>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td data-label="<fmt:message key='scheduling.status'/>">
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
                                        <td data-label="<fmt:message key='scheduling.actions'/>">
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
                                                    <c:set var="searchId" value="roomUnit-${room.id}"/>
                            <c:set var="searchName" value="owningUnitId"/>
                            <c:set var="searchScope" value="units"/>
                            <c:set var="searchBase" value="${ctx}/api/search"/>
                            <c:set var="searchLabel"><fmt:message key="scheduling.roomUnit"/></c:set>
                            <c:set var="searchRequired" value=""/>
                            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
                            <c:set var="searchValue" value="${room.owningUnitId}"/>
                            <c:set var="searchValueLabel" value="${room.unitLabel}"/>
                            <c:set var="searchError" value=""/>
                            <c:set var="searchHint"><fmt:message key="scheduling.roomUnitHint"/></c:set>
                            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
                            <c:set var="searchClass" value=""/>
                            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
                            <c:remove var="searchId"/><c:remove var="searchName"/>
                            <c:remove var="searchScope"/><c:remove var="searchBase"/>
                            <c:remove var="searchLabel"/><c:remove var="searchRequired"/>
                            <c:remove var="searchPlaceholder"/><c:remove var="searchValue"/>
                            <c:remove var="searchValueLabel"/><c:remove var="searchError"/>
                            <c:remove var="searchHint"/><c:remove var="searchClearLabel"/>
                            <c:remove var="searchClass"/>
                                                    <button type="submit" class="btn btn-sm"><fmt:message key="scheduling.update"/></button>
                                                </form>
                                                <details class="room-layout-details">
                                                    <summary><fmt:message key="scheduling.layoutTitle"/></summary>
                                                    <p class="hint"><fmt:message key="scheduling.layoutHint"/></p>
                                                    <form method="post" action="${ctx}/app/scheduling" class="grid">
                                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                        <input type="hidden" name="action" value="updateRoomLayout">
                                                        <input type="hidden" name="roomId" value="${room.id}">
                                                        <div class="field">
                                                            <label for="rowLengths-${room.id}"><fmt:message key="scheduling.rowLengths"/></label>
                                                            <input id="rowLengths-${room.id}" name="rowLengths" type="text" required
                                                                   value="<c:out value='${room.rowLengths}'/>"
                                                                   placeholder="<fmt:message key='scheduling.rowLengthsPlaceholder'/>">
                                                        </div>
                                                        <div class="field">
                                                            <label for="aisleAfter-${room.id}"><fmt:message key="scheduling.aisleAfter"/></label>
                                                            <input id="aisleAfter-${room.id}" name="aisleAfterColumns" type="text"
                                                                   value="<c:out value='${room.aisleAfterColumns}'/>"
                                                                   placeholder="<fmt:message key='scheduling.aislePlaceholder'/>">
                                                        </div>
                                                        <div class="field">
                                                            <label for="blockedSeats-${room.id}"><fmt:message key="scheduling.blockedSeats"/></label>
                                                            <input id="blockedSeats-${room.id}" name="blockedSeats" type="text"
                                                                   value="<c:out value='${room.blockedSeats}'/>"
                                                                   placeholder="<fmt:message key='scheduling.blockedPlaceholder'/>">
                                                        </div>
                                                        <div class="form-actions">
                                                            <button type="submit" class="btn btn-sm"><fmt:message key="scheduling.saveLayout"/></button>
                                                        </div>
                                                    </form>
                                                    <c:if test="${room.layoutConfigured}">
                                                        <form method="post" action="${ctx}/app/scheduling">
                                                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                            <input type="hidden" name="action" value="clearRoomLayout">
                                                            <input type="hidden" name="roomId" value="${room.id}">
                                                            <button type="submit" class="btn btn-ghost btn-sm"><fmt:message key="scheduling.clearLayout"/></button>
                                                        </form>
                                                    </c:if>
                                                </details>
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
                                            <c:if test="${not room.active}">
                                                <form method="post" action="${ctx}/app/scheduling"
                                                    class="inline-form">
                                                    <input type="hidden" name="csrfToken"
                                                        value="${csrfToken}">
                                                    <input type="hidden" name="action"
                                                        value="reactivateRoom">
                                                    <input type="hidden" name="roomId" value="${room.id}">
                                                    <button type="submit" class="btn btn-sm"><fmt:message key="scheduling.reactivate"/></button>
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
                        <label for="roomCode"><fmt:message key="scheduling.code"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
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
                        <label for="roomName"><fmt:message key="scheduling.name"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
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
                        <label for="roomCapacity"><fmt:message key="scheduling.capacity"/> <span class="req" aria-hidden="true">*</span><span class="visually-hidden"> <fmt:message key="common.required"/></span></label>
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
                    <div class="field grow">
                        <c:set var="searchId" value="newRoomUnit"/>
                            <c:set var="searchName" value="owningUnitId"/>
                            <c:set var="searchScope" value="units"/>
                            <c:set var="searchBase" value="${ctx}/api/search"/>
                            <c:set var="searchLabel"><fmt:message key="scheduling.roomUnit"/></c:set>
                            <c:set var="searchRequired" value=""/>
                            <c:set var="searchPlaceholder"><fmt:message key="searchSelect.searchPlaceholder"/></c:set>
                            <c:set var="searchValue" value="${page.roomForm.owningUnitId}"/>
                            <c:set var="searchValueLabel" value=""/>
                            <c:set var="searchError" value=""/>
                            <c:set var="searchHint"><fmt:message key="scheduling.roomUnitHint"/></c:set>
                            <c:set var="searchClearLabel"><fmt:message key="searchSelect.clear"/></c:set>
                            <c:set var="searchClass" value=""/>
                            <%@ include file="/WEB-INF/views/components/search-select.jspf" %>
                            <c:remove var="searchId"/><c:remove var="searchName"/>
                            <c:remove var="searchScope"/><c:remove var="searchBase"/>
                            <c:remove var="searchLabel"/><c:remove var="searchRequired"/>
                            <c:remove var="searchPlaceholder"/><c:remove var="searchValue"/>
                            <c:remove var="searchValueLabel"/><c:remove var="searchError"/>
                            <c:remove var="searchHint"/><c:remove var="searchClearLabel"/>
                            <c:remove var="searchClass"/>
                    </div>
                    <details class="room-layout-details span-2">
                        <summary><fmt:message key="scheduling.layoutTitle"/></summary>
                        <p class="hint"><fmt:message key="scheduling.layoutHint"/></p>
                        <div class="grid">
                            <div class="field">
                                <label for="newRowLengths"><fmt:message key="scheduling.rowLengths"/></label>
                                <input id="newRowLengths" name="rowLengths" type="text"
                                       value="<c:out value='${page.roomForm.rowLengths}'/>"
                                       placeholder="<fmt:message key='scheduling.rowLengthsPlaceholder'/>">
                            </div>
                            <div class="field">
                                <label for="newAisleAfter"><fmt:message key="scheduling.aisleAfter"/></label>
                                <input id="newAisleAfter" name="aisleAfterColumns" type="text"
                                       value="<c:out value='${page.roomForm.aisleAfterColumns}'/>"
                                       placeholder="<fmt:message key='scheduling.aislePlaceholder'/>">
                            </div>
                            <div class="field">
                                <label for="newBlockedSeats"><fmt:message key="scheduling.blockedSeats"/></label>
                                <input id="newBlockedSeats" name="blockedSeats" type="text"
                                       value="<c:out value='${page.roomForm.blockedSeats}'/>"
                                       placeholder="<fmt:message key='scheduling.blockedPlaceholder'/>">
                            </div>
                        </div>
                    </details>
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
                            <c:if test="${not empty page.selectedRoomLabel}">
                                <fmt:message key="scheduling.room"/> <c:out value="${page.selectedRoomLabel}"/> &mdash;
                            </c:if>
                            <fmt:message key="scheduling.availableFor"/> <c:out value="${page.availabilityRange}"/> (UTC).
                            <a href="${ctx}/app/scheduling?section=availability"><fmt:message key="scheduling.showAllRooms"/></a>
                        </c:when>
                        <c:otherwise>
                            <c:if test="${not empty page.selectedRoomLabel}">
                                <fmt:message key="scheduling.room"/> <c:out value="${page.selectedRoomLabel}"/> &mdash;
                            </c:if>
                            <fmt:message key="scheduling.weekOf"/>
                            <c:out value="${page.availabilityNavigation.weekLabel}" />.
                            <fmt:message key="scheduling.selectedDay"/>
                            <c:out value="${page.availabilityNavigation.selectedDayLabel}" />.
                            <fmt:message key="scheduling.timesAreUtc"/>
                        </c:otherwise>
                    </c:choose>
                </p>
            </div>
        </div>

        <div class="availability-nav">
            <a class="btn btn-ghost" href="${ctx}/app/scheduling${page.availabilityNavigation.previousDayUrl}">&larr; <fmt:message key="scheduling.previousDay"/></a>
            <form method="get" action="${ctx}/app/scheduling" class="form-row availability-day-form">
                <input type="hidden" name="section" value="availability">
                <c:if test="${not empty page.selectedRoomId}">
                    <input type="hidden" name="room" value="${page.selectedRoomId}">
                </c:if>
                <div class="field">
                    <label for="availabilityDay"><fmt:message key="scheduling.selectedDay"/></label>
                    <input id="availabilityDay" name="day" type="date"
                        value="${page.availabilityNavigation.selectedDayIso}">
                </div>
                <div class="form-actions compact">
                    <button class="btn btn-sm" type="submit"><fmt:message key="scheduling.showDay"/></button>
                </div>
            </form>
            <a class="btn btn-ghost" href="${ctx}/app/scheduling${page.availabilityNavigation.nextDayUrl}"><fmt:message key="scheduling.nextDay"/> &rarr;</a>
        </div>

        <nav class="room-picker" aria-label="<fmt:message key='scheduling.chooseRoom'/>">
            <a class="room-chip${empty page.selectedRoomId ? ' room-chip-active' : ''}"
                href="${ctx}/app/scheduling?section=availability"><fmt:message key="scheduling.allRooms"/></a>
            <c:forEach var="room" items="${page.rooms}">
                <c:if test="${room.active}">
                    <a class="room-chip${page.selectedRoomId == room.id ? ' room-chip-active' : ''}"
                        data-room-id="${room.id}"
                        href="${ctx}/app/scheduling?section=availability&amp;room=${room.id}">
                        <c:out value="${room.code}" />
                    </a>
                </c:if>
            </c:forEach>
        </nav>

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
                    <div class="cal-day${day.selected ? ' cal-day-selected' : ''}">
                        <h3 class="cal-day-title">
                            <c:out value="${day.label}" />
                        </h3>
                        <div class="cal-day-body" data-date="${day.isoDate}">
                            <c:forEach var="block" items="${day.blocks}">
                                <div class="cal-block"
                                    style="top:${block.topPercent}%;height:${block.heightPercent}%"
                                    <c:if test="${canWrite and block.ownerType != 'WEEKLY'}">draggable="true"</c:if>
                                    data-owner-type="${block.ownerType}"
                                    data-owner-id="${block.ownerId}"
                                    data-booking-id="${block.bookingId}"
                                    data-room-id="${block.roomId}"
                                    data-day="${block.dayIso}">
                                    <span class="cal-room">
                                        <c:out value="${block.roomLabel}" />
                                    </span>
                                    <span class="cal-time">
                                        <c:out value="${block.timeLabel}" />
                                    </span>
                                    <span class="cal-class">
                                        <c:out value="${block.occupantLabel}" />
                                    </span>
                                    <c:if test="${not empty block.courseLabel}">
                                        <span class="cal-class">
                                            <c:out value="${block.courseLabel}" />
                                        </span>
                                    </c:if>
                                </div>
                            </c:forEach>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </div>

        <div class="cal-list">
            <c:forEach var="day" items="${page.roomCalendar}">
                <section class="cal-list-day${day.selected ? ' cal-list-day-selected' : ''}">
                    <h3 class="cal-list-title"><c:out value="${day.label}"/></h3>
                    <c:choose>
                        <c:when test="${empty day.blocks}">
                            <p class="muted"><fmt:message key="scheduling.noBookingThatDay"/></p>
                        </c:when>
                        <c:otherwise>
                            <ul class="cal-list-items">
                                <c:forEach var="block" items="${day.blocks}">
                                    <li>
                                        <span class="mono"><c:out value="${block.timeLabel}"/></span>
                                        <span><c:out value="${block.roomLabel}"/></span>
                                        <span><c:out value="${block.occupantLabel}"/></span>
                                        <c:if test="${not empty block.courseLabel}">
                                            <span class="muted"><c:out value="${block.courseLabel}"/></span>
                                        </c:if>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                </section>
            </c:forEach>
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

        <c:if test="${canWrite}">
            <form id="moveForm" method="post" action="${ctx}/app/scheduling" hidden>
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="moveOccupation">
                <input type="hidden" name="bookingId" id="moveBookingId">
                <input type="hidden" name="ownerType" id="moveOwnerType">
                <input type="hidden" name="ownerId" id="moveOwnerId">
                <input type="hidden" name="roomId" id="moveRoomId">
                <input type="hidden" name="date" id="moveDate">
                <input type="hidden" name="startTime" id="moveStartTime">
                <input type="hidden" name="returnRoom" value="${page.selectedRoomId}">
            </form>
            <script>
                (function () {
                    var dragged = null;
                    document.querySelectorAll('.cal-block[draggable="true"]').forEach(function (block) {
                        block.addEventListener('dragstart', function (event) {
                            dragged = block;
                            event.dataTransfer.effectAllowed = 'move';
                            event.dataTransfer.setData('text/plain', 'occupation');
                        });
                    });
                    function blockStartTime(block) {
                        var label = block.querySelector('.cal-time').textContent.trim();
                        return label.split('-')[0].trim();
                    }
                    function submitMove(roomId, date, startTime) {
                        if (!dragged) {
                            return;
                        }
                        document.getElementById('moveBookingId').value = dragged.dataset.bookingId;
                        document.getElementById('moveOwnerType').value = dragged.dataset.ownerType;
                        document.getElementById('moveOwnerId').value = dragged.dataset.ownerId;
                        document.getElementById('moveRoomId').value = roomId;
                        document.getElementById('moveDate').value = date;
                        document.getElementById('moveStartTime').value = startTime;
                        document.getElementById('moveForm').submit();
                    }
                    document.querySelectorAll('.cal-day-body').forEach(function (zone) {
                        zone.addEventListener('dragover', function (event) {
                            event.preventDefault();
                            zone.classList.add('drop-hover');
                        });
                        zone.addEventListener('dragleave', function () {
                            zone.classList.remove('drop-hover');
                        });
                        zone.addEventListener('drop', function (event) {
                            event.preventDefault();
                            zone.classList.remove('drop-hover');
                            if (!dragged) {
                                return;
                            }
                            var rect = zone.getBoundingClientRect();
                            var ratio = (event.clientY - rect.top) / rect.height;
                            var minutes = 7 * 60 + Math.round(ratio * 720 / 30) * 30;
                            if (minutes < 7 * 60) {
                                minutes = 7 * 60;
                            }
                            if (minutes > 18 * 60 + 30) {
                                minutes = 18 * 60 + 30;
                            }
                            var startTime = String(Math.floor(minutes / 60)).padStart(2, '0')
                                    + ':' + String(minutes % 60).padStart(2, '0');
                            submitMove(dragged.dataset.roomId, zone.dataset.date, startTime);
                        });
                    });
                    document.querySelectorAll('.room-chip[data-room-id]').forEach(function (chip) {
                        chip.addEventListener('dragover', function (event) {
                            event.preventDefault();
                            chip.classList.add('drop-hover');
                        });
                        chip.addEventListener('dragleave', function () {
                            chip.classList.remove('drop-hover');
                        });
                        chip.addEventListener('drop', function (event) {
                            event.preventDefault();
                            chip.classList.remove('drop-hover');
                            if (dragged) {
                                submitMove(chip.dataset.roomId, dragged.dataset.day,
                                        blockStartTime(dragged));
                            }
                        });
                    });
                })();
            </script>
        </c:if>
    </section>
</c:if>

<c:if test="${page.section == 'plan'}">
    <div class="plan-layout">
    <section class="panel" aria-labelledby="plan-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="plan-title"><fmt:message key="scheduling.planSession"/></h2>
                <p class="panel-note"><fmt:message key="scheduling.planNote"/> <fmt:message key="examSessions.localTimeNote"/> <p class="panel-note"><fmt:message key="scheduling.weeklySame"/></p>
            </div>
        </div>
        <c:choose>
            <c:when test="${not canWrite}">
                <p class="empty"><fmt:message key="scheduling.planNotAllowed"/></p>
            </c:when>
            <c:when test="${empty page.offerings}">
                <p class="empty"><fmt:message key="scheduling.noOffering"/></p>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/app/scheduling" class="plan-form" id="planForm">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="planSession">
                    <div class="segmented" role="radiogroup">
                        <label class="segmented-option">
                            <input type="radio" name="mode" value="weekly"<c:if test="${empty page.planForm.mode or page.planForm.mode == 'weekly'}"> checked</c:if>>
                            <span><fmt:message key="scheduling.weeklyMode"/></span>
                        </label>
                        <label class="segmented-option">
                            <input type="radio" name="mode" value="dated"<c:if test="${page.planForm.mode == 'dated'}"> checked</c:if>>
                            <span><fmt:message key="scheduling.datedMode"/></span>
                        </label>
                    </div>
                    <p class="plan-summary" id="planSummary"></p>
                    <div class="field">
                        <label for="planOffering"><fmt:message key="scheduling.offering"/> <span class="req" aria-hidden="true">*</span></label>
                        <select id="planOffering" name="offeringId" required>
                            <option value=""></option>
                            <c:forEach var="offering" items="${page.offerings}">
                                <option value="${offering.id}" data-teacher="<c:out value='${offering.teacherName}'/>"<c:if test="${offering.id == page.planForm.offeringId}"> selected</c:if>>
                                    <c:out value="${offering.label}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="field" id="weeklyTeacherField">
                        <label><fmt:message key="scheduling.weeklyTeacherAuto"/></label>
                        <p class="plan-teacher" id="planTeacherAuto"></p>
                    </div>
                    <div class="field" id="datedTeacherField" hidden>
                        <label for="planTeacher"><fmt:message key="scheduling.planTeacher"/></label>
                        <select id="planTeacher" name="teacherId">
                            <option value=""><fmt:message key="scheduling.planNoTeacher"/></option>
                            <c:forEach var="teacher" items="${page.teachers}">
                                <option value="${teacher.id}"<c:if test="${teacher.id == page.planForm.teacherId}"> selected</c:if>>
                                    <c:out value="${teacher.name}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="field" id="weeklyDayField">
                        <label><fmt:message key="scheduling.weeklyDay"/></label>
                        <div class="day-picker">
                            <c:forEach var="d" items="${['MONDAY:dayMon','TUESDAY:dayTue','WEDNESDAY:dayWed','THURSDAY:dayThu','FRIDAY:dayFri','SATURDAY:daySat']}">
                                <label class="day-option">
                                    <input type="radio" name="dayOfWeek" value="${fn:substringBefore(d, ':')}"<c:if test="${fn:substringBefore(d, ':') == page.planForm.dayOfWeek or (empty page.planForm.dayOfWeek and fn:substringBefore(d, ':') == 'MONDAY')}"> checked</c:if>>
                                    <span><fmt:message key="scheduling.${fn:substringAfter(d, ':')}"/></span>
                                </label>
                            </c:forEach>
                        </div>
                    </div>
                    <div class="field" id="datedDateField" hidden>
                        <label for="planDate"><fmt:message key="scheduling.date"/> <span class="req" aria-hidden="true">*</span></label>
                        <input id="planDate" name="date" type="date"
                               value="<c:out value='${page.planForm.date}'/>">
                    </div>
                    <div class="form-row">
                        <div class="field field-small">
                            <label for="planStarts"><fmt:message key="scheduling.planStarts"/> <span class="req" aria-hidden="true">*</span></label>
                            <input id="planStarts" name="startsAt" type="time" required
                                   value="<c:out value='${page.planForm.startsAt}'/>">
                        </div>
                        <div class="field field-small">
                            <label for="planEnds"><fmt:message key="scheduling.planEnds"/> <span class="req" aria-hidden="true">*</span></label>
                            <input id="planEnds" name="endsAt" type="time" required
                                   value="<c:out value='${page.planForm.endsAt}'/>">
                        </div>
                    </div>
                    <div class="field">
                        <label for="planRoom"><fmt:message key="scheduling.room"/> <span class="req" aria-hidden="true">*</span></label>
                        <select id="planRoom" name="roomId" required>
                            <option value=""></option>
                            <c:forEach var="room" items="${page.rooms}">
                                <c:if test="${room.active}">
                                    <option value="${room.id}"<c:if test="${room.id == page.planForm.roomId}"> selected</c:if>>
                                        <c:out value="${room.code}" /> - <c:out value="${room.name}" /> (<c:out value="${room.capacity}" />)
                                    </option>
                                </c:if>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-actions">
                        <button class="btn plan-submit" type="submit" id="planSubmit"><fmt:message key="scheduling.weeklyAdd"/></button>
                    </div>
                </form>
                <script>
                (function () {
                    var form = document.getElementById('planForm');
                    if (!form) return;
                    var offering = document.getElementById('planOffering');
                    var room = document.getElementById('planRoom');
                    var starts = document.getElementById('planStarts');
                    var ends = document.getElementById('planEnds');
                    var date = document.getElementById('planDate');
                    var summary = document.getElementById('planSummary');
                    var teacherAuto = document.getElementById('planTeacherAuto');
                    var submit = document.getElementById('planSubmit');
                    function mode() {
                        var checked = form.querySelector('input[name="mode"]:checked');
                        return checked ? checked.value : 'weekly';
                    }
                    function refresh() {
                        var weekly = mode() === 'weekly';
                        document.getElementById('weeklyDayField').hidden = !weekly;
                        document.getElementById('weeklyTeacherField').hidden = !weekly;
                        document.getElementById('datedDateField').hidden = weekly;
                        document.getElementById('datedTeacherField').hidden = weekly;
                        date.required = !weekly;
                        var opt = offering.options[offering.selectedIndex];
                        var teacher = opt ? (opt.getAttribute('data-teacher') || '') : '';
                        teacherAuto.textContent = teacher || '—';
                        var day = form.querySelector('input[name="dayOfWeek"]:checked');
                        var dayLabel = day ? day.parentElement.textContent.trim() : '';
                        var parts = [];
                        if (opt && opt.value) parts.push(opt.textContent.trim());
                        if (teacher) parts.push(teacher);
                        if (weekly && dayLabel) parts.push(dayLabel);
                        if (!weekly && date.value) parts.push(date.value);
                        if (starts.value && ends.value) parts.push(starts.value + ' - ' + ends.value);
                        var roomOpt = room.options[room.selectedIndex];
                        if (roomOpt && roomOpt.value) parts.push(roomOpt.textContent.trim());
                        summary.textContent = parts.join(', ');
                        summary.hidden = parts.length === 0;
                    }
                    form.addEventListener('change', refresh);
                    form.addEventListener('input', refresh);
                    refresh();
                })();
                </script>
            </c:otherwise>
        </c:choose>
    </section>
    <section class="panel" aria-labelledby="weekly-preview-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="weekly-preview-title"><fmt:message key="scheduling.weeklyPreview"/></h2>
                <p class="panel-note"><fmt:message key="scheduling.weeklySame"/></p>
            </div>
        </div>
        <div class="weekly-slot-scroll">
                <div class="weekly-slot-grid">
                    <div class="weekly-slot-corner"><fmt:message key="scheduling.hoursLabel"/></div>
                    <c:forEach var="day" items="${page.timetableDays}">
                        <div class="weekly-slot-day-head${day.today ? ' weekly-today' : ''}">
                            <span><c:out value="${day.label}" /></span>
                            <c:if test="${day.today}"><span class="weekly-today-dot" title="<fmt:message key='scheduling.today'/>"></span></c:if>
                        </div>
                    </c:forEach>
                    <div class="weekly-slot-hours" aria-hidden="true">
                        <c:forEach var="h" begin="7" end="18">
                            <span>${h}:00</span>
                        </c:forEach>
                    </div>
                    <c:forEach var="day" items="${page.timetableDays}">
                        <div class="weekly-slot-day${day.today ? ' weekly-today' : ''}">
                            <c:forEach var="block" items="${day.blocks}">
                                <article class="weekly-course ${block.colorClass}"
                                         style="top:${block.topPercent}%;height:${block.heightPercent}%">
                                    <p class="weekly-course-time"><c:out value="${block.timeLabel}" /></p>
                                    <p class="weekly-course-title"><c:out value="${block.courseLabel}" /></p>
                                    <c:if test="${not empty block.detailLabel}">
                                        <p class="weekly-course-detail"><c:out value="${block.detailLabel}" /></p>
                                    </c:if>
                                    <p class="weekly-course-room"><fmt:message key="scheduling.room"/> <c:out value="${block.roomLabel}"/></p>
                                </article>
                            </c:forEach>
                        </div>
                    </c:forEach>
                </div>
            </div>
    </section>
    </div>
</c:if>

<c:if test="${page.section == 'timetable' or page.section == 'teachers' or page.section == 'roomTimetable'}">
    <c:if test="${not empty page.selectedGroup or not empty page.selectedTeacher or not empty page.selectedTimetableRoom}">
        <section class="panel" aria-labelledby="timetable-title">
            <div class="panel-head weekly-head">
                <div class="weekly-avatar" aria-hidden="true"><c:out value="${page.timetableInitials}" /></div>
                <div class="weekly-head-main">
                    <h2 class="section-title" id="timetable-title">
                        <fmt:message key="scheduling.timetableTitle"/> &ndash;
                        <c:choose>
                            <c:when test="${not empty page.selectedTeacher}">
                                <c:out value="${page.selectedTeacher}" />
                            </c:when>
                            <c:when test="${not empty page.selectedTimetableRoom}">
                                <c:out value="${page.selectedTimetableRoom}" />
                            </c:when>
                            <c:otherwise>
                                <c:out value="${page.selectedGroup}" />
                            </c:otherwise>
                        </c:choose>
                    </h2>
                    <p class="panel-note"><fmt:message key="scheduling.weeklySame"/></p>
                </div>
                <div class="weekly-badges">
                    <span class="weekly-badge"><c:out value="${page.timetableCourseCount}"/> <fmt:message key="scheduling.weeklyCourseCount"/></span>
                    <span class="weekly-badge"><c:out value="${page.timetableHours}"/> <fmt:message key="scheduling.weeklyHoursCount"/></span>
                </div>
            </div>
            <p>
                <c:choose>
                    <c:when test="${not empty page.selectedTeacher}">
                        <a href="${ctx}/app/scheduling?section=teachers"><fmt:message key="scheduling.backToTeachers"/></a>
                    </c:when>
                    <c:when test="${not empty page.selectedTimetableRoom}">
                        <a href="${ctx}/app/scheduling?section=roomTimetable"><fmt:message key="scheduling.backToRooms"/></a>
                    </c:when>
                    <c:otherwise>
                        <a href="${ctx}/app/scheduling?section=timetable"><fmt:message key="scheduling.backToClasses"/></a>
                    </c:otherwise>
                </c:choose>
            </p>
            <div class="weekly-slot-scroll">
                <div class="weekly-slot-grid">
                    <div class="weekly-slot-corner"><fmt:message key="scheduling.hoursLabel"/></div>
                    <c:forEach var="day" items="${page.timetableDays}">
                        <div class="weekly-slot-day-head${day.today ? ' weekly-today' : ''}">
                            <span><c:out value="${day.label}" /></span>
                            <c:if test="${day.today}"><span class="weekly-today-dot" title="<fmt:message key='scheduling.today'/>"></span></c:if>
                        </div>
                    </c:forEach>
                    <div class="weekly-slot-hours" aria-hidden="true">
                        <c:forEach var="h" begin="7" end="18">
                            <span>${h}:00</span>
                        </c:forEach>
                    </div>
                    <c:forEach var="day" items="${page.timetableDays}">
                        <div class="weekly-slot-day${day.today ? ' weekly-today' : ''}">
                            <c:forEach var="block" items="${day.blocks}">
                                <article class="weekly-course ${block.colorClass}"
                                         style="top:${block.topPercent}%;height:${block.heightPercent}%">
                                    <p class="weekly-course-time"><c:out value="${block.timeLabel}" /></p>
                                    <p class="weekly-course-title"><c:out value="${block.courseLabel}" /></p>
                                    <c:if test="${not empty block.detailLabel}">
                                        <p class="weekly-course-detail"><c:out value="${block.detailLabel}" /></p>
                                    </c:if>
                                    <p class="weekly-course-room"><fmt:message key="scheduling.room"/> <c:out value="${block.roomLabel}"/></p>
                                </article>
                            </c:forEach>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </section>
    </c:if>

    <c:if test="${page.section == 'timetable' and empty page.selectedGroup and not empty page.selection}">
        <section class="panel" aria-labelledby="select-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="select-title">
                        <c:out value="${page.selectionTitle}" />
                    </h2>
                    <p class="panel-note"><fmt:message key="scheduling.selectLevelNote"/></p>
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

    <c:if test="${page.section == 'teachers' and empty page.selectedTeacher}">
        <section class="panel" aria-labelledby="teachers-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="teachers-title"><fmt:message key="scheduling.teachers"/></h2>
                    <p class="panel-note"><fmt:message key="scheduling.selectTeacher"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.teachers}">
                    <p class="empty"><fmt:message key="scheduling.noTeacher"/></p>
                </c:when>
                <c:otherwise>
                    <nav aria-label="<fmt:message key='scheduling.teachers'/>">
                        <ul class="teacher-list">
                            <c:forEach var="teacher" items="${page.teachers}">
                                <li>
                                    <a class="teacher-row"
                                        href="${ctx}/app/scheduling?section=teachers&amp;teacher=${teacher.id}">
                                        <span class="teacher-avatar" aria-hidden="true">
                                            <c:out value="${teacher.initials}" />
                                        </span>
                                        <span class="teacher-row-main">
                                            <span class="teacher-row-name">
                                                <c:out value="${teacher.name}" />
                                            </span>
                                            <span class="teacher-row-rank">
                                                <c:out value="${teacher.academicRank}" />
                                            </span>
                                        </span>
                                        <span class="teacher-row-chevron" aria-hidden="true">&#8250;</span>
                                    </a>
                                </li>
                            </c:forEach>
                        </ul>
                    </nav>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>

    <c:if test="${page.section == 'roomTimetable' and empty page.selectedTimetableRoom}">
        <section class="panel" aria-labelledby="room-timetable-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="room-timetable-title"><fmt:message key="scheduling.menuRoomTimetableTitle"/></h2>
                    <p class="panel-note"><fmt:message key="scheduling.selectRoom"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.rooms}">
                    <p class="empty"><fmt:message key="scheduling.noRoomYet"/></p>
                </c:when>
                <c:otherwise>
                    <nav aria-label="<fmt:message key='scheduling.menuRoomTimetableTitle'/>">
                        <div class="menu-grid">
                            <c:forEach var="room" items="${page.rooms}">
                                <a class="menu-card"
                                    href="${ctx}/app/scheduling?section=roomTimetable&amp;room=${room.id}">
                                    <span class="menu-card-title">
                                        <c:out value="${room.code}" />
                                    </span>
                                    <span class="menu-card-note">
                                        <c:out value="${room.name}" /> ·
                                        <fmt:message key="scheduling.capacity"/> :
                                        <c:out value="${room.capacity}" />
                                    </span>
                                </a>
                            </c:forEach>
                        </div>
                    </nav>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>

    <c:if test="${page.section == 'timetable' and empty page.selectedGroup and empty page.selection}">
        <section class="panel" aria-labelledby="classes-title">
            <div class="panel-head">
                <div>
                    <h2 class="section-title" id="classes-title"><fmt:message key="scheduling.classes"/></h2>
                    <p class="panel-note"><fmt:message key="scheduling.selectLevel"/></p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.tree}">
                    <p class="empty"><fmt:message key="scheduling.noClass"/></p>
                </c:when>
                <c:otherwise>
                    <div>${page.treeHtml}</div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
