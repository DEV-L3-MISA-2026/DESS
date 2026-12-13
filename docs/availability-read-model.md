# Availability read model

Status: implemented for issue #87.

The timetable view needs the occupied slots of one resource for one day
without looping over every resource. The read model is served by
`AvailabilityService`, which the scheduling module owns.

## Model

`DayAvailability` is an immutable record:

| Field | Meaning |
| --- | --- |
| `day` | The UTC day the model describes. |
| `taken` | Active bookings clipped to the day, merged when they touch or overlap. |
| `free` | The complement of `taken` inside the day. |

Intervals are half open: a booking ending at 10:00 frees the resource
from 10:00. Times are UTC, like the booking contract.

## Filters

- `findRoom(roomId, day)` reads the `ROOM` slots.
- `findTeacher(personId, day)` reads the `PERSON` slots. The numeric
  Person id is mapped with `ResourceRef.personId`, the same mapping the
  booking contract uses for invigilators.
- `findStudentGroup(groupId, day)` reads the `STUDENT_GROUP` slots.
- `find(resource, day)` is the general form for a typed `ResourceRef`.
- `findTaken(resource, from, to)` returns the merged busy intervals for a
  half-open UTC range. The constraints export uses it to read a whole window
  with one query per resource instead of one query per day.

## Rules

1. One call is served by one query,
   `BookingSlotRepository.findByResource(type, id, dayStart, dayEnd)`.
   The view does not query each booking or each resource.
2. The model is read-only. It does not create, move or cancel a booking.
3. Only the scheduling tables `booking_slot` and `booking` are read. The
   room, teacher and group names stay with their owning modules, which
   the view resolves separately through the application interfaces.
4. Cancelled slots never appear in `taken`.

`BookingService.findRoomAvailability` keeps its existing return type for
the current page and delegates to the same model.
