<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:if test="${page.section == 'menu'}">
    <section class="panel" aria-labelledby="scheduling-menu-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="scheduling-menu-title">Scheduling menu</h2>
            </div>
        </div>
        <nav aria-label="Scheduling menu">
            <div class="menu-grid">
                <a class="menu-card" href="${ctx}/app/scheduling?section=rooms">
                    <span class="menu-card-title">Rooms list</span>
                    <span class="menu-card-note">All rooms, their capacity and status</span>
                </a>
                <c:if test="${canWrite}">
                    <a class="menu-card" href="${ctx}/app/scheduling?section=add">
                        <span class="menu-card-title">Add a room</span>
                        <span class="menu-card-note">Create a new room</span>
                    </a>
                </c:if>
                <c:if test="${canWrite}">
                    <a class="menu-card" href="${ctx}/app/scheduling?section=plan">
                        <span class="menu-card-title">Plan a session</span>
                        <span class="menu-card-note">Create a teaching session in a room</span>
                    </a>
                </c:if>
                <a class="menu-card" href="${ctx}/app/scheduling?section=availability">
                    <span class="menu-card-title">Room availability</span>
                    <span class="menu-card-note">Check whether a room is free for a time range</span>
                </a>
                <a class="menu-card" href="${ctx}/app/scheduling?section=timetable">
                    <span class="menu-card-title">Timetable</span>
                    <span class="menu-card-note">Bookings by level and class</span>
                </a>
            </div>
        </nav>
    </section>
</c:if>

<c:if test="${page.section != 'menu'}">
    <p><a href="${ctx}/app/scheduling">Retour au menu Scheduling</a></p>
</c:if>

<c:if test="${page.section == 'rooms'}">
    <section class="panel" aria-labelledby="rooms-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="rooms-title">Rooms</h2>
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
                <div class="table-wrap" tabindex="0" role="region" aria-label="Rooms">
                    <table>
                        <thead>
                            <tr>
                                <th scope="col">Code</th>
                                <th scope="col">Name</th>
                                <th scope="col">Capacity</th>
                                <th scope="col">Status</th>
                                <c:if test="${canWrite}">
                                    <th scope="col">Actions</th>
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
                                    <td>${room.active ? 'Active' : 'Inactive'}</td>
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
                                                        aria-label="Room name">
                                                    <input type="number" name="capacity"
                                                        value="${room.capacity}" min="1"
                                                        aria-label="Room capacity">
                                                    <button type="submit">Update</button>
                                                </form>
                                                <form method="post" action="${ctx}/app/scheduling"
                                                    class="inline-form">
                                                    <input type="hidden" name="csrfToken"
                                                        value="${csrfToken}">
                                                    <input type="hidden" name="action"
                                                        value="deactivateRoom">
                                                    <input type="hidden" name="roomId" value="${room.id}">
                                                    <button type="submit">Deactivate</button>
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
                                                    <button type="submit">Reactivate</button>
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
                <h2 class="section-title" id="add-room-title">Add a room</h2>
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
                        <button class="btn" type="submit">Add room</button>
                    </div>
                </form>
            </c:when>
            <c:otherwise>
                <p class="empty">Only the establishment manager can add a room.</p>
            </c:otherwise>
        </c:choose>
    </section>
</c:if>

