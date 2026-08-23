package org.example.seatmap.event;

public record BookSeatEvent(String name, String flightId, String passengerId) implements Event {}
