package com.aerolinea.repositories;

import com.aerolinea.models.AirportDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class AirportRepository {
    public List<AirportDto> findAll(Connection cn) throws Exception {
        String sql = """
            SELECT ID, CODE, CITY, COUNTRY
            FROM AIRPORTS
            ORDER BY COUNTRY, CITY
        """;

        List<AirportDto> airports = new ArrayList<>();

        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AirportDto item = new AirportDto();
                item.id = rs.getInt("ID");
                item.code = rs.getString("CODE");
                item.city = rs.getString("CITY");
                item.country = rs.getString("COUNTRY");
                airports.add(item);
            }
        }

        return airports;
    }

    public int findIdByCode(Connection cn, String code) throws Exception {
        String sql = "SELECT ID FROM AIRPORTS WHERE CODE = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("No existe aeropuerto con código " + code);
                }
                return rs.getInt("ID");
            }
        }
    }
}
