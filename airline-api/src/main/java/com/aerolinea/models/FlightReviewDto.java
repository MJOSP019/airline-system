package com.aerolinea.models;

import java.math.BigDecimal;

public class FlightReviewDto {
    public int id;
    public int flightId;
    public Integer parentId;
    public String userName;
    public String email;
    public BigDecimal rating;
    public String commentText;
    public String createdAt;
}
