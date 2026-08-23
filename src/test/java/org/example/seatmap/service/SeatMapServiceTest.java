package org.example.seatmap.service;

import org.example.seatmap.dto.BookingDto;
import org.example.seatmap.exception.FlightAlreadyExistsException;
import org.example.seatmap.exception.FlightFullException;
import org.example.seatmap.exception.FlightNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Black-box tests written from the ICF SeatMap task spec (Levels 1-2: Initial Design & Basic Functions,
 * Data Structures & Data Processing), without reading SeatMapService's method bodies.
 *
 * <p>addFlight, bookSeat, cancelSeat, getManifest, and getAvailability all exist now, with three
 * dedicated exception types: FlightAlreadyExistsException, FlightNotFoundException, and
 * FlightFullException. The one spec case with no dedicated type is cancelSeat's "passenger has no
 * booking on that flight" — that is asserted against the generic RuntimeException the spec describes,
 * not a specific type.
 *
 * <p>Organized by domain (which method is under test) first, then Unit/Integration, then
 * Happy path/Edge cases/Negative cases, using {@code @Nested} so the grouping shows up in the test
 * run output, not just the source.
 */
class SeatMapServiceTest {

    private SeatMapService seatMapService;

    @BeforeEach
    void setUp() {
        seatMapService = new SeatMapService();
    }

    // ===== AddFlight =====

    @Nested
    @DisplayName("AddFlight")
    class AddFlight {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void addFlightWithSingleSeatAllowsExactlyOneBooking() {
                seatMapService.addFlight("BA212", 1);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
            }

            // ----- Edge cases -----

