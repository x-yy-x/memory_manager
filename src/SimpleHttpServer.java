import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.io.*;
import java.util.HashMap;
import java.util.Map;

/**
 * 轻量级 HTTP 服务器，提供 API 和静态文件服务。
 * 使用 JDK 内置 com.sun.net.httpserver，无外部依赖。
 *
 * API 端点：
 *   GET /api/run?algorithm=fifo&seed=42     → 运行单算法模拟
 *   GET /api/compare?seed=42                 → 同时运行 FIFO+LRU
 *   GET /api/ping                            → 健康检查
 *
 * 静态文件：自动从 frontend/ 目录提供。
 */
public class SimpleHttpServer {

    public static void start(int port) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // ─── API: 运行单算法 ───
        server.createContext("/api/run", exchange -> {
            try {
                Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
                Config cfg = new Config();
                cfg.algorithm = params.getOrDefault("algorithm", "fifo");
                cfg.seed = parseInt(params.get("seed"), (int) System.currentTimeMillis());
                cfg.verbose = false;

                SimulationResult result = Simulator.simulate(cfg);
                String json = JsonSerializer.toJson(result);
                sendJson(exchange, json);
            } catch (Exception e) {
                sendError(exchange, e.getMessage());
            }
        });

        // ─── API: 运行对比 ───
        server.createContext("/api/compare", exchange -> {
            try {
                Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
                int seed = parseInt(params.get("seed"), (int) System.currentTimeMillis());

                Config fc = new Config(); fc.algorithm = "fifo"; fc.seed = seed; fc.verbose = false;
                Config lc = new Config(); lc.algorithm = "lru"; lc.seed = seed; lc.verbose = false;

                SimulationResult fr = Simulator.simulate(fc);
                SimulationResult lr = Simulator.simulate(lc);

                String json = "{\"fifo\":" + JsonSerializer.toJson(fr) + ",\"lru\":" + JsonSerializer.toJson(lr) + "}";
                sendJson(exchange, json);
            } catch (Exception e) {
                sendError(exchange, e.getMessage());
            }
        });

        // ─── API: 健康检查 ───
        server.createContext("/api/ping", exchange -> {
            sendJson(exchange, "{\"status\":\"ok\"}");
        });

        // ─── 静态文件服务 ───
        server.createContext("/", exchange -> {
            try {
                String path = exchange.getRequestURI().getPath();
                if (path.equals("/")) path = "/frontend/index.html";

                File file = new File("." + path).getCanonicalFile();
                // 安全检查：禁止跳出项目目录
                String projectRoot = new File(".").getCanonicalPath();
                if (!file.getPath().startsWith(projectRoot)) {
                    sendText(exchange, 403, "Forbidden");
                    return;
                }
                if (!file.exists() || file.isDirectory()) {
                    sendText(exchange, 404, "404 Not Found");
                    return;
                }

                String contentType = getMimeType(file.getName());
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, file.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    Files.copy(file.toPath(), os);
                }
            } catch (Exception e) {
                sendText(exchange, 500, "Internal Server Error");
            }
            exchange.close();
        });

        server.setExecutor(null);
        server.start();

        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║    请求调页存储管理方式模拟服务           ║");
        System.out.println("║                                          ║");
        System.out.printf("║  地址: http://localhost:%d%n", port);
        System.out.println("║                                          ║");
        System.out.println("║  API:                                     ║");
        System.out.println("║    /api/run?algorithm=fifo&seed=42     ║");
        System.out.println("║    /api/compare?seed=42                ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    // ─── 辅助方法 ───

    private static void sendJson(HttpExchange ex, String json) throws IOException {
        byte[] bytes = json.getBytes("UTF-8");
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private static void sendText(HttpExchange ex, int code, String text) throws IOException {
        byte[] bytes = text.getBytes("UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private static void sendError(HttpExchange ex, String msg) throws IOException {
        String json = "{\"error\":\"" + msg.replace("\"", "\\\"") + "\"}";
        sendJson(ex, json);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String param : query.split("&")) {
            String[] parts = param.split("=", 2);
            if (parts.length == 2) map.put(parts[0], parts[1]);
        }
        return map;
    }

    private static int parseInt(String val, int def) {
        if (val == null) return def;
        try { return Integer.parseInt(val); } catch (Exception e) { return def; }
    }

    private static String getMimeType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css"))  return "text/css; charset=utf-8";
        if (name.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        if (name.endsWith(".png"))  return "image/png";
        return "application/octet-stream";
    }
}
