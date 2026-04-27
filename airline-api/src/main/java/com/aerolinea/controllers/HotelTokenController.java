package com.aerolinea.controllers;

import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class HotelTokenController extends BaseController {
    private final AirlineService service = new AirlineService();
    private static final String PREFIX = "/api/airline/hotel-tokens/";

    public void register(HttpServer server) { server.createContext(PREFIX, this::byToken); }

    private void byToken(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
        try {
            String token = HttpUtil.afterPrefix(exchange, PREFIX);
            if (token == null || token.isBlank()) { HttpUtil.sendJson(exchange, 400, Map.of("error", "Debe enviar token.")); return; }
            HttpUtil.sendJson(exchange, 200, service.validateHotelToken(token));
        } catch (Exception ex) { handleError(exchange, ex); }
    }
}
