import java.sql.*;

public class JavaDBC {
    public static void main(String[] args) {
        try{
            Connection connection = DriverManager.getConnection(
                    "jdbc:mysql://127.0.0.1:3306/cogs",
                    "root", //user here
                    ""); //password here
            Statement statement = connection.createStatement();
            ResultSet result = statement.executeQuery("SELECT * FROM User_Record");
            while (result.next()){
                System.out.println(result.getInt("steam_id"));
                System.out.println(result.getString("username"));
            }
        }
        catch(SQLException sqle){
            sqle.printStackTrace();
        }
    };

}
