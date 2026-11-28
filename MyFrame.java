import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;

public class MyFrame extends JFrame implements ActionListener {
    private final DevDAO devDao;
    private final JButton submitDev;
    private final JTextField devNameInput;
    MyFrame(DevDAO devDao) {
        this.devDao = devDao;

        this.setDefaultCloseOperation(EXIT_ON_CLOSE);
        this.setLayout(new FlowLayout());

        submitDev = new JButton("Submit");
        submitDev.addActionListener(this);

        JLabel devNameLabel = new JLabel("Developer name:");
        devNameInput = new JTextField();
        devNameInput.setPreferredSize(new Dimension(250,40));

        this.add(submitDev);
        this.add(devNameLabel);
        this.add(devNameInput);
        this.pack();
        this.setVisible(true);
    }
    @Override
    public void actionPerformed(ActionEvent e) {
        if(e.getSource()== submitDev){
            String devName = devNameInput.getText().trim();
            if(devNameInput.getText().isEmpty()){
                JOptionPane.showMessageDialog(null, "Field cannot be empty");
                return;
            }
            try{
                int rows = devDao.insertDev(devName);
                JOptionPane.showMessageDialog(null, "Developer Registered.");
            }
            catch (SQLException sqle){
                sqle.printStackTrace();
            }
        }
    }
}
