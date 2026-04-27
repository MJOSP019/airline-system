package com.aerolinea.controllers;

import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;

public class AirportController extends BaseController {
    private final AirlineService service = new AirlineService();

    public void register(HttpServer server) {
        server.createContext("/api/airline/airports", this::airports);
    }

    private void airports(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            HttpUtil.methodNotAllowed(exchange);
            return;
        }

        try {
            HttpUtil.sendJson(exchange, 200, service.getAirports());
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }
}
