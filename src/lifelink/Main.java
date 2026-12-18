package lifelink;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Life Link server (Java + JDBC + MySQL).
 * Serves the web pages in web/ and the data API under /api/.
 * The matching rules are the same as the original script.js.
 */
public class Main {

    static final Path WEB = Paths.get("web");
    static final Random RND = new Random();
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US);
    static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("M/d/yyyy, h:mm:ss a", Locale.US);

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", Main::api);
        server.createContext("/", Main::staticFile);
        server.start();
        System.out.println("Life Link is running: http://localhost:" + port);
        System.out.println("Admin page:           http://localhost:" + port + "/admin.html");
    }

    // ---------------- HTTP helpers ----------------

    static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    static Map<String, String> form(HttpExchange ex) throws IOException {
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) continue;
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(key, value);
        }
        return map;
    }

    static void staticFile(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = WEB.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB.normalize()) || !Files.isRegularFile(file)) {
            send(ex, 404, "text/plain", "Not found");
            return;
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html"
                : name.endsWith(".css") ? "text/css"
                : name.endsWith(".js") ? "application/javascript"
                : "application/octet-stream";
        send(ex, 200, type, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    static void api(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            if (method.equals("GET") && path.equals("/api/state")) {
                send(ex, 200, "application/json", state());
            } else if (method.equals("POST") && path.equals("/api/donor")) {
                send(ex, 200, "application/json", addDonor(form(ex)));
            } else if (method.equals("POST") && path.equals("/api/recipient")) {
                send(ex, 200, "application/json", addRecipient(form(ex)));
            } else if (method.equals("POST") && path.equals("/api/hospital")) {
                send(ex, 200, "application/json", hospitalUpdate(form(ex)));
            } else {
                send(ex, 404, "application/json", "{\"error\":\"Not found\"}");
            }
        } catch (IllegalArgumentException e) {
            send(ex, 400, "application/json", "{\"error\":" + q(e.getMessage()) + "}");
        } catch (SQLException e) {
            send(ex, 500, "application/json", "{\"error\":" + q("Database error: " + e.getMessage()) + "}");
        }
    }

    // ---------------- Small JSON and SQL helpers ----------------

    static String q(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "") + "\"";
    }

    static String json(Object o) {
        if (o == null) return "null";
        if (o instanceof Number || o instanceof Boolean) return String.valueOf(o);
        if (o instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append(q(String.valueOf(e.getKey()))).append(":").append(json(e.getValue()));
            }
            return sb.append("}").toString();
        }
        if (o instanceof List) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object x : (List<?>) o) {
                if (!first) sb.append(",");
                first = false;
                sb.append(json(x));
            }
            return sb.append("]").toString();
        }
        return q(o.toString());
    }

    static List<Map<String, Object>> query(Connection c, String sql, Object... params) throws SQLException {
        List<Map<String, Object>> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        row.put(md.getColumnLabel(i), rs.getObject(i));
                    }
                    out.add(row);
                }
            }
        }
        return out;
    }

    static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : v.toString();
    }

    static String get(Map<String, String> f, String key) {
        String v = f.get(key);
        return v == null ? "" : v.trim();
    }

    static int ageOf(Map<String, String> f) {
        try {
            return Integer.parseInt(get(f, "age"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid age.");
        }
    }

    static void requireFields(Map<String, String> f, String... keys) {
        for (String k : keys) {
            if (get(f, k).isEmpty()) throw new IllegalArgumentException("Please fill in all the fields.");
        }
    }

    // ---------------- Reading the state ----------------

    static String state() throws SQLException {
        try (Connection c = Db.get()) {
            createMatches(c);

            Map<String, Object> s = new LinkedHashMap<>();
            s.put("donors", query(c,
                    "SELECT id, name, age, gender, blood, organ, medical, id_proof AS idProof, phone, location, status "
                    + "FROM donors ORDER BY seq"));
            s.put("recipients", query(c,
                    "SELECT id, name, age, gender, blood, organ, cond_level AS `condition`, phone, location "
                    + "FROM recipients ORDER BY seq"));

            List<Map<String, Object>> matches = query(c,
                    "SELECT id, donor_id AS donorId, recipient_id AS recipientId, donor_name AS donorName, "
                    + "recipient_name AS recipientName, organ, blood, match_percent AS matchPercent, "
                    + "match_status AS matchStatus, match_reasons AS reasonsRaw, readiness, "
                    + "admin_status AS adminStatus, hospital_status AS hospitalStatus, "
                    + "hospital_comments AS hospitalComments, document_request AS documentRequest, "
                    + "match_date AS date FROM matches ORDER BY seq");
            for (Map<String, Object> m : matches) {
                List<String> reasons = new ArrayList<>();
                for (String r : str(m, "reasonsRaw").split("\\|")) {
                    if (!r.isEmpty()) reasons.add(r);
                }
                m.remove("reasonsRaw");
                m.put("matchReasons", reasons);
            }
            s.put("matches", matches);

            s.put("notifications", query(c,
                    "SELECT message, created AS date FROM notifications ORDER BY id DESC LIMIT 8"));
            return json(s);
        }
    }

    // ---------------- Registration and hospital review ----------------

    static String addDonor(Map<String, String> f) throws SQLException {
        requireFields(f, "name", "gender", "blood", "organ", "medical", "location");
        String phone = get(f, "phone");
        String idProof = get(f, "idProof");
        if (!phone.matches("\\d{10}")) throw new IllegalArgumentException("Please enter a valid 10 digit phone number.");
        if (!idProof.matches("\\d{12}")) throw new IllegalArgumentException("Please enter a valid 12 digit Aadhaar / Government ID.");
        int age = ageOf(f);

        try (Connection c = Db.get()) {
            String id = "D" + (10000 + RND.nextInt(90000));
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO donors (id, name, age, gender, blood, organ, medical, id_proof, phone, location, status) "
                    + "VALUES (?,?,?,?,?,?,?,?,?,?,'Available')")) {
                ps.setString(1, id);
                ps.setString(2, get(f, "name"));
                ps.setInt(3, age);
                ps.setString(4, get(f, "gender"));
                ps.setString(5, get(f, "blood"));
                ps.setString(6, get(f, "organ"));
                ps.setString(7, get(f, "medical"));
                ps.setString(8, idProof);
                ps.setString(9, phone);
                ps.setString(10, get(f, "location"));
                ps.executeUpdate();
            }
            createMatches(c);
            addNotification(c, "New donor registered: " + get(f, "name"));
        }
        return state();
    }

    static String addRecipient(Map<String, String> f) throws SQLException {
        requireFields(f, "name", "gender", "blood", "organ", "condition", "location");
        String phone = get(f, "phone");
        if (!phone.matches("\\d{10}")) throw new IllegalArgumentException("Please enter a valid 10 digit phone number.");
        int age = ageOf(f);

        try (Connection c = Db.get()) {
            String id = "R" + (10000 + RND.nextInt(90000));
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO recipients (id, name, age, gender, blood, organ, cond_level, phone, location) "
                    + "VALUES (?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, id);
                ps.setString(2, get(f, "name"));
                ps.setInt(3, age);
                ps.setString(4, get(f, "gender"));
                ps.setString(5, get(f, "blood"));
                ps.setString(6, get(f, "organ"));
                ps.setString(7, get(f, "condition"));
                ps.setString(8, phone);
                ps.setString(9, get(f, "location"));
                ps.executeUpdate();
            }
            createMatches(c);
            addNotification(c, "New recipient request added: " + get(f, "name") + " (" + get(f, "condition") + ")");
        }
        return state();
    }

    static String hospitalUpdate(Map<String, String> f) throws SQLException {
        String id = get(f, "id");
        String status = get(f, "status");
        String comments = get(f, "comments");
        List<String> allowed = Arrays.asList("Pending Review", "Approved", "Rejected", "Need More Details");
        if (!allowed.contains(status)) throw new IllegalArgumentException("Invalid hospital status.");

        String documentRequest = "";
        if (status.equals("Need More Details")) {
            documentRequest = comments.isEmpty() ? "Additional medical documents required" : comments;
        }

        try (Connection c = Db.get()) {
            String donorId = null;
            try (PreparedStatement ps = c.prepareStatement("SELECT donor_id FROM matches WHERE id = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Match not found.");
                    donorId = rs.getString(1);
                }
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE matches SET hospital_status = ?, hospital_comments = ?, document_request = ? WHERE id = ?")) {
                ps.setString(1, status);
                ps.setString(2, comments);
                ps.setString(3, documentRequest);
                ps.setString(4, id);
                ps.executeUpdate();
            }

            if (status.equals("Rejected")) {
                try (PreparedStatement ps = c.prepareStatement("UPDATE donors SET status = 'Available' WHERE id = ?")) {
                    ps.setString(1, donorId);
                    ps.executeUpdate();
                }
            }

            addNotification(c, "Hospital updated " + id + " as " + status);
        }
        return state();
    }

    // ---------------- Matching (same rules as script.js) ----------------

    static void createMatches(Connection c) throws SQLException {
        List<Map<String, Object>> donors = query(c,
                "SELECT id, name, age, blood, organ, medical, location, status FROM donors ORDER BY seq");
        List<Map<String, Object>> recipients = query(c,
                "SELECT id, name, blood, organ, cond_level AS cond, location FROM recipients ORDER BY seq");
        List<Map<String, Object>> matches = query(c,
                "SELECT donor_id AS donorId, recipient_id AS recipientId, hospital_status AS hospitalStatus FROM matches");

        for (Map<String, Object> r : recipients) {
            for (Map<String, Object> d : donors) {
                if (canMatch(d, r) && !matchExists(matches, str(d, "id"), str(r, "id"))) {
                    Det det = details(d, r);
                    String matchId = "M" + (10000 + RND.nextInt(90000));

                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO matches (id, donor_id, recipient_id, donor_name, recipient_name, organ, blood, "
                            + "match_percent, match_status, match_reasons, readiness, admin_status, hospital_status, "
                            + "hospital_comments, document_request, match_date) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                        ps.setString(1, matchId);
                        ps.setString(2, str(d, "id"));
                        ps.setString(3, str(r, "id"));
                        ps.setString(4, str(d, "name"));
                        ps.setString(5, str(r, "name"));
                        ps.setString(6, str(r, "organ"));
                        ps.setString(7, str(r, "blood"));
                        ps.setInt(8, det.score);
                        ps.setString(9, det.status);
                        ps.setString(10, String.join("|", det.reasons));
                        ps.setString(11, "Ready for Hospital Review");
                        ps.setString(12, "Donor Reserved");
                        ps.setString(13, "Pending Review");
                        ps.setString(14, "");
                        ps.setString(15, "");
                        ps.setString(16, LocalDateTime.now().format(DATE));
                        ps.executeUpdate();
                    }

                    try (PreparedStatement ps = c.prepareStatement("UPDATE donors SET status = 'Reserved' WHERE id = ?")) {
                        ps.setString(1, str(d, "id"));
                        ps.executeUpdate();
                    }
                    d.put("status", "Reserved");

                    Map<String, Object> created = new HashMap<>();
                    created.put("donorId", str(d, "id"));
                    created.put("recipientId", str(r, "id"));
                    created.put("hospitalStatus", "Pending Review");
                    matches.add(created);

                    addNotification(c, "Match created: " + str(d, "name") + " with " + str(r, "name")
                            + " (" + det.score + "% - " + det.status + ")");
                    break;
                }
            }
        }
    }

    static boolean canMatch(Map<String, Object> d, Map<String, Object> r) {
        return str(d, "blood").equals(str(r, "blood"))
                && str(d, "organ").equals(str(r, "organ"))
                && str(d, "status").equals("Available")
                && str(d, "medical").equals("Fit");
    }

    static boolean matchExists(List<Map<String, Object>> matches, String donorId, String recipientId) {
        for (Map<String, Object> m : matches) {
            boolean sameDonorOrRecipient = str(m, "donorId").equals(donorId) || str(m, "recipientId").equals(recipientId);
            if (sameDonorOrRecipient && !str(m, "hospitalStatus").equals("Rejected")) return true;
        }
        return false;
    }

    static class Det {
        int score;
        String status;
        List<String> reasons = new ArrayList<>();
    }

    static Det details(Map<String, Object> d, Map<String, Object> r) {
        Det det = new Det();
        int score = 0;

        if (str(d, "blood").equals(str(r, "blood"))) {
            score += 30;
            det.reasons.add("Blood group matched");
        }
        if (str(d, "organ").equals(str(r, "organ"))) {
            score += 30;
            det.reasons.add("Organ type matched");
        }
        if (str(d, "location").toLowerCase().equals(str(r, "location").toLowerCase())) {
            score += 15;
            det.reasons.add("Same location");
        } else {
            score += 5;
            det.reasons.add("Different location");
        }

        String cond = str(r, "cond");
        score += priority(cond);
        det.reasons.add("Priority: " + cond);

        int age = Integer.parseInt(str(d, "age"));
        if (age <= 45) {
            score += 10;
            det.reasons.add("Donor age is suitable");
        } else {
            score += 5;
            det.reasons.add("Donor age needs review");
        }

        det.score = score;
        det.status = score >= 90 ? "Strong Match" : score >= 75 ? "Good Match" : "Needs Review";
        return det;
    }

    static int priority(String condition) {
        switch (condition) {
            case "Critical": return 15;
            case "High": return 10;
            case "Medium": return 8;
            default: return 5;
        }
    }

    static void addNotification(Connection c, String message) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO notifications (message, created) VALUES (?, ?)")) {
            ps.setString(1, message);
            ps.setString(2, LocalDateTime.now().format(DATETIME));
            ps.executeUpdate();
        }
    }
}
