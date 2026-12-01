import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Transaction Record functions: add, update, delete, view, list (Narvasa)
// Same rules and messages as the old routes/transactions.js.
public class TransactionDAO {

    public static final List<String> METHODS = List.of("Credit Card", "GCash", "PayPal");
    public static final List<String> STATUSES = List.of("Pending", "Completed", "Cancelled");

    private static final String SELECT =
        "SELECT t.transaction_id, t.steam_id, u.username, t.purchase_date, t.payment_method, t.transaction_status "
      + "FROM transactions t JOIN users u ON u.steam_id = t.steam_id ";

    // List transactions. Every filter can be null (= not used).
    // sortById: true = by transaction ID, false = newest purchase first
    public List<Map<String, Object>> list(Integer steamId, String status, LocalDate from, LocalDate to,
                                          boolean sortById) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT + "WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        if (steamId != null) { sql.append("AND t.steam_id = ? "); args.add(steamId); }
        if (status != null)  { sql.append("AND t.transaction_status = ? "); args.add(status); }
        if (from != null)    { sql.append("AND t.purchase_date >= ? "); args.add(Date.valueOf(from)); }
        if (to != null)      { sql.append("AND t.purchase_date <= ? "); args.add(Date.valueOf(to)); }
        sql.append(sortById ? "ORDER BY t.transaction_id" : "ORDER BY t.purchase_date DESC, t.transaction_id DESC");

        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) ps.setObject(i + 1, args.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(row(rs));
            }
        }
        return out;
    }

    // View one transaction
    public Map<String, Object> view(int transactionId) throws SQLException {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE t.transaction_id = ?")) {
            ps.setInt(1, transactionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Transaction not found.");
                return row(rs);
            }
        }
    }

    // Add a transaction. Returns the new transaction ID.
    public int add(Integer steamId, LocalDate purchaseDate, String paymentMethod, String status) throws SQLException {
        if (steamId == null || steamId <= 0) throw new IllegalArgumentException("Enter a valid Steam ID.");
        if (purchaseDate == null) throw new IllegalArgumentException("Enter a valid purchase date.");
        checkMethodAndStatus(paymentMethod, status);
        String sql = "INSERT INTO transactions (steam_id, purchase_date, payment_method, transaction_status) VALUES (?, ?, ?, ?)";
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, steamId);
            ps.setDate(2, Date.valueOf(purchaseDate));
            ps.setString(3, paymentMethod);
            ps.setString(4, status);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); return keys.getInt(1); }
        } catch (SQLIntegrityConstraintViolationException e) {
            // 1452 = no user with that Steam ID
            if (e.getErrorCode() == 1452) throw new IllegalArgumentException("No user with that Steam ID.");
            throw e;
        }
    }

    // Update ONLY the payment method and status
    public void update(int transactionId, String paymentMethod, String status) throws SQLException {
        checkMethodAndStatus(paymentMethod, status);
        String sql = "UPDATE transactions SET payment_method = ?, transaction_status = ? WHERE transaction_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, paymentMethod);
            ps.setString(2, status);
            ps.setInt(3, transactionId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Transaction not found.");
        }
    }

    // Delete a transaction (only Cancelled ones; completed history is kept)
    // Its detail rows are removed too (ON DELETE CASCADE).
    public void delete(int transactionId) throws SQLException {
        try (Connection c = DBConnection.get()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT transaction_status FROM transactions WHERE transaction_id = ?")) {
                ps.setInt(1, transactionId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Transaction not found.");
                    if (!"Cancelled".equals(rs.getString(1)))
                        throw new IllegalStateException(
                            "Only cancelled transactions can be deleted. Completed purchase history is kept.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM transactions WHERE transaction_id = ?")) {
                ps.setInt(1, transactionId);
                ps.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException e) {
                throw new IllegalStateException("This transaction still has detail rows. Remove them first.");
            }
        }
    }

    // Helper methods below
    private static void checkMethodAndStatus(String method, String status) {
        if (!METHODS.contains(method)) throw new IllegalArgumentException("Pick a payment method.");
        if (!STATUSES.contains(status)) throw new IllegalArgumentException("Pick a status.");
    }

    private static Map<String, Object> row(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("transaction_id", rs.getInt("transaction_id"));
        m.put("steam_id", rs.getInt("steam_id"));
        m.put("username", rs.getString("username"));
        m.put("purchase_date", rs.getDate("purchase_date").toLocalDate());
        m.put("payment_method", rs.getString("payment_method"));
        m.put("transaction_status", rs.getString("transaction_status"));
        return m;
    }
}
