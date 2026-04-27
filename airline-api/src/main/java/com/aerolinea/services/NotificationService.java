package com.aerolinea.services;

import com.aerolinea.config.Database;
import com.aerolinea.models.NotificationDto;
import com.aerolinea.repositories.NotificationRepository;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

public class NotificationService {
    private final NotificationRepository repo = new NotificationRepository();

    public List<NotificationDto> latest(int limit) throws Exception {
        if (limit <= 0 || limit > 100) limit = 25;
        try (Connection cn = Database.getConnection()) { return repo.latest(cn, limit); }
    }

    public Map<String, Object> sendPendingDemo() throws Exception {
        try (Connection cn = Database.getConnection()) {
            int updated = repo.markPendingAsSentDemo(cn);
            return Map.of(
                "message", "Notificaciones marcadas como enviadas en modo demo.",
                "updated", updated,
                "mode", "SENT_DEMO"
            );
        }
    }
}
