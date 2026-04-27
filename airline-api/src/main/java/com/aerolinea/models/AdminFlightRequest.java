package com.aerolinea.models;

import java.math.BigDecimal;

public class AdminFlightRequest {
    public Integer id;

    public String flightCode;
    public String originCode;
    public String destinationCode;
    public String departureTime;
    public String arrivalTime;
    public String seatType;
    public String flightType;
    public String scaleCity;
    public BigDecimal price;
    public int totalSeats;
    public int reservedSeats;
    public boolean active;

    public BigDecimal ratingAverage;
    public String baggageInfo;
    public String aircraft;
    public String gate;
}
