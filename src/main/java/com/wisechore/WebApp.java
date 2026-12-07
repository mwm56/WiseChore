package com.wisechore;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.wisechore.models.Chore;
import com.wisechore.models.Frequency;
import com.wisechore.services.ChoreService;
import com.wisechore.services.FairnessService;
import com.wisechore.services.OverdueService;
import com.wisechore.services.RotationService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One-page HTML front end that reuses the same services as ConsoleApp. */
public class WebApp {

    private static final String STYLE = """
            body { font-family: Arial, sans-serif; max-width: 900px; margin: 30px auto; padding: 0 16px; color: #222; }
            h1 { color: #2d6a4f; }
            table { border-collapse: collapse; width: 100%; margin-bottom: 24px; }
            th, td { border: 1px solid #ccc; padding: 8px; text-align: left; }
            th { background: #e9f5ee; }
            .status-overdue { color: #b00020; font-weight: bold; }
            .status-pending { color: #8a6d00; }
            .status-completed { color: #2d6a4f; }
            .message { padding: 10px; margin-bottom: 16px; border-radius: 4px; }
            .ok { background: #e3f6e8; border: 1px solid #2d6a4f; }
            .error { background: #fde7e9; border: 1px solid #b00020; }
            form.add label { display: block; margin: 8px 0; }
            input, select { padding: 6px; margin-left: 6px; }
            button, a.button { background: #2d6a4f; color: white; border: none; padding: 8px 14px;
                border-radius: 4px; cursor: pointer; text-decoration: none; font-size: 14px; }
            """;

    private final ChoreService choreService;
    private final RotationService rotationService;
    private final OverdueService overdueService;
    private final FairnessService fairnessService;
    private final int port;

