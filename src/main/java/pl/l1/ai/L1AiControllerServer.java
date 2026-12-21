package pl.l1.ai;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.Executors;

public final class L1AiControllerServer {
    private static HttpServer server;

    private L1AiControllerServer() {}

    public static synchronized boolean start() {
        if (server != null) return true;
        try {
            int port = L1AiConfig.get().controllerPort;
            HttpServer candidate = HttpServer.create(
                    new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
            candidate.createContext("/status", exchange -> {
                if (!authorized(exchange)) return;
                if (!"GET".equals(exchange.getRequestMethod())) {
                    reply(exchange, 405, "{\"error\":\"Use GET\"}");
                    return;
                }
                JsonObject result = new JsonObject();
                result.addProperty("name", L1AiConfig.get().companionName);
                result.addProperty("status", L1AiState.getStatus().name());
                result.addProperty("detail", L1AiState.getDetail());
                result.addProperty("in_game", L1AiState.isInGame());
                result.addProperty("queued_tasks", L1AiTaskEngine.queuedTasks());
                result.addProperty("moving", L1AiTaskEngine.isMoving());
                result.addProperty("last_controller_contact", L1AiState.getLastControllerContact());
                reply(exchange, 200, result.toString());
            });
            candidate.createContext("/heartbeat", exchange -> {
                if (!authorized(exchange)) return;
                if (!"POST".equals(exchange.getRequestMethod())) {
                    reply(exchange, 405, "{\"error\":\"Use POST\"}");
                    return;
                }
                L1AiState.controllerHeartbeat();
                reply(exchange, 200, "{\"ok\":true}");
            });
            candidate.createContext("/task", exchange -> {
                if (!authorized(exchange)) return;
                if (!"POST".equals(exchange.getRequestMethod())) {
                    reply(exchange, 405, "{\"error\":\"Use POST\"}");
                    return;
                }
                try {
                    byte[] body = exchange.getRequestBody().readNBytes(8193);
                    if (body.length > 8192) {
                        reply(exchange, 413, "{\"error\":\"Payload too large\"}");
                        return;
                    }
                    JsonObject task = JsonParser.parseString(
                            new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (!L1AiTaskEngine.enqueue(task)) {
                        reply(exchange, 400, "{\"error\":\"Invalid or unsupported task\"}");
                        return;
                    }
                    L1AiState.controllerHeartbeat();
                    reply(exchange, 202, "{\"accepted\":true,\"queued\":" +
                            L1AiTaskEngine.queuedTasks() + "}");
                } catch (RuntimeException exception) {
                    reply(exchange, 400, "{\"error\":\"Invalid JSON task\"}");
                }
            });
            candidate.createContext("/stop", exchange -> {
                if (!authorized(exchange)) return;
                if (!"POST".equals(exchange.getRequestMethod())) {
                    reply(exchange, 405, "{\"error\":\"Use POST\"}");
                    return;
                }
                L1AiTaskEngine.stop();
                L1AiState.setStatus(L1AiState.Status.WAITING_FOR_CONTROLLER, "Tasks stopped");
                reply(exchange, 200, "{\"stopped\":true}");
            });
            candidate.setExecutor(Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "L1-AI-Controller");
                thread.setDaemon(true);
                return thread;
            }));
            candidate.start();
            server = candidate;
            L1AiState.setStatus(L1AiState.Status.WAITING_FOR_CONTROLLER,
                    "API listening on 127.0.0.1:" + port);
            L1AiClient.LOGGER.info("L1-AI local controller API listening on 127.0.0.1:{}", port);
            return true;
        } catch (IOException | RuntimeException exception) {
            server = null;
            L1AiState.setStatus(L1AiState.Status.ERROR, "Could not start local API: " + exception.getMessage());
            L1AiClient.LOGGER.error("Could not start L1-AI controller API.", exception);
            return false;
        }
    }

    public static synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        L1AiTaskEngine.stop();
        L1AiState.setStatus(L1AiState.Status.OFFLINE, "Controller API stopped");
    }

    public static synchronized boolean isRunning() { return server != null; }

    private static boolean authorized(HttpExchange exchange) throws IOException {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        String expected = "Bearer " + L1AiConfig.get().controllerToken;
        if (header != null && MessageDigest.isEqual(
                header.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8))) {
            return true;
        }
        reply(exchange, 401, "{\"error\":\"Unauthorized\"}");
        return false;
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}