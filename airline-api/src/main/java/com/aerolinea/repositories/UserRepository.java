package com.aerolinea.repositories;

import com.aerolinea.models.RegisterRequest;
import com.aerolinea.models.UserDto;
import com.aerolinea.util.SecurityUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class UserRepository {
    public UserDto findByEmail(Connection cn, String email) throws Exception {
        String sql = "SELECT * FROM AIRLINE_USERS WHERE LOWER(EMAIL) = LOWER(?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public boolean passwordMatches(Connection cn, String email, String password) throws Exception {
        String sql = """
            SELECT COUNT(*) AS TOTAL
            FROM AIRLINE_USERS
            WHERE LOWER(EMAIL) = LOWER(?)
              AND IS_ACTIVE = 1
              AND (PASSWORD_HASH = ? OR PASSWORD_HASH = ?)
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password); // compatibilidad con seeds/demo antiguos
            ps.setString(3, SecurityUtil.sha256(password));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt("TOTAL") > 0; }
        }
    }

    public UserDto insert(Connection cn, RegisterRequest request) throws Exception {
        String sql = """
            INSERT INTO AIRLINE_USERS
            (EMAIL, PASSWORD_HASH, FIRST_NAME, LAST_NAME, AGE, COUNTRY, PASSPORT_NUMBER, ROLE)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'REGISTERED')
        """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, request.email);
            ps.setString(2, SecurityUtil.sha256(request.password));
            ps.setString(3, request.firstName);
            ps.setString(4, request.lastName);
            ps.setInt(5, request.age);
            ps.setString(6, request.country);
            ps.setString(7, request.passportNumber);
            ps.executeUpdate();
        }
        return findByEmail(cn, request.email);
    }

    public List<UserDto> findAll(Connection cn) throws Exception {
        List<UserDto> users = new ArrayList<>();
        String sql = "SELECT * FROM AIRLINE_USERS ORDER BY CREATED_AT DESC";
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(map(rs));
        }
        return users;
    }

    public void updateRole(Connection cn, int id, String role) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE AIRLINE_USERS SET ROLE = ? WHERE ID = ?")) {
            ps.setString(1, role);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private UserDto map(ResultSet rs) throws Exception {
        UserDto u = new UserDto();
        u.id = rs.getInt("ID");
        u.email = rs.getString("EMAIL");
        u.firstName = rs.getString("FIRST_NAME");
        u.lastName = rs.getString("LAST_NAME");
        u.age = rs.getInt("AGE");
        u.country = rs.getString("COUNTRY");
        u.passportNumber = rs.getString("PASSPORT_NUMBER");
        u.role = rs.getString("ROLE");
        u.active = rs.getInt("IS_ACTIVE") == 1;
        u.createdAt = rs.getTimestamp("CREATED_AT").toString();
        return u;
    }
}
