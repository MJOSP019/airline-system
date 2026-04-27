package com.aerolinea.models;

import java.math.BigDecimal;

public class FlightDto {
    public int id;
    public String flightCode;
    public String originCode;
    public String originCity;
    public String destinationCode;
    public String destinationCity;
    public String departureTime;
    public String arrivalTime;
    public String seatType;
    public String flightType;
    public String scaleCity;
    public BigDecimal price;
    public int availableSeats;
    public int totalSeats;
    public int reservedSeats;
    public boolean active;
    public BigDecimal ratingAverage;
    public String baggageInfo;
    public String aircraft;
    public String gate;
    public String cancelReason;
}
