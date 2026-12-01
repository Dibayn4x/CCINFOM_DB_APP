import java.sql.Date;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

// Game Genre Report: games grouped by genre, with developer names.
// Date range is required; genre is optional (null or blank = all genres).
public class GameGenreReport {

    public record Row(String genre, String gameName, String developerName, LocalDate releaseDate) {}

    public Map<String, List<Row>> generate(LocalDate start, LocalDate end, String genre) throws SQLException {
        Check.dateRange(start, end);
        StringBuilder sql = new StringBuilder(
              "SELECT g.genre, g.game_name, d.developer_name, g.release_date "
            + "FROM games g JOIN developers d ON d.developer_id = g.developer_id "
            + "WHERE g.release_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<>(List.of(Date.valueOf(start), Date.valueOf(end)));

        if (genre != null && !genre.isBlank()) {
            sql.append("AND g.genre = ? ");
            params.add(genre);
        }
        sql.append("ORDER BY g.genre ASC, g.game_name ASC");

        Map<String, List<Row>> grouped = new LinkedHashMap<>();
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Row r = new Row(rs.getString("genre"), rs.getString("game_name"),
                                    rs.getString("developer_name"),
                                    rs.getDate("release_date").toLocalDate());
                    grouped.computeIfAbsent(r.genre(), k -> new ArrayList<>()).add(r);
                }
            }
        }
        return grouped;
    }
}
