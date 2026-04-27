package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.FlightSearchRequest;
import com.aerolinea.models.PartnerDto;
import com.aerolinea.models.ReservationRequest;
import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;

public class IntegrationController extends BaseController {
    private final AirlineService service = new AirlineService();
    private static final String BASE = "/api/airline/integration";

    public void register(HttpServer server) {
        server.createContext(BASE + "/flights/search", this::searchFlights);
        server.createContext(BASE + "/reservations", this::createReservation);
    }

    private void searchFlights(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            HttpUtil.methodNotAllowed(exchange);
            return;
        }

        try {
            PartnerDto partner = authenticate(exchange);
            FlightSearchRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), FlightSearchRequest.class);
            HttpUtil.sendJson(exchange, 200, service.searchFlightsForPartner(request, partner));
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }

    private void createReservation(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            HttpUtil.methodNotAllowed(exchange);
            return;
        }

        try {
            PartnerDto partner = authenticate(exchange);
            ReservationRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), ReservationRequest.class);
            HttpUtil.sendJson(exchange, 201, service.createReservationForPartner(request, partner));
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }

    private PartnerDto authenticate(HttpExchange exchange) throws Exception {
        String apiKey = exchange.getRequestHeaders().getFirst("X-Api-Key");
        return service.authenticatePartner(apiKey);
    }
}
