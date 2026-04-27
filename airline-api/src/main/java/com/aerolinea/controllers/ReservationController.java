package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.ReservationDetailDto;
import com.aerolinea.models.ReservationRequest;
import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.aerolinea.util.TicketPdfGenerator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class ReservationController extends BaseController {
    private final AirlineService service = new AirlineService();
    private static final String BASE = "/api/airline/reservations";
    private static final String BASE_SLASH = "/api/airline/reservations/";

    public void register(HttpServer server) {
        server.createContext(BASE, this::reservationsRoot);
        server.createContext(BASE_SLASH, this::reservationByCode);
    }

    private void reservationsRoot(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;

        if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            try {
                ReservationRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), ReservationRequest.class);
                HttpUtil.sendJson(exchange, 201, service.createReservation(request));
            } catch (Exception ex) {
                handleError(exchange, ex);
            }
            return;
        }

        HttpUtil.methodNotAllowed(exchange);
    }

    private void reservationByCode(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;

        String rest = HttpUtil.afterPrefix(exchange, BASE_SLASH);
        if (rest == null || rest.isBlank()) {
            HttpUtil.sendJson(exchange, 400, Map.of("error", "Debe enviar código de reserva."));
            return;
        }

        if (rest.endsWith("/cancel")) {
            String code = rest.substring(0, rest.length() - "/cancel".length());
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) { HttpUtil.methodNotAllowed(exchange); return; }
            try { HttpUtil.sendJson(exchange, 200, service.cancelReservation(code)); } catch (Exception ex) { handleError(exchange, ex); }
            return;
        }

        if (rest.endsWith("/pdf")) {
            String code = rest.substring(0, rest.length() - "/pdf".length());
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) { HttpUtil.methodNotAllowed(exchange); return; }
            try {
                ReservationDetailDto reservation = service.getReservation(code);
                byte[] pdf = TicketPdfGenerator.generate(reservation);
                HttpUtil.sendBytes(exchange, 200, pdf, "application/pdf", "boleto-" + code + ".pdf");
            } catch (Exception ex) { handleError(exchange, ex); }
            return;
        }

        if (rest.endsWith("/hotel-token")) {
            String code = rest.substring(0, rest.length() - "/hotel-token".length());
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) { HttpUtil.methodNotAllowed(exchange); return; }
            try { HttpUtil.sendJson(exchange, 200, service.createHotelToken(code)); } catch (Exception ex) { handleError(exchange, ex); }
            return;
        }

        if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            try { HttpUtil.sendJson(exchange, 200, service.getReservation(rest)); } catch (Exception ex) { handleError(exchange, ex); }
            return;
        }

        HttpUtil.methodNotAllowed(exchange);
    }
}
