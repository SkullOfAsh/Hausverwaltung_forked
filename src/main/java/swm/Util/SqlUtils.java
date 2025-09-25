package swm.Util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Statement;
import java.util.stream.Collectors;

public class SqlUtils {
    /**
     * Executes all SQL statements from a file located in the classpath.
     * Each statement must be separated by a semicolon.
     *
     * @param connection Database connection to use for execution
     * @param resourcePath Path to the SQL file in the classpath
     * @throws Exception if a file isn't found or SQL execution fails
     */
    public static void executeSqlFile(Connection connection, String resourcePath) throws Exception {
        // Load SQL file from classpath
        InputStream inputStream = SqlUtils.class.getClassLoader().getResourceAsStream(resourcePath);
        if (inputStream == null) {
            throw new IllegalArgumentException("SQL file not found: " + resourcePath);
        }
        // Read the entire SQL file into a single string
        String sql = new BufferedReader(new InputStreamReader(inputStream)).lines().collect(Collectors.joining("\n"));

        // Split SQL script into individual statements by semicolon
        for (String statement : sql.split(";")) {
            String trimmed = statement.trim();
            if (!trimmed.isEmpty()) {
                // Execute each non-empty statement
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute(trimmed);
                }
            }
        }
    }
}
