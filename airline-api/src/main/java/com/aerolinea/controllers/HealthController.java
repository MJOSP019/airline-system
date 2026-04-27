package com.aerolinea.controllers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.aerolinea.util.HttpUtil;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class HealthController extends BaseController {
    public void register(HttpServer server) {
        server.createContext("/api/airline/health", this::health);
    }

    private void health(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            HttpUtil.methodNotAllowed(exchange);
            return;
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "AIRLINE_API_OK");
        response.put("architecture", "MVC simple sin Spring");
        response.put("database", "Oracle XE");
        response.put("backend", "Java");
        response.put("port", 7070);
        HttpUtil.sendJson(exchange, 200, response);
    }
}
