import javax.swing.*;
import java.sql.*;

public class JavaDBC {
    public static void main(String[] args) {
        DevDAO devDAO = new DevDAO();
        UserDAO userDAO = new UserDAO();
        GameDAO gameDAO = new GameDAO();
        TransactionDAO tDAO = new TransactionDAO();
        SwingUtilities.invokeLater(() -> new MyFrame(devDAO));
        //Developer creation
        String devName = ConsoleInput.adminChar("Enter Developer Name: ");
        try{
            int devRows = devDAO.insertDev(devName);
        }
        catch(SQLException sqle){
            sqle.printStackTrace();
        }
    };
}
