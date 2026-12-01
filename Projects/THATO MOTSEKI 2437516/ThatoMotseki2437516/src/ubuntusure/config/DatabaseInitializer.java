package ubuntusure.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates the UbuntuSure database on first launch.
 *
 * On startup the application checks whether the database and its tables
 * exist on the MySQL server. If they do not, the bundled script
 * /db/ThatoMotseki2437516.sql is executed, so the database does not have to
 * be imported manually through MySQL Workbench.
 *
 * @author thato
 */
public final class DatabaseInitializer {

    private static final String SCRIPT = "/db/ThatoMotseki2437516.sql";

    private DatabaseInitializer() {
        // Utility class.
    }

    /**
     * Imports the database script if the database has not been set up yet.
     *
     * @return true if the script was executed, false if the database
     * already existed
     */
    public static boolean initialise() throws SQLException, IOException {

        try (Connection connection = DatabaseConnection.getServerConnection()) {

            if (isInstalled(connection)) {
                return false;
            }

            runScript(connection, readScript());
            return true;
        }
    }

    /**
     * The database counts as installed when its USER table exists, which
     * also covers an empty schema left behind by a failed import.
     */
    private static boolean isInstalled(Connection connection)
            throws SQLException {

        String sql = "SELECT COUNT(*) FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'USER'";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, DatabaseConnection.DATABASE_NAME);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static String readScript() throws IOException {

        InputStream in = DatabaseInitializer.class.getResourceAsStream(SCRIPT);

        if (in == null) {
            throw new IOException("Database script not found: " + SCRIPT);
        }

        StringBuilder script = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {
                // Skip full-line comments.
                if (!line.trim().startsWith("--")) {
                    script.append(line).append('\n');
                }
            }
        }

        return script.toString();
    }

    /**
     * Executes each statement in the script. The script contains no stored
     * procedures or triggers, so splitting on semicolons is sufficient.
     */
    private static void runScript(Connection connection, String script)
            throws SQLException {

        try (Statement stmt = connection.createStatement()) {

            for (String sql : script.split(";")) {
                if (!sql.isBlank()) {
                    stmt.execute(sql.trim());
                }
            }
        }
    }
}
