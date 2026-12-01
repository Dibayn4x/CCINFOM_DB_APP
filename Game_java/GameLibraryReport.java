import java.sql.SQLException;
import java.time.LocalDate;
import java.sql.Date;
import java.util.List;

// Game Library Report (Aninias)
// Shows the games released between two dates, with their developer.
public class GameLibraryReport {

    public List<Game> generate(LocalDate start, LocalDate end) throws SQLException {
        Check.dateRange(start, end);
        String sql = "SELECT g.game_id, g.developer_id, d.developer_name, g.game_name, g.genre, "
                   + "g.status, g.release_date "
                   + "FROM games g JOIN developers d ON d.developer_id = g.developer_id "
                   + "WHERE g.release_date BETWEEN ? AND ? "
                   + "ORDER BY g.release_date ASC, g.game_name ASC";
        return GameDAO.query(sql, ps -> {
            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));
        });
    }
}
