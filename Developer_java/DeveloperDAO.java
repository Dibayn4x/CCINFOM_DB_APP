package cogs.dao;

import cogs.db.DBConnection;
import cogs.model.Developer;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Developer functions: add, rename, delete, view, list (Banzon)
// Wrong input shows a simple error message.
public class DeveloperDAO {

    private static final int MAX_NAME = 100;

    // Add a developer (steamId can be null)
    public void add(int developerId, String developerName, Integer steamId) throws SQLException {
        validateId(developerId);
        String name = validateName(developerName);
        String sql = "INSERT INTO developers (developer_id, developer_name, steam_id) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, developerId);
            ps.setString(2, name);
            if (steamId == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, steamId);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // 1062 = already exists, 1452 = user not found
            if (e.getErrorCode() == 1062) {
                if (e.getMessage().contains("steam_id"))
                    throw new IllegalArgumentException("That user is already linked to another developer.");
                throw new IllegalArgumentException("Developer ID " + developerId + " is already taken.");
            }
            if (e.getErrorCode() == 1452)
                throw new IllegalArgumentException("Steam ID " + steamId + " does not exist in users.");
            throw e;
        }
    }

    // Rename a developer
    public void rename(int developerId, String newName) throws SQLException {
        String name = validateName(newName);
        String sql = "UPDATE developers SET developer_name = ? WHERE developer_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, developerId);
            if (ps.executeUpdate() == 0) throw notFound(developerId);
        }
    }

    // Delete a developer (only if they have no games)
    public void delete(int developerId) throws SQLException {
        try (Connection c = DBConnection.get()) {
            int games;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM games WHERE developer_id = ?")) {
                ps.setInt(1, developerId);
                try (ResultSet rs = ps.executeQuery()) { rs.next(); games = rs.getInt(1); }
            }
            if (games > 0)
                throw new IllegalArgumentException("Cannot delete: developer " + developerId
                    + " still has " + games + " game(s) in the game record.");
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM developers WHERE developer_id = ?")) {
                ps.setInt(1, developerId);
                if (ps.executeUpdate() == 0) throw notFound(developerId);
            } catch (SQLIntegrityConstraintViolationException e) {
                // backup check from the database
                throw new IllegalArgumentException("Cannot delete: developer still has games.");
            }
        }
    }

    // View a developer and their games by id
    public Developer view(int developerId) throws SQLException {
        String sql = "SELECT d.developer_id, d.developer_name, d.steam_id, g.game_id, g.game_name "
                   + "FROM developers d LEFT JOIN games g ON g.developer_id = d.developer_id "
                   + "WHERE d.developer_id = ? ORDER BY g.game_name";
        List<Developer> found = queryWithGames(sql, ps -> ps.setInt(1, developerId));
        if (found.isEmpty()) throw notFound(developerId);
        return found.get(0);
    }

    // Search developers by name
    public List<Developer> searchByName(String name) throws SQLException {
        String sql = "SELECT d.developer_id, d.developer_name, d.steam_id, g.game_id, g.game_name "
                   + "FROM developers d LEFT JOIN games g ON g.developer_id = d.developer_id "
                   + "WHERE d.developer_name LIKE CONCAT('%', ?, '%') "
                   + "ORDER BY d.developer_name, g.game_name";
        return queryWithGames(sql, ps -> ps.setString(1, name == null ? "" : name.trim()));
    }

    // List developers A to Z
    public List<Developer> listAlphabetical() throws SQLException {
        String sql = "SELECT developer_id, developer_name, steam_id FROM developers ORDER BY developer_name ASC";
        List<Developer> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(map(rs));
        }
        return out;
    }

    // List developers by most games
    public List<Developer> listByMostPublished() throws SQLException {
        String sql = "SELECT d.developer_id, d.developer_name, d.steam_id, COUNT(g.game_id) AS published_count "
                   + "FROM developers d LEFT JOIN games g ON g.developer_id = d.developer_id "
                   + "GROUP BY d.developer_id, d.developer_name, d.steam_id "
                   + "ORDER BY published_count DESC, d.developer_name ASC";
        List<Developer> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Developer d = map(rs);
                d.setPublishedCount(rs.getInt("published_count"));
                out.add(d);
            }
        }
        return out;
    }

    // Helper methods below
    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    private List<Developer> queryWithGames(String sql, Binder binder) throws SQLException {
        Map<Integer, Developer> byId = new LinkedHashMap<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Developer d = byId.computeIfAbsent(rs.getInt("developer_id"), k -> {
                        try { return map(rs); } catch (SQLException e) { throw new RuntimeException(e); }
                    });
                    int gameId = rs.getInt("game_id");
                    if (!rs.wasNull()) d.getGames().add(new Developer.GameSummary(gameId, rs.getString("game_name")));
                }
            }
        }
        byId.values().forEach(d -> d.setPublishedCount(d.getGames().size()));
        return new ArrayList<>(byId.values());
    }

    private static Developer map(ResultSet rs) throws SQLException {
        int steam = rs.getInt("steam_id");
        Integer steamId = rs.wasNull() ? null : steam;
        return new Developer(rs.getInt("developer_id"), rs.getString("developer_name"), steamId);
    }

    private static void validateId(int id) {
        if (id <= 0) throw new IllegalArgumentException("Developer ID must be a positive whole number.");
    }

    private static String validateName(String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Developer name is required.");
        String t = name.trim();
        if (t.length() > MAX_NAME)
            throw new IllegalArgumentException("Developer name must be " + MAX_NAME + " characters or fewer.");
        return t;
    }

    private static IllegalArgumentException notFound(int id) {
        return new IllegalArgumentException("Developer " + id + " not found.");
    }
}
