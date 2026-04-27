package com.aerolinea.models;

import java.math.BigDecimal;

public class PartnerDto {
    public int id;
    public String partnerCode;
    public String name;
    public String apiKey;
    public BigDecimal discountPercent;
    public String contactEmail;
    public String callbackUrl;
    public boolean active;
}
