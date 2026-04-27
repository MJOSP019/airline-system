package com.aerolinea.repositories;

import com.aerolinea.models.AdminFlightRequest;
import com.aerolinea.models.FlightDto;
import com.aerolinea.models.FlightSearchRequest;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class FlightRepository {
    private final AirportRepository airportRepository = new AirportRepository();
    private static final DateTimeFormatter INPUT_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public List<FlightDto> search(Connection cn, FlightSearchRequest request) throws Exception {
        StringBuilder sql = new StringBuilder(baseSelect());
        sql.append("""
            WHERE F.IS_ACTIVE = 1
              AND O.CODE = ?
              AND D.CODE = ?
              AND TRUNC(F.DEPARTURE_TIME) = TO_DATE(?, 'YYYY-MM-DD')
              AND F.SEAT_TYPE = ?
              AND (F.TOTAL_SEATS - F.RESERVED_SEATS) >= ?
        """);

        List<Object> args = new ArrayList<>();
        args.add(request.originCode);
        args.add(request.destinationCode);
        args.add(request.departureDate);
        args.add(request.seatType);
        args.add(request.passengers);

        if (request.minPrice != null) {
            sql.append(" AND F.PRICE >= ?\n");
            args.add(request.minPrice);
        }

        if (request.maxPrice != null) {
            sql.append(" AND F.PRICE <= ?\n");
            args.add(request.maxPrice);
        }

        if (request.flightType != null && !request.flightType.isBlank()) {
            sql.append(" AND F.FLIGHT_TYPE = ?\n");
            args.add(request.flightType);
        }

        if (request.minRating != null) {
            sql.append(" AND NVL(F.RATING_AVERAGE, 0) >= ?\n");
            args.add(request.minRating);
        }

        sql.append(" ORDER BY F.PRICE ASC");

        List<FlightDto> flights = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    flights.add(mapFlight(rs));
                }
            }
        }
        return flights;
    }

    public List<FlightDto> findAll(Connection cn, boolean onlyActive) throws Exception {
        String sql = baseSelect()
            + (onlyActive ? " WHERE F.IS_ACTIVE = 1\n" : " WHERE 1 = 1\n")
            + " ORDER BY F.DEPARTURE_TIME ASC";

        List<FlightDto> flights = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                flights.add(mapFlight(rs));
            }
        }
        return flights;
    }

    public FlightDto findById(Connection cn, int id) throws Exception {
        String sql = baseSelect() + " WHERE F.ID = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFlight(rs) : null;
            }
        }
    }

    public FlightInventory findInventoryForUpdate(Connection cn, int flightId) throws Exception {
        String sql = """
            SELECT ID, FLIGHT_CODE, PRICE, TOTAL_SEATS, RESERVED_SEATS
            FROM FLIGHTS
            WHERE ID = ? AND IS_ACTIVE = 1
            FOR UPDATE
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                FlightInventory item = new FlightInventory();
                item.id = rs.getInt("ID");
                item.flightCode = rs.getString("FLIGHT_CODE");
                item.price = rs.getBigDecimal("PRICE");
                item.totalSeats = rs.getInt("TOTAL_SEATS");
                item.reservedSeats = rs.getInt("RESERVED_SEATS");
                return item;
            }
        }
    }

    public void increaseReservedSeats(Connection cn, int flightId, int passengers) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHTS SET RESERVED_SEATS = RESERVED_SEATS + ? WHERE ID = ?")) {
            ps.setInt(1, passengers);
            ps.setInt(2, flightId);
            ps.executeUpdate();
        }
    }

    public void decreaseReservedSeats(Connection cn, int flightId, int passengers) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHTS SET RESERVED_SEATS = GREATEST(RESERVED_SEATS - ?, 0) WHERE ID = ?")) {
            ps.setInt(1, passengers);
            ps.setInt(2, flightId);
            ps.executeUpdate();
        }
    }

    public void clearReservedSeats(Connection cn, int flightId) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHTS SET RESERVED_SEATS = 0 WHERE ID = ?")) {
            ps.setInt(1, flightId);
            ps.executeUpdate();
        }
    }

    public FlightDto create(Connection cn, AdminFlightRequest request) throws Exception {
        int originId = airportRepository.findIdByCode(cn, request.originCode);
        int destinationId = airportRepository.findIdByCode(cn, request.destinationCode);

        String sql = """
            INSERT INTO FLIGHTS
            (FLIGHT_CODE, ORIGIN_ID, DESTINATION_ID, DEPARTURE_TIME, ARRIVAL_TIME,
             SEAT_TYPE, FLIGHT_TYPE, SCALE_CITY, PRICE, TOTAL_SEATS, RESERVED_SEATS, IS_ACTIVE,
             RATING_AVERAGE, BAGGAGE_INFO, AIRCRAFT, GATE)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            bindAdmin(ps, request, originId, destinationId, false, 0);
            ps.executeUpdate();
        }

        return findByCode(cn, request.flightCode);
    }

    public FlightDto findByCode(Connection cn, String flightCode) throws Exception {
        String sql = baseSelect() + " WHERE F.FLIGHT_CODE = ?";

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, flightCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFlight(rs) : null;
            }
        }
    }

    public void deactivate(Connection cn, int id) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHTS SET IS_ACTIVE = 0 WHERE ID = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public void reactivate(Connection cn, int id) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHTS SET IS_ACTIVE = 1, CANCEL_REASON = NULL WHERE ID = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public void cancelByAirline(Connection cn, int id, String reason) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE FLIGHTS SET IS_ACTIVE = 0, CANCEL_REASON = ? WHERE ID = ?")) {
            ps.setString(1, reason);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void update(Connection cn, int id, AdminFlightRequest request) throws Exception {
        int originId = airportRepository.findIdByCode(cn, request.originCode);
        int destinationId = airportRepository.findIdByCode(cn, request.destinationCode);

        String sql = """
            UPDATE FLIGHTS
            SET FLIGHT_CODE = ?, ORIGIN_ID = ?, DESTINATION_ID = ?, DEPARTURE_TIME = ?, ARRIVAL_TIME = ?,
                SEAT_TYPE = ?, FLIGHT_TYPE = ?, SCALE_CITY = ?, PRICE = ?, TOTAL_SEATS = ?, IS_ACTIVE = ?,
                RATING_AVERAGE = ?, BAGGAGE_INFO = ?, AIRCRAFT = ?, GATE = ?
            WHERE ID = ?
        """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            bindAdmin(ps, request, originId, destinationId, true, id);
            ps.executeUpdate();
        }
    }

    public int countConfirmedReservationsByFlight(Connection cn, int flightId) throws Exception {
        String sql = "SELECT COUNT(*) AS TOTAL FROM FLIGHT_RESERVATIONS WHERE FLIGHT_ID = ? AND STATUS = 'CONFIRMED'";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("TOTAL");
            }
        }
    }

    public void insertCancellationAudit(Connection cn, int flightId, String flightCode, String reason, int affectedReservations) throws Exception {
        String sql = """
            INSERT INTO FLIGHT_CANCELLATION_AUDIT (FLIGHT_ID, FLIGHT_CODE, REASON, AFFECTED_RESERVATIONS)
            VALUES (?, ?, ?, ?)
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, flightId);
            ps.setString(2, flightCode);
            ps.setString(3, reason);
            ps.setInt(4, affectedReservations);
            ps.executeUpdate();
        }
    }

    private void bindAdmin(PreparedStatement ps, AdminFlightRequest request, int originId, int destinationId, boolean update, int id) throws Exception {
        ps.setString(1, request.flightCode);
        ps.setInt(2, originId);
        ps.setInt(3, destinationId);
        ps.setTimestamp(4, parseTimestamp(request.departureTime));
        ps.setTimestamp(5, parseTimestamp(request.arrivalTime));
        ps.setString(6, request.seatType);
        ps.setString(7, request.flightType);
        ps.setString(8, request.scaleCity);
        ps.setBigDecimal(9, request.price);
        ps.setInt(10, request.totalSeats);
        if (update) {
            ps.setInt(11, request.active ? 1 : 0);
            ps.setBigDecimal(12, request.ratingAverage != null ? request.ratingAverage : new BigDecimal("4.50"));
            ps.setString(13, valueOrDefault(request.baggageInfo, "Artículo personal + equipaje de mano 10kg"));
            ps.setString(14, valueOrDefault(request.aircraft, "Airbus A320"));
            ps.setString(15, valueOrDefault(request.gate, "A1"));
            ps.setInt(16, id);
        } else {
            ps.setInt(11, request.reservedSeats);
            ps.setInt(12, request.active ? 1 : 0);
            ps.setBigDecimal(13, request.ratingAverage != null ? request.ratingAverage : new BigDecimal("4.50"));
            ps.setString(14, valueOrDefault(request.baggageInfo, "Artículo personal + equipaje de mano 10kg"));
            ps.setString(15, valueOrDefault(request.aircraft, "Airbus A320"));
            ps.setString(16, valueOrDefault(request.gate, "A1"));
        }
    }

    private String baseSelect() {
        return """
            SELECT
                F.ID,
                F.FLIGHT_CODE,
                O.CODE AS ORIGIN_CODE,
                O.CITY AS ORIGIN_CITY,
                D.CODE AS DESTINATION_CODE,
                D.CITY AS DESTINATION_CITY,
                F.DEPARTURE_TIME,
                F.ARRIVAL_TIME,
                F.SEAT_TYPE,
                F.FLIGHT_TYPE,
                F.SCALE_CITY,
                F.PRICE,
                F.TOTAL_SEATS,
                F.RESERVED_SEATS,
                F.TOTAL_SEATS - F.RESERVED_SEATS AS AVAILABLE_SEATS,
                F.IS_ACTIVE,
                NVL(F.RATING_AVERAGE, 4.50) AS RATING_AVERAGE,
                NVL(F.BAGGAGE_INFO, 'Artículo personal + equipaje de mano 10kg') AS BAGGAGE_INFO,
                NVL(F.AIRCRAFT, 'Airbus A320') AS AIRCRAFT,
                NVL(F.GATE, 'A1') AS GATE,
                F.CANCEL_REASON
            FROM FLIGHTS F
            INNER JOIN AIRPORTS O ON O.ID = F.ORIGIN_ID
            INNER JOIN AIRPORTS D ON D.ID = F.DESTINATION_ID
        """;
    }

    private Timestamp parseTimestamp(String value) {
        if (value == null) return null;
        String normalized = value.trim().replace('T', ' ');
        if (normalized.length() == 16) normalized = normalized + ":00";
        return Timestamp.valueOf(LocalDateTime.parse(normalized, INPUT_DATE_TIME));
    }

    private FlightDto mapFlight(ResultSet rs) throws Exception {
        FlightDto item = new FlightDto();
        item.id = rs.getInt("ID");
        item.flightCode = rs.getString("FLIGHT_CODE");
        item.originCode = rs.getString("ORIGIN_CODE");
        item.originCity = rs.getString("ORIGIN_CITY");
        item.destinationCode = rs.getString("DESTINATION_CODE");
        item.destinationCity = rs.getString("DESTINATION_CITY");
        item.departureTime = rs.getTimestamp("DEPARTURE_TIME").toString();
        item.arrivalTime = rs.getTimestamp("ARRIVAL_TIME").toString();
        item.seatType = rs.getString("SEAT_TYPE");
        item.flightType = rs.getString("FLIGHT_TYPE");
        item.scaleCity = rs.getString("SCALE_CITY");
        item.price = rs.getBigDecimal("PRICE");
        item.totalSeats = rs.getInt("TOTAL_SEATS");
        item.reservedSeats = rs.getInt("RESERVED_SEATS");
        item.availableSeats = rs.getInt("AVAILABLE_SEATS");
        item.active = rs.getInt("IS_ACTIVE") == 1;
        item.ratingAverage = rs.getBigDecimal("RATING_AVERAGE");
        item.baggageInfo = rs.getString("BAGGAGE_INFO");
        item.aircraft = rs.getString("AIRCRAFT");
        item.gate = rs.getString("GATE");
        item.cancelReason = rs.getString("CANCEL_REASON");
        return item;
    }

    private void bind(PreparedStatement ps, List<Object> args) throws Exception {
        for (int i = 0; i < args.size(); i++) {
            Object arg = args.get(i);
            if (arg instanceof BigDecimal value) {
                ps.setBigDecimal(i + 1, value);
            } else if (arg instanceof Integer value) {
                ps.setInt(i + 1, value);
            } else {
                ps.setString(i + 1, String.valueOf(arg));
            }
        }
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    public static class FlightInventory {
        public int id;
        public String flightCode;
        public BigDecimal price;
        public int totalSeats;
        public int reservedSeats;

        public int availableSeats() {
            return totalSeats - reservedSeats;
        }
    }
}
