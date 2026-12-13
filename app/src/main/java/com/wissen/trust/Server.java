package com.wissen.trust;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * HTTP server for the POC. Agent-facing endpoint: POST /api/orders (a signed order in, a decision out).
 * Everything else serves the retailer's dashboard.
 */
public final class Server {
    private final TrustEngine engine = new TrustEngine(new Policy());
    private final Path webRoot;

    Server(Path webRoot) { this.webRoot = webRoot; }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Path web = Path.of(System.getProperty("web.root", "web")).toAbsolutePath().normalize();
        Server s = new Server(web);
        HttpServer http = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        http.createContext("/", s::handle);
        http.setExecutor(Executors.newFixedThreadPool(8));
        http.start();
        System.out.println("Agentic commerce trust layer POC running at http://localhost:" + port);
    }

    private void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/")) api(ex, path.substring(4), ex.getRequestMethod());
            else serveStatic(ex, path);
        } catch (IllegalArgumentException e) {
            send(ex, 400, Json.map("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, Json.map("error", "Internal error: " + e.getClass().getSimpleName()));
        } finally {
            ex.close();
        }
    }

    private void api(HttpExchange ex, String path, String method) throws IOException {
        long now = System.currentTimeMillis();
        String[] parts = path.split("/");
        boolean get = method.equals("GET"), post = method.equals("POST");

        if (get && path.equals("/scenarios")) { send(ex, 200, Simulator.SCENARIOS); return; }
        if (get && path.equals("/agents")) { send(ex, 200, Data.AGENTS); return; }
        if (get && path.equals("/customers")) { send(ex, 200, Data.CUSTOMERS); return; }
        if (get && path.equals("/catalog")) { send(ex, 200, Data.PRODUCTS); return; }
        if (get && parts.length == 4 && parts[1].equals("catalog") && parts[3].equals("jsonld")) {
            Data.Product p = Data.product(parts[2]);
            if (p == null) send(ex, 404, Json.map("error", "No such product"));
            else send(ex, 200, p.toJsonLd());
            return;
        }
        if (path.equals("/policy")) {
            if (post) engine.policy().update(body(ex));
            send(ex, 200, engine.policy());
            return;
        }
        if (get && path.equals("/stats")) { send(ex, 200, engine.stats()); return; }
        if (get && path.equals("/audit")) {
            int limit = (int) Json.num(query(ex), "limit", 50);
            send(ex, 200, engine.auditSummary(limit));
            return;
        }
        if (post && path.equals("/reset")) { engine.reset(); send(ex, 200, Json.map("ok", true)); return; }

        // Agent-facing: evaluate a signed order
        if (post && path.equals("/orders")) {
            Map<String, Object> order = body(ex);
            order.putIfAbsent("scenario", "api");
            send(ex, 200, engine.evaluate(order, now));
            return;
        }
        // Dashboard: run a scenario (may produce several orders)
        if (post && path.equals("/simulate")) {
            String scenario = Json.str(body(ex), "scenario");
            if (scenario == null) throw new IllegalArgumentException("scenario is required");
            List<Object> results = new ArrayList<>();
            for (Map<String, Object> o : Simulator.build(scenario, now)) results.add(engine.evaluate(o, now));
            send(ex, 200, results);
            return;
        }
        // Dashboard: order builder
        if (post && path.equals("/orders/custom")) {
            send(ex, 200, engine.evaluate(Simulator.custom(body(ex), now), now));
            return;
        }
        if (parts.length >= 3 && parts[1].equals("orders")) {
            String id = parts[2];
            if (get && parts.length == 3) {
                TrustEngine.Decision d = engine.find(id);
                if (d == null) send(ex, 404, Json.map("error", "No such order"));
                else send(ex, 200, d);
                return;
            }
            if (post && parts.length == 4 && parts[3].equals("confirm")) {
                TrustEngine.Decision d = engine.resolveStepUp(id, Json.bool(body(ex), "confirmed", false));
                if (d == null) send(ex, 404, Json.map("error", "No such order"));
                else send(ex, 200, d);
                return;
            }
        }
        send(ex, 404, Json.map("error", "Not found: " + method + " /api" + path));
    }

    private void serveStatic(HttpExchange ex, String path) throws IOException {
        if (path.equals("/")) path = "/index.html";
        Path file = webRoot.resolve(path.substring(1)).normalize();
        if (!file.startsWith(webRoot) || !Files.isRegularFile(file)) {
            byte[] b = "Not found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, b.length);
            ex.getResponseBody().write(b);
            return;
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".js") ? "text/javascript; charset=utf-8"
                : name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".svg") ? "image/svg+xml" : "application/octet-stream";
        byte[] b = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

    private static Map<String, Object> body(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            String s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return s.isBlank() ? new LinkedHashMap<>() : Json.parseObject(s);
        }
    }

    private static Map<String, Object> query(HttpExchange ex) {
        Map<String, Object> m = new LinkedHashMap<>();
        String q = ex.getRequestURI().getRawQuery();
        if (q == null) return m;
        for (String kv : q.split("&")) {
            String[] p = kv.split("=", 2);
            m.put(URLDecoder.decode(p[0], StandardCharsets.UTF_8), p.length > 1 ? URLDecoder.decode(p[1], StandardCharsets.UTF_8) : "");
        }
        return m;
    }

    private static void send(HttpExchange ex, int code, Object body) throws IOException {
        byte[] b = Json.write(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }
}
