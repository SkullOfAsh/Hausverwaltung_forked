package swm.test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Assertions.*;
import swm.DatabaseConnection;

import java.sql.SQLException;
import java.sql.Connection;



public class DatabaseConnectionTest {
    private DatabaseConnection db;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseConnection();
        db.openConnection("src/main/resources/db.properties");
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.closeConnection();
    }

    @Test
    public void testConnection() throws SQLException {
        Connection connection = db.getConnection();
        Assertions.assertNotNull(connection, "Connection should not be null");
    }
}