    public WebApp(ChoreService choreService, RotationService rotationService,
                  OverdueService overdueService, FairnessService fairnessService, int port) {
        this.choreService = choreService;
        this.rotationService = rotationService;
        this.overdueService = overdueService;
        this.fairnessService = fairnessService;
        this.port = port;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", port), 0);
        server.createContext("/", this::handle);
        server.start();
        System.out.println("WiseChore web app running at http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.");
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (path.equals("/") && method.equals("GET")) {
                showPage(exchange);
            } else if (path.equals("/add") && method.equals("POST")) {
                addChore(exchange);
            } else if (path.equals("/done") && method.equals("POST")) {
                markDone(exchange);
            } else {
                sendHtml(exchange, 404, "<p>Page not found.</p>");
            }
        } catch (RuntimeException e) {
            sendHtml(exchange, 500, "<p>Something went wrong: " + escape(String.valueOf(e.getMessage())) + "</p>");
        }
    }

    private void showPage(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseParams(exchange.getRequestURI().getRawQuery());
        overdueService.refreshOverdueStatuses();
        List<Chore> chores = choreService.listChoresByDueDate();

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"><title>WiseChore</title><style>")
                .append(STYLE).append("</style></head><body>");
        html.append("<h1>WiseChore</h1>");

        String message = query.get("msg");
        if (message != null) {
            String cssClass = "1".equals(query.get("ok")) ? "ok" : "error";
            html.append("<div class=\"message ").append(cssClass).append("\">")
                    .append(escape(message)).append("</div>");
        }

        html.append("<h2>Chores</h2>");
        html.append("<table><tr><th>#</th><th>Chore</th><th>Frequency</th><th>Assigned to</th>")
                .append("<th>Due</th><th>Status</th><th></th></tr>");
        if (chores.isEmpty()) {
            html.append("<tr><td colspan=\"7\">No chores yet. Add one below.</td></tr>");
        }
        int number = 1;
        for (Chore chore : chores) {
            html.append("<tr><td>").append(number++).append("</td>")
                    .append("<td>").append(escape(chore.getName())).append("</td>")
                    .append("<td>").append(chore.getFrequency()).append("</td>")
                    .append("<td>").append(escape(chore.getCurrentRoommate())).append("</td>")
                    .append("<td>").append(chore.getNextDueDate()).append("</td>")
                    .append("<td class=\"status-").append(chore.getStatus().name().toLowerCase()).append("\">")
                    .append(chore.getStatus()).append("</td>")
                    .append("<td><form method=\"post\" action=\"/done\">")
                    .append("<input type=\"hidden\" name=\"id\" value=\"").append(escape(chore.getId())).append("\">")
                    .append("<button type=\"submit\">Mark done</button></form></td></tr>");
        }
        html.append("</table>");

        html.append("<h2>Add chore</h2>");
        html.append("<form class=\"add\" method=\"post\" action=\"/add\">");
        html.append("<label>Chore name: <input type=\"text\" name=\"name\" required></label>");
        html.append("<label>Frequency: <select name=\"frequency\">");
        for (Frequency frequency : Frequency.values()) {
            String label = frequency.name().charAt(0) + frequency.name().substring(1).toLowerCase();
            html.append("<option value=\"").append(frequency.name()).append("\">").append(label).append("</option>");
        }
        html.append("</select></label>");
        html.append("<label>Roommates in rotation order (comma-separated, first is assigned first): ")
                .append("<input type=\"text\" name=\"roommates\" size=\"30\" placeholder=\"Alex, Sam, Jo\" required></label>");
        html.append("<label>First due date: <input type=\"date\" name=\"due\" required></label>");
        html.append("<button type=\"submit\">Add chore</button></form>");

        html.append("<h2>Fairness</h2>");
        html.append("<p><a class=\"button\" href=\"/?fairness=1\">Fairness summary</a></p>");
        if ("1".equals(query.get("fairness"))) {
            appendFairness(html);
        }

        html.append("</body></html>");
        sendHtml(exchange, 200, html.toString());
    }

    private void appendFairness(StringBuilder html) {
        Map<String, Integer> counts = fairnessService.completionCounts(null);
        if (counts.isEmpty()) {
            html.append("<p>No completed chores yet. Mark a chore done first.</p>");
            return;
        }
        Map<String, Double> percents = fairnessService.fairnessPercentages();
        html.append("<table><tr><th>Roommate</th><th>Completed</th><th>Share</th></tr>");
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            html.append("<tr><td>").append(escape(entry.getKey())).append("</td>")
                    .append("<td>").append(entry.getValue()).append("</td>")
                    .append("<td>").append(String.format("%.1f%%", percents.get(entry.getKey()))).append("</td></tr>");
        }
        html.append("</table>");
    }

    private void addChore(HttpExchange exchange) throws IOException {
        Map<String, String> form = parseParams(readBody(exchange));
        LocalDate dueDate;
        try {
            dueDate = LocalDate.parse(form.getOrDefault("due", "").trim());
        } catch (DateTimeParseException e) {
            redirect(exchange, "Error: due date must look like 2026-11-15.", false);
            return;
        }
        try {
            Frequency frequency = Frequency.valueOf(form.getOrDefault("frequency", ""));
            Chore chore = choreService.addChore(form.getOrDefault("name", ""), frequency,
                    Arrays.asList(form.getOrDefault("roommates", "").split(",")), dueDate);
            redirect(exchange, "Added: " + chore.getName() + " (assigned to " + chore.getCurrentRoommate() + ")", true);
        } catch (IllegalArgumentException e) {
            redirect(exchange, "Error: " + e.getMessage(), false);
        }
    }

    private void markDone(HttpExchange exchange) throws IOException {
        Map<String, String> form = parseParams(readBody(exchange));
        try {
            Chore updated = rotationService.markDone(form.getOrDefault("id", ""));
            redirect(exchange, "Done! '" + updated.getName() + "' is now assigned to "
                    + updated.getCurrentRoommate() + ", due " + updated.getNextDueDate() + ".", true);
        } catch (RuntimeException e) {
            redirect(exchange, "Error: " + e.getMessage(), false);
        }
    }

    private String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private Map<String, String> parseParams(String raw) {
        Map<String, String> params = new HashMap<>();
        if (raw == null || raw.isEmpty()) return params;
        for (String pair : raw.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            params.put(key, value);
        }
        return params;
    }

    private void redirect(HttpExchange exchange, String message, boolean success) throws IOException {
        String location = "/?msg=" + URLEncoder.encode(message, StandardCharsets.UTF_8)
                + "&ok=" + (success ? "1" : "0");
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
        exchange.close();
    }

    private void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(bytes);
        }
    }

    private String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}