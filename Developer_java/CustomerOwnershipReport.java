import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Customer Game Ownership Report (Banzon)
// Shows the games each user bought between two dates.
public class CustomerOwnershipReport {

    public record Row(int steamId, String username, int gameId, String gameName, String genre,
                      int transactionId, LocalDate purchaseDate, String libStatus) {}

    public record Summary(int steamId, String username, int gamesOwned) {}

    private static final String FROM_WHERE =
          "FROM user_library ul "
        + "JOIN transactions t ON t.steam_id = ul.steam_id "
        + "JOIN transaction_detail td ON td.transaction_id = t.transaction_id AND td.game_id = ul.game_id "
        + "JOIN games g ON g.game_id = ul.game_id "
        + "JOIN users u ON u.steam_id = ul.steam_id "
        + "WHERE t.transaction_status = 'Completed' AND t.purchase_date BETWEEN ? AND ? ";

    public List<Row> generate(LocalDate start, LocalDate end) throws SQLException {
        checkRange(start, end);
        String sql = "SELECT u.steam_id, u.username, g.game_id, g.game_name, g.genre, "
                   + "t.transaction_id, t.purchase_date, ul.lib_status " + FROM_WHERE
                   + "ORDER BY u.username ASC, t.purchase_date ASC";
        List<Row> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Row(
                    rs.getInt("steam_id"), rs.getString("username"),
                    rs.getInt("game_id"), rs.getString("game_name"), rs.getString("genre"),
                    rs.getInt("transaction_id"), rs.getDate("purchase_date").toLocalDate(),
                    rs.getString("lib_status")));
            }
        }
        return out;
    }

    // Number of games each user bought in the same dates
    public List<Summary> summary(LocalDate start, LocalDate end) throws SQLException {
        checkRange(start, end);
        String sql = "SELECT u.steam_id, u.username, COUNT(DISTINCT ul.game_id) AS games_owned " + FROM_WHERE
                   + "GROUP BY u.steam_id, u.username ORDER BY games_owned DESC, u.username ASC";
        List<Summary> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Summary(
                    rs.getInt("steam_id"), rs.getString("username"), rs.getInt("games_owned")));
            }
        }
        return out;
    }

    private static void checkRange(LocalDate start, LocalDate end) {
        if (start == null || end == null)
            throw new IllegalArgumentException("Select both a start date and an end date.");
        if (start.isAfter(end))
            throw new IllegalArgumentException("Start date must be on or before the end date.");
    }
}
