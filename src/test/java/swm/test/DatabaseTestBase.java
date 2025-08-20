package swm.test;

import org.junit.jupiter.api.*;
import swm.Util.SqlUtils;

import java.sql.*;
import java.sql.DriverManager;

public abstract class DatabaseTestBase {

    protected static Connection connection;

    @BeforeAll
    static void globalSetup() throws Exception {
        connection = DriverManager.getConnection(
            "jdbc:mariadb://localhost:3306/hausverwaltung_test?allowMultiQueries=true", "hausverwaltung-test", "1234"
        );

        SqlUtils.executeSqlFile(connection, "sql/foreignKeyOff.sql");
        SqlUtils.executeSqlFile(connection, "sql/dropAllTables.sql");
        SqlUtils.executeSqlFile(connection, "sql/createAllTables.sql");
        SqlUtils.executeSqlFile(connection, "sql/insertTestData.sql");
        SqlUtils.executeSqlFile(connection, "sql/foreignKeyOn.sql");
    }

    @AfterAll
    static void globalTeardown() throws Exception {
        connection.close();
    }

    public static Connection getConnection() {
        return connection;
    }
}