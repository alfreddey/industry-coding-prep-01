# SeatMap

Backend logic for a small airline's reservation engine. Flights have a fixed number of seats; passengers book and cancel seats, and once a flight is full, new requests join a **FIFO waitlist** instead of failing outright.

This project is a solution to the *SeatMap — Flight Reservation & Waitlist System* mock practice assessment (`ICF_Mock_SeatMap.pdf`), an original practice task modeled on the publicly documented structure of CodeSignal's Industry Coding Framework (ICF). It is not an official CodeSignal product.

## Progress

| Level | Focus | Status |
|---|---|---|
| 1 | Basic Functions — add flight, book seat, cancel seat | ✅ Done |
| 2 | Data Processing — manifest, availability | ✅ Done |
| 3 | Refactoring — timestamped operations, waitlist | ✅ Done (2 open bugs, see below) |
| 4 | Extending Design — add seats, booking history | ⬜ Not started |

## Operations implemented

All operations live on [`SeatMapService`](src/main/java/org/example/seatmap/service/SeatMapService.java).

| Method | Behavior |
|---|---|
| `addFlight(flightId, totalSeats)` | Creates a flight with seats numbered 1 through `totalSeats`. Throws if `flightId` already exists. |
| `bookSeat(flightId, passengerId)` | Assigns the lowest-numbered available seat. Throws if the flight doesn't exist or is full. |
| `cancelSeat(flightId, passengerId)` | Frees the seat held by `passengerId`. Throws if the flight doesn't exist or the passenger has no booking. |
| `getManifest(flightId)` | Returns all current bookings as `(seatNumber, passengerId)`, ordered by seat ascending. Throws if the flight doesn't exist. |
| `getAvailability(flightId)` | Returns the count of open seats. Throws if the flight doesn't exist. |
| `bookSeatAt(timestamp, flightId, passengerId)` | Books directly like `bookSeat` if a seat is open; otherwise waitlists `passengerId` and returns `"waitlisted"` instead of throwing. |
| `cancelSeatAt(timestamp, flightId, passengerId)` | Same contract as `cancelSeat`, and also promotes the earliest waitlisted passenger into the freed seat, if any are waiting. |
| `getWaitlistPosition(flightId, passengerId)` | Returns the passenger's 1-indexed waitlist position, or `null` if they aren't waitlisted. |

## Design notes

- **Old methods keep their old contract.** `bookSeat` still throws when a flight is full, and `cancelSeat` still just frees a seat without touching the waitlist — only the `*At` methods know about waitlisting. This is intentional per the spec ("do not change the signature or contract of a method once you've implemented it in an earlier level").
- **Waitlisting never throws.** `bookSeatAt` replaces `FlightFullException` with a `"waitlisted"` return value once a flight is full, including a flight created with zero seats.

## Running the tests

```bash
./mvnw test
```

Tests live in [`SeatMapServiceTest`](src/test/java/org/example/seatmap/service/SeatMapServiceTest.java), grouped by method under test (`AddFlight`, `BookSeat`, `CancelSeat`, `GetManifest`, `GetAvailability`, `BookSeatAt`, `CancelSeatAt`, `GetWaitlistPosition`), each split into Unit and Integration cases.

## Known issues

**Still open:**

- `cancelSeatAt` doesn't actually free the seat when the waitlist is empty — it returns `"ok - seat assigned to null"` as if it succeeded, but the seat stays occupied. Calling it twice for the same passenger should throw the second time and doesn't.
- `getWaitlistPosition` throws `FlightNotFoundException` for an unknown flight instead of returning `null`. The spec calls this out specifically ("do not throw") as an exception to every other method's throw-on-unknown-flight contract.
