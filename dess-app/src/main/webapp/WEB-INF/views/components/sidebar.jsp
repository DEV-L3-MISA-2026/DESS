<%--
    Shared application sidebar.

    The links are permission-aware for navigation only. The server still guards every
    request; hiding a link is not a security boundary. The current item is marked with
    an EL expression inside the attribute so the markup stays valid HTML.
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
            <button type="button" class="dess-sidebar-close" data-nav-close
                    aria-label="${closeNavLabel}"><fmt:message key="shell.close"/></button>
        </div>
    </div>

    <nav class="dess-nav" aria-label="${primaryNavLabel}">
        <c:choose>
            <c:when test="${professorOnly}">
                <p class="dess-nav-heading"><fmt:message key="shell.professorSpace"/></p>
                <ul class="dess-nav-list">
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/professor"
                           ${active == 'professor-exams' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                                <path d="M14 2v6h6"/>
                                <path d="M8 13h8M8 17h5"/>
                            </svg>
                            <fmt:message key="nav.professorExams"/>
                        </a>
                    </li>
                    <c:if test="${sessionUser.hasRole('STUDENT')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/student"
                               ${active == 'student-overview' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <rect x="3" y="3" width="7" height="7" rx="1.5"/>
                                    <rect x="14" y="3" width="7" height="7" rx="1.5"/>
                                    <rect x="3" y="14" width="7" height="7" rx="1.5"/>
                                    <rect x="14" y="14" width="7" height="7" rx="1.5"/>
                                </svg>
                                <fmt:message key="nav.studentOverview"/>
                            </a>
                        </li>
                    </c:if>
                </ul>
            </c:when>
            <c:when test="${studentOnly}">
                <p class="dess-nav-heading"><fmt:message key="shell.studentSpace"/></p>
                <ul class="dess-nav-list">
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student"
                           ${active == 'student-overview' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="3" y="14" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="14" width="7" height="7" rx="1.5"/>
                            </svg>
                            <fmt:message key="nav.studentOverview"/>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/academic"
                           ${active == 'student-academic' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                <path d="M8 7h7M8 11h5"/>
                            </svg>
                            <fmt:message key="nav.studentAcademic"/>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/schedule"
                           ${active == 'student-schedule' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="4" width="18" height="17" rx="2"/>
                                <path d="M8 2v4M16 2v4M3 9h18"/>
                                <path d="M8 13h3M8 17h6"/>
                            </svg>
                            <fmt:message key="nav.studentSchedule"/>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/exams"
                           ${active == 'student-exams' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                                <path d="M14 2v6h6"/>
                                <path d="M8 13h8M8 17h5"/>
                            </svg>
                            <fmt:message key="nav.studentExams"/>
                        </a>
                    </li>
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app/student/results"
                           ${active == 'student-results' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <path d="M3 3v18h18"/>
                                <path d="m7 14 4-4 4 4 5-6"/>
                            </svg>
                            <fmt:message key="nav.studentResults"/>
                        </a>
                    </li>
                </ul>
            </c:when>
            <c:otherwise>
                <p class="dess-nav-heading"><fmt:message key="shell.workspace"/></p>
                <ul class="dess-nav-list">
                    <li>
                        <a class="dess-nav-link" href="${ctx}/app"
                           ${active == 'overview' ? 'aria-current="page"' : ''}>
                            <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                 stroke-linejoin="round" aria-hidden="true">
                                <rect x="3" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="3" width="7" height="7" rx="1.5"/>
                                <rect x="3" y="14" width="7" height="7" rx="1.5"/>
                                <rect x="14" y="14" width="7" height="7" rx="1.5"/>
                            </svg>
                            <fmt:message key="nav.overview"/>
                        </a>
                    </li>
                    <c:if test="${sessionUser.isPermitted('institution:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/institution"
                               ${active == 'institution' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M3 21h18"/>
                                    <path d="M5 21V7l7-4 7 4v14"/>
                                    <path d="M9 21v-6h6v6"/>
                                    <path d="M9 9h.01M15 9h.01"/>
                                </svg>
                                <fmt:message key="nav.institution"/>
                            </a>
                        </li>
                    </c:if>
                </ul>

                <p class="dess-nav-heading"><fmt:message key="shell.academicOperations"/></p>
                <ul class="dess-nav-list">
                    <c:if test="${sessionUser.isPermitted('people:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/people"
                               ${active == 'people' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/>
                                    <circle cx="9" cy="7" r="4"/>
                                    <path d="M22 21v-2a4 4 0 0 0-3-3.87"/>
                                    <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
                                </svg>
                                <fmt:message key="nav.people"/>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('academic:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/academic"
                               ${active == 'academic' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M4 19.5V5a2 2 0 0 1 2-2h13v18H6.5a2.5 2.5 0 0 1 0-5H19"/>
                                    <path d="M8 7h7M8 11h5"/>
                                </svg>
                                <fmt:message key="nav.academic"/>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('assessment:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/exam-sessions"
                               ${active == 'examinations' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/>
                                    <path d="M14 2v6h6"/>
                                    <path d="M8 13h8M8 17h5"/>
                                </svg>
                                <fmt:message key="nav.examinations"/>
                            </a>
                        </li>
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/results"
                               ${active == 'results' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M3 3v18h18"/>
                                    <path d="m7 14 4-4 4 4 5-6"/>
                                </svg>
                                <fmt:message key="nav.results"/>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${sessionUser.isPermitted('scheduling:read')}">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/scheduling"
                               ${active == 'scheduling' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <rect x="3" y="4" width="18" height="17" rx="2"/>
                                    <path d="M8 2v4M16 2v4M3 9h18"/>
                                    <path d="M8 13h3M8 17h6"/>
                                </svg>
                                <fmt:message key="nav.scheduling"/>
                            </a>
                        </li>
                    </c:if>
                </ul>

                <c:if test="${sessionUser.admin}">
                    <p class="dess-nav-heading"><fmt:message key="shell.administration"/></p>
                    <ul class="dess-nav-list">
                        <li>
                            <a class="dess-nav-link" href="${ctx}/app/security"
                               ${active == 'security' ? 'aria-current="page"' : ''}>
                                <svg class="dess-nav-icon" viewBox="0 0 24 24" fill="none"
                                     stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
                                     stroke-linejoin="round" aria-hidden="true">
                                    <path d="M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5l-8-3Z"/>
                                    <path d="m9 12 2 2 4-4"/>
                                </svg>
                                <fmt:message key="nav.security"/>
                            </a>
                        </li>
                    </ul>
                </c:if>
            </c:otherwise>
        </c:choose>
    </nav>

    <div class="dess-sidebar-footer">
        <p>DESS</p>
        <p><fmt:message key="shell.localOnly"/></p>
    </div>
</aside>

<button type="button" class="dess-scrim" data-nav-close tabindex="-1"
        aria-hidden="true" hidden></button>
