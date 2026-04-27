package com.aerolinea.controllers;

import com.aerolinea.services.NotificationService;
import com.aerolinea.util.HttpUtil;
import com.aerolinea.util.QueryUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class NotificationController extends BaseController {
    private final NotificationService service = new NotificationService();

    public void register(HttpServer server) {
        server.createContext("/api/airline/notifications", this::notifications);
        server.createContext("/api/airline/notifications/send-pending", this::sendPending);
    }

    private void notifications(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            Map<String, String> query = QueryUtil.parse(exchange.getRequestURI().getQuery());
            int limit = Integer.parseInt(query.getOrDefault("limit", "25"));
            HttpUtil.sendJson(exchange, 200, service.latest(limit));
        } catch (Exception ex) { handleError(exchange, ex); }
    }

    private void sendPending(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) { HttpUtil.methodNotAllowed(exchange); return; }
        try { HttpUtil.sendJson(exchange, 200, service.sendPendingDemo()); } catch (Exception ex) { handleError(exchange, ex); }
    }
}
