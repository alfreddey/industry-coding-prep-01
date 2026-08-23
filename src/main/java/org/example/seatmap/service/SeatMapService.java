package org.example.seatmap.service;

import org.example.seatmap.dto.BookingDto;
import org.example.seatmap.entity.Flight;
import org.example.seatmap.event.BookSeatEvent;
import org.example.seatmap.event.CancelSeatEvent;
import org.example.seatmap.event.Event;
import org.example.seatmap.exception.FlightAlreadyExistsException;
import org.example.seatmap.exception.FlightFullException;
import org.example.seatmap.exception.FlightNotFoundException;

import java.util.*;
import java.util.stream.IntStream;

public class SeatMapService {
    private final Map<String, Flight> flightMap;
    private final Map<Integer, Event> eventLogMap;

    public SeatMapService() {
        this.flightMap = new HashMap<>();
        this.eventLogMap = new HashMap<>();
    }

    public void addFlight(String flightId, Integer totalSeats) {
        errorIf(flightMap.containsKey(flightId), new FlightAlreadyExistsException("Flight already exists"));
        flightMap.put(flightId, new Flight(totalSeats));
    }

    public Integer bookSeat(String flightId, String passengerId) {
        Flight flight = getFlight(flightId);
        List<String> seats = flight.getSeats();
        Integer seatNumber = assignPassenger(passengerId, seats);
        flight.setSeats(seats);
        return seatNumber;
    }

    public void cancelSeat(String flightId, String passengerId) {
        Flight flight = getFlight(flightId);
        List<String> seats = flight.getSeats();
        freeSeat(passengerId, seats);
        flight.setSeats(seats);
    }

    public List<BookingDto> getManifest(String flightId) {
        List<String> seats = getFlightSeats(flightId);
        return IntStream.range(0, seats.size())
                .filter(index -> Objects.nonNull(seats.get(index)))
                .mapToObj(index -> new BookingDto(index + 1, seats.get(index)))
                .toList();
    }

    public Long getAvailability(String flightId) {
        List<String> seats = getFlightSeats(flightId);
        return seats.stream()
                .filter(Objects::isNull)
                .count();
    }

    public String bookSeatAt(Integer timestamp, String flightId, String passengerId) {
        eventLogMap.put(timestamp, new BookSeatEvent("bookSeat", flightId, passengerId));
        try {
            Integer seatNumber = bookSeat(flightId, passengerId);
            return String.valueOf(seatNumber);
        } catch (FlightFullException e) {
            return addToWaitlist(flightId, passengerId);
        }
    }

    public String cancelSeatAt(Integer timestamp, String flightId, String passengerId) {
        eventLogMap.put(timestamp, new CancelSeatEvent("cancelSeat", flightId, passengerId));
        Flight flight = getFlight(flightId);
        List<String> seats = flight.getSeats();
        Integer seatIndex = freeSeat(passengerId, seats);
        Deque<String> waitlist = flight.getWaitlist();
        String waitlistedPassengerId = waitlist.pollFirst();

        if (waitlistedPassengerId != null) {
            seats.set(seatIndex, waitlistedPassengerId);
            flight.setWaitlist(waitlist);
        }

        flight.setSeats(seats);
        return "ok - seat assigned to " + waitlistedPassengerId;
    }

    public Integer getWaitlistPosition(String flightId, String passengerId) {
        Deque<String> waitlistQueue = getFlight(flightId).getWaitlist();
        List<String> waitlist = new ArrayList<>(waitlistQueue);
        OptionalInt seatIndex = IntStream.range(0, waitlist.size())
                .filter(index -> waitlist.get(index).equals(passengerId))
                .findFirst();
        return seatIndex.isEmpty() ? null : seatIndex.getAsInt() + 1;
    }

    private String addToWaitlist(String flightId, String passengerId) {
        Flight flight = getFlight(flightId);
        Deque<String> waitlist = flight.getWaitlist();
        waitlist.add(passengerId);
        flight.setWaitlist(waitlist);
        return "waitlisted";
    }

    private Integer freeSeat(String passengerId, List<String> seats) {
        for (int index = 0; index < seats.size(); index++) {
            if (seats.get(index) != null && seats.get(index).equals(passengerId)) {
                seats.set(index, null);
                return index;
            }
        }
        throw new RuntimeException("Flight not booked for passenger");
    }

    private Integer assignPassenger(String passengerId, List<String> seats) {
        for (int index = 0; index < seats.size(); index++) {
            if (seats.get(index) == null) {
                seats.set(index, passengerId);
                return index + 1;
            }
        }
        throw new FlightFullException("Flight is full");
    }

    private Flight getFlight(String flightId) {
        errorIf(!flightMap.containsKey(flightId), new FlightNotFoundException("Flight doesn't exist"));
        return flightMap.get(flightId);
    }

    private List<String> getFlightSeats(String flightId) {
        return getFlight(flightId).getSeats();
    }

    private void errorIf(Boolean condition, RuntimeException runtimeException) {
        if (condition) {
            throw runtimeException;
        }
    }
}
