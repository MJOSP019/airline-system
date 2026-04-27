package com.aerolinea.repositories;

import com.aerolinea.models.NotificationDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class NotificationRepository {
    public void insert(Connection cn, String type, String email, String subject, String body, String relatedCode) throws Exception {
        String sql = """
            INSERT INTO AIRLINE_NOTIFICATIONS (NOTIFICATION_TYPE, RECIPIENT_EMAIL, SUBJECT, BODY, RELATED_CODE)
            VALUES (?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, type);
            ps.setString(2, email);
            ps.setString(3, subject);
            ps.setString(4, body);
            ps.setString(5, relatedCode);
            ps.executeUpdate();
        }
    }

    public List<NotificationDto> latest(Connection cn, int limit) throws Exception {
        List<NotificationDto> items = new ArrayList<>();
        String sql = """
            SELECT * FROM (
                SELECT * FROM AIRLINE_NOTIFICATIONS ORDER BY CREATED_AT DESC
            ) WHERE ROWNUM <= ?
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) items.add(map(rs)); }
        }
        return items;
    }

    public int markPendingAsSentDemo(Connection cn) throws Exception {
        String sql = """
            UPDATE AIRLINE_NOTIFICATIONS
            SET SENT_STATUS = 'SENT_DEMO'
            WHERE SENT_STATUS IN ('PENDING', 'SIMULATED', 'GENERATED') OR SENT_STATUS IS NULL
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) { return ps.executeUpdate(); }
    }

    private NotificationDto map(ResultSet rs) throws Exception {
        NotificationDto n = new NotificationDto();
        n.id = rs.getInt("ID");
        n.notificationType = rs.getString("NOTIFICATION_TYPE");
        n.recipientEmail = rs.getString("RECIPIENT_EMAIL");
        n.subject = rs.getString("SUBJECT");
        n.body = rs.getString("BODY");
        n.relatedCode = rs.getString("RELATED_CODE");
        n.createdAt = rs.getTimestamp("CREATED_AT").toString();
        n.sentStatus = rs.getString("SENT_STATUS");
        return n;
    }
}
