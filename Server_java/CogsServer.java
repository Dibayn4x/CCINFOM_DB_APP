import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

// Cogs web server (replaces server.js and the routes folder)
// Shows the web page (cogs_ui/index.html) and answers its /api requests
// using the DAO classes. Run this, then open http://localhost:3000
public class CogsServer {

    private static final int PORT = Integer.parseInt(Optional.ofNullable(System.getenv("PORT")).orElse("3000"));
    private static final Path UI_DIR = Path.of(Optional.ofNullable(System.getenv("UI_DIR")).orElse("cogs_ui"))
                                           .toAbsolutePath().normalize();

    private final UserDAO users = new UserDAO();
    private final DeveloperDAO developers = new DeveloperDAO();
    private final GameDAO games = new GameDAO();
    private final LibraryDAO library = new LibraryDAO();
    private final FavoritesDAO favorites = new FavoritesDAO();
    private final WishlistDAO wishlist = new WishlistDAO();
    private final TransactionDAO transactions = new TransactionDAO();
    private final TransactionDetailDAO details = new TransactionDetailDAO();
    private final GameLibraryReport gameReport = new GameLibraryReport();
    private final CustomerOwnershipReport ownershipReport = new CustomerOwnershipReport();
    private final GameGenreReport genreReport = new GameGenreReport();
    private final GamePurchaseTransactionReport purchaseReport = new GamePurchaseTransactionReport();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        CogsServer app = new CogsServer();
        server.createContext("/", app::handle);
        server.start();
        System.out.println("Cogs running at http://localhost:" + PORT);
        System.out.println("Web page folder: " + UI_DIR);
    }

    // Every request comes here first
    private void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                String[] parts = path.substring(5).split("/");
                Object result = route(ex.getRequestMethod(), parts, query(ex), body(ex));
                send(ex, ex.getRequestMethod().equals("POST") ? 201 : 200, Json.write(result));
            } else {
                serveFile(ex, path);
            }
        } catch (IllegalStateException e) {                 // conflict, e.g. already exists
            send(ex, 409, error(e.getMessage()));
        } catch (IllegalArgumentException e) {              // bad input or not found
            boolean notFound = e.getMessage() != null && e.getMessage().contains("not found");
            send(ex, notFound ? 404 : 400, error(e.getMessage()));
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            send(ex, 500, error("Database error. Check that MySQL is running."));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, error("Something went wrong."));
        }
    }

    // Picks the right DAO method for each /api address
    private Object route(String method, String[] p, Map<String, String> q, Map<String, Object> b) throws SQLException {
        String what = p[0];
        int n = p.length;

        switch (what) {
            // ---------- Users ----------
            case "users" -> {
                if (method.equals("GET") && n == 1) return users.list("desc".equals(q.get("sort")), q.get("q"));
                if (method.equals("GET") && n == 2) return users.view(id(p[1]));
                if (method.equals("POST") && n == 1) { users.add(num(b, "steam_id"), str(b, "username")); return ok(); }
                if (method.equals("PUT") && n == 2) { users.rename(id(p[1]), str(b, "username")); return ok(); }
                if (method.equals("DELETE") && n == 2) { users.delete(id(p[1])); return ok(); }
            }
            // ---------- Developers ----------
            case "developers" -> {
                if (method.equals("GET") && n == 1) {
                    List<Developer> list = "published".equals(q.get("order"))
                        ? developers.listByMostPublished() : developers.listAlphabetical();
                    List<Object> out = new ArrayList<>();
                    for (Developer d : list) out.add(devMap(d));
                    return out;
                }
                if (method.equals("GET") && n == 2) {
                    Developer d = developers.view(id(p[1]));
                    Map<String, Object> m = devMap(d);
                    List<Object> gl = new ArrayList<>();
                    for (Developer.GameSummary g : d.getGames()) gl.add(map("game_id", g.gameId(), "game_name", g.gameName()));
                    m.put("games", gl);
                    return m;
                }
                if (method.equals("POST") && n == 1) {
                    developers.add(num(b, "developer_id"), str(b, "developer_name"), optNum(b, "steam_id"));
                    return ok();
                }
                if (method.equals("PUT") && n == 2) { developers.rename(id(p[1]), str(b, "developer_name")); return ok(); }
                if (method.equals("DELETE") && n == 2) { developers.delete(id(p[1])); return ok(); }
            }
            // ---------- Games ----------
            case "games" -> {
                if (method.equals("GET") && n == 1) return gameList(games.listByReleaseDate(!"oldest".equals(q.get("order"))));
                if (method.equals("GET") && n == 2) return gameMap(games.view(id(p[1])));
                if (method.equals("POST") && n == 1) {
                    games.add(num(b, "game_id"), num(b, "developer_id"), str(b, "game_name"),
                              str(b, "genre"), str(b, "status"), date(b, "release_date"));
                    return ok();
                }
                if (method.equals("PUT") && n == 3 && p[2].equals("status")) {
                    games.updateStatus(id(p[1]), str(b, "status"));
                    return ok();
                }
                if (method.equals("DELETE") && n == 3 && p[2].equals("libraries")) {
                    return map("removed", games.removeFromLibraries(id(p[1])));
                }
            }
            // ---------- User Library ----------
            case "library" -> {
                if (method.equals("GET") && n == 2) {
                    int steamId = id(p[1]);
                    List<LibraryDAO.Entry> list;
                    if (q.containsKey("start") || q.containsKey("end"))
                        list = library.filterByDateAdded(steamId, qDate(q, "start"), qDate(q, "end"));
                    else if ("date".equals(q.get("order"))) list = library.listByDateAdded(steamId);
                    else list = library.listAlphabetical(steamId);
                    List<Object> out = new ArrayList<>();
                    for (LibraryDAO.Entry e : list) out.add(map("game_id", e.gameId(), "game_name", e.gameName(),
                        "genre", e.genre(), "lib_status", e.libStatus(), "date_added", e.dateAdded()));
                    return out;
                }
                if (method.equals("POST") && n == 1) {
                    library.add(num(b, "steam_id"), num(b, "game_id"), date(b, "date_added"));
                    return ok();
                }
                if (method.equals("PUT") && n == 3) { library.updateStatus(id(p[1]), id(p[2]), str(b, "lib_status")); return ok(); }
                if (method.equals("DELETE") && n == 3) { library.delete(id(p[1]), id(p[2])); return ok(); }
            }
            // ---------- User Favorites ----------
            case "favorites" -> {
                if (method.equals("GET") && n == 2) {
                    List<Object> out = new ArrayList<>();
                    for (FavoritesDAO.Entry e : favorites.listAlphabetical(id(p[1])))
                        out.add(map("game_id", e.gameId(), "game_name", e.gameName(),
                                    "genre", e.genre(), "date_added", e.dateAdded()));
                    return out;
                }
                if (method.equals("POST") && n == 1) {
                    favorites.add(num(b, "steam_id"), num(b, "game_id"), date(b, "date_added"));
                    return ok();
                }
                if (method.equals("PUT") && n == 3) {
                    LocalDate d = date(b, "date_added");
                    if (d == null) throw new IllegalArgumentException("Date is required.");
                    favorites.updateDateAdded(id(p[1]), id(p[2]), d);
                    return ok();
                }
                if (method.equals("DELETE") && n == 3) { favorites.delete(id(p[1]), id(p[2])); return ok(); }
            }
            // ---------- User Wishlist ----------
            case "wishlist" -> {
                if (method.equals("GET") && n == 2) {
                    int steamId = id(p[1]);
                    List<WishlistDAO.Entry> list = "alpha".equals(q.get("order"))
                        ? wishlist.listAlphabetical(steamId) : wishlist.listByPriority(steamId);
                    List<Object> out = new ArrayList<>();
                    for (WishlistDAO.Entry e : list) out.add(map("game_id", e.gameId(), "game_name", e.gameName(),
                        "genre", e.genre(), "priority", e.priority(), "date_added", e.dateAdded()));
                    return out;
                }
                if (method.equals("POST") && n == 1) {
                    wishlist.add(num(b, "steam_id"), num(b, "game_id"), num(b, "priority"), date(b, "date_added"));
                    return ok();
                }
                if (method.equals("PUT") && n == 3) { wishlist.updatePriority(id(p[1]), id(p[2]), num(b, "priority")); return ok(); }
                if (method.equals("DELETE") && n == 3) { wishlist.delete(id(p[1]), id(p[2])); return ok(); }
            }
            // ---------- Transactions (Narvasa) ----------
            case "transactions" -> {
                if (method.equals("GET") && n == 1)
                    return transactions.list(qNum(q, "steam_id"), q.get("status"),
                        qDate(q, "from"), qDate(q, "to"), "id".equals(q.get("sort")));
                if (method.equals("GET") && n == 2) return transactions.view(id(p[1]));
                if (method.equals("POST") && n == 1)
                    return map("transaction_id", transactions.add(optNum(b, "steam_id"), date(b, "purchase_date"),
                        str(b, "payment_method"), str(b, "transaction_status")));
                if (method.equals("PUT") && n == 2) {
                    transactions.update(id(p[1]), str(b, "payment_method"), str(b, "transaction_status"));
                    return ok();
                }
                if (method.equals("DELETE") && n == 2) { transactions.delete(id(p[1])); return ok(); }
            }
            // ---------- Transaction details (Narvasa) ----------
            case "transaction-details" -> {
                if (method.equals("GET") && n == 3 && p[1].equals("games") && p[2].equals("list")) return details.gameList();
                if (method.equals("GET") && n == 1)
                    return details.list(qNum(q, "transaction_id"), qNum(q, "game_id"), "price".equals(q.get("sort")));
                if (method.equals("POST") && n == 1) {
                    details.add(optNum(b, "transaction_id"), optNum(b, "game_id"), String.valueOf(b.get("game_price")));
                    return ok();
                }
                if (method.equals("PUT") && n == 3) {
                    details.updatePrice(id(p[1]), id(p[2]), String.valueOf(b.get("game_price")));
                    return ok();
                }
                if (method.equals("DELETE") && n == 3) { details.delete(id(p[1]), id(p[2])); return ok(); }
            }
            // ---------- Reports ----------
            case "reports" -> {
                if (method.equals("GET") && n == 2) {
                    switch (p[1]) {
                        // genre list for the dropdowns
                        case "genres" -> {
                            TreeSet<String> genres = new TreeSet<>();
                            for (Game g : games.listByReleaseDate(true)) genres.add(g.getGenre());
                            return new ArrayList<>(genres);
                        }
                        // developer list for the dropdowns
                        case "developers" -> {
                            List<Object> out = new ArrayList<>();
                            for (Developer d : developers.listAlphabetical())
                                out.add(map("developer_id", d.getDeveloperId(), "developer_name", d.getDeveloperName()));
                            return out;
                        }
                        // Game Library Report (Aninias) + optional genre / status / developer filters
                        case "library" -> {
                            String genre = q.get("genre");
                            String status = q.containsKey("status") ? Check.status(q.get("status")) : null;
                            Integer devId = qNum(q, "developer_id");
                            List<Game> out = new ArrayList<>();
                            for (Game g : gameReport.generate(qDate(q, "start"), qDate(q, "end"))) {
                                if (genre != null && !genre.equals(g.getGenre())) continue;
                                if (status != null && !status.equals(g.getStatus())) continue;
                                if (devId != null && devId != g.getDeveloperId()) continue;
                                out.add(g);
                            }
                            return gameList(out);
                        }
                        // Game Genre Report
                        case "genre" -> {
                            List<Object> out = new ArrayList<>();
                            for (List<GameGenreReport.Row> group :
                                    genreReport.generate(qDate(q, "start"), qDate(q, "end"), q.get("genre")).values())
                                for (GameGenreReport.Row r : group)
                                    out.add(map("genre", r.genre(), "game_name", r.gameName(),
                                                "developer_name", r.developerName(), "release_date", r.releaseDate()));
                            return out;
                        }
                        // Customer Game Ownership Report (Banzon): one row per user
                        case "ownership" -> {
                            Integer steamId = qNum(q, "steam_id");
                            Map<Integer, Map<String, Object>> byUser = new LinkedHashMap<>();
                            for (CustomerOwnershipReport.Row r : ownershipReport.generate(qDate(q, "start"), qDate(q, "end"))) {
                                if (steamId != null && steamId != r.steamId()) continue;
                                Map<String, Object> u = byUser.computeIfAbsent(r.steamId(), k -> map(
                                    "steam_id", r.steamId(), "username", r.username(),
                                    "owned_games", new TreeSet<String>(), "game_count", 0));
                                @SuppressWarnings("unchecked")
                                TreeSet<String> names = (TreeSet<String>) u.get("owned_games");
                                names.add(r.gameName());
                            }
                            List<Object> out = new ArrayList<>();
                            for (Map<String, Object> u : byUser.values()) {
                                @SuppressWarnings("unchecked")
                                TreeSet<String> names = (TreeSet<String>) u.get("owned_games");
                                u.put("game_count", names.size());
                                u.put("owned_games", String.join(", ", names));
                                out.add(u);
                            }
                            return out;
                        }
                        // Game Purchase Transaction Report
                        case "purchases" -> {
                            GamePurchaseTransactionReport.Result r =
                                purchaseReport.generate(qDate(q, "start"), qDate(q, "end"), q.get("sort"));
                            List<Object> rows = new ArrayList<>();
                            for (GamePurchaseTransactionReport.Row x : r.rows())
                                rows.add(map("game_id", x.gameId(), "game_name", x.gameName(),
                                    "developer_name", x.developerName(), "genre", x.genre(),
                                    "purchases", x.purchases(), "total_paid", x.totalPaid()));
                            return map("rows", rows, "grand_total_purchases", r.grandTotalPurchases(),
                                       "overall_revenue", r.overallRevenue());
                        }
                        default -> { }
                    }
                }
            }
            default -> { }
        }
        throw new IllegalArgumentException("Page not found.");
    }

    // ---------- turning objects into JSON-ready maps ----------
    private static Map<String, Object> devMap(Developer d) {
        return map("developer_id", d.getDeveloperId(), "developer_name", d.getDeveloperName(),
                   "steam_id", d.getSteamId(), "published_count", d.getPublishedCount());
    }

    private static Map<String, Object> gameMap(Game g) {
        return map("game_id", g.getGameId(), "developer_id", g.getDeveloperId(),
                   "developer_name", g.getDeveloperName(), "game_name", g.getGameName(),
                   "genre", g.getGenre(), "status", g.getStatus(), "release_date", g.getReleaseDate());
    }

    private static List<Object> gameList(List<Game> list) {
        List<Object> out = new ArrayList<>();
        for (Game g : list) out.add(gameMap(g));
        return out;
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static Map<String, Object> ok() { return map("ok", true); }
    private static String error(String msg) { return Json.write(map("error", msg)); }

    // ---------- reading the request ----------
    private static Map<String, Object> body(HttpExchange ex) throws IOException {
        String text = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return Json.readObject(text);
    }

    private static Map<String, String> query(HttpExchange ex) {
        Map<String, String> q = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) return q;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && !kv[1].isEmpty())
                q.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return q;
    }

    // whole number from the address, e.g. /api/users/1001
    private static int id(String s) {
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("ID must be a whole number."); }
    }

    // whole number from the form
    private static int num(Map<String, Object> b, String key) {
        Integer v = optNum(b, key);
        if (v == null) throw new IllegalArgumentException(label(key) + " is required.");
        return v;
    }

    private static Integer optNum(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (v == null || v.toString().isBlank()) return null;
        try {
            double d = Double.parseDouble(v.toString().trim());
            if (d != Math.floor(d)) throw new NumberFormatException();
            return (int) d;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label(key) + " must be a whole number.");
        }
    }

    private static String str(Map<String, Object> b, String key) {
        Object v = b.get(key);
        return v == null ? null : v.toString();
    }

    // date from the form (empty = null)
    private static LocalDate date(Map<String, Object> b, String key) {
        return parseDate(str(b, key), label(key));
    }

    private static LocalDate qDate(Map<String, String> q, String key) {
        String label = switch (key) {
            case "start", "from" -> "Start date";
            default -> "End date";
        };
        return parseDate(q.get(key), label);
    }

    // whole number from the address (?steam_id=1001), or null if not given
    private static Integer qNum(Map<String, String> q, String key) {
        String v = q.get(key);
        if (v == null || v.isBlank()) return null;
        try { return Integer.parseInt(v.trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(label(key) + " must be a whole number."); }
    }

    private static LocalDate parseDate(String s, String label) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim()); }
        catch (Exception e) { throw new IllegalArgumentException(label + " must be a date (YYYY-MM-DD)."); }
    }

    private static String label(String key) {
        String s = key.replace("_id", "_ID").replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---------- sending the answer ----------
    private static void send(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    // Sends index.html and other page files from the cogs_ui folder
    private static void serveFile(HttpExchange ex, String path) throws IOException {
        if (path.equals("/")) path = "/index.html";
        Path file = UI_DIR.resolve(path.substring(1)).normalize();
        if (!file.startsWith(UI_DIR) || !Files.isRegularFile(file)) {
            byte[] msg = "Not found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, msg.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(msg); }
            return;
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                    : name.endsWith(".css") ? "text/css" : name.endsWith(".js") ? "application/javascript"
                    : name.endsWith(".png") ? "image/png" : "application/octet-stream";
        byte[] bytes = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }
}
