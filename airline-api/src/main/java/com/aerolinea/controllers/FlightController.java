package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.FlightSearchRequest;
import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;

public class FlightController extends BaseController {
    private final AirlineService service = new AirlineService();
    private static final String SEARCH = "/api/airline/flights/search";
    private static final String DETAIL_PREFIX = "/api/airline/flights/";

    public void register(HttpServer server) {
        server.createContext(SEARCH, this::search);
        server.createContext(DETAIL_PREFIX, this::detail);
    }

    private void search(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            HttpUtil.methodNotAllowed(exchange);
            return;
        }

        try {
            String body = HttpUtil.readBody(exchange);
            FlightSearchRequest request = Json.mapper().readValue(body, FlightSearchRequest.class);
            HttpUtil.sendJson(exchange, 200, service.searchFlights(request));
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }

    private void detail(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            HttpUtil.methodNotAllowed(exchange);
            return;
        }
        try {
            String rest = HttpUtil.afterPrefix(exchange, DETAIL_PREFIX);
            int id = Integer.parseInt(rest);
            HttpUtil.sendJson(exchange, 200, service.getFlight(id));
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }
}
