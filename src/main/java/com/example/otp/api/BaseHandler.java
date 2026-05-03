package com.example.otp.api;

import com.example.otp.exception.AppException;
import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.service.TokenService;
import com.example.otp.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public abstract class BaseHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(BaseHandler.class);
    protected final TokenService tokenService;

    protected BaseHandler(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        addCommonHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        long startedAt = System.currentTimeMillis();
        try {
            doHandle(exchange);
        } catch (AppException e) {
            logger.warn("{} {} -> {} {}", exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                    e.getStatusCode(), e.getMessage());
            sendJson(exchange, e.getStatusCode(), Map.of("error", e.getMessage()));
        } catch (Exception e) {
            logger.error("{} {} -> 500", exchange.getRequestMethod(), exchange.getRequestURI().getPath(), e);
            sendJson(exchange, 500, Map.of("error", "Internal server error"));
        } finally {
            long elapsed = System.currentTimeMillis() - startedAt;
            logger.info("{} {} completed in {} ms", exchange.getRequestMethod(), exchange.getRequestURI().getPath(), elapsed);
            exchange.close();
        }
    }

    protected abstract void doHandle(HttpExchange exchange) throws Exception;

    protected <T> T readBody(HttpExchange exchange, Class<T> clazz) throws IOException {
        return JsonUtil.fromJson(exchange.getRequestBody(), clazz);
    }

    protected void sendJson(HttpExchange exchange, int statusCode, Object body) throws IOException {
        byte[] bytes = JsonUtil.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    protected void requireMethod(HttpExchange exchange, String method) {
        if (!method.equalsIgnoreCase(exchange.getRequestMethod())) {
            throw new AppException(405, "Method not allowed");
        }
    }

    protected User requireAuth(HttpExchange exchange) {
        return tokenService.authenticate(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    protected User requireRole(HttpExchange exchange, Role role) {
        User user = requireAuth(exchange);
        if (user.getRole() != role) {
            throw new AppException(403, "Forbidden");
        }
        return user;
    }

    protected long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            throw new AppException(400, "Invalid id");
        }
    }

    private void addCommonHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Authorization,Content-Type");
    }
}