<c:if test="${page.section == 'availability'}">
    <section class="panel" aria-labelledby="availability-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="availability-title">Room availability</h2>
                <p class="panel-note">
                    <c:choose>
                        <c:when test="${not empty page.availabilityRange}">
                            <c:if test="${not empty page.selectedRoomLabel}">
                                Room
                                <c:out value="${page.selectedRoomLabel}" /> —
                            </c:if>
                            Rooms available for
                            <c:out value="${page.availabilityRange}" /> (UTC).
                            <a href="${ctx}/app/scheduling?section=availability">Show all rooms</a>
                        </c:when>
                        <c:otherwise>
                            <c:if test="${not empty page.selectedRoomLabel}">
                                Room
                                <c:out value="${page.selectedRoomLabel}" /> —
                            </c:if>
                            Current week, Monday to Saturday. Times are in UTC.
                        </c:otherwise>
                    </c:choose>
                </p>
            </div>
        </div>

        <nav class="room-picker" aria-label="Choose a room">
            <a class="room-chip${empty page.selectedRoomId ? ' room-chip-active' : ''}"
                href="${ctx}/app/scheduling?section=availability">All rooms</a>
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
            <p class="empty">No room is available for that range.</p>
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
                        <div class="cal-day-body" data-date="${day.isoDate}">
                            <c:forEach var="block" items="${day.blocks}">
                                <div class="cal-block"
                                    style="top:${block.topPercent}%;height:${block.heightPercent}%"
                                    <c:if test="${canWrite}">draggable="true"</c:if>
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

        <form method="post" action="${ctx}/app/scheduling" class="form-row">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="checkAvailability">
            <div class="field">
                <label for="availabilityStarts">Starts at (UTC)</label>
                <input id="availabilityStarts" name="startsAt" type="datetime-local" required>
            </div>
            <div class="field">
                <label for="availabilityEnds">Ends at (UTC)</label>
                <input id="availabilityEnds" name="endsAt" type="datetime-local" required>
            </div>
            <div class="form-actions compact">
                <button class="btn" type="submit">Check</button>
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
    <section class="panel" aria-labelledby="plan-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="plan-title">Plan a session</h2>
                <p class="panel-note">The session books the room and the class at once. Times are in UTC.</p>
            </div>
        </div>
        <c:choose>
            <c:when test="${not canWrite}">
                <p class="empty">Only the establishment manager can plan a session.</p>
            </c:when>
            <c:when test="${empty page.offerings}">
                <p class="empty">No course offering yet. An offering links a course to a class for a period.</p>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/app/scheduling" class="form-row">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="action" value="planSession">
                    <div class="field grow">
                        <label for="planOffering">Course and class</label>
                        <select id="planOffering" name="offeringId" required>
                            <c:forEach var="offering" items="${page.offerings}">
                                <option value="${offering.id}">
                                    <c:out value="${offering.label}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="field">
                        <label for="planRoom">Room</label>
                        <select id="planRoom" name="roomId" required>
                            <c:forEach var="room" items="${page.rooms}">
                                <c:if test="${room.active}">
                                    <option value="${room.id}">
                                        <c:out value="${room.code}" /> -
                                        <c:out value="${room.name}" />
                                    </option>
                                </c:if>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="field">
                        <label for="planDate">Date</label>
                        <input id="planDate" name="date" type="date" required>
                    </div>
                    <div class="field field-small">
                        <label for="planStarts">Starts</label>
                        <input id="planStarts" name="startsAt" type="time" required>
                    </div>
                    <div class="field field-small">
                        <label for="planEnds">Ends</label>
                        <input id="planEnds" name="endsAt" type="time" required>
                    </div>
                    <div class="form-actions compact">
                        <button class="btn" type="submit">Plan session</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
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
                    <p class="panel-note">Current week, Monday to Saturday. Times are in UTC.</p>
                </div>
            </div>
            <p><a href="${ctx}/app/scheduling?section=timetable">Back to classes</a></p>
            <div class="timetable-grid">
                <c:forEach var="day" items="${page.timetableDays}">
                    <div class="timetable-day">
                        <h3 class="timetable-day-title">
                            <c:out value="${day.label}" />
                        </h3>
                        <c:choose>
                            <c:when test="${empty day.blocks}">
                                <p class="timetable-empty">No session</p>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="block" items="${day.blocks}">
                                    <div class="timetable-block">
                                        <p class="timetable-time">
                                            <c:out value="${block.timeLabel}" />
                                        </p>
                                        <p class="timetable-label">
                                            <c:out value="${block.courseLabel}" />
                                        </p>
                                        <c:if test="${not empty block.roomLabel}">
                                            <p class="timetable-room">Room <c:out value="${block.roomLabel}" /></p>
                                        </c:if>
                                        <c:if test="${block.statusLabel == 'CANCELLED'}">
                                            <p class="timetable-cancelled">Cancelled</p>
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
            <p><a href="${ctx}/app/scheduling?section=timetable">Back to classes</a></p>
            <nav aria-label="Levels">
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
                    <h2 class="section-title" id="classes-title">Classes</h2>
                    <p class="panel-note">Select a level to see its timetable. The last level is the class.</p>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty page.tree}">
                    <p class="empty">No class yet. Classes appear here once the institution structure and its
                        classes exist.</p>
                </c:when>
                <c:otherwise>
                    <div class="org-wrap">${page.treeHtml}</div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>
</c:if>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>