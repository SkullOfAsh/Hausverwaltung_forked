//package swm.test;
//
//import org.junit.jupiter.api.*;
//import swm.database.DatabaseConnection;
//
//import java.sql.ResultSet;
//import java.sql.SQLException;
//import java.sql.Connection;
//import java.sql.Statement;
//import java.util.UUID;
//
//
//public class DatabaseConnectionTest {
//    private DatabaseConnection db;
//
//    @BeforeEach
//    void setUp() throws SQLException {
//        db = new DatabaseConnection();
//        if (db.getConnection() == null || db.getConnection().isClosed()) {
//            db.openConnection("src/main/resources/db.properties");
//        }
//        db.removeAllTables();
//        db.createAllTables();
//    }
//
//    @AfterEach
//    void tearDown() throws SQLException {
//        db.closeConnection();
//    }
//
//    @Test
//    public void testConnection() throws SQLException {
//        Connection connection = db.getConnection();
//        Assertions.assertNotNull(connection, "Connection should not be null");
//    }
//
//    @Test
//    @DisplayName("closeConnectionTest - Connection is null")
//    public void closeConnectionTest_ifNull() throws SQLException {
//        DatabaseConnection databaseConnectionFailure = new DatabaseConnection();
//        Assertions.assertDoesNotThrow(databaseConnectionFailure::closeConnection,
//                "Problem should have been handled by exception");
//    }
//
//
//    //Tests for Missed Instructions
//    @Nested
//    @DisplayName("Tests for createAllTables")
//    class createAllTablesTests{
//
//        @Test
//        @DisplayName("createAllTables - Successful")
//        public void createAllTablesTest_success() throws SQLException {
//            db.createAllTables();
//            var meta = db.getConnection().getMetaData();
//            ResultSet rs = meta.getTables(null, null, "customer", null);
//            Assertions.assertTrue(rs.next(), "Table 'customer' should exist");
//
//            rs = meta.getTables(null, null, "reading", null);
//            Assertions.assertTrue(rs.next(), "Table 'reading' should exist");
//
//
//        }
//
//        @Test
//        @DisplayName("createAllTables - SQL-Exception")
//        public void createAllTablesTest_sqlException() throws SQLException {
//            db.closeConnection();
//            Assertions.assertDoesNotThrow(() ->
//                    db.createAllTables(), "Problem should have been handled by exception");
//        }
//    }
//
//    @Nested
//    @DisplayName("Tests for removeAllTables")
//    class removeAllTablesTests{
//        @Test
//        @DisplayName("removeAllTables - Successful")
//        public void removeAllTablesTest_success() throws SQLException {
//            db.createAllTables();
//            db.removeAllTables();
//
//            var meta = db.getConnection().getMetaData();
//
//            ResultSet rsc = meta.getTables(null, null, "customer", null);
//            Assertions.assertFalse(rsc.next(), "Table 'customer' should not exist");
//
//            ResultSet rsr = meta.getTables(null, null, "reading", null);
//            Assertions.assertFalse(rsr.next(), "Table 'reading' should not exist");
//
//
//        }
//
//        @Test
//        @DisplayName("removeAllTables - SQL-Exception")
//        public void removeAllTablesTest_sqlException() throws SQLException {
//            db.createAllTables();
//            db.closeConnection();
//            Assertions.assertDoesNotThrow(() ->
//                    db.removeAllTables(), "Problem should have been handled by exception");
//        }
//    }
//
//    @Nested
//    @DisplayName("Tests for truncateAllTables")
//    class truncateAllTablesTests{
//        @Test
//        @DisplayName("truncateAllTables - Successful")
//        public void truncateAllTablesTest_success() throws SQLException {
//            UUID customerId = UUID.randomUUID();
//            UUID readingId = UUID.randomUUID();
//            db.createAllTables();
//            try(Statement statement = db.getConnection().createStatement()) {
//                statement.executeUpdate("INSERT INTO customer (id, first_name, last_name, gender, birth_date)" +
//                        "VALUES ('" + customerId.toString() + "', 'Falk', 'Penzkischner', 'M', '2003-05-01')");
//                statement.executeUpdate("INSERT INTO reading (id, customer_id, date_of_reading, kind_of_meter, meter_count, meter_id, comment, substitute)" +
//                        "VALUES ('" + readingId.toString() + "','" + customerId.toString() + "', '2025-08-02', 'WASSER', 1520.5, '123', 'water-test', false)");
//
//                db.truncateAllTables();
//
//                var rsc = statement.executeQuery("SELECT * FROM customer");
//                Assertions.assertFalse(rsc.next(), "Customer should be empty");
//
//                var rsr = statement.executeQuery("SELECT * FROM reading");
//                Assertions.assertFalse(rsr.next(), "Reading should be empty");
//            }
//
//        }
//
//        @Test
//        @DisplayName("truncateAllTables - SQL-Exception")
//        public void truncateAllTablesTest_sqlException() throws SQLException {
//            db.createAllTables();
//            db.closeConnection();
//            Assertions.assertDoesNotThrow(()
//                    -> db.truncateAllTables(), "Problem should have been handled by exception");
//        }
//    }
//
//    //Console: mvn clean test site
//}