            @Test
            void addFlightWithZeroSeatsLeavesNoSeatsToBook() {
                seatMapService.addFlight("BA212", 0);

                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "amara"));
            }

            @Test
            void addFlightTreatsFlightIdsCaseSensitively() {
                seatMapService.addFlight("BA212", 1);

                assertDoesNotThrow(() -> seatMapService.addFlight("ba212", 1));
                assertEquals(1, seatMapService.bookSeat("ba212", "amara"));
            }

            @Test
            void twoDifferentFlightsBookIndependently() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.addFlight("KQ100", 1);

                seatMapService.bookSeat("BA212", "amara");

                assertEquals(1, seatMapService.bookSeat("KQ100", "kwesi"));
            }

            // ----- Negative cases -----

            @Test
            void addFlightWithDuplicateIdThrowsFlightAlreadyExistsException() {
                seatMapService.addFlight("BA212", 2);

                assertThrows(FlightAlreadyExistsException.class, () -> seatMapService.addFlight("BA212", 5));
            }

            @Test
            void addFlightDuplicateIdThrowsEvenAfterASeatHasBeenBooked() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");

                assertThrows(FlightAlreadyExistsException.class, () -> seatMapService.addFlight("BA212", 5));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Edge cases -----

            @Test
            void bookSeatKeepsWorkingOnExistingFlightAfterAFailedDuplicateAddFlight() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");

                assertThrows(FlightAlreadyExistsException.class, () -> seatMapService.addFlight("BA212", 5));

                assertEquals(2, seatMapService.bookSeat("BA212", "kwesi"));
            }
        }
    }

    // ===== BookSeat =====

    @Nested
    @DisplayName("BookSeat")
    class BookSeat {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void bookSeatAssignsLowestNumberedAvailableSeat() {
                seatMapService.addFlight("BA212", 2);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertEquals(2, seatMapService.bookSeat("BA212", "kwesi"));
            }

            @Test
            void bookSeatAssignsSeatsInAscendingOrderForFiveSequentialBookings() {
                seatMapService.addFlight("BA212", 5);
                String[] passengerIds = {"p1", "p2", "p3", "p4", "p5"};

                for (int index = 0; index < passengerIds.length; index++) {
                    assertEquals(index + 1, seatMapService.bookSeat("BA212", passengerIds[index]));
                }
            }

            @Test
            void bookSeatNeverAssignsTheSameSeatToTwoPassengers() {
                int totalSeats = 6;
                seatMapService.addFlight("BA212", totalSeats);
                Set<Integer> assignedSeats = new HashSet<>();

                for (int index = 0; index < totalSeats; index++) {
                    assignedSeats.add(seatMapService.bookSeat("BA212", "passenger" + index));
                }

                assertEquals(totalSeats, assignedSeats.size());
            }

            @Test
            void bookSeatAssignsSequentialSeatsAcrossALargeCapacityFlight() {
                int totalSeats = 50;
                seatMapService.addFlight("BA212", totalSeats);

                for (int seatNumber = 1; seatNumber <= totalSeats; seatNumber++) {
                    assertEquals(seatNumber, seatMapService.bookSeat("BA212", "passenger" + seatNumber));
                }
            }

            @Test
            void bookSeatSequenceMatchesTheDocumentedWorkedExample() {
                seatMapService.addFlight("BA212", 2);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertEquals(2, seatMapService.bookSeat("BA212", "kwesi"));
                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "nia"));
            }

            // ----- Edge cases -----

            @Test
            void bookSeatFillsCapacityExactlyBeforeThrowing() {
                int totalSeats = 3;
                seatMapService.addFlight("BA212", totalSeats);

                for (int index = 0; index < totalSeats; index++) {
                    String passengerId = "passenger" + index;
                    assertDoesNotThrow(() -> seatMapService.bookSeat("BA212", passengerId));
                }

                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "oneTooMany"));
            }

            @Test
            void bookSeatAcceptsPassengerIdWithSpecialCharacters() {
                seatMapService.addFlight("BA212", 1);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara-nia_2 O'Brien"));
            }

            @Test
            void bookSeatTreatsPassengerIdsCaseSensitively() {
                seatMapService.addFlight("BA212", 2);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertEquals(2, seatMapService.bookSeat("BA212", "Amara"));
            }

            @Test
            void bookSeatAllowsSamePassengerIdOnTwoDifferentFlights() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.addFlight("KQ100", 1);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertEquals(1, seatMapService.bookSeat("KQ100", "amara"));
            }

            // ----- Negative cases -----

            @Test
            void bookSeatThrowsWhenFlightIsFull() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "nia"));
            }

            @Test
            void bookSeatOnUnknownFlightThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.bookSeat("ZZ999", "amara"));
            }

            @Test
            void bookSeatOnEmptyStringFlightIdThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.bookSeat("", "amara"));
            }

            @Test
            void bookSeatOnFlightIdThatDiffersOnlyByCaseThrowsFlightNotFoundException() {
                seatMapService.addFlight("BA212", 2);

                assertThrows(FlightNotFoundException.class, () -> seatMapService.bookSeat("ba212", "amara"));
            }

            @Test
            void bookSeatThrowsRepeatedlyWhenCalledMultipleTimesOnAFullFlight() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");

                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "kwesi"));
                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "nia"));
            }

            @Test
            void bookSeatOnCapacityOneFlightThrowsOnTheSecondAttempt() {
                seatMapService.addFlight("BA212", 1);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "kwesi"));
            }

            @Test
            void bookSeatOnUnknownFlightThrowsRegardlessOfPassengerId() {
                for (String passengerId : List.of("amara", "kwesi", "nia")) {
                    assertThrows(FlightNotFoundException.class, () -> seatMapService.bookSeat("ZZ999", passengerId));
                }
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Edge cases -----

            @Test
            void addFlightAndBookSeatWorkTogetherAcrossManyFlightsWithoutCrossContamination() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.addFlight("KQ100", 1);
                seatMapService.addFlight("ET302", 3);

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertEquals(1, seatMapService.bookSeat("KQ100", "kwesi"));
                assertEquals(1, seatMapService.bookSeat("ET302", "nia"));
                assertEquals(2, seatMapService.bookSeat("BA212", "zola"));
                assertEquals(2, seatMapService.bookSeat("ET302", "moses"));
                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("KQ100", "oneTooMany"));
            }
        }
    }

    // ===== CancelSeat =====

    @Nested
    @DisplayName("CancelSeat")
    class CancelSeat {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Edge cases -----

            @Test
            void cancelSeatOnOneFlightDoesNotAffectTheSamePassengersBookingOnAnotherFlight() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.addFlight("KQ100", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("KQ100", "amara");

                seatMapService.cancelSeat("BA212", "amara");

                assertDoesNotThrow(() -> seatMapService.cancelSeat("KQ100", "amara"));
            }

            // ----- Negative cases -----

            @Test
            void cancelSeatOnUnknownFlightThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.cancelSeat("ZZ999", "amara"));
            }

            @Test
            void cancelSeatForPassengerWithNoBookingOnAnEmptyFlightThrows() {
                seatMapService.addFlight("BA212", 2);

                assertThrows(RuntimeException.class, () -> seatMapService.cancelSeat("BA212", "amara"));
            }

            @Test
            void cancelSeatForPassengerBookedOnADifferentFlightThrows() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.addFlight("KQ100", 2);
                seatMapService.bookSeat("KQ100", "amara");

                assertThrows(RuntimeException.class, () -> seatMapService.cancelSeat("BA212", "amara"));
            }

            @Test
            void cancelSeatCalledTwiceForTheSamePassengerThrowsOnTheSecondCall() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");

                seatMapService.cancelSeat("BA212", "amara");

                assertThrows(RuntimeException.class, () -> seatMapService.cancelSeat("BA212", "amara"));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Happy path -----

            @Test
            void cancelSeatFreesTheSeatSoADifferentPassengerCanBookIt() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(1, seatMapService.bookSeat("BA212", "kwesi"));
            }

            @Test
            void cancelSeatOnAFullFlightAllowsANewBookingAfterwards() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "nia"));

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(1, seatMapService.bookSeat("BA212", "nia"));
            }

            @Test
            void cancelSeatThenBookSeatReproducesTheDocumentedWorkedExample() {
                seatMapService.addFlight("BA212", 2);
                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
                assertEquals(2, seatMapService.bookSeat("BA212", "kwesi"));

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(1, seatMapService.bookSeat("BA212", "nia"));
            }

            // ----- Edge cases -----

            @Test
            void cancelSeatFreesExactlyTheSeatNumberThePassengerHeld() {
                seatMapService.addFlight("BA212", 3);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeat("BA212", "nia");

                seatMapService.cancelSeat("BA212", "kwesi");

                assertEquals(2, seatMapService.bookSeat("BA212", "zola"));
            }

            @Test
            void cancelSeatAllowsTheSamePassengerToBookAgainLater() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(1, seatMapService.bookSeat("BA212", "amara"));
            }
        }
    }

    // ===== GetManifest =====

    @Nested
    @DisplayName("GetManifest")
    class GetManifest {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void getManifestReturnsEmptyListForAFlightWithNoBookings() {
                seatMapService.addFlight("BA212", 2);

                assertEquals(List.of(), seatMapService.getManifest("BA212"));
            }

            @Test
            void getManifestReturnsAllBookingsOrderedBySeatNumberAscending() {
                seatMapService.addFlight("BA212", 3);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeat("BA212", "nia");

                assertEquals(
                        List.of(new BookingDto(1, "amara"), new BookingDto(2, "kwesi"), new BookingDto(3, "nia")),
                        seatMapService.getManifest("BA212"));
            }

            // ----- Edge cases -----

            @Test
            void getManifestOnAFlightWithASingleSeatBooked() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");

                assertEquals(List.of(new BookingDto(1, "amara")), seatMapService.getManifest("BA212"));
            }

            @Test
            void getManifestReflectsAFullyBookedFlight() {
                int totalSeats = 4;
                seatMapService.addFlight("BA212", totalSeats);
                for (int index = 0; index < totalSeats; index++) {
                    seatMapService.bookSeat("BA212", "passenger" + index);
                }

                assertEquals(totalSeats, seatMapService.getManifest("BA212").size());
            }

            @Test
            void getManifestIsIndependentAcrossDifferentFlights() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.addFlight("KQ100", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("KQ100", "kwesi");

                assertEquals(List.of(new BookingDto(1, "amara")), seatMapService.getManifest("BA212"));
                assertEquals(List.of(new BookingDto(1, "kwesi")), seatMapService.getManifest("KQ100"));
            }

            // ----- Negative cases -----

            @Test
            void getManifestOnUnknownFlightThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.getManifest("ZZ999"));
            }

            @Test
            void getManifestOnEmptyStringFlightIdThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.getManifest(""));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Happy path -----

            @Test
            void getManifestAfterBookThenCancelMatchesTheDocumentedWorkedExample() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(List.of(new BookingDto(2, "kwesi")), seatMapService.getManifest("BA212"));
            }

            @Test
            void getManifestReflectsARebookedSeatAfterCancellation() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                seatMapService.cancelSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "nia");

                assertEquals(
                        List.of(new BookingDto(1, "nia"), new BookingDto(2, "kwesi")),
                        seatMapService.getManifest("BA212"));
            }

            // ----- Edge cases -----

            @Test
            void getManifestStaysOrderedWhenAMiddleSeatIsCancelledAndRebooked() {
                seatMapService.addFlight("BA212", 3);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeat("BA212", "nia");

                seatMapService.cancelSeat("BA212", "kwesi");
                seatMapService.bookSeat("BA212", "zola");

                assertEquals(
                        List.of(new BookingDto(1, "amara"), new BookingDto(2, "zola"), new BookingDto(3, "nia")),
                        seatMapService.getManifest("BA212"));
            }

            @Test
            void getManifestReturnsEmptyListAfterAllPassengersCancel() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                seatMapService.cancelSeat("BA212", "amara");
                seatMapService.cancelSeat("BA212", "kwesi");

                assertEquals(List.of(), seatMapService.getManifest("BA212"));
            }

            @Test
            void getManifestNoLongerIncludesACancelledPassengerWithoutAffectingOthers() {
                seatMapService.addFlight("BA212", 3);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeat("BA212", "nia");

                seatMapService.cancelSeat("BA212", "kwesi");

                List<BookingDto> manifest = seatMapService.getManifest("BA212");
                assertEquals(2, manifest.size());
                assertTrue(manifest.contains(new BookingDto(1, "amara")));
                assertTrue(manifest.contains(new BookingDto(3, "nia")));
            }
        }
    }

    // ===== GetAvailability =====

    @Nested
    @DisplayName("GetAvailability")
    class GetAvailability {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void getAvailabilityReturnsTotalSeatsForAFlightWithNoBookings() {
                seatMapService.addFlight("BA212", 3);

                assertEquals(3L, seatMapService.getAvailability("BA212"));
            }

            @Test
            void getAvailabilityDecreasesByOneAfterEachBooking() {
                seatMapService.addFlight("BA212", 3);

                seatMapService.bookSeat("BA212", "amara");
                assertEquals(2L, seatMapService.getAvailability("BA212"));

                seatMapService.bookSeat("BA212", "kwesi");
                assertEquals(1L, seatMapService.getAvailability("BA212"));
            }

            // ----- Edge cases -----

            @Test
            void getAvailabilityIsZeroWhenFlightIsFullyBooked() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                assertEquals(0L, seatMapService.getAvailability("BA212"));
            }

            @Test
            void getAvailabilityForAZeroSeatFlightIsZero() {
                seatMapService.addFlight("BA212", 0);

                assertEquals(0L, seatMapService.getAvailability("BA212"));
            }

            @Test
            void getAvailabilityIsIndependentAcrossDifferentFlights() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.addFlight("KQ100", 5);
                seatMapService.bookSeat("BA212", "amara");

                assertEquals(1L, seatMapService.getAvailability("BA212"));
                assertEquals(5L, seatMapService.getAvailability("KQ100"));
            }

            // ----- Negative cases -----

            @Test
            void getAvailabilityOnUnknownFlightThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.getAvailability("ZZ999"));
            }

            @Test
            void getAvailabilityOnEmptyStringFlightIdThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.getAvailability(""));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Happy path -----

            @Test
            void getAvailabilityMatchesTheDocumentedWorkedExample() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                assertEquals(0L, seatMapService.getAvailability("BA212"));

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(1L, seatMapService.getAvailability("BA212"));
            }

            @Test
            void getAvailabilityIncreasesAfterCancelAndDecreasesAgainAfterRebooking() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                seatMapService.cancelSeat("BA212", "amara");
                assertEquals(1L, seatMapService.getAvailability("BA212"));

                seatMapService.bookSeat("BA212", "nia");
                assertEquals(0L, seatMapService.getAvailability("BA212"));
            }

            // ----- Edge cases -----

            @Test
            void getAvailabilityStaysConsistentAcrossMultipleBookAndCancelCycles() {
                seatMapService.addFlight("BA212", 2);

                for (int cycle = 0; cycle < 3; cycle++) {
                    String passengerId = "passenger" + cycle;
                    seatMapService.bookSeat("BA212", passengerId);
                    assertEquals(1L, seatMapService.getAvailability("BA212"));

                    seatMapService.cancelSeat("BA212", passengerId);
                    assertEquals(2L, seatMapService.getAvailability("BA212"));
                }
            }
        }
    }

    // ===== BookSeatAt =====
    //
    // Level 3 spec also describes CANCEL_SEAT_AT and GET_WAITLIST_POSITION, but neither is
    // implemented on SeatMapService yet (no public method exists for either), so only
    // BOOK_SEAT_AT is covered here.

    @Nested
    @DisplayName("BookSeatAt")
    class BookSeatAt {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void bookSeatAtBooksDirectlySameAsBookSeatWhenASeatIsAvailable() {
                seatMapService.addFlight("BA212", 2);

                assertEquals("1", seatMapService.bookSeatAt(100, "BA212", "amara"));
            }

            @Test
            void bookSeatAtReturnsWaitlistedWhenFlightIsFullMatchingTheDocumentedWorkedExample() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                assertEquals("waitlisted", seatMapService.bookSeatAt(100, "BA212", "nia"));
            }

            // ----- Edge cases -----

            @Test
            void bookSeatAtWaitlistsImmediatelyOnZeroCapacityFlight() {
                seatMapService.addFlight("BA212", 0);

                assertEquals("waitlisted", seatMapService.bookSeatAt(100, "BA212", "amara"));
            }

            @Test
            void bookSeatAtNeverThrowsRegardlessOfHowManyPassengersAreWaitlisted() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");

                assertEquals("waitlisted", seatMapService.bookSeatAt(100, "BA212", "kwesi"));
                assertEquals("waitlisted", seatMapService.bookSeatAt(101, "BA212", "nia"));
                assertEquals("waitlisted", seatMapService.bookSeatAt(102, "BA212", "zola"));
            }

            @Test
            void bookSeatAtDoesNotAppearInManifestOrChangeAvailabilityWhileWaitlisted() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");

                seatMapService.bookSeatAt(100, "BA212", "kwesi");

                assertEquals(List.of(new BookingDto(1, "amara")), seatMapService.getManifest("BA212"));
                assertEquals(0L, seatMapService.getAvailability("BA212"));
            }

            // ----- Negative cases -----

            @Test
            void bookSeatAtOnUnknownFlightThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.bookSeatAt(100, "ZZ999", "amara"));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Edge cases -----

            @Test
            void plainBookSeatStillThrowsFlightFullExceptionEvenAfterBookSeatAtHasWaitlistedSomeone() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeatAt(100, "BA212", "kwesi");

                assertThrows(FlightFullException.class, () -> seatMapService.bookSeat("BA212", "nia"));
            }
        }
    }

    // ===== CancelSeatAt =====
    //
    // GET_WAITLIST_POSITION still isn't implemented, so waitlist ordering here is verified
    // indirectly, through cancelSeatAt's own return value and getManifest/getAvailability.

    @Nested
    @DisplayName("CancelSeatAt")
    class CancelSeatAt {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void cancelSeatAtFreesSeatAndReturnsOkAssignedToNullWhenWaitlistIsEmpty() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");

                assertEquals("ok - seat assigned to null", seatMapService.cancelSeatAt(100, "BA212", "amara"));
                assertEquals(2L, seatMapService.getAvailability("BA212"));
            }

            @Test
            void cancelSeatAtAssignsFreedSeatToEarliestWaitlistedPassengerMatchingTheDocumentedWorkedExample() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeatAt(100, "BA212", "nia");

                assertEquals("ok - seat assigned to nia", seatMapService.cancelSeatAt(110, "BA212", "kwesi"));
                assertEquals(
                        List.of(new BookingDto(1, "amara"), new BookingDto(2, "nia")),
                        seatMapService.getManifest("BA212"));
            }

            // ----- Edge cases -----

            @Test
            void cancelSeatAtPromotesTheEarliestOfMultipleWaitlistedPassengers() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeatAt(100, "BA212", "kwesi");
                seatMapService.bookSeatAt(101, "BA212", "nia");

                assertEquals("ok - seat assigned to kwesi", seatMapService.cancelSeatAt(102, "BA212", "amara"));
                assertEquals(List.of(new BookingDto(1, "kwesi")), seatMapService.getManifest("BA212"));
            }

            @Test
            void cancelSeatAtAssignsThePromotedPassengerToTheExactSeatNumberFreed() {
                seatMapService.addFlight("BA212", 3);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeat("BA212", "nia");
                seatMapService.bookSeatAt(100, "BA212", "zola");

                assertEquals("ok - seat assigned to zola", seatMapService.cancelSeatAt(110, "BA212", "kwesi"));
                assertEquals(
                        List.of(new BookingDto(1, "amara"), new BookingDto(2, "zola"), new BookingDto(3, "nia")),
                        seatMapService.getManifest("BA212"));
            }

            // ----- Negative cases -----

            @Test
            void cancelSeatAtOnUnknownFlightThrowsFlightNotFoundException() {
                assertThrows(FlightNotFoundException.class, () -> seatMapService.cancelSeatAt(100, "ZZ999", "amara"));
            }

            @Test
            void cancelSeatAtForPassengerWithNoBookingThrows() {
                seatMapService.addFlight("BA212", 2);

                assertThrows(RuntimeException.class, () -> seatMapService.cancelSeatAt(100, "BA212", "amara"));
            }

            @Test
            void cancelSeatAtCalledTwiceForTheSamePassengerThrowsOnTheSecondCall() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.cancelSeatAt(100, "BA212", "amara");

                assertThrows(RuntimeException.class, () -> seatMapService.cancelSeatAt(101, "BA212", "amara"));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Edge cases -----

            @Test
            void plainCancelSeatDoesNotPromoteFromWaitlistEvenThoughCancelSeatAtWould() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeatAt(100, "BA212", "kwesi");

                seatMapService.cancelSeat("BA212", "amara");

                assertEquals(List.of(), seatMapService.getManifest("BA212"));
                assertEquals(1L, seatMapService.getAvailability("BA212"));
                assertEquals(1, seatMapService.bookSeat("BA212", "nia"));
            }

            @Test
            void flightFillsUpAgainAndWaitlistsANewPassengerAfterCancelSeatAtPromotesSomeone() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeatAt(100, "BA212", "kwesi");
                seatMapService.cancelSeatAt(110, "BA212", "amara");

                assertEquals("waitlisted", seatMapService.bookSeatAt(120, "BA212", "nia"));
            }
        }
    }

    // ===== GetWaitlistPosition =====

    @Nested
    @DisplayName("GetWaitlistPosition")
    class GetWaitlistPosition {

        @Nested
        @DisplayName("Unit")
        class Unit {

            // ----- Happy path -----

            @Test
            void reflectsThirdWaitlistedPassengersPosition() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeatAt(100, "BA212", "kwesi");
                seatMapService.bookSeatAt(101, "BA212", "nia");
                seatMapService.bookSeatAt(102, "BA212", "zola");

                assertEquals(3, seatMapService.getWaitlistPosition("BA212", "zola"));
            }

            // ----- Edge cases -----

            @Test
            void returnsNullForPassengerNeverInvolvedWithFlight() {
                seatMapService.addFlight("BA212", 1);

                assertNull(seatMapService.getWaitlistPosition("BA212", "ghost"));
            }

            @Test
            void returnsNullForPassengerHoldingASeat() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");

                assertNull(seatMapService.getWaitlistPosition("BA212", "amara"));
            }

            @Test
            void onUnknownFlightDoesNotThrowAndReturnsNull() {
                assertNull(seatMapService.getWaitlistPosition("ZZ999", "amara"));
            }

            @Test
            void positionShiftsUpForRemainingWaitlistedPassengersAfterEarliestIsPromoted() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeatAt(100, "BA212", "kwesi");
                seatMapService.bookSeatAt(101, "BA212", "nia");
                assertEquals(1, seatMapService.getWaitlistPosition("BA212", "kwesi"));
                assertEquals(2, seatMapService.getWaitlistPosition("BA212", "nia"));

                seatMapService.cancelSeatAt(102, "BA212", "amara");

                assertNull(seatMapService.getWaitlistPosition("BA212", "kwesi"));
                assertEquals(1, seatMapService.getWaitlistPosition("BA212", "nia"));
            }
        }

        @Nested
        @DisplayName("Integration")
        class Integration {

            // ----- Happy path -----

            @Test
            void matchesTheDocumentedWorkedExampleAcrossBookSeatAtAndCancelSeatAt() {
                seatMapService.addFlight("BA212", 2);
                seatMapService.bookSeat("BA212", "amara");
                seatMapService.bookSeat("BA212", "kwesi");

                assertEquals("waitlisted", seatMapService.bookSeatAt(100, "BA212", "nia"));
                assertEquals(1, seatMapService.getWaitlistPosition("BA212", "nia"));

                seatMapService.cancelSeatAt(110, "BA212", "kwesi");

                assertNull(seatMapService.getWaitlistPosition("BA212", "nia"));
            }

            // ----- Edge cases -----

            @Test
            void positionsAreIndependentAcrossDifferentFlights() {
                seatMapService.addFlight("BA212", 1);
                seatMapService.addFlight("KQ100", 1);
                seatMapService.bookSeat("BA212", "kwesi");
                seatMapService.bookSeat("KQ100", "nia");

                assertEquals("waitlisted", seatMapService.bookSeatAt(100, "BA212", "amara"));
                assertEquals("waitlisted", seatMapService.bookSeatAt(101, "KQ100", "amara"));
                assertEquals(1, seatMapService.getWaitlistPosition("BA212", "amara"));
                assertEquals(1, seatMapService.getWaitlistPosition("KQ100", "amara"));

                seatMapService.cancelSeatAt(102, "BA212", "kwesi");

                assertNull(seatMapService.getWaitlistPosition("BA212", "amara"));
                assertEquals(1, seatMapService.getWaitlistPosition("KQ100", "amara"));
            }
        }
    }
}
