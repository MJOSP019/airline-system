package com.aerolinea.repositories;

import com.aerolinea.models.HotelTokenResponse;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public class HotelTokenRepository {
    public void insert(Connection cn, String token, String reservationCode, String destinationCode, int passengers, java.math.BigDecimal discount) throws Exception {
        String sql = """
            INSERT INTO HOTEL_DISCOUNT_TOKENS
            (TOKEN, RESERVATION_CODE, DESTINATION_CODE, CHECK_IN, CHECK_OUT, PASSENGERS, DISCOUNT_PERCENT, LOCKED_DATA, STATUS)
            VALUES (?, ?, ?, ?, ?, ?, ?, 1, 'ACTIVE')
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, token);
            ps.setString(2, reservationCode);
            ps.setString(3, destinationCode);
            ps.setDate(4, Date.valueOf(LocalDate.now().plusDays(7)));
            ps.setDate(5, Date.valueOf(LocalDate.now().plusDays(10)));
            ps.setInt(6, passengers);
            ps.setBigDecimal(7, discount == null ? new java.math.BigDecimal("10") : discount);
            ps.executeUpdate();
        }
    }

    public HotelTokenResponse findByToken(Connection cn, String token) throws Exception {
        String sql = """
            SELECT TOKEN, RESERVATION_CODE, DESTINATION_CODE, CHECK_IN, CHECK_OUT, PASSENGERS,
                   DISCOUNT_PERCENT, LOCKED_DATA
            FROM HOTEL_DISCOUNT_TOKENS
            WHERE TOKEN = ? AND STATUS = 'ACTIVE'
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                HotelTokenResponse dto = new HotelTokenResponse();
                dto.token = rs.getString("TOKEN");
                dto.reservationCode = rs.getString("RESERVATION_CODE");
                dto.destinationCode = rs.getString("DESTINATION_CODE");
                dto.checkIn = rs.getDate("CHECK_IN") == null ? null : rs.getDate("CHECK_IN").toString();
                dto.checkOut = rs.getDate("CHECK_OUT") == null ? null : rs.getDate("CHECK_OUT").toString();
                dto.passengers = rs.getInt("PASSENGERS");
                dto.discountPercent = rs.getBigDecimal("DISCOUNT_PERCENT");
                dto.lockedData = rs.getInt("LOCKED_DATA") == 1;
                dto.hotelUrl = "http://localhost:5127/partner-flights?flightReservationCode=" + dto.reservationCode + "&token=" + dto.token;
                dto.message = "Token válido para hotel aliado.";
                return dto;
            }
        }
    }
}
