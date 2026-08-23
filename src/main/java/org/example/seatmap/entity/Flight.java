package org.example.seatmap.entity;

import java.util.*;

public class Flight {
    private String[] seats;
    private Deque<String> waitlist;

    public Flight(Integer totalSeats) {
        this.seats = new String[totalSeats];
        this.waitlist = new ArrayDeque<>();
    }

    public List<String> getSeats() {
        return new ArrayList<>(Arrays.asList(this.seats));
    }

    public Deque<String> getWaitlist() {
        return new ArrayDeque<>(this.waitlist);
    }

    public void setWaitlist(Deque<String> waitlist) {
        this.waitlist = new ArrayDeque<>(waitlist);
    }

    public void setSeats(List<String> seats) {
        this.seats = seats.toArray(String[]::new);
    }
}
