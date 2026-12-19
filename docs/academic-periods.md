# Academic periods and overlap

Status: decision recorded for issue #57.

## Model

An academic period is one term slot identified by an academic year and a
term number:

```text
(academicYear, term)   e.g. ("2026-2027", 1)
```

The academic year is two consecutive calendar years. The term is 1, 2 or 3.
Periods do not carry start or end dates yet.

Each period is linked automatically to the first root unit of the institution
structure when it is created. The link is stored in `period.owning_unit_id`.
Creation is refused while the institution has no root unit, and existing
periods created before this column was added stay unlinked.

## Decision

Two periods overlap when they have the same academic year and the same term.
That combination is refused. Periods with different years, or with different
terms of the same year, do not overlap.

Consecutive terms **touch**: term 1 and term 2 of 2026-2027 are both valid and
are stored as separate rows. The boundary between them is the end of one term
and the start of the next, not an overlap.

## Enforcement

- The domain record rejects an invalid academic year, a year that does not
  cover two consecutive calendar years, and a term outside 1..3.
- The database has `CONSTRAINT uq_period UNIQUE (academic_year, term)`.
  Hibernate never changes the schema; Flyway owns it.
- `JpaPeriodRepository` catches the constraint violation and throws
  `DuplicatePeriodException` with the message "Cette période académique
  existe déjà". The academic page shows that message.
- `PeriodServiceImplTest` covers the two sides of the rule: consecutive terms
  are accepted, and the same term in the same year is refused. The PostgreSQL
  integration test covers the database constraint.

## If dates are added later

An issue such as #106 needs period start and end dates. When they are added,
the same rule must hold: periods may touch at a boundary but must not overlap.
The unique term slot stays the primary rule; a date range, if introduced, must
agree with it.
