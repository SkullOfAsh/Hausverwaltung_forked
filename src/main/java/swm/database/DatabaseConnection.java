package swm.database;

import swm.Util.SqlUtils;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.io.FileInputStream;

public class DatabaseConnection implements IDatabaseConnection {

    private Connection connection;

    /**
     * Retrieves the current database connection, opening a new one if necessary.
     *
     * @return Active database connection
     * @throws SQLException if connection fails
     */
    @Override
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String filename = "src/main/resources/db.properties";
            openConnection(filename);
        }
        return connection;
    }

    /**
     * Opens a database connection using properties from the given file.
     *
     * @param filename Path to properties file
     * @throws SQLException if connection fails
     */
    @Override
    public void openConnection(String filename) throws SQLException {
        Properties prop = new Properties();

        try (FileInputStream fis = new FileInputStream(filename)) {
            prop.load(fis);
        } catch (FileNotFoundException e) {
            System.out.println("Properties file not found: " + filename);
        } catch (IOException e) {
            System.out.println("Error reading properties file: " + e.getMessage());
        }

        String url = prop.getProperty("db.url");
        String username = prop.getProperty("db.username");
        String password = prop.getProperty("db.password");
        connection = DriverManager.getConnection(url, username, password);
    }

    /**
     * Creates all database tables by executing the SQL script.
     */
    @Override
    public void createAllTables() {
        try {
            SqlUtils.executeSqlFile(getConnection(), "sql/createAllTables.sql");
        } catch (Exception e) {
            System.out.println("Error creating tables: " + e.getMessage());
        }
    }

    /**
     * Removes all database tables by executing the SQL script.
     */
    @Override
    public void removeAllTables() {
        try {
            SqlUtils.executeSqlFile(getConnection(), "sql/dropAllTables.sql");
        } catch (Exception e) {
            System.out.println("Error removing tables: " + e.getMessage());
        }
    }

    /**
     * Truncates all database tables by executing the SQL script.
     * Temporarily disables foreign key checks to avoid constraint violations.
     */
    @Override
    public void truncateAllTables() {
        try {
            SqlUtils.executeSqlFile(getConnection(), "sql/foreignKeyOff.sql");
            SqlUtils.executeSqlFile(getConnection(), "sql/truncateAllTables.sql");
            SqlUtils.executeSqlFile(getConnection(), "sql/foreignKeyOn.sql");
        } catch (Exception e) {
            System.out.println("Error truncating tables: " + e.getMessage());
        }
    }

    /**
     * Closes the database connection if it is open.
     *
     * @throws SQLException if closing, the connection fails
     */
    @Override
    public void closeConnection() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }
}
