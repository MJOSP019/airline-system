package com.aerolinea.services;

import com.aerolinea.config.Database;
import com.aerolinea.models.AnalyticsDashboardDto;
import com.aerolinea.models.SearchAuditDto;
import com.aerolinea.repositories.ReportExportRepository;
import com.aerolinea.repositories.ReservationRepository;
import com.aerolinea.repositories.SearchAuditRepository;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsService {
    private final SearchAuditRepository searchAuditRepository = new SearchAuditRepository();
    private final ReservationRepository reservationRepository = new ReservationRepository();
    private final ReportExportRepository reportExportRepository = new ReportExportRepository();

    public List<SearchAuditDto> latestSearches(int limit) throws Exception {
        try (Connection cn = Database.getConnection()) { return searchAuditRepository.findLatest(cn, limit <= 0 ? 25 : limit); }
    }

    public AnalyticsDashboardDto dashboard() throws Exception {
        try (Connection cn = Database.getConnection()) {
            AnalyticsDashboardDto dto = new AnalyticsDashboardDto();
            dto.totalSearches = safe(() -> searchAuditRepository.countAll(cn));
            dto.webSearches = safe(() -> searchAuditRepository.countBySource(cn, "WEB"));
            dto.integrationSearches = safe(() -> searchAuditRepository.countBySource(cn, "INTEGRATION"));
            dto.totalReservations = reservationRepository.countAll(cn);
            dto.confirmedReservations = reservationRepository.countByStatus(cn, "CONFIRMED");
            dto.canceledReservations = reservationRepository.countByStatus(cn, "CANCELED");
            dto.topRoutes = safeList(() -> searchAuditRepository.topRoutes(cn));
            dto.searchesBySource = safeList(() -> searchAuditRepository.searchesBySource(cn));
            return dto;
        }
    }

    public CsvExport exportSearchesCsv(int limit, String requestedEmail) throws Exception {
        int safeLimit = limit <= 0 ? 25 : Math.min(limit, 500);
        try (Connection cn = Database.getConnection()) {
            List<SearchAuditDto> rows = searchAuditRepository.findLatest(cn, safeLimit);
            String filename = "aerolink-search-audit-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".csv";
            reportExportRepository.insert(cn, "SEARCH_AUDIT_CSV", requestedEmail, filename, requestedEmail == null || requestedEmail.isBlank() ? "GENERATED" : "GENERATED_AND_EMAIL_SIMULATED");
            return new CsvExport(filename, toCsv(rows).getBytes(StandardCharsets.UTF_8));
        }
    }

    private String toCsv(List<SearchAuditDto> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("id,origin,destination,departureDate,returnDate,passengers,seatType,source,agencyCode,resultCount,createdAt\n");
        for (SearchAuditDto r : rows) {
            sb.append(r.id).append(',')
              .append(csv(r.originCode)).append(',')
              .append(csv(r.destinationCode)).append(',')
              .append(csv(r.departureDate)).append(',')
              .append(csv(r.returnDate)).append(',')
              .append(r.passengers).append(',')
              .append(csv(r.seatType)).append(',')
              .append(csv(r.source)).append(',')
              .append(csv(r.agencyCode)).append(',')
              .append(r.resultCount).append(',')
              .append(csv(r.createdAt)).append('\n');
        }
        return sb.toString();
    }

    private String csv(String value) { if (value == null) return ""; return "\"" + value.replace("\"", "\"\"") + "\""; }
    private int safe(SqlInt supplier) { try { return supplier.get(); } catch (Exception ex) { return 0; } }
    private java.util.List<java.util.Map<String, Object>> safeList(SqlList supplier) { try { return supplier.get(); } catch (Exception ex) { return new ArrayList<>(); } }
    private interface SqlInt { int get() throws Exception; }
    private interface SqlList { java.util.List<java.util.Map<String, Object>> get() throws Exception; }
    public static class CsvExport { public final String filename; public final byte[] bytes; public CsvExport(String filename, byte[] bytes) { this.filename = filename; this.bytes = bytes; } }
}
