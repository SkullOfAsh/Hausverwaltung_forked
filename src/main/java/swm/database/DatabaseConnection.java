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

    @Override
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String filename = "src/main/resources/db.properties";
            openConnection(filename);
        }
        return connection;
    }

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

    @Override
    public void createAllTables() {
        try {
            if (connection == null || connection.isClosed()) {
                openConnection("src/main/resources/db.properties");
            }
            SqlUtils.executeSqlFile(connection, "sql/createAllTables.sql");
        } catch (Exception e) {
            System.out.println("Error creating tables: " + e.getMessage());
            //e.printStackTrace();
            //remove // for testing reasons
        }
    }

    @Override
    public void removeAllTables() {
        try {
            if (connection == null || connection.isClosed()) {
                openConnection("src/main/resources/db.properties");
            }
            SqlUtils.executeSqlFile(connection, "sql/dropAllTables.sql");
        } catch (Exception e) {
            System.out.println("Error removing tables: " + e.getMessage());
            //e.printStackTrace();
            //remove // for testing reasons
        }
    }

    @Override
    public void truncateAllTables() {
        try {
            if (connection == null || connection.isClosed()) {
                openConnection("src/main/resources/db.properties");
            }
            // Disable foreign key checks to allow truncation
            SqlUtils.executeSqlFile(connection, "sql/foreignKeyOff.sql");
            // Truncate all tables
            SqlUtils.executeSqlFile(connection, "sql/truncateAllTables.sql");
            // Re-enable foreign key checks
            SqlUtils.executeSqlFile(connection, "sql/foreignKeyOn.sql");
        } catch (Exception e) {
            System.out.println("Error truncating tables: " + e.getMessage());
            //e.printStackTrace();
            //remove // for testing reasons
        }
    }

    @Override
    public void closeConnection() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }
}
