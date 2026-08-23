package org.example.seatmap.dto;

public record BookingDto(Integer seatNumber, String passengerId) {
    @Override
    public String toString() {
        return "(" + seatNumber + ", " + passengerId + ")";
    }
}
