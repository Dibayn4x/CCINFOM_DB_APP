import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Game functions: add, update status, delete from libraries, view, list (Aninias)
// Wrong input shows a simple error message.
public class GameDAO {

    private static final String SELECT_GAME =
        "SELECT g.game_id, g.developer_id, d.developer_name, g.game_name, g.genre, g.status, g.release_date "
      + "FROM games g JOIN developers d ON d.developer_id = g.developer_id ";

    // Add a new game
    public void add(int gameId, int developerId, String gameName, String genre,
                    String status, LocalDate releaseDate) throws SQLException {
        if (gameId <= 0) throw new IllegalArgumentException("Game ID must be a positive whole number.");
        String name = Check.text(gameName, "Game name", 100);
        String g = Check.text(genre, "Genre", 50);
        String s = Check.status(status);
        if (releaseDate == null) throw new IllegalArgumentException("Release date is required.");

        String sql = "INSERT INTO games (game_id, developer_id, game_name, genre, status, release_date) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, gameId);
            ps.setInt(2, developerId);
            ps.setString(3, name);
            ps.setString(4, g);
            ps.setString(5, s);
            ps.setDate(6, Date.valueOf(releaseDate));
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // 1062 = already exists, 1452 = developer not found
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("Game ID " + gameId + " is already taken.");
            if (e.getErrorCode() == 1452) throw new IllegalArgumentException("Developer " + developerId + " does not exist.");
            throw e;
        }
    }

    // Change a game's status (Available / Unavailable)
    public void updateStatus(int gameId, String status) throws SQLException {
        String s = Check.status(status);
        String sql = "UPDATE games SET status = ? WHERE game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s);
            ps.setInt(2, gameId);
            if (ps.executeUpdate() == 0) throw notFound(gameId);
        }
    }

    // Delete: remove an Unavailable game from every user's library
    // Returns how many library rows were removed.
    public int removeFromLibraries(int gameId) throws SQLException {
        Game game = view(gameId);
        if (!"Unavailable".equals(game.getStatus()))
            throw new IllegalArgumentException("Only Unavailable games can be removed. "
                + game.getGameName() + " is still Available.");
        String sql = "DELETE FROM user_library WHERE game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, gameId);
            return ps.executeUpdate();
        }
    }

    // View one game
    public Game view(int gameId) throws SQLException {
        List<Game> found = query(SELECT_GAME + "WHERE g.game_id = ?", ps -> ps.setInt(1, gameId));
        if (found.isEmpty()) throw notFound(gameId);
        return found.get(0);
    }

    // View the games in a user's library
    public List<Game> viewUserGames(int steamId) throws SQLException {
        String sql = SELECT_GAME
                   + "JOIN user_library ul ON ul.game_id = g.game_id "
                   + "WHERE ul.steam_id = ? ORDER BY g.game_name ASC";
        return query(sql, ps -> ps.setInt(1, steamId));
    }

    // List all games by release date (newest first or oldest first)
    public List<Game> listByReleaseDate(boolean newestFirst) throws SQLException {
        String sql = SELECT_GAME + "ORDER BY g.release_date " + (newestFirst ? "DESC" : "ASC");
        return query(sql, ps -> {});
    }

    // Helper methods below
    interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    static List<Game> query(String sql, Binder binder) throws SQLException {
        List<Game> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Game(
                    rs.getInt("game_id"), rs.getInt("developer_id"), rs.getString("developer_name"),
                    rs.getString("game_name"), rs.getString("genre"), rs.getString("status"),
                    rs.getDate("release_date").toLocalDate()));
            }
        }
        return out;
    }

    private static IllegalArgumentException notFound(int id) {
        return new IllegalArgumentException("Game " + id + " not found.");
    }
}
