package com.aerolinea.services;

import com.aerolinea.config.Database;
import com.aerolinea.models.*;
import com.aerolinea.repositories.UserRepository;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

public class AuthService {
    private final UserRepository repo = new UserRepository();

    public UserDto register(RegisterRequest request) throws Exception {
        validateRegister(request);
        try (Connection cn = Database.getConnection()) {
            if (repo.findByEmail(cn, request.email) != null) throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
            return repo.insert(cn, request);
        }
    }

    public LoginResponse login(LoginRequest request) throws Exception {
        if (request == null || blank(request.email) || blank(request.password)) throw new IllegalArgumentException("Debe enviar correo y contraseña.");
        try (Connection cn = Database.getConnection()) {
            if (!repo.passwordMatches(cn, request.email, request.password)) throw new AirlineService.UnauthorizedException("Credenciales inválidas.");
            UserDto user = repo.findByEmail(cn, request.email);
            LoginResponse response = new LoginResponse();
            response.user = user;
            response.token = "DEMO-" + user.role + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            return response;
        }
    }

    public List<UserDto> users() throws Exception {
        try (Connection cn = Database.getConnection()) { return repo.findAll(cn); }
    }

    public void updateRole(UserRoleRequest request) throws Exception {
        if (request == null || request.userId <= 0 || blank(request.role)) throw new IllegalArgumentException("Debe enviar usuario y rol.");
        String role = request.role.trim().toUpperCase();
        if (!(role.equals("ADMIN") || role.equals("EMPLOYEE") || role.equals("WEBSERVICE") || role.equals("REGISTERED"))) {
            throw new IllegalArgumentException("Rol no válido.");
        }
        try (Connection cn = Database.getConnection()) { repo.updateRole(cn, request.userId, role); }
    }

    private void validateRegister(RegisterRequest r) {
        if (r == null) throw new IllegalArgumentException("Debe enviar datos de registro.");
        if (blank(r.email) || blank(r.password) || blank(r.firstName) || blank(r.lastName)) throw new IllegalArgumentException("Correo, password, nombres y apellidos son obligatorios.");
        if (r.age <= 0) throw new IllegalArgumentException("Edad inválida.");
        if (blank(r.country) || blank(r.passportNumber)) throw new IllegalArgumentException("País y pasaporte son obligatorios.");
        if (!"AERO2026".equalsIgnoreCase(r.captcha == null ? "" : r.captcha.trim())) throw new IllegalArgumentException("Captcha inválido. Usa AERO2026 para la demo.");
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
}
