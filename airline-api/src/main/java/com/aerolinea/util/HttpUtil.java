package com.aerolinea.util;

import com.aerolinea.config.Json;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class HttpUtil {
    private HttpUtil() {}

    public static void enableCors(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Api-Key");
    }

    public static boolean isOptions(HttpExchange exchange) { return exchange.getRequestMethod().equalsIgnoreCase("OPTIONS"); }

    public static void sendEmpty(HttpExchange exchange) throws IOException {
        enableCors(exchange); exchange.sendResponseHeaders(204, -1); exchange.close();
    }

    public static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    public static void sendJson(HttpExchange exchange, int statusCode, Object data) throws IOException {
        enableCors(exchange);
        String json = Json.mapper().writeValueAsString(data);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    public static void sendBytes(HttpExchange exchange, int statusCode, byte[] bytes, String contentType, String filename) throws IOException {
        enableCors(exchange);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        if (filename != null && !filename.isBlank()) {
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        }
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    public static void methodNotAllowed(HttpExchange exchange) throws IOException { sendJson(exchange, 405, Map.of("error", "Método no permitido")); }

    public static String path(HttpExchange exchange) { return exchange.getRequestURI().getPath(); }

    public static String afterPrefix(HttpExchange exchange, String prefix) {
        String path = path(exchange);
        if (!path.startsWith(prefix)) return "";
        return path.substring(prefix.length());
    }
}
