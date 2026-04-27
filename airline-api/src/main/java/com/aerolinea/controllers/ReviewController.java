package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.FlightReviewRequest;
import com.aerolinea.services.ReviewService;
import com.aerolinea.util.HttpUtil;
import com.aerolinea.util.QueryUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class ReviewController extends BaseController {
    private final ReviewService service = new ReviewService();

    public void register(HttpServer server) {
        server.createContext("/api/airline/reviews", this::reviews);
    }

    private void reviews(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;
        try {
            if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                Map<String, String> query = QueryUtil.parse(exchange.getRequestURI().getQuery());
                int flightId = Integer.parseInt(query.getOrDefault("flightId", "0"));
                HttpUtil.sendJson(exchange, 200, service.list(flightId));
                return;
            }
            if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                FlightReviewRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), FlightReviewRequest.class);
                HttpUtil.sendJson(exchange, 201, service.create(request));
                return;
            }
            HttpUtil.methodNotAllowed(exchange);
        } catch (Exception ex) { handleError(exchange, ex); }
    }
}
