import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// User functions: add, rename, delete, view, list (Aquino)
// Same rules and messages as the old routes/users.js.
public class UserDAO {

    // List users A to Z (or Z to A)
    // search can be empty, or part of a Steam ID or username
    public List<Map<String, Object>> list(boolean desc, String search) throws SQLException {
        String q = search == null ? "" : search.trim();
        String sql = "SELECT steam_id, username FROM users "
                   + (q.isEmpty() ? "" : "WHERE CAST(steam_id AS CHAR) LIKE ? OR username LIKE ? ")
                   + "ORDER BY username " + (desc ? "DESC" : "ASC");
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (!q.isEmpty()) {
                ps.setString(1, "%" + q + "%");
                ps.setString(2, "%" + q + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(row(rs.getInt(1), rs.getString(2)));
            }
        }
        return out;
    }

    // View one user
    public Map<String, Object> view(int steamId) throws SQLException {
        String sql = "SELECT steam_id, username FROM users WHERE steam_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("User not found.");
                return row(rs.getInt(1), rs.getString(2));
            }
        }
    }

    // Add a user
    public void add(int steamId, String username) throws SQLException {
        String name = check(steamId, username);
        String sql = "INSERT INTO users (steam_id, username) VALUES (?, ?)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            ps.setString(2, name);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) throw new IllegalStateException("That Steam ID is already registered.");
            throw e;
        }
    }

    // Change a user's display name
    public void rename(int steamId, String username) throws SQLException {
        String name = check(steamId, username);
        String sql = "UPDATE users SET username = ? WHERE steam_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, steamId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("User not found.");
        }
    }

    // Delete a user (blocked if they still have library, wishlist, favorites or transactions)
    public void delete(int steamId) throws SQLException {
        String sql = "DELETE FROM users WHERE steam_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("User not found.");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(
                "Cannot delete: this user still has library, wishlist, favorites or transaction records.");
        }
    }

    private static String check(int steamId, String username) {
        if (steamId <= 0) throw new IllegalArgumentException("Steam ID must be a positive whole number.");
        return Check.text(username, "Username", 50);
    }

    private static Map<String, Object> row(int id, String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("steam_id", id);
        m.put("username", name);
        return m;
    }
}
