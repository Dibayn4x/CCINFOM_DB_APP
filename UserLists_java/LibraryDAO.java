import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// User Library functions: add, delete, update status, view, list (all members)
// Wrong input shows a simple error message.
public class LibraryDAO {

    // One game in a user's library
    public record Entry(int steamId, int gameId, String gameName, String genre,
                        String libStatus, LocalDate dateAdded) {}

    private static final String SELECT_ENTRY =
        "SELECT ul.steam_id, ul.game_id, g.game_name, g.genre, ul.lib_status, ul.date_added "
      + "FROM user_library ul JOIN games g ON g.game_id = ul.game_id ";

    // Add a purchased game to a user's library (date can be null = today)
    // The game is also taken off the user's wishlist, since they own it now.
    public void add(int steamId, int gameId, LocalDate dateAdded) throws SQLException {
        try (Connection c = DBConnection.get()) {
            // the game must exist and still be sold
            try (PreparedStatement ps = c.prepareStatement("SELECT status FROM games WHERE game_id = ?")) {
                ps.setInt(1, gameId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Game " + gameId + " not found.");
                    if ("Unavailable".equals(rs.getString(1)))
                        throw new IllegalArgumentException("Game " + gameId + " is Unavailable and can't be added.");
                }
            }
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO user_library (steam_id, game_id, lib_status, date_added) VALUES (?, ?, 'Available', ?)")) {
                    ps.setInt(1, steamId);
                    ps.setInt(2, gameId);
                    ps.setDate(3, Date.valueOf(Check.dateOrToday(dateAdded)));
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM user_wishlist WHERE steam_id = ? AND game_id = ?")) {
                    ps.setInt(1, steamId);
                    ps.setInt(2, gameId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLIntegrityConstraintViolationException e) {
                c.rollback();
                // 1062 = already owned, 1452 = user not found
                if (e.getErrorCode() == 1062) throw new IllegalArgumentException("User " + steamId + " already owns this game.");
                if (e.getErrorCode() == 1452) throw new IllegalArgumentException("User " + steamId + " not found.");
                throw e;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // Remove a game from a user's library
    public void delete(int steamId, int gameId) throws SQLException {
        String sql = "DELETE FROM user_library WHERE steam_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, steamId);
            ps.setInt(2, gameId);
            if (ps.executeUpdate() == 0) throw notInLibrary(steamId, gameId);
        }
    }

    // Change the library status (Available / Unavailable)
    public void updateStatus(int steamId, int gameId, String status) throws SQLException {
        String s = Check.status(status);
        String sql = "UPDATE user_library SET lib_status = ? WHERE steam_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s);
            ps.setInt(2, steamId);
            ps.setInt(3, gameId);
            if (ps.executeUpdate() == 0) throw notInLibrary(steamId, gameId);
        }
    }

    // View a user's library, game names A to Z
    public List<Entry> listAlphabetical(int steamId) throws SQLException {
        return query(SELECT_ENTRY + "WHERE ul.steam_id = ? ORDER BY g.game_name ASC",
            ps -> ps.setInt(1, steamId));
    }

    // View a user's library, newest added first
    public List<Entry> listByDateAdded(int steamId) throws SQLException {
        return query(SELECT_ENTRY + "WHERE ul.steam_id = ? ORDER BY ul.date_added DESC, g.game_name ASC",
            ps -> ps.setInt(1, steamId));
    }

    // Only the games added between two dates
    public List<Entry> filterByDateAdded(int steamId, LocalDate start, LocalDate end) throws SQLException {
        Check.dateRange(start, end);
        return query(SELECT_ENTRY + "WHERE ul.steam_id = ? AND ul.date_added BETWEEN ? AND ? "
                   + "ORDER BY ul.date_added DESC, g.game_name ASC", ps -> {
            ps.setInt(1, steamId);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
        });
    }

    // Helper methods below
    private List<Entry> query(String sql, GameDAO.Binder binder) throws SQLException {
        List<Entry> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Entry(
                    rs.getInt("steam_id"), rs.getInt("game_id"), rs.getString("game_name"),
                    rs.getString("genre"), rs.getString("lib_status"),
                    rs.getDate("date_added").toLocalDate()));
            }
        }
        return out;
    }

    private static IllegalArgumentException notInLibrary(int steamId, int gameId) {
        return new IllegalArgumentException("Game " + gameId + " is not in user " + steamId + "'s library.");
    }
}
