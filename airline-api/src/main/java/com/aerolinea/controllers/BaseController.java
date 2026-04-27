package com.aerolinea.controllers;

import com.aerolinea.services.AirlineService;
import com.aerolinea.util.HttpUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public abstract class BaseController {
    protected boolean preflight(HttpExchange exchange) throws IOException {
        HttpUtil.enableCors(exchange);
        if (HttpUtil.isOptions(exchange)) {
            HttpUtil.sendEmpty(exchange);
            return true;
        }
        return false;
    }

    protected void handleError(HttpExchange exchange, Exception ex) throws IOException {
        if (ex instanceof IllegalArgumentException) {
            HttpUtil.sendJson(exchange, 400, Map.of("error", ex.getMessage()));
            return;
        }

        if (ex instanceof AirlineService.NotFoundException) {
            HttpUtil.sendJson(exchange, 404, Map.of("error", ex.getMessage()));
            return;
        }

        if (ex instanceof AirlineService.UnauthorizedException) {
            HttpUtil.sendJson(exchange, 401, Map.of("error", ex.getMessage()));
            return;
        }

        HttpUtil.sendJson(exchange, 500, Map.of("error", ex.getMessage()));
    }
}
