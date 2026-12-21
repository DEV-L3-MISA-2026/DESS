# Security module

Status: **working for local development**. Accounts, login, roles, CSRF checks, request
filtering and email invitations are implemented. Accounts are stored in PostgreSQL, in the
`security_account` table created by Flyway migration `V20261129_1600`. Invitations are stored in
`security_account_invitation` (`V20261129_1700`). The in-memory repository is kept as a CDI
alternative for tests and explicit switches.

## Layout

```text
com.dess.security/
├── domain/
│   ├── UserAccount.java            # account record
│   ├── UserAccountRepository.java  # storage port
│   ├── AccountInvitation.java      # invitation record and lifecycle
│   ├── AccountInvitationRepository.java
│   ├── InvitationStatus.java
│   ├── PasswordPolicy.java         # one minimum-length rule
│   ├── Role.java
│   ├── Permission.java
│   └── RoleCatalog.java            # main roles, module roles and their codes
├── application/
│   ├── AuthenticationService.java
│   ├── AuthorizationService.java
│   ├── InvitationService.java
│   ├── UserManagementService.java
│   ├── spi/PasswordEncoder.java
│   └── impl/
│       ├── AuthenticationServiceImpl.java
│       ├── AuthorizationServiceImpl.java
│       ├── InvitationServiceImpl.java
│       ├── LoginThrottle.java
│       └── UserManagementServiceImpl.java
├── infrastructure/
│   ├── password/Pbkdf2PasswordEncoder.java
│   ├── persistence/
│   │   ├── JpaUserAccountRepository.java   # active store
│   │   ├── SecurityAccountEntity.java
│   │   ├── JpaAccountInvitationRepository.java
│   │   ├── SecurityAccountInvitationEntity.java
│   │   └── InMemoryUserAccountRepository.java  # CDI alternative
│   └── session/
└── web/
    ├── SessionUser.java            # what the session stores
    ├── CsrfTokens.java
    ├── filter/
    │   ├── CsrfFilter.java
    │   └── SecurityFilter.java
    ├── servlet/
    │   ├── JoinServlet.java
    │   ├── LoginServlet.java
    │   └── LogoutServlet.java
    ├── controller/AuthResource.java
    └── config/
```

## What each package does

| Package | Job |
| --- | --- |
| `security.domain` | Holds accounts, roles and permissions. It has no database or web code. |
| `security.application` | Defines login, access checks and account management. |
| `security.infrastructure` | Implements password hashing and account storage. |
| `security.web` | Servlets, filters, CSRF tokens and the session user type. |
| `security.web.controller` | JSON authentication endpoint. |

## What works

| Area | Behaviour |
| --- | --- |
| Passwords | PBKDF2-HMAC-SHA256, 210 000 iterations, 16-byte random salt per account, 256-bit hash, constant-time comparison. Encoded as `pbkdf2-sha256$iterations$salt$hash`. |
| Accounts | Stored in `security_account`. No account is created at startup. On a fresh database every browser request is sent to the first-start page `/setup`, which creates the first `ADMIN` account; the application then continues to the institution setup page. A restart never resets a stored password. No password ships in the code. |
| Login | `POST /login` with a CSRF token. Success sends the browser to `next` when that path is local, otherwise to `/app`. |
| Session | Stores `SessionUser` (id, username, display name, roles). The session id changes after sign-in. The cookie is HTTP-only and the session expires after 30 minutes. |
| Logout | `POST /logout` with a CSRF token; it invalidates the session. |
| CSRF | One random 32-byte token per session, sent as the `csrfToken` form field or the `X-CSRF-Token` header. Any POST without a valid token gets `403` before authentication runs. |
| Throttling | Five failed logins in five minutes lock the username and client address for five minutes. State is in memory. |
| Authorization | `SecurityFilter` requires a session for every page except the public list and enforces per-module permissions on every module route (`/app/people`, `/app/academic`, `/app/scheduling`, `/app/exam-sessions`, `/app/examinations`, `/app/results`, `/app/security`, and the institution editor `/`). Student and professor accounts retain their personal spaces, and may also open any module route allowed by their roles or supplementary module permissions. Reads require the module read permission; writes require its write permission. Security account management requires `security:manage`. Non-GET requests outside `/app/`, `/api/`, `/login`, `/logout` and `/assets/` require `institution:write`, so the institution editor cannot be changed through an alias path. Requests under `/api/` get a JSON `401` or `403` instead of a redirect. |
| Roles | `ADMIN` has the `ALL` permission. `PROFESSOR` may read institution, people, academic, scheduling and assessment data. `STUDENT` may read institution, academic, scheduling and assessment data, but not people records. Supplementary module roles grant `INSTITUTION`, `PEOPLE`, `ACADEMIC`, `SCHEDULING` or `ASSESSMENT` read access (`<MODULE>_READER`) or read and write access (`<MODULE>_EDITOR`); `SECURITY_MANAGER` grants `security:manage`. These roles can be combined with a student or professor account and are stored on accounts and invitations. `RoleCatalog.byCode` resolves them; the security form exposes them as supplementary per-module permissions. Pages name roles through `RoleLabels`, in French or English. |
| Student space | `/app/student` shows a student dashboard, academic information, timetable, exams and results. The servlet resolves the student from the signed-in account email and queries only that person's records; request parameters never select a student. Missing profiles and load failures show explicit message states. |
| Security page | Administrators invite people by email, revoke pending links, list accounts and invitations, and create an account with a password directly. Passwords are never displayed. Each account row has a **Manage** panel: tick the roles and save (`action=assignRoles`, one `role` field per ticked code), or deactivate and reactivate the account (`action=deactivate` or `reactivate`). A deactivated account cannot sign in; its history stays. |
| Administrator guard | An administrator cannot take the `ADMIN` role from their own account or deactivate it; the page explains why. `UserManagementService` also refuses, with `LastAdministratorException`, any change that would leave no active administrator. |
| Invitations | `POST /app/security` with `action=invite` stores an address, a role and a 64-character hex token valid for seven days. The page shows the join link; the application does not send email. One open invitation is allowed per address. Accepting, revoking or expiring a link keeps the row for history. |
| Unit scope (PPL-4) | An account may be limited to one unit of the institution (`security_account.scope_unit_id`, null for the whole institution). Set it in the **Manage** panel (`action=assignScope`, field `scopeUnitId`) or on the invitation form, which stores it in `security_account_invitation.scope_unit_id`; the account created at `/join` starts with it. The servlet checks that the unit exists in the institution configuration; there is no foreign key because units live in XML. Accounts that manage accounts (`ADMIN`, `SECURITY_MANAGER`) cannot be limited: `ScopedAccountManagementException`. `SessionUser.getScopeUnitId()` carries the limit; it applies at the next sign-in. On the people page a limited account sees only the students of the classes owned by its unit or a unit below it, creates a student only into one of those classes (`UnitScopeService.createStudentInGroup`, one transaction), and cannot manage teachers, who belong to no unit. A request outside the unit gets `403`. |
| Join | `GET /join?token=…` is public and shows the invited address and role. `POST /join` with a CSRF token creates the account, whose username is the invited address, and sends the browser to the login page. A used, revoked or expired link returns `410`; an unknown token returns `404`. |

