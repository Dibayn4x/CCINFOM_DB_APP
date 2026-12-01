import java.sql.Date;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

// Game Purchase Transaction Report: purchases and revenue per game (Completed only).
public class GamePurchaseTransactionReport {

    public record Row(int gameId, String gameName, String developerName, String genre,
                      int purchases, BigDecimal totalPaid) {}

    public record Result(List<Row> rows, int grandTotalPurchases, BigDecimal overallRevenue) {}

    // sortBy: "amount" (default) or "purchases"
    public Result generate(LocalDate start, LocalDate end, String sortBy) throws SQLException {
        Check.dateRange(start, end);
        String order = "purchases".equals(sortBy)
                ? "purchases DESC, total_paid DESC"
                : "total_paid DESC, purchases DESC";   // whitelisted, never user text

        String sql = "SELECT g.game_id, g.game_name, d.developer_name, g.genre, "
                   + "COUNT(td.game_id) AS purchases, SUM(td.game_price) AS total_paid "
                   + "FROM transactions t "
                   + "JOIN transaction_detail td ON td.transaction_id = t.transaction_id "
                   + "JOIN games g ON g.game_id = td.game_id "
                   + "JOIN developers d ON d.developer_id = g.developer_id "
                   + "WHERE t.purchase_date BETWEEN ? AND ? AND t.transaction_status = 'Completed' "
                   + "GROUP BY g.game_id, g.game_name, d.developer_name, g.genre "
                   + "ORDER BY " + order + ", g.game_name ASC";

        List<Row> rows = new ArrayList<>();
        int totalPurchases = 0;
        BigDecimal revenue = BigDecimal.ZERO;

        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Row r = new Row(rs.getInt("game_id"), rs.getString("game_name"),
                                    rs.getString("developer_name"), rs.getString("genre"),
                                    rs.getInt("purchases"), rs.getBigDecimal("total_paid"));
                    rows.add(r);
                    totalPurchases += r.purchases();
                    revenue = revenue.add(r.totalPaid());
                }
            }
        }
        return new Result(rows, totalPurchases, revenue);
    }
}
