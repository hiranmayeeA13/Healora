package com.clinic.server;

import com.clinic.exception.NotFoundException;
import com.clinic.exception.SchedulingConflictException;
import com.clinic.exception.ValidationException;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Patient;
import com.clinic.service.AppointmentManager;
import com.clinic.util.JsonUtil;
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
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Built-in Java HttpServer serving the static HTML/CSS/JS frontend and REST API endpoints.
 */
public class ClinicHttpServer {
    private final AppointmentManager manager;
    private final Path webRoot;
    private final int port;
    private HttpServer server;

    public ClinicHttpServer(AppointmentManager manager, Path webRoot, int port) {
        this.manager = manager;
        this.webRoot = webRoot;
        this.port = port;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/dashboard", this::handleDashboard);
        server.createContext("/api/patients", this::handlePatients);
        server.createContext("/api/appointments/daily", this::handleDailyAppointments);
        server.createContext("/api/appointments", this::handleAppointments);
        server.createContext("/", this::handleStaticFiles);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ---------------- API Handlers ----------------

    private void handleDashboard(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, JsonUtil.errorToJson("METHOD_NOT_ALLOWED", "Use GET."));
            return;
        }
        String payload = "{"
                + "\"doctor\":" + JsonUtil.doctorToJson(manager.getPrimaryDoctor()) + ","
                + "\"doctors\":" + JsonUtil.doctorsToJson(manager.getDoctors()) + ","
                + "\"stats\":" + JsonUtil.statsToJson(manager.getDashboardStats())
                + "}";
        sendJson(exchange, 200, payload);
    }

    private void handlePatients(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        try {
            if (("DELETE".equals(method) && path.matches("^/api/patients/[^/]+$"))
                    || ("POST".equals(method) && path.matches("^/api/patients/[^/]+/delete$"))) {
                String[] parts = path.split("/");
                String patientId = URLDecoder.decode(parts[3], StandardCharsets.UTF_8);
                Patient removed = manager.deletePatient(patientId);
                sendJson(exchange, 200, JsonUtil.patientToJson(removed));
                return;
            }

            if ("GET".equals(method)) {
                Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI().getRawQuery());
                String q = queryParams.getOrDefault("q", "");
                List<Patient> patients = manager.searchPatients(q);
                sendJson(exchange, 200, JsonUtil.patientsToJson(patients));
            } else if ("POST".equals(method)) {
                Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
                String name = body.getOrDefault("name", "");
                String ageStr = body.getOrDefault("age", "");
                String phone = body.getOrDefault("phoneNumber", "");
                boolean save = !"false".equalsIgnoreCase(body.getOrDefault("save", "true"));

                int age;
                try {
                    age = Integer.parseInt(ageStr.trim());
                } catch (NumberFormatException e) {
                    throw new ValidationException("Age must be a valid whole number.");
                }

                Patient created = manager.registerPatient(name, age, phone, save);
                String responseJson = "{\"saved\":" + save + ",\"patient\":" + JsonUtil.patientToJson(created) + ","
                        + "\"patientId\":" + JsonUtil.quote(created.getPatientId()) + ","
                        + "\"name\":" + JsonUtil.quote(created.getName()) + ","
                        + "\"age\":" + created.getAge() + ","
                        + "\"phoneNumber\":" + JsonUtil.quote(created.getPhoneNumber()) + "}";
                sendJson(exchange, save ? 201 : 200, responseJson);
            } else {
                sendJson(exchange, 405, JsonUtil.errorToJson("METHOD_NOT_ALLOWED", "Unsupported method."));
            }
        } catch (ValidationException e) {
            sendJson(exchange, 400, JsonUtil.errorToJson("VALIDATION_ERROR", e.getMessage()));
        } catch (NotFoundException e) {
            sendJson(exchange, 404, JsonUtil.errorToJson("NOT_FOUND", e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, JsonUtil.errorToJson("SERVER_ERROR", "Unexpected server error: " + e.getMessage()));
        }
    }

    private void handleDailyAppointments(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, JsonUtil.errorToJson("METHOD_NOT_ALLOWED", "Use GET."));
            return;
        }
        try {
            Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI().getRawQuery());
            String dateStr = queryParams.getOrDefault("date", LocalDate.now().toString());
            String doctorId = queryParams.getOrDefault("doctorId", "");
            LocalDate date = AppointmentManager.parseDate(dateStr);

            List<Appointment> daily = manager.getDailyAppointments(date);
            List<String> occupiedSlots = manager.getOccupiedSlotsForDate(doctorId, date);

            String payload = "{"
                    + "\"date\":" + JsonUtil.quote(date.toString()) + ","
                    + "\"appointments\":" + JsonUtil.appointmentsToJson(daily) + ","
                    + "\"occupiedSlots\":" + JsonUtil.stringListToJson(occupiedSlots)
                    + "}";
            sendJson(exchange, 200, payload);
        } catch (ValidationException e) {
            sendJson(exchange, 400, JsonUtil.errorToJson("VALIDATION_ERROR", e.getMessage()));
        }
    }

    private void handleAppointments(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        try {
            // Match POST /api/appointments/{id}/cancel
            if ("POST".equals(method) && path.matches("^/api/appointments/[^/]+/cancel$")) {
                String[] parts = path.split("/");
                String appointmentId = URLDecoder.decode(parts[3], StandardCharsets.UTF_8);
                Appointment cancelled = manager.cancelAppointment(appointmentId);
                sendJson(exchange, 200, JsonUtil.appointmentToJson(cancelled));
                return;
            }

            if ("GET".equals(method)) {
                Map<String, String> queryParams = parseQueryParams(exchange.getRequestURI().getRawQuery());
                String q = queryParams.getOrDefault("q", "");
                String dateParam = queryParams.getOrDefault("date", "").trim();
                String statusParam = queryParams.getOrDefault("status", "").trim().toUpperCase();

                LocalDate date = dateParam.isEmpty() ? null : AppointmentManager.parseDate(dateParam);
                AppointmentStatus status = null;
                if (!statusParam.isEmpty() && !"ALL".equals(statusParam)) {
                    try {
                        status = AppointmentStatus.valueOf(statusParam);
                    } catch (IllegalArgumentException e) {
                        throw new ValidationException("Invalid status filter '" + statusParam + "'.");
                    }
                }

                List<Appointment> result = manager.filterAppointments(q, date, status);
                sendJson(exchange, 200, JsonUtil.appointmentsToJson(result));
            } else if ("POST".equals(method)) {
                Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
                String patientId = body.getOrDefault("patientId", "");
                String doctorId = body.getOrDefault("doctorId", "");
                String dateStr = body.getOrDefault("date", "");
                String timeStr = body.getOrDefault("time", "");
                String reason = body.getOrDefault("reason", "");
                boolean save = !"false".equalsIgnoreCase(body.getOrDefault("save", "true"));

                Appointment created = manager.bookAppointment(patientId, doctorId, dateStr, timeStr, reason, save);
                sendJson(exchange, save ? 201 : 200, JsonUtil.appointmentToJson(created));
            } else {
                sendJson(exchange, 405, JsonUtil.errorToJson("METHOD_NOT_ALLOWED", "Unsupported method."));
            }
        } catch (ValidationException e) {
            sendJson(exchange, 400, JsonUtil.errorToJson("VALIDATION_ERROR", e.getMessage()));
        } catch (NotFoundException e) {
            sendJson(exchange, 404, JsonUtil.errorToJson("NOT_FOUND", e.getMessage()));
        } catch (SchedulingConflictException e) {
            sendJson(exchange, 409, JsonUtil.errorToJson("CONFLICT", e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, JsonUtil.errorToJson("SERVER_ERROR", "Unexpected server error: " + e.getMessage()));
        }
    }

    // ---------------- Static File Serving ----------------

    private void handleStaticFiles(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "text/plain", "Method Not Allowed");
            return;
        }
        String rawPath = exchange.getRequestURI().getPath();
        String relativePath = "/".equals(rawPath) ? "index.html" : rawPath.replaceFirst("^/+", "");
        Path resolved = webRoot.resolve(relativePath).normalize();

        if (!resolved.startsWith(webRoot) || !Files.exists(resolved) || Files.isDirectory(resolved)) {
            sendText(exchange, 404, "text/plain", "404 Not Found");
            return;
        }

        byte[] content = Files.readAllBytes(resolved);
        String contentType = detectContentType(resolved.getFileName().toString());
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(content);
        }
    }

    // ---------------- Helpers ----------------

    private boolean handleCorsPreflight(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        addCorsHeaders(exchange);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendText(HttpExchange exchange, int statusCode, String contentType, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            }
        }
        return params;
    }

    private static String detectContentType(String filename) {
        if (filename.endsWith(".html")) return "text/html";
        if (filename.endsWith(".css")) return "text/css";
        if (filename.endsWith(".js")) return "application/javascript";
        if (filename.endsWith(".json")) return "application/json";
        return "application/octet-stream";
    }
}
