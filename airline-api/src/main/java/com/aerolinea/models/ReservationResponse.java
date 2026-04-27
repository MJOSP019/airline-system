package com.aerolinea.models;

import java.math.BigDecimal;

public class ReservationResponse {
    public String reservationCode;
    public String status;
    public BigDecimal totalAmount;
    public int passengers;
    public String flightCode;
}
