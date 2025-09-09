//package swm.test;
//
//import io.javalin.Javalin;
//import org.junit.jupiter.api.*;
//import swm.database.DatabaseConnection;
//import swm.database.IDatabaseConnection;
//import swm.database.SetupDB;
//
//import java.sql.Connection;
//import java.sql.ResultSet;
//import java.sql.SQLException;
//import java.sql.Statement;
//
//import static io.restassured.RestAssured.given;
//
//public class SetupDBTest {
//
//    private static Javalin app;
//    private static IDatabaseConnection iDatabaseConnection;
//
//    @BeforeAll
//    static void startServer() throws Exception {
//        iDatabaseConnection = new DatabaseConnection();
//        iDatabaseConnection.openConnection("src/main/resources/db.properties");
//
//        SetupDB setupDB = new SetupDB(iDatabaseConnection);
//
//        app = Javalin.create().start(7000);
//        setupDB.registerRoutes(app);
//    }
//
//    @AfterAll
//    static void setupDBTestsFinish() throws SQLException {
//        if (app != null) app.stop();
//        if (iDatabaseConnection != null) iDatabaseConnection.closeConnection();
//        System.out.println("SetupDB testing finished!");
//    }
//
//    @AfterEach
//    void tearDown() throws Exception {
//        System.out.println("Test Completed");
//    }
//
//    @Test
//    void deleteTables_successful() {
//        given().when().delete("http://localhost:7000/setupDB").then().statusCode(200);
//    }
//
//    @Test
//    void createTables_successful() throws Exception {
//        given().when().delete("http://localhost:7000/setupDB").then().statusCode(200);
//
//        try (Connection conn = iDatabaseConnection.getConnection();
//             Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM Customer")) {
//            rs.next();
//            int count = rs.getInt(1);
//            Assertions.assertEquals(0, count, "Customer table should be empty after setupDB");
//        }
//
//        try (Connection conn = iDatabaseConnection.getConnection();
//             Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM Reading")) {
//            rs.next();
//            int count = rs.getInt(1);
//            Assertions.assertEquals(0, count, "Reading table should be empty after setupDB");
//        }
//    }
//}
//
