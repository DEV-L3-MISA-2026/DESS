# Timetable constraints export

Status: implemented for issue #92. This document defines the file format that
a timetable solver reads. Generating a timetable is not part of this feature.

## Endpoint

```text
GET /app/scheduling/constraints?from=2026-12-14&to=2026-12-20
```

- `from` and `to` are inclusive UTC calendar dates in `yyyy-MM-dd` format.
- When both are missing, the window is the current UTC day plus the next six
  days.
- `to` defaults to six days after `from`.
- The range may contain at most 366 days. A missing date, a reversed range or
  a longer range returns HTTP 400.
- The response is an attachment named
  `timetable-constraints-<from>_<to>.json`.
- The caller must hold `scheduling:read`. The menu card on `/app/scheduling`
  downloads the default window.

## Format

The file is UTF-8 JSON with the versioned identifier
`dess.timetable-constraints/v1`.

```json
{
  "format": "dess.timetable-constraints/v1",
  "generatedAt": "2026-12-13T15:00:00Z",
  "from": "2026-12-14",
  "to": "2026-12-20",
  "timeZone": "UTC",
  "intervalSemantics": "half-open [startsAt, endsAt)",
  "rooms": [
    {
      "id": "3f2c1e42-5f5b-4f77-a6f6-1f6f3dcf4f4a",
      "code": "A101",
      "name": "Amphithéâtre A",
      "capacity": 120,
      "busy": [
        {"startsAt": "2026-12-15T08:00:00Z", "endsAt": "2026-12-15T10:00:00Z"}
      ]
    }
  ],
  "teachers": [
    {
      "personId": 12,
      "resourceId": "d3c1a8a4-5e7b-3f57-9d0d-6f8f7a1b2c3d",
      "firstName": "Zoé",
      "lastName": "Zola",
      "email": "zoe@example.org",
      "academicRank": "Professor",
      "busy": []
    }
  ],
  "groups": [
    {
      "id": "e1b2c3d4-1111-4222-8333-444455556666",
      "code": "L3-A",
      "name": "Licence 3 A",
      "academicPeriodId": 2,
      "size": 42,
      "busy": []
    }
  ]
}
```

## Fields

| Field | Meaning |
| --- | --- |
| `format` | Format identifier and version. Reject an unknown value. |
| `generatedAt` | Snapshot instant in UTC. |
| `from`, `to` | Inclusive UTC date window that the snapshot describes. |
| `timeZone` | Always `UTC`. |
| `intervalSemantics` | Always half-open: a booking ending at 10:00 frees the resource from 10:00. |
| `rooms[].id` | Room identifier used by the booking tables. |
| `rooms[].capacity` | Maximum number of people. |
| `teachers[].personId` | Numeric Person identifier from the people module. |
| `teachers[].resourceId` | Identifier used by the booking tables for this teacher. |
| `groups[].academicPeriodId` | Period the group belongs to. |
| `groups[].size` | Number of current members when the file is generated. |
| `busy` | Active bookings clipped to the date window and merged when they touch. |

## Rules

1. The export is a read-only snapshot. It does not create, move or cancel a
   booking, and it does not generate a timetable.
2. Only active rooms, active teachers and active student groups are written.
   Inactive resources cannot be scheduled and are omitted.
3. A resource is available outside the intervals in its `busy` array. The
   array is empty when no active booking reserves it inside the window.
4. The current system stores reservations, not declared preferences such as
   "this teacher prefers mornings". `busy` is therefore the complete
   availability constraint that exists today. A later preference model must
   extend this format and raise its version.
5. The export lives in `com.dess.platform.export`, outside the teaching pattern
   and timetable code. It reads through application interfaces only.
6. Adding course demand (which offering needs which hours) is a later feature;
   this version lists the resources and their existing reservations.

## Code map

| Class | Responsibility |
| --- | --- |
| `TimetableConstraints` | Immutable document model. |
| `TimetableConstraintsExporter` | Reads rooms, teachers, groups and their busy intervals. |
| `TimetableConstraintsJson` | Writes the versioned JSON document. |
| `TimetableConstraintsServlet` | Downloads the file after the permission check. |
| `AvailabilityService.findTaken` | Returns merged busy intervals for a whole range. |
