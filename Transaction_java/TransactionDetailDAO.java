import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Transaction Detail functions: add, update price, remove, list (Narvasa)
// The games (and price paid) inside each transaction.
// Same rules and messages as the old routes/transactionDetails.js.
public class TransactionDetailDAO {

    // Games for the dropdowns
    public List<Map<String, Object>> gameList() throws SQLException {
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("SELECT game_id, game_name FROM games ORDER BY game_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("game_id", rs.getInt(1));
                m.put("game_name", rs.getString(2));
                out.add(m);
            }
        }
        return out;
    }

    // List detail rows. Filters can be null. sortByPrice: true = highest price first
    public List<Map<String, Object>> list(Integer transactionId, Integer gameId, boolean sortByPrice) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT d.transaction_id, d.game_id, g.game_name, d.game_price, t.transaction_status "
          + "FROM transaction_detail d "
          + "JOIN games g ON g.game_id = d.game_id "
          + "JOIN transactions t ON t.transaction_id = d.transaction_id WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        if (transactionId != null) { sql.append("AND d.transaction_id = ? "); args.add(transactionId); }
        if (gameId != null)        { sql.append("AND d.game_id = ? "); args.add(gameId); }
        sql.append(sortByPrice ? "ORDER BY d.game_price DESC, d.game_id" : "ORDER BY d.transaction_id, d.game_id");

        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) ps.setObject(i + 1, args.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("transaction_id", rs.getInt("transaction_id"));
                    m.put("game_id", rs.getInt("game_id"));
                    m.put("game_name", rs.getString("game_name"));
                    m.put("game_price", rs.getBigDecimal("game_price"));
                    m.put("transaction_status", rs.getString("transaction_status"));
                    out.add(m);
                }
            }
        }
        return out;
    }

    // Add a game + price to a transaction (only while the transaction is Pending)
    public void add(Integer transactionId, Integer gameId, String price) throws SQLException {
        if (transactionId == null || transactionId <= 0) throw new IllegalArgumentException("Enter a valid transaction ID.");
        if (gameId == null || gameId <= 0) throw new IllegalArgumentException("Pick a game.");
        BigDecimal p = checkPrice(price);
        try (Connection c = DBConnection.get()) {
            String status = statusOf(c, transactionId, "No transaction with that ID.");
            if (!"Pending".equals(status))
                throw new IllegalStateException("Games can only be added to Pending transactions.");
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO transaction_detail (transaction_id, game_id, game_price) VALUES (?, ?, ?)")) {
                ps.setInt(1, transactionId);
                ps.setInt(2, gameId);
                ps.setBigDecimal(3, p);
                ps.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException e) {
                // 1062 = game already in this transaction, 1452 = unknown game
                if (e.getErrorCode() == 1062) throw new IllegalStateException("That game is already in this transaction.");
                if (e.getErrorCode() == 1452) throw new IllegalArgumentException("Unknown transaction or game.");
                throw e;
            }
        }
    }

    // Correct the price of one transaction-game pair
    public void updatePrice(int transactionId, int gameId, String price) throws SQLException {
        BigDecimal p = checkPrice(price);
        String sql = "UPDATE transaction_detail SET game_price = ? WHERE transaction_id = ? AND game_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, p);
            ps.setInt(2, transactionId);
            ps.setInt(3, gameId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Detail row not found.");
        }
    }

    // Remove a row (not from Completed transactions: purchase history is kept)
    public void delete(int transactionId, int gameId) throws SQLException {
        try (Connection c = DBConnection.get()) {
            String status = statusOf(c, transactionId, "Transaction not found.");
            if ("Completed".equals(status))
                throw new IllegalStateException("Rows of Completed transactions cannot be removed.");
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM transaction_detail WHERE transaction_id = ? AND game_id = ?")) {
                ps.setInt(1, transactionId);
                ps.setInt(2, gameId);
                if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Detail row not found.");
            }
        }
    }

    // Helper methods below
    private static String statusOf(Connection c, int transactionId, String notFoundMsg) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT transaction_status FROM transactions WHERE transaction_id = ?")) {
            ps.setInt(1, transactionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException(notFoundMsg);
                return rs.getString(1);
            }
        }
    }

    // Price must be a number from 0 up to 99,999,999.99
    private static BigDecimal checkPrice(String price) {
        try {
            BigDecimal p = new BigDecimal(price.trim());
            if (p.signum() < 0 || p.compareTo(new BigDecimal("100000000")) >= 0) throw new NumberFormatException();
            return p.setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            throw new IllegalArgumentException("Enter a valid price (0 or more).");
        }
    }
}
