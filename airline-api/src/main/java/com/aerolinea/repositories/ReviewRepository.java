package com.aerolinea.repositories;

import com.aerolinea.models.FlightReviewDto;
import com.aerolinea.models.FlightReviewRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class ReviewRepository {
    public List<FlightReviewDto> findByFlight(Connection cn, int flightId) throws Exception {
        List<FlightReviewDto> reviews = new ArrayList<>();
        String sql = """
            SELECT * FROM FLIGHT_REVIEWS
            WHERE FLIGHT_ID = ? AND IS_ACTIVE = 1
            ORDER BY NVL(PARENT_ID, ID), PARENT_ID NULLS FIRST, CREATED_AT ASC
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) reviews.add(map(rs));
            }
        }
        return reviews;
    }

    public FlightReviewDto insert(Connection cn, FlightReviewRequest request) throws Exception {
        String sql = """
            INSERT INTO FLIGHT_REVIEWS (FLIGHT_ID, PARENT_ID, USER_NAME, EMAIL, RATING, COMMENT_TEXT)
            VALUES (?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, request.flightId);
            if (request.parentId == null || request.parentId <= 0) ps.setNull(2, java.sql.Types.INTEGER); else ps.setInt(2, request.parentId);
            ps.setString(3, request.userName);
            ps.setString(4, request.email);
            ps.setBigDecimal(5, request.rating);
            ps.setString(6, request.commentText);
            ps.executeUpdate();
        }
        updateFlightRating(cn, request.flightId);
        List<FlightReviewDto> reviews = findByFlight(cn, request.flightId);
        return reviews.isEmpty() ? null : reviews.get(reviews.size() - 1);
    }

    public void updateFlightRating(Connection cn, int flightId) throws Exception {
        String sql = """
            UPDATE FLIGHTS
            SET RATING_AVERAGE = (
                SELECT ROUND(AVG(RATING), 1)
                FROM FLIGHT_REVIEWS
                WHERE FLIGHT_ID = ? AND PARENT_ID IS NULL AND RATING IS NOT NULL AND IS_ACTIVE = 1
            )
            WHERE ID = ?
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, flightId);
            ps.setInt(2, flightId);
            ps.executeUpdate();
        }
    }

    private FlightReviewDto map(ResultSet rs) throws Exception {
        FlightReviewDto r = new FlightReviewDto();
        r.id = rs.getInt("ID");
        r.flightId = rs.getInt("FLIGHT_ID");
        int parent = rs.getInt("PARENT_ID");
        r.parentId = rs.wasNull() ? null : parent;
        r.userName = rs.getString("USER_NAME");
        r.email = rs.getString("EMAIL");
        r.rating = rs.getBigDecimal("RATING");
        r.commentText = rs.getString("COMMENT_TEXT");
        r.createdAt = rs.getTimestamp("CREATED_AT").toString();
        return r;
    }
}
