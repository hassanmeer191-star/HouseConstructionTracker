import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Database connection settings are read from a local .env file in the
 * project root (DB_URL, DB_USER, DB_PASSWORD), or from environment
 * variables with the same names. The .env file is git-ignored and must
 * never be committed. See .env.example for the expected format.
 */
public class DatabaseConnection {

    private static final Map<String, String> CONFIG = loadConfig();

    public static Connection getConnection() throws SQLException {
        String url = CONFIG.get("DB_URL");
        String user = CONFIG.get("DB_USER");
        String password = CONFIG.get("DB_PASSWORD");

        if (url == null || user == null || password == null) {
            throw new SQLException(
                    "Database settings missing. Create a .env file in the project "
                    + "root with DB_URL, DB_USER and DB_PASSWORD (see .env.example).");
        }

        return DriverManager.getConnection(url, user, password);
    }

    private static Map<String, String> loadConfig() {
        Map<String, String> config = new HashMap<>();

        Path envFile = findEnvFile();
        if (envFile != null) {
            try {
                for (String line : Files.readAllLines(envFile)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }
                    int equals = trimmed.indexOf('=');
                    if (equals > 0) {
                        String key = trimmed.substring(0, equals).trim();
                        String value = trimmed.substring(equals + 1).trim();
                        if (value.length() >= 2
                                && ((value.startsWith("\"") && value.endsWith("\""))
                                || (value.startsWith("'") && value.endsWith("'")))) {
                            value = value.substring(1, value.length() - 1);
                        }
                        config.put(key, value);
                    }
                }
            } catch (IOException e) {
                System.err.println("Could not read .env file: " + e.getMessage());
            }
        }

        // Real environment variables override the .env file.
        for (String key : new String[]{"DB_URL", "DB_USER", "DB_PASSWORD"}) {
            String value = System.getenv(key);
            if (value != null && !value.isBlank()) {
                config.put(key, value);
            }
        }

        return config;
    }

    private static Path findEnvFile() {
        // Look in the working directory and a few parent folders, so the
        // app still finds .env when run from a subfolder.
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 4 && dir != null; i++) {
            Path candidate = dir.resolve(".env");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        return null;
    }
}
