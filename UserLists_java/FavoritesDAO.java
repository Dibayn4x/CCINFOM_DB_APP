import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// User Favorites functions: add, delete, update date, view (all members)
// Wrong input shows a simple error message.
public class FavoritesDAO {

    // One favorite game
    public record Entry(int steamId, int gameId, String gameName, String genre, LocalDate dateAdded) {}

    // Add a favorite game (date can be null = today)
    public void add(int steamId, int gameId, LocalDate dateAdded) throws SQLException {
        String sql = "INSERT INTO user_favorites (steam_id, game_id, date_added) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            ps.setInt(2, gameId);
            ps.setDate(3, Date.valueOf(Check.dateOrToday(dateAdded)));
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // 1062 = already a favorite, 1452 = user or game not found
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("This game is already a favorite.");
            if (e.getErrorCode() == 1452) throw new IllegalArgumentException("User " + steamId + " or game " + gameId + " not found.");
            throw e;
        }
    }

    // Remove a favorite game
    public void delete(int steamId, int gameId) throws SQLException {
        String sql = "DELETE FROM user_favorites WHERE steam_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            ps.setInt(2, gameId);
            if (ps.executeUpdate() == 0) throw notFavorite(steamId, gameId);
        }
    }

    // Change the date a favorite was added
    public void updateDateAdded(int steamId, int gameId, LocalDate newDate) throws SQLException {
        if (newDate == null) throw new IllegalArgumentException("Date is required.");
        String sql = "UPDATE user_favorites SET date_added = ? WHERE steam_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(newDate));
            ps.setInt(2, steamId);
            ps.setInt(3, gameId);
            if (ps.executeUpdate() == 0) throw notFavorite(steamId, gameId);
        }
    }

    // View a user's favorites, game names A to Z
    public List<Entry> listAlphabetical(int steamId) throws SQLException {
        String sql = "SELECT f.steam_id, f.game_id, g.game_name, g.genre, f.date_added "
                   + "FROM user_favorites f JOIN games g ON g.game_id = f.game_id "
                   + "WHERE f.steam_id = ? ORDER BY g.game_name ASC";
        List<Entry> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Entry(
                    rs.getInt("steam_id"), rs.getInt("game_id"), rs.getString("game_name"),
                    rs.getString("genre"), rs.getDate("date_added").toLocalDate()));
            }
        }
        return out;
    }

    private static IllegalArgumentException notFavorite(int steamId, int gameId) {
        return new IllegalArgumentException("Game " + gameId + " is not in user " + steamId + "'s favorites.");
    }
}
