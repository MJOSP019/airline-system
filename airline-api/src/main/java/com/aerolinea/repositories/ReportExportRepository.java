package com.aerolinea.repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class ReportExportRepository {
    public void insert(Connection cn, String exportType, String requestedEmail, String fileName, String status) throws Exception {
        String sql = """
            INSERT INTO REPORT_EXPORTS (EXPORT_TYPE, REQUESTED_EMAIL, FILE_NAME, STATUS)
            VALUES (?, ?, ?, ?)
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, exportType);
            ps.setString(2, requestedEmail);
            ps.setString(3, fileName);
            ps.setString(4, status == null || status.isBlank() ? "GENERATED" : status);
            ps.executeUpdate();
        }
    }
}
