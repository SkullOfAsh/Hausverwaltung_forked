package swm.test.common;

import org.junit.jupiter.api.*;
import swm.Util.SqlUtils;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.*;
import java.sql.DriverManager;
import java.util.Properties;

public abstract class DatabaseTestBase {

    protected static Connection connection;

    /**
     * Initializes the database connection and sets up the test database before all tests.
     *
     * @throws Exception if loading properties or database setup fails
     */
    @BeforeAll
    public static void globalSetup() throws Exception {
        String filename = "src/test/resources/db_test.properties";
        Properties prop = new Properties();
        try (FileInputStream fis = new FileInputStream("src/test/resources/db_test.properties")) {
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

        SqlUtils.executeSqlFile(connection, "sql/foreignKeyOff.sql");
        SqlUtils.executeSqlFile(connection, "sql/dropAllTables.sql");
        SqlUtils.executeSqlFile(connection, "sql/createAllTables.sql");
        SqlUtils.executeSqlFile(connection, "sql/insertTestData.sql");
        SqlUtils.executeSqlFile(connection, "sql/foreignKeyOn.sql");
    }

    /**
     * Closes the database connection after all tests have finished.
     *
     * @throws Exception if closing, the connection fails
     */
    @AfterAll
    public static void globalTeardown() throws Exception {
        connection.close();
    }

    /**
     * Returns the shared database connection for use in derived test classes.
     *
     * @return the database connection
     */
    public static Connection getConnection() {
        return connection;
    }
}