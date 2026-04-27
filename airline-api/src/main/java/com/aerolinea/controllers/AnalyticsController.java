package com.aerolinea.controllers;

import com.aerolinea.services.AnalyticsService;
import com.aerolinea.util.HttpUtil;
import com.aerolinea.util.QueryUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class AnalyticsController extends BaseController {
    private final AnalyticsService service = new AnalyticsService();

    public void register(HttpServer server) {
        server.createContext("/api/airline/analytics/searches", this::searches);
        server.createContext("/api/airline/analytics/searches/export", this::exportSearches);
        server.createContext("/api/airline/analytics/dashboard", this::dashboard);
    }

    private void searches(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            Map<String, String> query = QueryUtil.parse(exchange.getRequestURI().getQuery());
            int limit = Integer.parseInt(query.getOrDefault("limit", "25"));
            HttpUtil.sendJson(exchange, 200, service.latestSearches(limit));
        } catch (Exception ex) { handleError(exchange, ex); }
    }

    private void exportSearches(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            Map<String, String> query = QueryUtil.parse(exchange.getRequestURI().getQuery());
            int limit = Integer.parseInt(query.getOrDefault("limit", "25"));
            String email = query.getOrDefault("email", "");
            AnalyticsService.CsvExport export = service.exportSearchesCsv(limit, email);
            HttpUtil.sendBytes(exchange, 200, export.bytes, "text/csv; charset=UTF-8", export.filename);
        } catch (Exception ex) { handleError(exchange, ex); }
    }

    private void dashboard(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
        try { HttpUtil.sendJson(exchange, 200, service.dashboard()); } catch (Exception ex) { handleError(exchange, ex); }
    }
}
