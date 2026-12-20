<%--
    Shared application sidebar.

    The links are permission-aware for navigation only. The server still guards every
    request; hiding a link is not a security boundary. The current item is marked with
    an EL expression inside the attribute so the markup stays valid HTML.

    Each label is wrapped in .dess-nav-label: the compact rail hides it visually but
    keeps it in the accessibility tree, while data-tooltip provides the visible name
    on hover and keyboard focus. The rail toggle and these two parts were lost in a
    merge after PR #258; SidebarMarkupTest now keeps them.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="active" value="${empty activeNav ? 'institution' : activeNav}"/>
<c:set var="studentOnly" value="${sessionUser.hasRole('STUDENT') and not sessionUser.admin}"/>
<c:set var="professorOnly" value="${sessionUser.hasRole('PROFESSOR') and not sessionUser.admin}"/>
<c:choose>
    <c:when test="${professorOnly}">
        <c:set var="homeHref" value="${ctx}/app/professor"/>
    </c:when>
    <c:when test="${studentOnly}">
        <c:set var="homeHref" value="${ctx}/app/student"/>
    </c:when>
    <c:otherwise>
        <c:set var="homeHref" value="${ctx}/app"/>
    </c:otherwise>
</c:choose>
<fmt:message key="shell.sidebarLabel" var="sidebarAriaLabel"/>
<fmt:message key="shell.collapseNavigation" var="collapseNavLabel"/>
<fmt:message key="shell.expandNavigation" var="expandNavLabel"/>
<fmt:message key="shell.openNavigation" var="openNavLabel"/>
<fmt:message key="shell.closeNavigation" var="closeNavLabel"/>
<fmt:message key="shell.primaryNav" var="primaryNavLabel"/>
<aside class="dess-sidebar" id="dess-sidebar" aria-label="${sidebarAriaLabel}">
    <div class="dess-sidebar-header">
        <div class="dess-sidebar-header-row">
            <a class="dess-brand" href="${homeHref}">
                <span class="dess-brand-mark" aria-hidden="true">D</span>
                <span class="dess-brand-copy">
                    <span class="dess-brand-name">DESS</span>
                    <span class="dess-brand-sub"><fmt:message key="shell.brandSub"/></span>
                </span>
            </a>
            <div class="dess-sidebar-header-actions">
                <button type="button" class="dess-sidebar-toggle" data-nav-toggle
                        aria-expanded="true" aria-controls="dess-sidebar"
                        aria-label="${collapseNavLabel}"
                        data-label-collapse="${collapseNavLabel}"
                        data-label-expand="${expandNavLabel}"
                        data-label-open="${openNavLabel}"
                        data-label-close="${closeNavLabel}">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"
                         stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <path d="m15 18-6-6 6-6"/>
                    </svg>
                </button>
                <button type="button" class="dess-sidebar-close" data-nav-close
                        aria-label="${closeNavLabel}"><fmt:message key="shell.close"/></button>
            </div>
        </div>
    </div>

    <nav class="dess-nav" aria-label="${primaryNavLabel}">
        <c:choose>
            <c:when test="${professorOnly}">
                <p class="dess-nav-heading"><fmt:message key="shell.professorSpace"/></p>
                <ul class="dess-nav-list">
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/professor" data-tooltip="<fmt:message key='nav.professorExams'/>"
                           ${active == 'professor-exams' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                                <path d="M14 2v6h6"/>
                                <path d="M8 13h8M8 17h5"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.professorExams"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/professor/courses" data-tooltip="<fmt:message key='nav.professorCourses'/>"
                           ${active == 'professor-courses' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                <path d="M8 7h7M8 11h5"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.professorCourses"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/professor/create-exam" data-tooltip="<fmt:message key='nav.professorCreateExam'/>"
                           ${active == 'professor-create-exam' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>
                            <span class="dess-nav-label"><fmt:message key="nav.professorCreateExam"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/professor/request-session" data-tooltip="<fmt:message key='nav.professorRequestSession'/>"
                           ${active == 'professor-request-session' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 9h18M12 13v6M9 16h6"/></svg>
                            <span class="dess-nav-label"><fmt:message key="nav.professorRequestSession"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/professor/requests" data-tooltip="<fmt:message key='nav.professorRequests'/>"
                           ${active == 'professor-requests' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M4 4h16v16H4z"/>
                                <path d="M8 9h8M8 13h5"/>
                                <circle cx="17" cy="17" r="3"/>
                                <path d="M17 15.5V17l1 .7"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.professorRequests"/></span>
                        </a>
                    </li>
                    <c:if test="${sessionUser.hasRole('STUDENT')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/student" data-tooltip="<fmt:message key='nav.studentOverview'/>"
                               ${active == 'student-overview' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <rect x="3" y="3" width="7" height="7" rx="1.5"/>
                                    <rect x="14" y="3" width="7" height="7" rx="1.5"/>
                                    <rect x="3" y="14" width="7" height="7" rx="1.5"/>
                                    <rect x="14" y="14" width="7" height="7" rx="1.5"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.studentOverview"/></span>
                            </a>
                        </li>
                    </c:if>
                </ul>
            </c:when>
            <c:when test="${studentOnly}">
                <p class="dess-nav-heading"><fmt:message key="shell.studentSpace"/></p>
                <ul class="dess-nav-list">
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student" data-tooltip="<fmt:message key='nav.studentOverview'/>"
                           ${active == 'student-overview' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="3" y="14" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="14" width="7" height="7" rx="1.5"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.studentOverview"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/academic" data-tooltip="<fmt:message key='nav.studentAcademic'/>"
                           ${active == 'student-academic' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                <path d="M8 7h7M8 11h5"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.studentAcademic"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/schedule" data-tooltip="<fmt:message key='nav.studentSchedule'/>"
                           ${active == 'student-schedule' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="4" width="18" height="17" rx="2"/>
                                <path d="M8 2v4M16 2v4M3 9h18"/>
                                <path d="M8 13h3M8 17h6"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.studentSchedule"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/exams" data-tooltip="<fmt:message key='nav.studentExams'/>"
                           ${active == 'student-exams' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                                <path d="M14 2v6h6"/>
                                <path d="M8 13h8M8 17h5"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.studentExams"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/results" data-tooltip="<fmt:message key='nav.studentResults'/>"
                           ${active == 'student-results' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M3 3v18h18"/>
                                <path d="m7 14 4-4 4 4 5-6"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.studentResults"/></span>
                        </a>
                    </li>
                </ul>
            </c:when>
            <c:otherwise>
                <p class="dess-nav-heading"><fmt:message key="shell.workspace"/></p>
                <ul class="dess-nav-list">
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app" data-tooltip="<fmt:message key='nav.overview'/>"
                           ${active == 'overview' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="3" y="14" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="14" width="7" height="7" rx="1.5"/>
                            </svg>
                            <span class="dess-nav-label"><fmt:message key="nav.overview"/></span>
                        </a>
                    </li>
                    <c:if test="${sessionUser.isPermitted('institution:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/institution" data-tooltip="<fmt:message key='nav.institution'/>"
                               ${active == 'institution' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M3 21h18"/>
                                    <path d="M5 21V7l7-4 7 4v14"/>
                                    <path d="M9 21v-6h6v6"/>
                                    <path d="M9 9h.01M15 9h.01"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.institution"/></span>
                            </a>
                        </li>
                    </c:if>
                </ul>

                <p class="dess-nav-heading"><fmt:message key="shell.academicOperations"/></p>
                <ul class="dess-nav-list">
                    <c:if test="${sessionUser.isPermitted('people:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/people" data-tooltip="<fmt:message key='nav.people'/>"
                               ${active == 'people' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/>
                                    <circle cx="9" cy="7" r="4"/>
                                    <path d="M22 21v-2a4 4 0 0 0-3-3.87"/>
                                    <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.people"/></span>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('academic:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/academic" data-tooltip="<fmt:message key='nav.academic'/>"
                               ${active == 'academic' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                    <path d="M8 7h7M8 11h5"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.academic"/></span>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('assessment:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/exam-sessions" data-tooltip="<fmt:message key='nav.examinations'/>"
                               ${active == 'examinations' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                                    <path d="M14 2v6h6"/>
                                    <path d="M8 13h8M8 17h5"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.examinations"/></span>
                            </a>
                        </li>
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/results" data-tooltip="<fmt:message key='nav.results'/>"
                               ${active == 'results' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M3 3v18h18"/>
                                    <path d="m7 14 4-4 4 4 5-6"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.results"/></span>
                            </a>
                        </li>
                        <c:if test="${sessionUser.hasRole('PROFESSOR')}">
                            <li>
                                <a class="dess-nav-link" href="${ctx}/app/professor/courses" data-tooltip="<fmt:message key='nav.professorCourses'/>"
                                   ${active == 'professor-courses' ? 'aria-current="page"' : ''}>
                                    <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                         stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                         stroke-linejoin="round" aria-hidden="true">
                                        <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                        <path d="M8 7h7M8 11h5"/>
                                    </svg>
                                    <span class="dess-nav-label"><fmt:message key="nav.professorCourses"/></span>
                                </a>
                            </li>
                            <li>
                                        <a class="dess-nav-link" href="${ctx}/app/professor/create-exam" data-tooltip="<fmt:message key='nav.professorCreateExam'/>"
                                   ${active == 'professor-create-exam' ? 'aria-current="page"' : ''}>
                                    <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>
                                    <span class="dess-nav-label"><fmt:message key="nav.professorCreateExam"/></span>
                                </a>
                            </li>
                                    <li>
                                        <a class="dess-nav-link" href="${ctx}/app/professor/request-session" data-tooltip="<fmt:message key='nav.professorRequestSession'/>"
                                   ${active == 'professor-request-session' ? 'aria-current="page"' : ''}>
                                    <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 9h18M12 13v6M9 16h6"/></svg>
                                    <span class="dess-nav-label"><fmt:message key="nav.professorRequestSession"/></span>
                                </a>
                            </li>
                            <li>
                                <a class="dess-nav-link" href="${ctx}/app/professor/requests" data-tooltip="<fmt:message key='nav.professorRequests'/>"
                                   ${active == 'professor-requests' ? 'aria-current="page"' : ''}>
                                    <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                         stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                         stroke-linejoin="round" aria-hidden="true">
                                        <path d="M4 4h16v16H4z"/>
                                        <path d="M8 9h8M8 13h5"/>
                                        <circle cx="17" cy="17" r="3"/>
                                        <path d="M17 15.5V17l1 .7"/>
                                    </svg>
                                    <span class="dess-nav-label"><fmt:message key="nav.professorRequests"/></span>
                                </a>
                            </li>
                        </c:if>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('scheduling:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/scheduling" data-tooltip="<fmt:message key='nav.scheduling'/>"
                               ${active == 'scheduling' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <rect x="3" y="4" width="18" height="17" rx="2"/>
                                    <path d="M8 2v4M16 2v4M3 9h18"/>
                                    <path d="M8 13h3M8 17h6"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.scheduling"/></span>
                            </a>
                        </li>
                    </c:if>
                </ul>

                <c:if test="${sessionUser.admin or sessionUser.isPermitted('security:manage')}">
                    <p class="dess-nav-heading"><fmt:message key="shell.administration"/></p>
                    <ul class="dess-nav-list">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/security" data-tooltip="<fmt:message key='nav.security'/>"
                               ${active == 'security' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5l-8-3Z"/>
                                    <path d="m9 12 2 2 4-4"/>
                                </svg>
                                <span class="dess-nav-label"><fmt:message key="nav.security"/></span>
                            </a>
                        </li>
                    </ul>
                </c:if>
            </c:otherwise>
        </c:choose>
        <c:if test="${studentOnly or professorOnly}">
            <%@ include file="/WEB-INF/views/components/permission-navigation.jspf" %>
        </c:if>
    </nav>

    <div class="dess-sidebar-footer">
        <p>DESS</p>
        <p><fmt:message key="shell.localOnly"/></p>
    </div>
</aside>

<button type="button" class="dess-scrim" data-nav-close tabindex="-1"
        aria-hidden="true" hidden></button>
