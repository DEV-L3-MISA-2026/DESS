<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:if test="${not empty page.institution}">
    <c:set var="institutionInitial"
           value="${fn:toUpperCase(fn:substring(page.institution.name, 0, 1))}"/>
    <section class="dess-banner ${empty page.institution.code ? 'is-single' : ''}"
             aria-labelledby="institution-name">
        <div class="dess-banner-identity">
            <span class="dess-banner-mark" aria-hidden="true"><c:out value="${institutionInitial}"/></span>
            <div class="dess-banner-copy">
                <p class="dess-banner-eyebrow"><fmt:message key="overview.institutionEyebrow"/></p>
                <h2 class="dess-banner-title" id="institution-name"><c:out value="${page.institution.name}"/></h2>
                <c:if test="${not empty page.institution.description}">
                    <p class="dess-banner-note"><c:out value="${page.institution.description}"/></p>
                </c:if>
            </div>
        </div>
        <c:if test="${not empty page.institution.code}">
            <div class="dess-banner-context">
                <p><fmt:message key="overview.institutionCode"/>
                    <strong><c:out value="${page.institution.code}"/></strong></p>
            </div>
        </c:if>
    </section>
</c:if>

<fmt:message key="overview.upcomingBookingsLabel" var="bookingsLabel"/>
<fmt:message key="overview.shortcuts" var="shortcutsLabel"/>

<c:set var="quickActionsAvailable"
       value="${sessionUser.isPermitted('people:write')
               or sessionUser.isPermitted('academic:write')
               or sessionUser.isPermitted('scheduling:write')
               or sessionUser.isPermitted('assessment:write')
               or sessionUser.admin}"/>

<section class="overview-section" aria-labelledby="counts-title">
    <h2 class="section-title" id="counts-title"><fmt:message key="overview.currentData"/></h2>
    <ul class="stat-grid">
        <c:forEach var="card" items="${page.stats}">
            <li class="stat-card">
                <a class="stat-link" href="${ctx}${card.href}">
                    <span class="stat-copy">
                        <span class="stat-value"><c:out value="${card.value}"/></span>
                        <span class="stat-label"><c:out value="${card.label}"/></span>
                        <span class="stat-note"><c:out value="${card.note}"/></span>
                    </span>
                    <span class="stat-icon" aria-hidden="true">
                        <c:choose>
                            <c:when test="${card.icon == 'students'}">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/>
                                    <circle cx="9" cy="7" r="4"/>
                                    <path d="M22 21v-2a4 4 0 0 0-3-3.87"/>
                                    <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
                                </svg>
                            </c:when>
                            <c:when test="${card.icon == 'courses'}">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                    <path d="M8 7h7M8 11h5"/>
                                </svg>
                            </c:when>
                            <c:when test="${card.icon == 'periods'}">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <rect x="3" y="4" width="18" height="17" rx="2"/>
                                    <path d="M8 2v4M16 2v4M3 9h18"/>
                                    <path d="M8 13h3M8 17h6"/>
                                </svg>
                            </c:when>
                            <c:when test="${card.icon == 'programs'}">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <path d="M12 3 2 8l10 5 10-5-10-5Z"/>
                                    <path d="M6 10.5V16c0 1.7 2.7 3 6 3s6-1.3 6-3v-5.5"/>
                                    <path d="M22 8v6"/>
                                </svg>
                            </c:when>
                            <c:when test="${card.icon == 'rooms'}">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <path d="M3 21h18"/>
                                    <path d="M5 21V7l7-4 7 4v14"/>
                                    <path d="M9 21v-6h6v6"/>
                                    <path d="M9 9h.01M15 9h.01"/>
                                </svg>
                            </c:when>
                            <c:when test="${card.icon == 'bookings'}">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <circle cx="12" cy="12" r="9"/>
                                    <path d="M12 7v5l3 2"/>
                                </svg>
                            </c:when>
                            <c:otherwise>
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round">
                                    <path d="M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5l-8-3Z"/>
                                    <path d="m9 12 2 2 4-4"/>
                                </svg>
                            </c:otherwise>
                        </c:choose>
                    </span>
                </a>
            </li>
        </c:forEach>
    </ul>
</section>

<div class="overview-grid ${quickActionsAvailable ? '' : 'overview-grid-single'}">
    <section class="panel overview-bookings" aria-labelledby="bookings-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="bookings-title"><fmt:message key="overview.upcomingBookings"/></h2>
                <p class="panel-note"><fmt:message key="overview.bookingsNote"/></p>
            </div>
            <a class="btn btn-sm" href="${ctx}/app/scheduling"><fmt:message key="overview.openScheduling"/></a>
        </div>

        <c:choose>
            <c:when test="${empty page.bookings}">
                <c:set var="emptyState" value="${page.bookingsEmpty}"/>
                <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
            </c:when>
            <c:otherwise>
                <div class="table-wrap" tabindex="0" role="region" aria-label="${bookingsLabel}">
                    <table>
                        <thead>
                        <tr>
                            <th scope="col"><fmt:message key="overview.owner"/></th>
                            <th scope="col"><fmt:message key="overview.resources"/></th>
                            <th scope="col"><fmt:message key="overview.starts"/></th>
                            <th scope="col"><fmt:message key="overview.ends"/></th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="booking" items="${page.bookings}">
                            <tr>
                                <td><c:out value="${booking.ownerType}"/></td>
                                <td><c:out value="${booking.resources}"/></td>
                                <td class="mono"><c:out value="${booking.startsAt}"/></td>
                                <td class="mono"><c:out value="${booking.endsAt}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <c:if test="${quickActionsAvailable}">
        <aside class="overview-side" aria-label="${shortcutsLabel}">
            <section class="panel quick-panel" aria-labelledby="quick-title">
                <h2 class="section-title" id="quick-title"><fmt:message key="overview.quickActions"/></h2>
                <p class="panel-note"><fmt:message key="overview.quickNote"/></p>
                <ul class="quick-actions">
                    <c:if test="${sessionUser.isPermitted('people:write')}">
                        <li><a class="btn" href="${ctx}/app/people"><fmt:message key="overview.addPerson"/></a></li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('academic:write')}">
                        <li><a class="btn" href="${ctx}/app/academic"><fmt:message key="overview.addCourse"/></a></li>
                        <li><a class="btn" href="${ctx}/app/academic"><fmt:message key="overview.addPeriod"/></a></li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('scheduling:write')}">
                        <li><a class="btn" href="${ctx}/app/scheduling"><fmt:message key="overview.addRoom"/></a></li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('assessment:write')}">
                        <li><a class="btn" href="${ctx}/app/assessments"><fmt:message key="overview.createAssessment"/></a></li>
                    </c:if>
                    <c:if test="${sessionUser.admin}">
                        <li><a class="btn btn-ghost" href="${ctx}/app/security"><fmt:message key="overview.inviteAccount"/></a></li>
                    </c:if>
                </ul>
            </section>
        </aside>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
