import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// User Wishlist functions: add, update priority, delete, view, list (all members)
// Priority: 1 = want the most, 5 = want the least.
// Wrong input shows a simple error message.
public class WishlistDAO {

    // One wishlisted game
    public record Entry(int steamId, int gameId, String gameName, String genre,
                        int priority, LocalDate dateAdded) {}

    // Add a game to a user's wishlist (date can be null = today)
    public void add(int steamId, int gameId, int priority, LocalDate dateAdded) throws SQLException {
        checkPriority(priority);
        try (Connection c = DBConnection.get()) {
            // can't wishlist a game the user already owns
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM user_library WHERE steam_id = ? AND game_id = ?")) {
                ps.setInt(1, steamId);
                ps.setInt(2, gameId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) throw new IllegalArgumentException("User " + steamId + " already owns this game.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO user_wishlist (steam_id, game_id, priority, date_added) VALUES (?, ?, ?, ?)")) {
                ps.setInt(1, steamId);
                ps.setInt(2, gameId);
                ps.setInt(3, priority);
                ps.setDate(4, Date.valueOf(Check.dateOrToday(dateAdded)));
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // 1062 = already wishlisted, 1452 = user or game not found
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("This game is already on the wishlist.");
            if (e.getErrorCode() == 1452) throw new IllegalArgumentException("User " + steamId + " or game " + gameId + " not found.");
            throw e;
        }
    }

    // Change a wishlist game's priority
    public void updatePriority(int steamId, int gameId, int priority) throws SQLException {
        checkPriority(priority);
        String sql = "UPDATE user_wishlist SET priority = ? WHERE steam_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, priority);
            ps.setInt(2, steamId);
            ps.setInt(3, gameId);
            if (ps.executeUpdate() == 0) throw notWishlisted(steamId, gameId);
        }
    }

    // Remove a game from a user's wishlist
    public void delete(int steamId, int gameId) throws SQLException {
        String sql = "DELETE FROM user_wishlist WHERE steam_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            ps.setInt(2, gameId);
            if (ps.executeUpdate() == 0) throw notWishlisted(steamId, gameId);
        }
    }

    // View a user's wishlist, game names A to Z
    public List<Entry> listAlphabetical(int steamId) throws SQLException {
        return query(steamId, "g.game_name ASC");
    }

    // View a user's wishlist, most wanted first
    public List<Entry> listByPriority(int steamId) throws SQLException {
        return query(steamId, "w.priority ASC, g.game_name ASC");
    }

    // Helper methods below
    private List<Entry> query(int steamId, String orderBy) throws SQLException {
        String sql = "SELECT w.steam_id, w.game_id, g.game_name, g.genre, w.priority, w.date_added "
                   + "FROM user_wishlist w JOIN games g ON g.game_id = w.game_id "
                   + "WHERE w.steam_id = ? ORDER BY " + orderBy;
        List<Entry> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Entry(
                    rs.getInt("steam_id"), rs.getInt("game_id"), rs.getString("game_name"),
                    rs.getString("genre"), rs.getInt("priority"),
                    rs.getDate("date_added").toLocalDate()));
            }
        }
        return out;
    }

    private static void checkPriority(int p) {
        if (p < 1 || p > 5) throw new IllegalArgumentException("Priority must be from 1 (highest) to 5 (lowest).");
    }

    private static IllegalArgumentException notWishlisted(int steamId, int gameId) {
        return new IllegalArgumentException("Game " + gameId + " is not on user " + steamId + "'s wishlist.");
    }
}
