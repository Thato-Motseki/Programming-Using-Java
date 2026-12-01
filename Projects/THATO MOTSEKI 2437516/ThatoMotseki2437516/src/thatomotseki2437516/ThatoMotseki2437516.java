

package thatomotseki2437516; 
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import ubuntusure.config.DatabaseConnection;
import ubuntusure.config.DatabaseInitializer;
import ubuntusure.ui.Splash;

/**
 *
 * @author thato
 */
public class ThatoMotseki2437516 {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        // TODO code application logic here

        connectToDatabase();

        Splash splashScreen = new Splash();
        splashScreen.setVisible(true);
        splashScreen.pack();
        splashScreen.setLocationRelativeTo(null);
    }

    /**
     * Connects to MySQL and creates the database on first launch.
     *
     * The default login (root, no password) suits XAMPP. If MySQL rejects
     * it, as on a MySQL Workbench installation where root has a password,
     * the user is asked for their credentials, which are then saved to
     * db.properties so they are not asked again.
     */
    private static void connectToDatabase() {

        boolean enteredByUser = false;

        while (true) {
            try {
                if (DatabaseInitializer.initialise()) {
                    System.out.println("Database created from the bundled script.");
                }

                if (enteredByUser) {
                    try {
                        DatabaseConnection.saveCredentials();
                    } catch (IOException e) {
                        System.err.println("Could not save db.properties: " + e.getMessage());
                    }
                }
                return;

            } catch (SQLException e) {

                if (!DatabaseConnection.isAccessDenied(e)) {
                    showFatalError("Could not connect to MySQL.\n\n"
                            + "Check that MySQL is running on localhost\n"
                            + "(start it from the XAMPP Control Panel or Windows Services).\n\n"
                            + "Reason: " + e.getMessage());
                }

                if (!askForCredentials(enteredByUser)) {
                    System.exit(0);
                }
                enteredByUser = true;

            } catch (IOException e) {
                showFatalError("Could not set up the database.\n\nReason: " + e.getMessage());
            }
        }
    }

    /** Shows a username/password prompt. Returns false if cancelled. */
    private static boolean askForCredentials(boolean previousAttemptFailed) {

        JTextField userField = new JTextField(DatabaseConnection.getUser(), 15);
        JPasswordField passwordField = new JPasswordField(15);

        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel(previousAttemptFailed
                ? "Incorrect username or password. Please try again."
                : "Enter your MySQL username and password."));
        panel.add(new JLabel("Username:"));
        panel.add(userField);
        panel.add(new JLabel("Password:"));
        panel.add(passwordField);

        int choice = JOptionPane.showConfirmDialog(null, panel,
                "MySQL Login", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return false;
        }

        DatabaseConnection.setCredentials(userField.getText().trim(),
                new String(passwordField.getPassword()));
        return true;
    }

    private static void showFatalError(String message) {
        JOptionPane.showMessageDialog(null, message,
                "Database Error", JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }

}


        
   