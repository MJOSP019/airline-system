package com.aerolinea.repositories;

import com.aerolinea.models.CancelReservationResponse;
import com.aerolinea.models.ReservationDetailDto;
import com.aerolinea.models.ReservationRequest;
import com.aerolinea.models.ReservationResponse;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public class ReservationRepository {
    public void insert(Connection cn, String reservationCode, ReservationRequest request, BigDecimal totalAmount, BigDecimal discountPercent) throws Exception {
        String sql = """
            INSERT INTO FLIGHT_RESERVATIONS
            (RESERVATION_CODE, FLIGHT_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSENGERS, TOTAL_AMOUNT, STATUS,
             DATE_OF_BIRTH, NATIONALITY, CARD_HOLDER_NAME, CARD_LAST4, BILLING_ADDRESS, PAYMENT_STATUS, PARTNER_CODE, DISCOUNT_PERCENT)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'CONFIRMED', ?, ?, ?, ?, ?, 'APPROVED', ?, ?)
        """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, reservationCode);
            ps.setInt(2, request.flightId);
            ps.setString(3, request.firstName);
            ps.setString(4, request.lastName);
            ps.setString(5, request.email);
            ps.setInt(6, request.passengers);
            ps.setBigDecimal(7, totalAmount);
            ps.setDate(8, parseDate(request.dateOfBirth));
            ps.setString(9, request.nationality);
            ps.setString(10, request.cardHolderName);
            ps.setString(11, last4(request.cardNumber));
            ps.setString(12, request.billingAddress);
            ps.setString(13, request.partnerCode);
            ps.setBigDecimal(14, discountPercent == null ? BigDecimal.ZERO : discountPercent);
            ps.executeUpdate();
        }
    }

    public ReservationDetailDto findByCode(Connection cn, String code) throws Exception {
        String sql = """
            SELECT
                R.RESERVATION_CODE,
                R.FIRST_NAME,
                R.LAST_NAME,
                R.EMAIL,
                R.PASSENGERS,
                R.TOTAL_AMOUNT,
                R.STATUS,
                R.CREATED_AT,
                F.FLIGHT_CODE,
                O.CITY AS ORIGIN_CITY,
                D.CITY AS DESTINATION_CITY,
                F.DEPARTURE_TIME,
                F.ARRIVAL_TIME
            FROM FLIGHT_RESERVATIONS R
            INNER JOIN FLIGHTS F ON F.ID = R.FLIGHT_ID
            INNER JOIN AIRPORTS O ON O.ID = F.ORIGIN_ID
            INNER JOIN AIRPORTS D ON D.ID = F.DESTINATION_ID
            WHERE R.RESERVATION_CODE = ?
        """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                ReservationDetailDto item = new ReservationDetailDto();
                item.reservationCode = rs.getString("RESERVATION_CODE");
                item.firstName = rs.getString("FIRST_NAME");
                item.lastName = rs.getString("LAST_NAME");
                item.email = rs.getString("EMAIL");
                item.passengers = rs.getInt("PASSENGERS");
                item.totalAmount = rs.getBigDecimal("TOTAL_AMOUNT");
                item.status = rs.getString("STATUS");
                item.createdAt = rs.getTimestamp("CREATED_AT").toString();
                item.flightCode = rs.getString("FLIGHT_CODE");
                item.originCity = rs.getString("ORIGIN_CITY");
                item.destinationCity = rs.getString("DESTINATION_CITY");
                item.departureTime = rs.getTimestamp("DEPARTURE_TIME").toString();
                item.arrivalTime = rs.getTimestamp("ARRIVAL_TIME").toString();
                return item;
            }
        }
    }

    public ReservationForCancel findForCancel(Connection cn, String code) throws Exception {
        String sql = """
            SELECT RESERVATION_CODE, FLIGHT_ID, PASSENGERS, STATUS
            FROM FLIGHT_RESERVATIONS
            WHERE RESERVATION_CODE = ?
            FOR UPDATE
        """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                ReservationForCancel item = new ReservationForCancel();
                item.reservationCode = rs.getString("RESERVATION_CODE");
                item.flightId = rs.getInt("FLIGHT_ID");
                item.passengers = rs.getInt("PASSENGERS");
                item.status = rs.getString("STATUS");
                return item;
            }
        }
    }

    public void markCanceled(Connection cn, String code) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHT_RESERVATIONS SET STATUS = 'CANCELED' WHERE RESERVATION_CODE = ?")) {
            ps.setString(1, code);
            ps.executeUpdate();
        }
    }


    public int markConfirmedByFlightCanceledByAirline(Connection cn, int flightId) throws Exception {
        String sql = """
            UPDATE FLIGHT_RESERVATIONS
            SET STATUS = 'CANCELED_BY_AIRLINE'
            WHERE FLIGHT_ID = ? AND STATUS = 'CONFIRMED'
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, flightId);
            return ps.executeUpdate();
        }
    }

    public ReservationResponse buildResponse(String code, String status, BigDecimal totalAmount, int passengers, String flightCode) {
        ReservationResponse response = new ReservationResponse();
        response.reservationCode = code;
        response.status = status;
        response.totalAmount = totalAmount;
        response.passengers = passengers;
        response.flightCode = flightCode;
        return response;
    }

    public CancelReservationResponse buildCancelResponse(String code, String oldStatus, String newStatus, int releasedSeats) {
        CancelReservationResponse response = new CancelReservationResponse();
        response.reservationCode = code;
        response.oldStatus = oldStatus;
        response.newStatus = newStatus;
        response.releasedSeats = releasedSeats;
        response.message = "Cancelación registrada y asientos liberados.";
        return response;
    }

    public int countByStatus(Connection cn, String status) throws Exception {
        String sql = "SELECT COUNT(*) AS TOTAL FROM FLIGHT_RESERVATIONS WHERE STATUS = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("TOTAL");
            }
        }
    }

    public int countAll(Connection cn) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*) AS TOTAL FROM FLIGHT_RESERVATIONS");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt("TOTAL");
        }
    }

    private Date parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        return Date.valueOf(LocalDate.parse(value));
    }

    private String last4(String cardNumber) {
        if (cardNumber == null) return null;
        String digits = cardNumber.replaceAll("\\D", "");
        if (digits.length() <= 4) return digits;
        return digits.substring(digits.length() - 4);
    }

    public static class ReservationForCancel {
        public String reservationCode;
        public int flightId;
        public int passengers;
        public String status;
    }
}
