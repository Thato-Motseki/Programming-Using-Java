package ubuntusure.config;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens connections to the UbuntuSure MySQL database.
 *
 * No credentials are written in the source code. They are looked up in
 * this order:
 *
 * 1. Environment variables (or -D system properties) UBUNTUSURE_DB_USER
 *    and UBUNTUSURE_DB_PASSWORD.
 * 2. A "db.properties" file in the project folder, written automatically
 *    after the user enters their credentials at startup.
 * 3. The XAMPP default: user "root" with an empty password.
 *
 * The port defaults to 3306 and can be changed with UBUNTUSURE_DB_PORT or
 * a "db.port" entry in db.properties.
 *
 * If MySQL rejects these (for example, a MySQL Workbench installation
 * where root has a password), the application asks for the username and
 * password at startup and saves them to db.properties.
 *
 * @author thato
 */
public class DatabaseConnection {

    public static final String DATABASE_NAME = "ThatoMotseki2437516";

    private static final String OPTIONS
            = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Africa/Maseru";

    private static final String CONFIG_FILE = "db.properties";

    /** Base server URL, e.g. jdbc:mysql://localhost:3306/ */
    private static final String SERVER;

    private static final String URL;

    /** MySQL error code for "Access denied for user". */
    private static final int ACCESS_DENIED = 1045;

    private static String user;
    private static String password;

    static {
        Properties file = loadConfigFile();

        // Port 3306 is the default for both MySQL and XAMPP. Override it
        // when both are installed and XAMPP has been moved to another port.
        String port = setting("UBUNTUSURE_DB_PORT",
                file.getProperty("db.port", "3306"));
        SERVER = "jdbc:mysql://localhost:" + port + "/";
        URL = SERVER + DATABASE_NAME + OPTIONS;

        user = setting("UBUNTUSURE_DB_USER",
                file.getProperty("db.user", "root"));
        password = setting("UBUNTUSURE_DB_PASSWORD",
                file.getProperty("db.password", ""));
    }

    private DatabaseConnection() {
        // Prevent unnecessary object creation.
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, user, password);
    }

    /**
     * Connects to the MySQL server without selecting a database, so the
     * database can be created if it does not exist yet.
     */
    public static Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection(SERVER + OPTIONS, user, password);
    }

    public static String getUser() {
        return user;
    }

    /** Replaces the credentials used for all later connections. */
    public static void setCredentials(String newUser, String newPassword) {
        user = newUser;
        password = newPassword;
    }

    /** True when MySQL refused the username or password. */
    public static boolean isAccessDenied(SQLException e) {
        return e.getErrorCode() == ACCESS_DENIED
                || "28000".equals(e.getSQLState());
    }

    /** Saves the current credentials so the user is not asked again. */
    public static void saveCredentials() throws IOException {

        // Keep any other settings (such as db.port) already in the file.
        Properties props = loadConfigFile();
        props.setProperty("db.user", user);
        props.setProperty("db.password", password);

        try (OutputStream out = new FileOutputStream(CONFIG_FILE)) {
            props.store(out, "UbuntuSure database login - do not share or commit this file");
        }
    }

    private static Properties loadConfigFile() {

        Properties props = new Properties();

        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            props.load(in);
        } catch (IOException e) {
            // No saved credentials yet; fall back to the defaults.
        }

        return props;
    }

    private static String setting(String name, String defaultValue) {

        String value = System.getProperty(name);

        if (value == null) {
            value = System.getenv(name);
        }

        return (value == null) ? defaultValue : value;
    }
}
