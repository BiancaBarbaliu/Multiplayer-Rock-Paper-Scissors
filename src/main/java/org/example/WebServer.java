package org.example;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class WebServer {
    private final int port;
    private final Game game;
    private HttpServer http;

    public WebServer(int port, Game game) {
        this.port = port;
        this.game = game;
    }

    public void start() throws IOException {
        long pid = ProcessHandle.current().pid();
        try {
            http = HttpServer.create(new InetSocketAddress(port), 0);
            http.createContext("/", this::handleRoot);
            http.createContext("/join", this::handleJoin);
            http.createContext("/move", this::handleMove);
            http.createContext("/status", this::handleStatus);
            http.createContext("/clearResult", this::handleClearResult);
            http.createContext("/resetGame", this::handleResetGame);
            http.setExecutor(null);
            http.start();
            System.out.println("HTTP server running on http://localhost:" + port + " (PID=" + pid + ")");
        } catch (BindException be) {
            System.err.println("Failed to bind HTTP port " + port + ": " + be.getMessage());
            System.err.println("PID=" + pid + " — run `lsof -iTCP:" + port + " -sTCP:LISTEN` to find the process and stop it.");
            System.err.println("Attempting to bind to an ephemeral port instead...");
            http = HttpServer.create(new InetSocketAddress(0), 0);
            http.createContext("/", this::handleRoot);
            http.createContext("/join", this::handleJoin);
            http.createContext("/move", this::handleMove);
            http.createContext("/status", this::handleStatus);
            http.createContext("/clearResult", this::handleClearResult);
            http.createContext("/resetGame", this::handleResetGame);
            http.setExecutor(null);
            http.start();
            int assignedPort = http.getAddress().getPort();
            System.out.println("HTTP server running on http://localhost:" + assignedPort + " (ephemeral port, PID=" + pid + ")");
        }
    }


    private void handleRoot(HttpExchange ex) throws IOException {
        String filePath = "src/main/resources/index.html";
        File file = new File(filePath);
        if (file.exists()) {
            byte[] pageBytes = java.nio.file.Files.readAllBytes(file.toPath());
            ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(200, pageBytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(pageBytes);
            }
        } else {
            ex.sendResponseHeaders(404, 0);
            ex.close();
        }
    }

private void handleJoin(HttpExchange ex) throws IOException {
    Map<String, String> q = queryToMap(ex.getRequestURI());
    String name = q.get("name");
    if (name != null) {
        name = name.trim();
    }
    if (name == null || name.isEmpty()) {
        ex.sendResponseHeaders(400, 0);
        ex.close();
        return;
    }
    int id = game.join(name);
    String response;
    if (id > 0) {
        response = String.format(
                "{\"id\":%d,\"name\":\"%s\"}",
                id,
                escapeJson(name)
        );
    } else {
        response = "{\"error\":\"game full\"}";
    }
    ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
    byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
    ex.sendResponseHeaders(200, responseBytes.length);
    try (OutputStream os = ex.getResponseBody()) {
        os.write(responseBytes);
    }
}

    private static String escapeJson(String s) {
        return s
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    private static String escapeJsonString(String s) {
        return "\"" + s
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }

    private void handleMove(HttpExchange ex) throws IOException {
        Map<String,String> q = queryToMap(ex.getRequestURI());
        int id = Integer.parseInt(q.getOrDefault("id","-1"));
        String move = q.get("move");
        String res = game.submitMove(id, move);

        ex.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
        byte[] b = res.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

private void handleStatus(HttpExchange ex) throws IOException {
    Map<String, String> q = queryToMap(ex.getRequestURI());
    int id = Integer.parseInt(q.getOrDefault("id", "-1"));
    String players = game.getPlayers();
    String scores = game.getScoresWithNames();
    String yourMove = game.getMove(id);

    String response = String.format("{\"players\":%s,\"scores\":%s,\"yourMove\":%s}",
                                      escapeJsonString(players),
                                      escapeJsonString(scores),
                                      escapeJsonString(yourMove));
    ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
    byte[] b = response.getBytes(StandardCharsets.UTF_8);
    ex.sendResponseHeaders(200, b.length);
    try (OutputStream os = ex.getResponseBody()) {
        os.write(b);
    }
}

    private void handleClearResult(HttpExchange ex) throws IOException {
        game.clearLastResult();
        String response = "{\"status\":\"ok\"}";
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        byte[] b = response.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    private void handleResetGame(HttpExchange ex) throws IOException {
        game.resetGame();
        String response = "{\"status\":\"ok\"}";
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        byte[] b = response.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    private static Map<String,String> queryToMap(URI uri) throws UnsupportedEncodingException {
        Map<String,String> map = new HashMap<>();
        String raw = uri.getRawQuery();
        if (raw == null) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf("=");
            String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
            String v = URLDecoder.decode(pair.substring(idx+1), StandardCharsets.UTF_8);
            map.put(k, v);
        }
        return map;
    }

    private void writeText(HttpExchange ex, String txt) throws IOException {
        byte[] b = txt.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

}