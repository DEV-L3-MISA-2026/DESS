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
                                                class="visually-hidden"> (required)</span></label>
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
                <label for="roomName">Name <span class="req" aria-hidden="true">*</span><span class="visually-hidden">
                        (required)</span></label>
                <input id="roomName" name="name" type="text" required value="<c:out value='${page.roomForm.name}'/>"
                    <c:if test="${not empty page.roomErrors.roomName}">aria-invalid="true"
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
                            <h2 class="section-title" id="availability-title">Check room availability</h2>
                        </div>
                    </div>
                    <form method="post" action="${ctx}/app/scheduling" class="form-row">
                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                        <input type="hidden" name="action" value="checkAvailability">
                        <div class="field">
                            <label for="availabilityRoom">Room</label>
                            <select id="availabilityRoom" name="roomId" required>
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
                </section>
            </c:if>

            <c:if test="${page.section == 'timetable'}">
                <section class="panel" aria-labelledby="bookings-title">
                    <div class="panel-head">
                        <div>
                            <h2 class="section-title" id="bookings-title">Bookings</h2>
                            <p class="panel-note">Newest first. Times are in UTC. A cancelled booking keeps its record
                                and time range.</p>
                        </div>
                    </div>

                    <c:choose>
                        <c:when test="${empty page.bookings}">
                            <c:set var="emptyState" value="${page.bookingsEmpty}" />
                            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
                        </c:when>
                        <c:otherwise>
                            <div class="table-wrap" tabindex="0" role="region" aria-label="Bookings">
                                <table>
                                    <thead>
                                        <tr>
                                            <th scope="col">Owner</th>
                                            <th scope="col">Reserved resources</th>
                                            <th scope="col">Starts (UTC)</th>
                                            <th scope="col">Ends (UTC)</th>
                                            <th scope="col">Status</th>
                                            <c:if test="${canWrite}">
                                                <th scope="col">Actions</th>
                                            </c:if>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="booking" items="${page.bookings}">
                                            <tr>
                                                <td>
                                                    <c:out value="${booking.ownerType}" />
                                                </td>
                                                <td>
                                                    <c:out value="${booking.resources}" />
                                                </td>
                                                <td class="mono">
                                                    <c:out value="${booking.startsAt}" />
                                                </td>
                                                <td class="mono">
                                                    <c:out value="${booking.endsAt}" />
                                                </td>
                                                <td>${booking.active ? 'Active' : 'Cancelled'}</td>
                                                <c:if test="${canWrite}">
                                                    <td>
                                                        <c:if test="${booking.active}">
                                                            <form method="post" action="${ctx}/app/scheduling"
                                                                class="inline-form">
                                                                <input type="hidden" name="csrfToken"
                                                                    value="${csrfToken}">
                                                                <input type="hidden" name="action"
                                                                    value="cancelBooking">
                                                                <input type="hidden" name="bookingId"
                                                                    value="${booking.id}">
                                                                <button type="submit">Cancel</button>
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

            <%@ include file="/WEB-INF/views/components/foot.jspf" %>