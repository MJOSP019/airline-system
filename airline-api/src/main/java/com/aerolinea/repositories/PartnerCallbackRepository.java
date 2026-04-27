package com.aerolinea.repositories;

import com.aerolinea.models.PartnerDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

public class PartnerCallbackRepository {
    public void logForPartners(Connection cn, List<PartnerDto> partners, String eventType, String relatedCode, String payload) {
        if (partners == null || partners.isEmpty()) return;

        String sql = """
            INSERT INTO PARTNER_CALLBACK_LOGS
            (PARTNER_CODE, EVENT_TYPE, RELATED_CODE, CALLBACK_URL, PAYLOAD, STATUS)
            VALUES (?, ?, ?, ?, ?, 'SIMULATED')
        """;

        for (PartnerDto partner : partners) {
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setString(1, partner.partnerCode);
                ps.setString(2, eventType);
                ps.setString(3, relatedCode);
                ps.setString(4, partner.callbackUrl);
                ps.setString(5, payload);
                ps.executeUpdate();
            } catch (Exception ex) {
                System.out.println("Aviso: no se pudo registrar callback para partner " + partner.partnerCode + ": " + ex.getMessage());
            }
        }
    }
}
