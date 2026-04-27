package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.LoginRequest;
import com.aerolinea.models.RegisterRequest;
import com.aerolinea.models.UserRoleRequest;
import com.aerolinea.services.AuthService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class AuthController extends BaseController {
    private final AuthService service = new AuthService();

    public void register(HttpServer server) {
        server.createContext("/api/airline/auth/register", this::registerUser);
        server.createContext("/api/airline/auth/login", this::login);
        server.createContext("/api/airline/auth/users", this::users);
        server.createContext("/api/airline/auth/users/role", this::role);
    }

    private void registerUser(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            RegisterRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), RegisterRequest.class);
            HttpUtil.sendJson(exchange, 201, service.register(request));
        } catch (Exception ex) { handleError(exchange, ex); }
    }

    private void login(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            LoginRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), LoginRequest.class);
            HttpUtil.sendJson(exchange, 200, service.login(request));
        } catch (Exception ex) { handleError(exchange, ex); }
    }

    private void users(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
        try { HttpUtil.sendJson(exchange, 200, service.users()); } catch (Exception ex) { handleError(exchange, ex); }
    }

    private void role(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("PUT")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            UserRoleRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), UserRoleRequest.class);
            service.updateRole(request);
            HttpUtil.sendJson(exchange, 200, Map.of("message", "Rol actualizado."));
        } catch (Exception ex) { handleError(exchange, ex); }
    }
}
