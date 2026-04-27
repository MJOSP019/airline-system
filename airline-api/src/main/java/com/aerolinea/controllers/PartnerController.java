package com.aerolinea.controllers;

import com.aerolinea.config.Json;
import com.aerolinea.models.PartnerRequest;
import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.util.Map;

public class PartnerController extends BaseController {
    private final AirlineService service = new AirlineService();
    private static final String ROOT = "/api/airline/admin/partners";
    private static final String ROOT_SLASH = "/api/airline/admin/partners/";

    public void register(HttpServer server) {
        server.createContext(ROOT, this::root);
        server.createContext(ROOT_SLASH, this::byId);
    }

    private void root(HttpExchange exchange) throws IOException {
        if (preflight(exchange)) return;

        try {
            if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                HttpUtil.sendJson(exchange, 200, service.listPartners());
                return;
            }

            if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                PartnerRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), PartnerRequest.class);
                HttpUtil.sendJson(exchange, 201, service.createPartner(request));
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
            String idValue = HttpUtil.afterPrefix(exchange, ROOT_SLASH);
            int id = Integer.parseInt(idValue);

            if (exchange.getRequestMethod().equalsIgnoreCase("PUT")) {
                PartnerRequest request = Json.mapper().readValue(HttpUtil.readBody(exchange), PartnerRequest.class);
                service.updatePartner(id, request);
                HttpUtil.sendJson(exchange, 200, Map.of("message", "Partner actualizado."));
                return;
            }

            if (exchange.getRequestMethod().equalsIgnoreCase("DELETE")) {
                service.deactivatePartner(id);
                HttpUtil.sendJson(exchange, 200, Map.of("message", "Partner desactivado."));
                return;
            }

            HttpUtil.methodNotAllowed(exchange);
        } catch (Exception ex) {
            handleError(exchange, ex);
        }
    }
}
