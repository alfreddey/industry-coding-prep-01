package org.example.seatmap.event;

public record CancelSeatEvent(String name, String flightId, String passengerId) implements Event {}
