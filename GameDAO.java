import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.*;

public class GameDAO {
    public int insertGame(String game_name, String genre, String status, Date release_date, int developer_id) throws SQLException {
        String sql = "INSERT INTO Game_Record (game_name, genre, status, release_date, developer_id) VALUES " +
                "(?,?,?,CURDATE(),?);";

        try (Connection conn = DBConnection.getConnection();)
        {
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, game_name);
            ps.setString(2, genre);
            ps.setString(3, status);
            ps.setDate(4, release_date);
            ps.setInt(5, developer_id);
            return ps.executeUpdate();
        }
    }
    public int updateGame(String status, int game_id) throws SQLException{
        String sql = "UPDATE game_record SET status=(?) WHERE game_id=(?)";

        try (Connection conn = DBConnection.getConnection();)
        {
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, status);
            ps.setInt(2, game_id);
            return ps.executeUpdate();
        }
    }
    public int deleteGame(int game_id) throws SQLException{
        String sql = "DELETE FROM game_record WHERE game_id=(?)";

        try (Connection conn = DBConnection.getConnection();)
        {
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, game_id);
            return ps.executeUpdate();
        }
    }
}
