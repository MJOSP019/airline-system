package com.aerolinea.repositories;

import com.aerolinea.models.AnalyticsDashboardDto;
import com.aerolinea.models.FlightSearchRequest;
import com.aerolinea.models.SearchAuditDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SearchAuditRepository {
    public void tryInsert(Connection cn, FlightSearchRequest request, String source, int resultCount) {
        try {
            insert(cn, request, source, resultCount);
        } catch (Exception ex) {
            System.out.println("Aviso: no se pudo registrar auditoría de búsqueda. " + ex.getMessage());
        }
    }

    public void insert(Connection cn, FlightSearchRequest request, String source, int resultCount) throws Exception {
        String sql = """
            INSERT INTO FLIGHT_SEARCH_AUDITS
            (ORIGIN_CODE, DESTINATION_CODE, DEPARTURE_DATE, RETURN_DATE, PASSENGERS,
             SEAT_TYPE, SOURCE, AGENCY_CODE, RESULT_COUNT)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, request.originCode);
            ps.setString(2, request.destinationCode);
            ps.setString(3, request.departureDate);
            ps.setString(4, request.returnDate);
            ps.setInt(5, request.passengers);
            ps.setString(6, request.seatType);
            ps.setString(7, source);
            ps.setString(8, request.agencyCode);
            ps.setInt(9, resultCount);
            ps.executeUpdate();
        }
    }

    public List<SearchAuditDto> findLatest(Connection cn, int limit) throws Exception {
        String sql = """
            SELECT * FROM (
                SELECT ID, ORIGIN_CODE, DESTINATION_CODE, DEPARTURE_DATE, RETURN_DATE,
                       PASSENGERS, SEAT_TYPE, SOURCE, AGENCY_CODE, RESULT_COUNT, CREATED_AT
                FROM FLIGHT_SEARCH_AUDITS
                ORDER BY CREATED_AT DESC
            ) WHERE ROWNUM <= ?
        """;

        List<SearchAuditDto> items = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SearchAuditDto item = new SearchAuditDto();
                    item.id = rs.getInt("ID");
                    item.originCode = rs.getString("ORIGIN_CODE");
                    item.destinationCode = rs.getString("DESTINATION_CODE");
                    item.departureDate = rs.getString("DEPARTURE_DATE");
                    item.returnDate = rs.getString("RETURN_DATE");
                    item.passengers = rs.getInt("PASSENGERS");
                    item.seatType = rs.getString("SEAT_TYPE");
                    item.source = rs.getString("SOURCE");
                    item.agencyCode = rs.getString("AGENCY_CODE");
                    item.resultCount = rs.getInt("RESULT_COUNT");
                    item.createdAt = rs.getTimestamp("CREATED_AT").toString();
                    items.add(item);
                }
            }
        }
        return items;
    }

    public int countAll(Connection cn) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*) AS TOTAL FROM FLIGHT_SEARCH_AUDITS");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt("TOTAL");
        }
    }

    public int countBySource(Connection cn, String source) throws Exception {
        String sql = "SELECT COUNT(*) AS TOTAL FROM FLIGHT_SEARCH_AUDITS WHERE SOURCE = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, source);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("TOTAL");
            }
        }
    }

    public List<Map<String, Object>> topRoutes(Connection cn) throws Exception {
        String sql = """
            SELECT * FROM (
                SELECT ORIGIN_CODE || ' → ' || DESTINATION_CODE AS ROUTE, COUNT(*) AS TOTAL
                FROM FLIGHT_SEARCH_AUDITS
                GROUP BY ORIGIN_CODE, DESTINATION_CODE
                ORDER BY TOTAL DESC
            ) WHERE ROWNUM <= 5
        """;

        List<Map<String, Object>> items = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("route", rs.getString("ROUTE"));
                row.put("total", rs.getInt("TOTAL"));
                items.add(row);
            }
        }
        return items;
    }

    public List<Map<String, Object>> searchesBySource(Connection cn) throws Exception {
        String sql = """
            SELECT SOURCE, COUNT(*) AS TOTAL
            FROM FLIGHT_SEARCH_AUDITS
            GROUP BY SOURCE
            ORDER BY SOURCE
        """;

        List<Map<String, Object>> items = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("source", rs.getString("SOURCE"));
                row.put("total", rs.getInt("TOTAL"));
                items.add(row);
            }
        }
        return items;
    }
}
