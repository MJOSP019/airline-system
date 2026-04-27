package com.aerolinea.models;

public class CancelReservationResponse {
    public String reservationCode;
    public String oldStatus;
    public String newStatus;
    public int releasedSeats;
    public String message;
}
