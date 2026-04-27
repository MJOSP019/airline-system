package com.aerolinea.models;

import java.math.BigDecimal;

public class FlightSearchRequest {
    public String originCode;
    public String destinationCode;
    public String departureDate;
    public String returnDate;
    public int passengers;
    public String seatType;
    public boolean roundTrip;
    public String agencyCode;
    public String source;

    public BigDecimal minPrice;
    public BigDecimal maxPrice;
    public String flightType;
    public BigDecimal minRating;
}
