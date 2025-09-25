package swm.test.database;

import org.junit.jupiter.api.*;
import swm.database.DatabaseConnection;

import java.sql.*;
import java.util.UUID;

public class DatabaseConnectionTest {
    private DatabaseConnection db;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseConnection();
        if (db.getConnection() == null || db.getConnection().isClosed()) {
            db.openConnection("src/main/resources/db.properties");
        }
        db.removeAllTables();
        db.createAllTables();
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

    @Test
    @DisplayName("closeConnectionTest - Connection is null")
    public void closeConnectionTest_ifNull() throws SQLException {
        DatabaseConnection databaseConnectionFailure = new DatabaseConnection();
        Assertions.assertDoesNotThrow(databaseConnectionFailure::closeConnection,
                "Problem should have been handled by exception");
    }

    @Nested
    @DisplayName("Tests for createAllTables")
    class createAllTablesTests {
        @Test
        @DisplayName("createAllTables - Successful")
        public void createAllTablesTest_success() throws SQLException {
            db.createAllTables();
            DatabaseMetaData meta = db.getConnection().getMetaData();
            ResultSet rs = meta.getTables(null, null, "customer", null);
            Assertions.assertTrue(rs.next(), "Table 'customer' should exist");

            rs = meta.getTables(null, null, "reading", null);
            Assertions.assertTrue(rs.next(), "Table 'reading' should exist");
        }
    }

    @Nested
    @DisplayName("Tests for removeAllTables")
    class removeAllTablesTests {
        @Test
        @DisplayName("removeAllTables - Successful")
        public void removeAllTablesTest_success() throws SQLException {
            db.removeAllTables();

            DatabaseMetaData meta = db.getConnection().getMetaData();

            ResultSet rsc = meta.getTables(null, null, "customer", null);
            Assertions.assertFalse(rsc.next(), "Table 'customer' should not exist");

            ResultSet rsr = meta.getTables(null, null, "reading", null);
            Assertions.assertFalse(rsr.next(), "Table 'reading' should not exist");
        }
    }

    @Nested
    @DisplayName("Tests for truncateAllTables")
    class truncateAllTablesTests {
        @Test
        @DisplayName("truncateAllTables - Successful")
        public void truncateAllTablesTest_success() throws SQLException {
            UUID customerId = UUID.randomUUID();
            UUID readingId = UUID.randomUUID();

            try (PreparedStatement ps = db.getConnection().prepareStatement(
                    "INSERT INTO customer (id, first_name, last_name, gender, birth_date) VALUES (?, ?, ?, ?, ?)")) {
                ps.setObject(1, customerId);
                ps.setString(2, "Max");
                ps.setString(3, "Mustermann");
                ps.setString(4, "M");
                ps.setDate(5, Date.valueOf("2003-05-01"));
                ps.executeUpdate();
            }

            try (PreparedStatement ps = db.getConnection().prepareStatement(
                    "INSERT INTO reading (id, customer_id, date_of_reading, kind_of_meter, meter_count, meter_id, comment, substitute) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setObject(1, readingId);
                ps.setObject(2, customerId);
                ps.setDate(3, Date.valueOf("2025-08-02"));
                ps.setString(4, "WASSER");
                ps.setDouble(5, 1520.5);
                ps.setString(6, "123");
                ps.setString(7, "water-test");
                ps.setBoolean(8, false);
                ps.executeUpdate();
            }

            db.truncateAllTables();

            try (Statement stmt = db.getConnection().createStatement()) {
                ResultSet rsc = stmt.executeQuery("SELECT * FROM customer");
                Assertions.assertFalse(rsc.next(), "Customer should be empty");

                ResultSet rsr = stmt.executeQuery("SELECT * FROM reading");
                Assertions.assertFalse(rsr.next(), "Reading should be empty");
            }
        }
    }
}