package com.dess.assessment.application;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Instant;
import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.PeriodType;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.exception.ExamSessionOutsidePeriodException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.assessment.application.impl.ExamSessionServiceImpl;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.SeatAssignmentRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

import com.dess.scheduling.application.RoomAvailability;

class ExamSessionServiceTest {
        private FakeExamSessionRepository repository;
        private FakeBookingService bookingService;
        private FakeRoomService roomService;
        private FakePeopleService peopleService;
        private FakeSeatAssignmentRepository seats;
        private ExamSessionServiceImpl service;

        private static final String CREATED_BY = "professor@example.com";

        @BeforeEach
        void setUp() {
                repository = new FakeExamSessionRepository();
                bookingService = new FakeBookingService();
                roomService = new FakeRoomService();
                peopleService = new FakePeopleService();
                seats = new FakeSeatAssignmentRepository();
                service = new ExamSessionServiceImpl(repository, bookingService, roomService,
                                peopleService, seats);
        }

        @Test
        void startsEmpty() {
                assertTrue(service.findAll().isEmpty());
        }

        @Test
        void createsAndFindsSession() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00+03:00"), date("2026-11-23T11:00:00+03:00"), CREATED_BY);

                assertEquals(created, service.findById(created.id()).orElseThrow());
                assertEquals(1, service.findAll().size());
                assertEquals(ZoneOffset.UTC, created.startsAt().getOffset());
        }

        @Test
        void refusesASessionOutsideItsPeriodDates() throws Exception
        {
                UUID courseId = UUID.randomUUID();
                UUID assessmentId = UUID.randomUUID();
                AcademicPeriod period = new AcademicPeriod(42L, "2026-2027", 1, PeriodType.TRIMESTER,
                        3, null, "unit-1", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 12, 31));
                CourseOffering offering = new CourseOffering(UUID.randomUUID(), courseId, 42L,
                        List.of(UUID.randomUUID()), Instant.now());
                Assessment assessment = new Assessment(assessmentId, courseId, null, "Final",
                        AssessmentType.EXAM, new BigDecimal("20"), 120, true,
                        OffsetDateTime.now(ZoneOffset.UTC), null);
                setServiceField("assessments", (AssessmentRepository) Proxy.newProxyInstance(
                        AssessmentRepository.class.getClassLoader(),
                        new Class<?>[]{AssessmentRepository.class},
                        (proxy, method, args) -> "findById".equals(method.getName())
                                ? Optional.of(assessment) : List.of()));
                setServiceField("offerings", (CourseOfferingService) Proxy.newProxyInstance(
                        CourseOfferingService.class.getClassLoader(),
                        new Class<?>[]{CourseOfferingService.class},
                        (proxy, method, args) -> "findByCourse".equals(method.getName())
                                ? List.of(offering) : List.of()));
                setServiceField("periods", (PeriodService) Proxy.newProxyInstance(
                        PeriodService.class.getClassLoader(),
                        new Class<?>[]{PeriodService.class},
                        (proxy, method, args) -> "listAll".equals(method.getName())
                                ? List.of(period) : List.of()));

                assertThrows(ExamSessionOutsidePeriodException.class,
                        () -> service.create(assessmentId, UUID.randomUUID(),
                                date("2027-01-10T09:00:00Z"), date("2027-01-10T11:00:00Z"), CREATED_BY));
                assertTrue(service.findAll().isEmpty());

                ExamSession inside = service.create(assessmentId, UUID.randomUUID(),
                        date("2026-10-05T09:00:00Z"), date("2026-10-05T11:00:00Z"), CREATED_BY);
                assertEquals(inside, service.findById(inside.id()).orElseThrow());
                assertEquals(1, service.findAll().size());
        }

        private void setServiceField(String name, Object value) throws Exception
        {
                Field field = ExamSessionServiceImpl.class.getDeclaredField(name);
                field.setAccessible(true);
                field.set(service, value);
        }

        @Test
        void reservesRoomAndInvigilatorsWhenCreating() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), List.of(11L, 12L),
                                CREATED_BY);

                Booking booking = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0);
                assertEquals(BookingService.EXAM_SESSION_OWNER, booking.ownerType());
                assertEquals(BookingStatus.ACTIVE, booking.status());
                List<BookingSlot> slots = bookingService.findSlotsByBookingId(booking.id());
                assertEquals(3, slots.size());
                assertTrue(slots.stream().anyMatch(s -> s.resourceId().equals(roomId)));
                assertTrue(slots.stream().anyMatch(s -> s.resourceId().equals(ResourceRef.personId(11L).id())));
                assertTrue(slots.stream().anyMatch(s -> s.resourceId().equals(ResourceRef.personId(12L).id())));
        }

        @Test
        void rejectsStudentInvigilatorAndDoesNotPersistSession() {
                peopleService.asStudent(21L);

                IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                                () -> service.create(UUID.randomUUID(), UUID.randomUUID(),
                                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                                List.of(21L), CREATED_BY));

                assertEquals("invigilator 21 is not a professor", exception.getMessage());
                assertTrue(service.findAll().isEmpty());
                assertTrue(bookingService.findAll().isEmpty());
        }

        @Test
        void rejectsUnknownInvigilatorAndNamesTheId() {
                peopleService.asUnknown(99L);

                IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                                () -> service.create(UUID.randomUUID(), UUID.randomUUID(),
                                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                                List.of(99L), CREATED_BY));

                assertEquals("invigilator not found: 99", exception.getMessage());
                assertTrue(service.findAll().isEmpty());
        }

        @Test
        void rejectsStudentOnInvigilatorChangeAndKeepsPreviousInvigilators() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), List.of(11L), CREATED_BY);
                UUID bookingId = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0).id();
                peopleService.asStudent(21L);

                assertThrows(IllegalArgumentException.class,
                                () -> service.withInvigilators(created.id(), List.of(21L)));

                assertEquals(List.of(11L),
                                service.findById(created.id()).orElseThrow().invigilatorPersonIds());
                assertEquals(BookingStatus.ACTIVE, bookingService.bookings.get(bookingId).status());
        }

        /** SCH-2: a retake session goes through the same booking contract as a normal one. */
        @Test
        void retakeSessionIsBookedLikeANormalSession() {
                Assessment original = Assessment.create(UUID.randomUUID(), "Algorithmique",
                                AssessmentType.EXAM, new BigDecimal("20"), 120);
                Assessment retake = Assessment.createRetake(original, "Rattrapage - Algorithmique",
                                AssessmentType.EXAM, new BigDecimal("20"), 120);
                UUID roomId = UUID.randomUUID();

                ExamSession normal = service.create(original.id(), roomId,
                                date("2027-01-15T09:00:00Z"), date("2027-01-15T11:00:00Z"), List.of(11L),
                                CREATED_BY);
                ExamSession second = service.create(retake.id(), roomId,
                                date("2027-02-15T09:00:00Z"), date("2027-02-15T11:00:00Z"), List.of(11L),
                                CREATED_BY);

                Booking normalBooking = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                normal.id()).get(0);
                Booking retakeBooking = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                second.id()).get(0);
                assertEquals(normalBooking.ownerType(), retakeBooking.ownerType());
                assertEquals(BookingStatus.ACTIVE, retakeBooking.status());
                assertEquals(bookingService.findSlotsByBookingId(normalBooking.id()).size(),
                                bookingService.findSlotsByBookingId(retakeBooking.id()).size());
                assertEquals(retake.id(), second.assessmentId());
        }

        @Test
        void retakeSessionMeetsTheSameRoomConflictAsANormalSession() {
                // Exam sessions may share a room while the combined candidate
                // count fits. Here the normal session fills the room, so the
                // retake overlapping it is refused like any other session.
                Assessment original = Assessment.create(UUID.randomUUID(), "Algorithmique",
                                AssessmentType.EXAM, new BigDecimal("20"), 120);
                Assessment retake = Assessment.createRetake(original, "Rattrapage - Algorithmique",
                                AssessmentType.EXAM, new BigDecimal("20"), 120);
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 2);
                service.createWithCandidates(original.id(), roomId, date("2027-01-15T09:00:00Z"),
                                date("2027-01-15T11:00:00Z"), List.of(21L, 22L), List.of(),
                                CREATED_BY, null);

                RoomCapacityExceededException exception = assertThrows(
                                RoomCapacityExceededException.class,
                                () -> service.createWithCandidates(retake.id(), roomId,
                                                date("2027-01-15T10:00:00Z"),
                                                date("2027-01-15T12:00:00Z"),
                                                List.of(31L), List.of(), CREATED_BY, null));
                assertEquals(2, exception.alreadyUsed());

                assertEquals(1, service.findAll().size());
                assertEquals(1, bookingService.bookings.size());
        }

        @Test
        void rejectsRoomConflictAndDoesNotPersistSession() {
                UUID roomId = UUID.randomUUID();
                bookingService.create(BookingService.TEACHING_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(new BookingService.ResourceRequest("ROOM", roomId)));

                assertThrows(ExamSessionConflictException.class,
                                () -> service.create(UUID.randomUUID(), roomId,
                                                date("2026-11-23T10:00:00Z"), date("2026-11-23T12:00:00Z"),
                                                CREATED_BY));

                assertTrue(service.findAll().isEmpty());
                assertEquals(1, bookingService.bookings.size());
        }

        @Test
        void rejectsInvigilatorConflictAndDoesNotPersistSession() {
                bookingService.create(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(new BookingService.ResourceRequest("PERSON",
                                                ResourceRef.personId(11L).id())));

                assertThrows(ExamSessionConflictException.class,
                                () -> service.create(UUID.randomUUID(), UUID.randomUUID(),
                                                date("2026-11-23T10:00:00Z"), date("2026-11-23T12:00:00Z"),
                                                List.of(11L), CREATED_BY));

                assertTrue(service.findAll().isEmpty());
        }

        @Test
        void acceptsAdjacentTimeRange() {
                UUID roomId = UUID.randomUUID();
                bookingService.create(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(new BookingService.ResourceRequest("ROOM", roomId)));

                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T11:00:00Z"), date("2026-11-23T12:00:00Z"), CREATED_BY);

                assertEquals(created, service.findById(created.id()).orElseThrow());
        }

        @Test
        void replacesInvigilatorsAndTheirBooking() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), List.of(11L), CREATED_BY);
                UUID oldBookingId = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0).id();

                ExamSession updated = service.withInvigilators(created.id(), List.of(12L));

                assertEquals(List.of(12L), updated.invigilatorPersonIds());
                assertEquals(BookingStatus.CANCELLED, bookingService.bookings.get(oldBookingId).status());
                Booking newBooking = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).stream()
                                .filter(b -> b.status() == BookingStatus.ACTIVE)
                                .findFirst().orElseThrow();
                List<BookingSlot> slots = bookingService.findSlotsByBookingId(newBooking.id());
                assertEquals(2, slots.size());
                assertTrue(slots.stream().anyMatch(s -> s.resourceId().equals(ResourceRef.personId(12L).id())));
                assertFalse(slots.stream().anyMatch(s -> s.resourceId().equals(ResourceRef.personId(11L).id())));
        }

        @Test
        void conflictingMoveKeepsOldTimeAndBooking() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                bookingService.create(BookingService.TEACHING_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T12:00:00Z"), date("2026-11-23T14:00:00Z"),
                                List.of(new BookingService.ResourceRequest("ROOM", roomId)));

                assertThrows(ExamSessionConflictException.class,
                                () -> service.reschedule(created.id(), roomId,
                                                date("2026-11-23T12:00:00Z"), date("2026-11-23T14:00:00Z")));

                ExamSession kept = service.findById(created.id()).orElseThrow();
                assertEquals(date("2026-11-23T09:00:00Z"), kept.startsAt());
                assertEquals(date("2026-11-23T11:00:00Z"), kept.endsAt());
                List<Booking> bookings = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id());
                assertEquals(1, bookings.stream().filter(b -> b.status() == BookingStatus.ACTIVE).count());
        }

        @Test
        void conflictingMoveKeepsOldInvigilatorBooking() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withInvigilators(created.id(), List.of(11L));
                bookingService.create(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T13:00:00Z"), date("2026-11-23T15:00:00Z"),
                                List.of(new BookingService.ResourceRequest("PERSON",
                                                ResourceRef.personId(11L).id())));

                assertThrows(ExamSessionConflictException.class,
                                () -> service.reschedule(created.id(), roomId,
                                                date("2026-11-23T13:00:00Z"), date("2026-11-23T15:00:00Z")));

                ExamSession kept = service.findById(created.id()).orElseThrow();
                assertEquals(List.of(11L), kept.invigilatorPersonIds());
                List<Booking> active = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).stream().filter(b -> b.status() == BookingStatus.ACTIVE).toList();
                assertEquals(1, active.size());
                List<BookingSlot> slots = bookingService.findSlotsByBookingId(active.get(0).id());
                assertEquals(2, slots.size());
        }

        @Test
        void successfulMoveFreesOldSlot() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);

                ExamSession moved = service.reschedule(created.id(), roomId,
                                date("2026-11-23T13:00:00Z"), date("2026-11-23T15:00:00Z"));

                assertEquals(date("2026-11-23T13:00:00Z"), moved.startsAt());
                assertEquals(date("2026-11-23T15:00:00Z"), moved.endsAt());
                List<Booking> bookings = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id());
                assertEquals(1, bookings.stream().filter(b -> b.status() == BookingStatus.CANCELLED).count());
                assertEquals(1, bookings.stream().filter(b -> b.status() == BookingStatus.ACTIVE).count());
                service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
        }

        @Test
        void failedInvigilatorChangeKeepsPreviousInvigilatorsAndBooking() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withInvigilators(created.id(), List.of(11L));
                bookingService.create(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(new BookingService.ResourceRequest("PERSON",
                                                ResourceRef.personId(12L).id())));

                assertThrows(ExamSessionConflictException.class,
                                () -> service.withInvigilators(created.id(), List.of(12L)));

                assertEquals(List.of(11L),
                                service.findById(created.id()).orElseThrow().invigilatorPersonIds());
                List<Booking> bookings = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id());
                List<Booking> active = bookings.stream()
                                .filter(b -> b.status() == BookingStatus.ACTIVE).toList();
                assertEquals(1, active.size());
                List<BookingSlot> slots = bookingService.findSlotsByBookingId(active.get(0).id());
                assertEquals(2, slots.size());
                assertTrue(slots.stream().anyMatch(s -> s.resourceId().equals(roomId)));
                assertTrue(slots.stream().anyMatch(s -> s.resourceId().equals(ResourceRef.personId(11L).id())));
        }

        @Test
        void failedInvigilatorChangeKeepsTheRoomBooked() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withInvigilators(created.id(), List.of(11L));
                bookingService.create(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(new BookingService.ResourceRequest("PERSON",
                                                ResourceRef.personId(12L).id())));

                assertThrows(ExamSessionConflictException.class,
                                () -> service.withInvigilators(created.id(), List.of(12L)));

                ExamSession shared = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T10:00:00Z"), date("2026-11-23T12:00:00Z"),
                                CREATED_BY);
                assertEquals(roomId, shared.roomId());
        }

        @Test
        void sameInvigilatorMayCoverSharedRoomExamsButNotAnotherRoom() {
                UUID roomA = UUID.randomUUID();
                UUID roomB = UUID.randomUUID();
                roomService.rooms.put(roomA, new Room(roomA, "A", "Salle A", 30));
                roomService.rooms.put(roomB, new Room(roomB, "B", "Salle B", 30));
                service.create(UUID.randomUUID(), roomA,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(11L), CREATED_BY);
                ExamSession second = service.create(UUID.randomUUID(), roomA,
                                date("2026-11-23T09:30:00Z"), date("2026-11-23T11:30:00Z"),
                                List.of(11L), CREATED_BY);

                assertEquals(roomA, second.roomId());
                assertThrows(ExamSessionConflictException.class,
                                () -> service.create(UUID.randomUUID(), roomB,
                                                date("2026-11-23T10:00:00Z"),
                                                date("2026-11-23T12:00:00Z"),
                                                List.of(11L), CREATED_BY));
        }

        @Test
        void invigilatorChangeAndRescheduleRecheckSharedRoomRule() {
                UUID roomA = UUID.randomUUID();
                UUID roomB = UUID.randomUUID();
                roomService.rooms.put(roomA, new Room(roomA, "A", "Salle A", 30));
                roomService.rooms.put(roomB, new Room(roomB, "B", "Salle B", 30));
                service.create(UUID.randomUUID(), roomA,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(11L), CREATED_BY);
                ExamSession second = service.create(UUID.randomUUID(), roomA,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(12L), CREATED_BY);

                ExamSession updated = service.withInvigilators(second.id(), List.of(11L));
                assertEquals(List.of(11L), updated.invigilatorPersonIds());
                assertThrows(ExamSessionConflictException.class,
                                () -> service.reschedule(second.id(), roomB,
                                                date("2026-11-23T09:00:00Z"),
                                                date("2026-11-23T11:00:00Z")));
                ExamSession kept = service.findById(second.id()).orElseThrow();
                assertEquals(roomA, kept.roomId());
                assertEquals(List.of(11L), kept.invigilatorPersonIds());
        }

        @Test
        void cancellingOneSharedExamKeepsInvigilatorOnTheOther() {
                UUID roomA = UUID.randomUUID();
                UUID roomB = UUID.randomUUID();
                roomService.rooms.put(roomA, new Room(roomA, "A", "Salle A", 30));
                roomService.rooms.put(roomB, new Room(roomB, "B", "Salle B", 30));
                ExamSession first = service.create(UUID.randomUUID(), roomA,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(11L), CREATED_BY);
                service.create(UUID.randomUUID(), roomA,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(11L), CREATED_BY);

                service.cancel(first.id(), "admin");

                assertThrows(ExamSessionConflictException.class,
                                () -> service.create(UUID.randomUUID(), roomB,
                                                date("2026-11-23T10:00:00Z"),
                                                date("2026-11-23T12:00:00Z"),
                                                List.of(11L), CREATED_BY));
        }

        @Test
        void linksCandidatesWithoutChangingTheBooking() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                UUID bookingId = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0).id();

                ExamSession updated = service.withCandidates(created.id(), List.of(21L, 22L));

                assertEquals(List.of(21L, 22L), updated.candidatePersonIds());
                assertEquals(BookingStatus.ACTIVE, bookingService.bookings.get(bookingId).status());
        }

        @Test
        void createsSessionWithCreator() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);

                assertEquals(CREATED_BY, created.createdBy());
                assertFalse(created.isCancelled());
        }

        @Test
        void rejectsMoveIntoUndersizedRoomAndKeepsTheOldBooking() {
                UUID roomId = UUID.randomUUID();
                UUID smallRoomId = UUID.randomUUID();
                roomService.room(smallRoomId, "B202", 1);
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withCandidates(created.id(), List.of(21L, 22L));
                UUID bookingId = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0).id();

                IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                                () -> service.reschedule(created.id(), smallRoomId,
                                                date("2026-11-23T13:00:00Z"), date("2026-11-23T15:00:00Z")));

                assertEquals("room capacity is insufficient: room B202 holds 1, 0 places already used by overlapping exam sessions, 2 candidates requested",
                                exception.getMessage());
                ExamSession kept = service.findById(created.id()).orElseThrow();
                assertEquals(roomId, kept.roomId());
                assertEquals(date("2026-11-23T09:00:00Z"), kept.startsAt());
                assertEquals(BookingStatus.ACTIVE, bookingService.bookings.get(bookingId).status());
        }

        @Test
        void rejectsUndersizedRoomWhenCandidatesGrow() {
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 2);
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                UUID bookingId = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0).id();

                RoomCapacityExceededException exception = assertThrows(
                                RoomCapacityExceededException.class,
                                () -> service.withCandidates(created.id(), List.of(21L, 22L, 23L)));
                assertEquals(3, exception.required());

                assertEquals("room capacity is insufficient: room A101 holds 2, 0 places already used by overlapping exam sessions, 3 candidates requested",
                                exception.getMessage());
                assertTrue(service.findById(created.id()).orElseThrow().candidatePersonIds().isEmpty());
                assertEquals(BookingStatus.ACTIVE, bookingService.bookings.get(bookingId).status());
        }

        @Test
        void acceptsRoomAtExactCapacity() {
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 2);
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);

                ExamSession updated = service.withCandidates(created.id(), List.of(21L, 22L));

                assertEquals(List.of(21L, 22L), updated.candidatePersonIds());
        }

        @Test
        void unknownRoomSkipsCapacityCheck() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);

                ExamSession updated = service.withCandidates(created.id(), List.of(21L, 22L, 23L));

                assertEquals(List.of(21L, 22L, 23L), updated.candidatePersonIds());
        }

        @Test
        void cancelReleasesBookingAndKeepsSessionWithActor() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(11L), CREATED_BY);

                service.cancel(created.id(), "admin");

                ExamSession kept = service.findById(created.id()).orElseThrow();
                assertTrue(kept.isCancelled());
                assertEquals(ExamSessionStatus.CANCELLED, kept.status());
                assertEquals("admin", kept.cancelledBy());
                assertTrue(kept.cancelledAt() != null);
                assertEquals(CREATED_BY, kept.createdBy());
                assertEquals(List.of(11L), kept.invigilatorPersonIds());
                assertEquals(1, service.findAll().size());
                Booking booking = bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER,
                                created.id()).get(0);
                assertEquals(BookingStatus.CANCELLED, booking.status());
                assertTrue(bookingService.findSlotsByBookingId(booking.id()).stream()
                                .allMatch(s -> s.status() == BookingStatus.CANCELLED));
                service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
        }

        @Test
        void cancelledSessionCannotChangeInvigilators() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.cancel(created.id(), "admin");

                assertThrows(ExamSessionConflictException.class,
                                () -> service.withInvigilators(created.id(), List.of(11L)));
        }

        @Test
        void cancelledSessionCannotChangeCandidates() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.cancel(created.id(), "admin");

                assertThrows(ExamSessionConflictException.class,
                                () -> service.withCandidates(created.id(), List.of(21L)));
        }

        @Test
        void cancelledSessionCannotBeRescheduled() {
                UUID roomId = UUID.randomUUID();
                ExamSession created = service.create(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.cancel(created.id(), "admin");

                assertThrows(ExamSessionConflictException.class,
                                () -> service.reschedule(created.id(), roomId,
                                                date("2026-11-23T13:00:00Z"), date("2026-11-23T15:00:00Z")));
                assertEquals(ExamSessionStatus.CANCELLED,
                                service.findById(created.id()).orElseThrow().status());
        }

        @Test
        void rejectsSecondCancel() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.cancel(created.id(), "admin");

                assertThrows(ExamSessionConflictException.class,
                                () -> service.cancel(created.id(), "someone-else"));

                assertEquals("admin", service.findById(created.id()).orElseThrow().cancelledBy());
        }

        @Test
        void rejectsBlankCanceller() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);

                assertThrows(IllegalArgumentException.class,
                                () -> service.cancel(created.id(), "  "));

                assertFalse(service.findById(created.id()).orElseThrow().isCancelled());
        }

        @Test
        void conflictMessageNamesTheResourceTimeRangeAndOwner() {
                UUID roomId = UUID.randomUUID();
                bookingService.create(BookingService.TEACHING_SESSION_OWNER, UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(new BookingService.ResourceRequest("ROOM", roomId)));

                ExamSessionConflictException exception = assertThrows(ExamSessionConflictException.class,
                                () -> service.create(UUID.randomUUID(), roomId,
                                                date("2026-11-23T10:00:00Z"), date("2026-11-23T12:00:00Z"),
                                                CREATED_BY));

                assertEquals("the room is already booked from 2026-11-23 12:00 to 2026-11-23 14:00 Madagascar local time by SESSION.",
                                exception.getMessage());
        }

        @Test
        void rejectsUnknownSessionForInvigilatorUpdate() {
                assertThrows(IllegalArgumentException.class,
                                () -> service.withInvigilators(UUID.randomUUID(), List.of(11L)));
        }

        @Test
        void assignsSeatsAndListsThemLowestFirst() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withCandidates(created.id(), List.of(21L, 22L));

                service.assignSeat(created.id(), 22L, 2);
                service.assignSeat(created.id(), 21L, 1);

                List<SeatAssignment> list = service.seatingList(created.id());
                assertEquals(List.of(new SeatAssignment(created.id(), 21L, 1),
                                new SeatAssignment(created.id(), 22L, 2)), list);
        }

        @Test
        void rejectsDuplicateSeatInOneSession() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withCandidates(created.id(), List.of(21L, 22L));
                service.assignSeat(created.id(), 21L, 1);

                ExamSessionConflictException exception = assertThrows(ExamSessionConflictException.class,
                                () -> service.assignSeat(created.id(), 22L, 1));

                assertEquals("seat 1 is already assigned in this room", exception.getMessage());
                assertEquals(1, service.seatingList(created.id()).size());
        }

        @Test
        void reassigningACandidateMovesTheirSeat() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withCandidates(created.id(), List.of(21L));
                service.assignSeat(created.id(), 21L, 1);

                service.assignSeat(created.id(), 21L, 5);

                assertEquals(List.of(new SeatAssignment(created.id(), 21L, 5)),
                                service.seatingList(created.id()));
        }

        @Test
        void rejectsSeatForNonCandidate() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);

                assertThrows(IllegalArgumentException.class,
                                () -> service.assignSeat(created.id(), 21L, 1));
        }

        @Test
        void rejectsNonPositiveSeatNumber() {
                ExamSession created = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                service.withCandidates(created.id(), List.of(21L));

                assertThrows(IllegalArgumentException.class,
                                () -> service.assignSeat(created.id(), 21L, 0));
        }

        @Test
        void rejectsSeatingListForUnknownSession() {
                assertThrows(IllegalArgumentException.class,
                                () -> service.seatingList(UUID.randomUUID()));
        }

        @Test
        void findByDayReturnsOnlyThatDaysSessions() {
                service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                ExamSession late = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T23:30:00Z"), date("2026-11-24T00:30:00Z"), CREATED_BY);
                service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-24T09:00:00Z"), date("2026-11-24T11:00:00Z"), CREATED_BY);

                List<ExamSession> day = service.findByDay(LocalDate.parse("2026-11-23"));

                assertEquals(2, day.size());
                assertEquals(date("2026-11-23T09:00:00Z"), day.get(0).startsAt());
                assertTrue(day.stream().anyMatch(session -> session.id().equals(late.id())));
        }

        @Test
        void listsNewestFirst() {
                service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"), CREATED_BY);
                ExamSession later = service.create(UUID.randomUUID(), UUID.randomUUID(),
                                date("2026-11-24T09:00:00Z"), date("2026-11-24T11:00:00Z"), CREATED_BY);

                List<ExamSession> sessions = service.findAll();

                assertEquals(2, sessions.size());
                assertEquals(later, sessions.get(0));
        }

        @Test
        void returnsEmptyForUnknownId() {
                assertTrue(service.findById(UUID.randomUUID()).isEmpty());
        }

        private static OffsetDateTime date(String text) {
                return OffsetDateTime.parse(text);
        }


        @Test
        void twoExamSessionsShareRoomWithinCombinedCapacity() {
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 4);
                ExamSession first = service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(21L, 22L), List.of(11L), CREATED_BY, null);
                ExamSession second = service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T10:00:00Z"), date("2026-11-23T12:00:00Z"),
                                List.of(31L, 32L), List.of(12L), CREATED_BY, null);

                assertEquals(2, service.sharedRoomSessions(first.id()).size());
                assertEquals(second.id(), service.sharedRoomSessions(first.id()).get(1).id());
        }

        @Test
        void sharedRoomRejectsCombinedCapacityOverflow() {
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 3);
                service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(21L, 22L), List.of(), CREATED_BY, null);

                assertThrows(IllegalArgumentException.class,
                                () -> service.createWithCandidates(UUID.randomUUID(), roomId,
                                                date("2026-11-23T10:00:00Z"),
                                                date("2026-11-23T12:00:00Z"),
                                                List.of(31L, 32L), List.of(), CREATED_BY, null));
                assertEquals(1, service.findAll().size());
        }

        @Test
        void sharedRoomRejectsDuplicateSeatAcrossSessionsAndSwapWorks() {
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 4);
                ExamSession first = service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(21L), List.of(), CREATED_BY, null);
                ExamSession second = service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(31L), List.of(), CREATED_BY, null);
                service.assignSeat(first.id(), 21L, 1);
                service.assignSeat(second.id(), 31L, 2);

                assertThrows(ExamSessionConflictException.class,
                                () -> service.assignSeat(second.id(), 31L, 1));
                service.swapSeats(first.id(), 21L, second.id(), 31L);
                assertEquals(2, service.seatingList(first.id()).get(0).seatNumber());
                assertEquals(1, service.seatingList(second.id()).get(0).seatNumber());
        }

        @Test
        void createWithCandidatesRetryDoesNotDuplicate() {
                UUID roomId = UUID.randomUUID();
                roomService.room(roomId, "A101", 4);
                UUID requestId = UUID.randomUUID();
                ExamSession first = service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(21L), List.of(11L), CREATED_BY, requestId);
                ExamSession retry = service.createWithCandidates(UUID.randomUUID(), roomId,
                                date("2026-11-23T09:00:00Z"), date("2026-11-23T11:00:00Z"),
                                List.of(21L), List.of(11L), CREATED_BY, requestId);

                assertEquals(first.id(), retry.id());
                assertEquals(1, service.findAll().size());
        }

        private static class FakeExamSessionRepository implements ExamSessionRepository {
                private final Map<UUID, ExamSession> sessions = new LinkedHashMap<>();

                @Override
                public ExamSession save(ExamSession session) {
                        sessions.put(session.id(), session);
                        return session;
                }

                @Override
                public Optional<ExamSession> findById(UUID id) {
                        return Optional.ofNullable(sessions.get(id));
                }

                @Override
                public Optional<ExamSession> findByClientRequestId(UUID clientRequestId) {
                        return sessions.values().stream()
                                .filter(session -> clientRequestId != null
                                        && clientRequestId.equals(session.clientRequestId()))
                                .findFirst();
                }

                @Override
                public List<ExamSession> findAll() {
                        return sessions.values().stream()
                                        .sorted(Comparator.comparing(ExamSession::startsAt).reversed())
                                        .toList();
                }

                @Override
                public List<ExamSession> findByDay(LocalDate day) {
                        return sessions.values().stream()
                                        .filter(session -> session.startsAt().toLocalDate().equals(day))
                                        .sorted(Comparator.comparing(ExamSession::startsAt))
                                        .toList();
                }
        }

        private static class FakeRoomService implements RoomService {
                private final Map<UUID, Room> rooms = new LinkedHashMap<>();

                void room(UUID id, String code, int capacity) {
                        rooms.put(id, new Room(id, code, "Salle " + code, capacity));
                }

                @Override
                public Room create(String code, String name, int capacity) {
                        throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                public Room update(UUID id, String name, int capacity) {
                        throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                public Room deactivate(UUID id) {
                        throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                public Room activate(UUID id) {
                        throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                public Optional<Room> findById(UUID id) {
                        return Optional.ofNullable(rooms.get(id));
                }

                @Override
                public Optional<Room> findByCode(String code) {
                        return rooms.values().stream().filter(room -> room.code().equals(code)).findFirst();
                }

                @Override
                public List<Room> findAll() {
                        return List.copyOf(rooms.values());
                }
        }

        private static class FakePeopleService implements PeopleService {
                private final Set<Long> students = new HashSet<>();
                private final Set<Long> unknown = new HashSet<>();

                void asStudent(long id) {
                        students.add(id);
                }

                void asUnknown(long id) {
                        unknown.add(id);
                }

                @Override
                public StudentProfile createStudent(CreateStudentCommand command) {
                        throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                public TeacherProfile createTeacher(CreateTeacherCommand command) {
                        throw new UnsupportedOperationException("not used by this test");
                }

                @Override
                public Optional<Person> findById(long id) {
                        if (unknown.contains(id)) {
                                return Optional.empty();
                        }
                        return Optional.of(new Person(id, "person" + id + "@dess.mg", "Last", "First", true));
                }

                @Override
                public Optional<Person> findByEmail(String email) {
                        return Optional.empty();
                }

                @Override
                public List<StudentProfile> listStudents() {
                        return List.of();
                }

                @Override
                public boolean studentExists(long id) {
                        return students.contains(id);
                }

                @Override
                public boolean teacherExists(long id) {
                        return !unknown.contains(id) && !students.contains(id);
                }
        }

        private static class FakeBookingService implements BookingService {
                private final Map<UUID, Booking> bookings = new LinkedHashMap<>();
                private final Map<UUID, List<BookingSlot>> slots = new LinkedHashMap<>();

                @Override
                public Booking create(String ownerType, UUID ownerId, OffsetDateTime startsAt,
                                OffsetDateTime endsAt, List<ResourceRequest> resources) {
                        Booking booking = Booking.create(ownerType, ownerId, startsAt, endsAt);
                        List<BookingSlot> created = new ArrayList<>();

                        for (ResourceRequest resource : resources) {
                                if (!isAvailable(resource.resourceType(), resource.resourceId(), startsAt, endsAt)) {
                                        throw new IllegalArgumentException("the "
                                                        + resource.resourceType().toLowerCase().replace('_', ' ')
                                                        + " " + resource.resourceId()
                                                        + " is already booked for this time range");
                                }
                                created.add(BookingSlot.create(booking.id(), ownerType,
                                                resource.resourceType(), resource.resourceId(),
                                                startsAt, endsAt, resource.requiredCapacity()));
                        }

                        bookings.put(booking.id(), booking);
                        slots.put(booking.id(), created);
                        return booking;
                }

                @Override
                public Booking createExamSession(com.dess.scheduling.application.BookingRequest request,
                                int candidateCount) {
                        Booking booking = Booking.create(request.ownerType(), request.ownerId(),
                                request.startsAt(), request.endsAt());
                        List<BookingSlot> created = new ArrayList<>();
                        for (ResourceRef resource : request.resources()) {
                                boolean room = "ROOM".equals(resource.typeName());
                                UUID requestedRoom = request.resources().stream()
                                                .filter(ref -> "ROOM".equals(ref.typeName()))
                                                .map(ResourceRef::id).findFirst().orElse(null);
                                boolean conflict = slots.entrySet().stream()
                                        .filter(entry -> bookings.get(entry.getKey()) != null
                                                && bookings.get(entry.getKey()).status()
                                                        == BookingStatus.ACTIVE)
                                        .flatMap(entry -> entry.getValue().stream()
                                                .map(slot -> Map.entry(entry.getKey(), slot)))
                                        .filter(entry -> entry.getValue().status()
                                                == BookingStatus.ACTIVE)
                                        .filter(entry -> entry.getValue().resourceType()
                                                .equals(resource.typeName()))
                                        .filter(entry -> entry.getValue().resourceId()
                                                .equals(resource.id()))
                                        .filter(entry -> entry.getValue().startsAt()
                                                .isBefore(request.endsAt())
                                                && entry.getValue().endsAt()
                                                        .isAfter(request.startsAt()))
                                        .anyMatch(entry -> {
                                                BookingSlot slot = entry.getValue();
                                                if (room) {
                                                        return !BookingService.EXAM_SESSION_OWNER
                                                                .equals(slot.ownerType());
                                                }
                                                if (!"PERSON".equals(resource.typeName())) {
                                                        return true;
                                                }
                                                UUID existingRoom = slots.getOrDefault(
                                                                entry.getKey(), List.of()).stream()
                                                        .filter(other -> other.status()
                                                                == BookingStatus.ACTIVE
                                                                && "ROOM".equals(
                                                                        other.resourceType()))
                                                        .map(BookingSlot::resourceId)
                                                        .findFirst().orElse(null);
                                                return !(BookingService.EXAM_SESSION_OWNER
                                                                .equals(slot.ownerType())
                                                        && requestedRoom != null
                                                        && requestedRoom.equals(existingRoom));
                                        });
                                if (conflict) {
                                        throw new IllegalArgumentException("resource already booked");
                                }
                                created.add(BookingSlot.create(booking.id(), request.ownerType(),
                                        resource.typeName(), resource.id(), request.startsAt(),
                                        request.endsAt(), room ? candidateCount : 0));
                        }
                        bookings.put(booking.id(), booking);
                        slots.put(booking.id(), created);
                        return booking;
                }

                @Override
                public void updateExamRoomCapacity(UUID examSessionId, UUID roomId,
                                OffsetDateTime startsAt, OffsetDateTime endsAt, int candidateCount) {
                        findByOwner(BookingService.EXAM_SESSION_OWNER, examSessionId).stream()
                                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                                .forEach(booking -> slots.put(booking.id(),
                                        slots.getOrDefault(booking.id(), List.of()).stream()
                                                .map(slot -> "ROOM".equals(slot.resourceType())
                                                        && slot.resourceId().equals(roomId)
                                                                ? slot.withRequiredCapacity(candidateCount)
                                                                : slot)
                                                .toList()));
                }

                @Override
                public int examRoomUsedCapacity(UUID roomId, OffsetDateTime startsAt,
                                OffsetDateTime endsAt, UUID excludingExamSessionId) {
                        return bookings.values().stream()
                                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                                .filter(booking -> excludingExamSessionId == null
                                        || !excludingExamSessionId.equals(booking.ownerId()))
                                .flatMap(booking -> slots.getOrDefault(booking.id(), List.of()).stream())
                                .filter(slot -> slot.status() == BookingStatus.ACTIVE)
                                .filter(slot -> "ROOM".equals(slot.resourceType()))
                                .filter(slot -> slot.resourceId().equals(roomId))
                                .filter(slot -> slot.startsAt().isBefore(endsAt)
                                        && slot.endsAt().isAfter(startsAt))
                                .mapToInt(BookingSlot::requiredCapacity).sum();
                }

                @Override
                public boolean isExamRoomAvailable(UUID roomId, OffsetDateTime startsAt,
                                OffsetDateTime endsAt, int candidateCount, UUID excludingExamSessionId) {
                        return slots.values().stream().flatMap(List::stream)
                                .filter(slot -> slot.status() == BookingStatus.ACTIVE)
                                .filter(slot -> "ROOM".equals(slot.resourceType()))
                                .filter(slot -> slot.resourceId().equals(roomId))
                                .filter(slot -> slot.startsAt().isBefore(endsAt)
                                        && slot.endsAt().isAfter(startsAt))
                                .noneMatch(slot -> !BookingService.EXAM_SESSION_OWNER
                                        .equals(slot.ownerType()));
                }

                @Override
                public Booking cancel(UUID bookingId) {
                        return cancel(bookingId, null);
                }

                @Override
                public Booking cancel(UUID bookingId, String cancelledBy) {
                        Booking booking = bookings.get(bookingId);
                        if (booking == null) {
                                throw new IllegalArgumentException("booking not found: " + bookingId);
                        }
                        Booking cancelled = booking.cancel(cancelledBy);
                        bookings.put(bookingId, cancelled);
                        slots.put(bookingId, slots.getOrDefault(bookingId, List.of()).stream()
                                        .map(BookingSlot::cancel).toList());
                        return cancelled;
                }

                @Override
                public Optional<Booking> findById(UUID id) {
                        return Optional.ofNullable(bookings.get(id));
                }

                @Override
                public List<Booking> findAll() {
                        return List.copyOf(bookings.values());
                }

                @Override
                public List<Booking> findByOwner(String ownerType, UUID ownerId) {
                        return bookings.values().stream()
                                        .filter(b -> b.ownerType().equals(ownerType) && b.ownerId().equals(ownerId))
                                        .toList();
                }

                @Override
                public List<BookingSlot> findSlotsByBookingId(UUID bookingId) {
                        return slots.getOrDefault(bookingId, List.of());
                }

                @Override
                public boolean isAvailable(String resourceType, UUID resourceId,
                                OffsetDateTime startsAt, OffsetDateTime endsAt) {
                        return slots.values().stream().flatMap(List::stream)
                                        .filter(s -> s.status() == BookingStatus.ACTIVE)
                                        .filter(s -> s.resourceType().equals(resourceType))
                                        .filter(s -> s.resourceId().equals(resourceId))
                                        .noneMatch(s -> s.startsAt().isBefore(endsAt) && s.endsAt().isAfter(startsAt));
                }

                @Override
                public RoomAvailability findRoomAvailability(UUID roomId, LocalDate day) {
                        throw new UnsupportedOperationException("not used by the exam session tests");
                }
        }

        private static class FakeSeatAssignmentRepository implements SeatAssignmentRepository {
                private final Map<UUID, Map<Long, SeatAssignment>> seats = new LinkedHashMap<>();

                @Override
                public SeatAssignment save(SeatAssignment assignment) {
                        seats.computeIfAbsent(assignment.sessionId(), id -> new LinkedHashMap<>())
                                        .put(assignment.personId(), assignment);
                        return assignment;
                }

                @Override
                public void delete(UUID sessionId, long personId) {
                        seats.getOrDefault(sessionId, Map.of()).remove(personId);
                }

                @Override
                public List<SeatAssignment> findBySessionId(UUID sessionId) {
                        return seats.getOrDefault(sessionId, Map.of()).values().stream()
                                        .sorted(Comparator.comparingInt(SeatAssignment::seatNumber))
                                        .toList();
                }
        }
}
