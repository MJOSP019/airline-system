package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.AdminFlightRequest;
import com.aerolinea.models.FlightCancelRequest;
import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class AdminFlightController extends BaseController {
    private final AirlineService service = new AirlineService();
    private static final String ROOT = "/api/airline/admin/flights";
    private static final String ROOT_SLASH = "/api/airline/admin/flights/";

    public void register(HttpServer server) {
        server.createContext(ROOT, this::root);
        server.createContext(ROOT_SLASH, this::byId);
    }

    private void root(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;

        try {
            if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                HttpUtil.sendJson(exchange, 200, service.listFlightsAdmin());
                return;
            }

            if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                AdminFlightRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), AdminFlightRequest.class);
                HttpUtil.sendJson(exchange, 201, service.createFlight(request));
                return;
            }

            HttpUtil.methodNotAllowed(exchange);
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }

    private void byId(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;

        try {
            String rest = HttpUtil.afterPrefix(exchange, ROOT_SLASH);
            String[] parts = rest.split("/");
            int id = Integer.parseInt(parts[0]);
            String action = parts.length > 1 ? parts[1] : "";

            if (exchange.getRequestMethod().equalsIgnoreCase("PUT") && action.isBlank()) {
                AdminFlightRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), AdminFlightRequest.class);
                service.updateFlight(id, request);
                HttpUtil.sendJson(exchange, 200, Map.of("message", "Vuelo actualizado."));
                return;
            }

            if (exchange.getRequestMethod().equalsIgnoreCase("DELETE") && action.isBlank()) {
                service.deactivateFlight(id);
                HttpUtil.sendJson(exchange, 200, Map.of("message", "Vuelo desactivado."));
                return;
            }

            if (exchange.getRequestMethod().equalsIgnoreCase("POST") && "reactivate".equalsIgnoreCase(action)) {
                service.reactivateFlight(id);
                HttpUtil.sendJson(exchange, 200, Map.of("message", "Vuelo reactivado."));
                return;
            }

            if (exchange.getRequestMethod().equalsIgnoreCase("POST") && "cancel-flight".equalsIgnoreCase(action)) {
                FlightCancelRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), FlightCancelRequest.class);
                HttpUtil.sendJson(exchange, 200, service.cancelFlightByAirline(id, request));
                return;
            }

            HttpUtil.methodNotAllowed(exchange);
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }
}