Public paths: `/login`, `/join`, `/setup`, `/api/auth/login`, `/api/health`, `/assets/` and
`/favicon.ico`. Everything else requires a session. Error pages are rendered by internal
forwards, not by public URLs.

## Rules

- The domain does not depend on the database, CDI or the web layer.
- The application layer uses the domain and small interfaces. It does not use servlets or JPA.
- Infrastructure implements those interfaces.
- The web layer calls the application services. It does not contain business rules.
- Other modules use `security.application` only.

## What is missing

- A JPA entity for `app_user`. The `app_user` table belongs to `people` and is not mapped yet.
  Security accounts live in their own `security_account` table instead.
- Password reset. A signed-in account can change its own password through
  `POST /api/auth/password`; there is no reset for a forgotten password. The only policy is the
  shared six-character minimum.
- Sending invitation email. The page shows a link the administrator copies and sends through
  another channel.
- Seeding is first start only. To start over with an empty account table, delete the rows from
  `security_account` and restart with the environment variables set.
- Removing a MAC-address identifier: no source, configuration, migration, message or delivered sample-data reference exists as of 18 December 2026, so there is nothing to remove. This was verified with a repository search; it still needs a running-application/data check when a local database is available.
- One installation holds the accounts of one institution (decision DEC-1, option a). There is
  no link between an account and an institution; the first administrator is created at
  `/setup`, and every other account comes from an invitation or the administrator's form.
  Inside the institution an account may be limited to one unit (PPL-4, see above). The limit
  covers the people page only: the student import page (PPL-1), the academic pages and the
  timetable do not read it yet.
- A deactivated account cannot sign in again, but a session it already holds keeps working
  until it expires (30 minutes) or signs out. Ending it at once needs a check in
  `SecurityFilter` on every request.
- Audit logging for sign-in, sign-out and account changes.
- Concurrent-session control beyond sign-out.
- Tests against the real container. Current tests use in-memory fakes.

## Decisions needed before further work

1. **Account storage.** Decided: accounts live in their own `security_account` table, not in
   `people.app_user`, so the security module never writes another module's table. The entity
   and repository sit in `security.infrastructure.persistence`; `ArchitectureTest` keeps the
   security domain free of JPA, REST and Servlet imports.
2. **Role model.** The plan gives `security` a dependency on `people`. The code does not use it
   yet. Decide whether accounts link to person records.
3. **Production use.** The application is local-only: no TLS, no credential store and no
   hardening for a public network.

## Next step

Add sign-in and account-change audit logging, and end the open sessions of a deactivated
account. Decide whether invitations should be sent by a mail server instead of a copied link.
