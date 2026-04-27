package com.aerolinea.repositories;

import com.aerolinea.models.PartnerDto;
import com.aerolinea.models.PartnerRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class PartnerRepository {
    public List<PartnerDto> findAll(Connection cn) throws Exception {
        String sql = """
            SELECT ID, PARTNER_CODE, NAME, API_KEY, DISCOUNT_PERCENT, CONTACT_EMAIL, IS_ACTIVE,
                   CALLBACK_URL
            FROM AIRLINE_PARTNERS
            ORDER BY NAME
        """;

        List<PartnerDto> partners = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) partners.add(map(rs));
        }
        return partners;
    }

    public PartnerDto findByApiKey(Connection cn, String apiKey) throws Exception {
        String sql = """
            SELECT ID, PARTNER_CODE, NAME, API_KEY, DISCOUNT_PERCENT, CONTACT_EMAIL, IS_ACTIVE,
                   CALLBACK_URL
            FROM AIRLINE_PARTNERS
            WHERE API_KEY = ? AND IS_ACTIVE = 1
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, apiKey);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public PartnerDto findByCode(Connection cn, String partnerCode) throws Exception {
        String sql = """
            SELECT ID, PARTNER_CODE, NAME, API_KEY, DISCOUNT_PERCENT, CONTACT_EMAIL, IS_ACTIVE,
                   CALLBACK_URL
            FROM AIRLINE_PARTNERS
            WHERE PARTNER_CODE = ? AND IS_ACTIVE = 1
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, partnerCode);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public PartnerDto create(Connection cn, PartnerRequest request) throws Exception {
        String sql = """
            INSERT INTO AIRLINE_PARTNERS
            (PARTNER_CODE, NAME, API_KEY, DISCOUNT_PERCENT, CONTACT_EMAIL, CALLBACK_URL, IS_ACTIVE)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, request.partnerCode);
            ps.setString(2, request.name);
            ps.setString(3, request.apiKey);
            ps.setBigDecimal(4, request.discountPercent);
            ps.setString(5, request.contactEmail);
            ps.setString(6, request.callbackUrl);
            ps.setInt(7, request.active ? 1 : 0);
            ps.executeUpdate();
        }
        return findByCode(cn, request.partnerCode);
    }

    public void update(Connection cn, int id, PartnerRequest request) throws Exception {
        String sql = """
            UPDATE AIRLINE_PARTNERS
            SET PARTNER_CODE = ?, NAME = ?, API_KEY = ?, DISCOUNT_PERCENT = ?, CONTACT_EMAIL = ?, CALLBACK_URL = ?, IS_ACTIVE = ?
            WHERE ID = ?
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, request.partnerCode);
            ps.setString(2, request.name);
            ps.setString(3, request.apiKey);
            ps.setBigDecimal(4, request.discountPercent);
            ps.setString(5, request.contactEmail);
            ps.setString(6, request.callbackUrl);
            ps.setInt(7, request.active ? 1 : 0);
            ps.setInt(8, id);
            ps.executeUpdate();
        }
    }

    public void deactivate(Connection cn, int id) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE AIRLINE_PARTNERS SET IS_ACTIVE = 0 WHERE ID = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private PartnerDto map(ResultSet rs) throws Exception {
        PartnerDto item = new PartnerDto();
        item.id = rs.getInt("ID");
        item.partnerCode = rs.getString("PARTNER_CODE");
        item.name = rs.getString("NAME");
        item.apiKey = rs.getString("API_KEY");
        item.discountPercent = rs.getBigDecimal("DISCOUNT_PERCENT");
        item.contactEmail = rs.getString("CONTACT_EMAIL");
        try { item.callbackUrl = rs.getString("CALLBACK_URL"); } catch (Exception ignored) { item.callbackUrl = null; }
        item.active = rs.getInt("IS_ACTIVE") == 1;
        return item;
    }
}
