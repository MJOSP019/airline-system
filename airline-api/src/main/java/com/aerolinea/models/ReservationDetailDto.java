package com.aerolinea.models;

import java.math.BigDecimal;

public class ReservationDetailDto {
    public String reservationCode;
    public String firstName;
    public String lastName;
    public String email;
    public int passengers;
    public BigDecimal totalAmount;
    public String status;
    public String createdAt;
    public String flightCode;
    public String originCity;
    public String destinationCity;
    public String departureTime;
    public String arrivalTime;
}
