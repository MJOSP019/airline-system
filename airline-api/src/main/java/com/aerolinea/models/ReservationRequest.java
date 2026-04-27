package com.aerolinea.models;

public class ReservationRequest {
    public int flightId;
    public String firstName;
    public String lastName;
    public String email;
    public int passengers;
    public String dateOfBirth;
    public String nationality;

    // Checkout simulado
    public String cardNumber;
    public String cvv;
    public String cardHolderName;
    public String billingAddress;

    // Cuando viene desde un cliente empresarial validado por X-Api-Key
    public String partnerCode;
}
