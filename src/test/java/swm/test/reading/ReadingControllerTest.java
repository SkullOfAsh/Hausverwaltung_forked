package swm.test.reading;

import io.javalin.Javalin;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.json.JSONObject;
import org.junit.jupiter.api.*;
import swm.customer.Customer;
import swm.customer.CustomerDao;
import swm.database.IDatabaseConnection;
import swm.reading.Reading;
import swm.reading.ReadingController;
import swm.reading.ReadingDao;
import swm.test.common.DatabaseTestBase;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.UUID;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ReadingControllerTest extends DatabaseTestBase {

    private Javalin app;
    private final int port = 7078;
    private ReadingDao readingDao;
    private CustomerDao customerDao;

    private UUID existingCustomerId;
    private UUID existingReadingId;

    @BeforeAll
    public void setup() throws Exception {
        if (connection == null || connection.isClosed()) {
            DatabaseTestBase.globalSetup();
        }

        IDatabaseConnection db = new IDatabaseConnection() {
            @Override
            public void openConnection(String filename) {
            }

            @Override
            public void createAllTables() {
            }

            @Override
            public void removeAllTables() {
            }

            @Override
            public void truncateAllTables() {
            }

            @Override
            public void closeConnection() {
            }

            @Override
            public Connection getConnection() {
                return connection;
            }
        };

        customerDao = new CustomerDao(connection);
        readingDao = new ReadingDao(connection);
        ReadingController controller = new ReadingController(db);

        app = Javalin.create().start(port);
        controller.registerRoutes(app);

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;

        existingCustomerId = UUID.randomUUID();
        Customer customer = new Customer();
        customer.setId(existingCustomerId);
        customer.setFirstName("Test");
        customer.setLastName("Kunde");
        customer.setGender(Customer.Gender.M);
        customerDao.createCustomer(customer);
    }

    @AfterAll
    public void tearDown() throws Exception {
        if (app != null) app.stop();
        if (connection != null && !connection.isClosed()) {
            DatabaseTestBase.globalTeardown();
        }
    }

    @Test
    @Order(1)
    public void testPostReading_success() {
        JSONObject readingJson = new JSONObject()
                .put("customer", new JSONObject().put("id", existingCustomerId.toString()))
                .put("dateOfReading", LocalDate.now().toString())
                .put("meterId", "M-1111")
                .put("meterCount", 100.0)
                .put("kindOfMeter", "STROM")
                .put("substitute", false);

        String readingId =
                given()
                        .contentType(ContentType.JSON)
                        .body(readingJson.toString())
                        .when()
                        .post("/readings")
                        .then()
                        .statusCode(201)
                        .body("meterId", equalTo("M-1111"))
                        .extract()
                        .path("id");

        existingReadingId = UUID.fromString(readingId);
    }

    @Test
    @Order(2)
    public void testGetReadingByUuid_success() {
        when()
                .get("/readings/" + existingReadingId)
                .then()
                .statusCode(200)
                .body("meterId", equalTo("M-1111"));
    }

    @Test
    @Order(3)
    public void testPutReading_success() {
        JSONObject readingJson = new JSONObject()
                .put("customer", new JSONObject().put("id", existingCustomerId.toString()))
                .put("dateOfReading", LocalDate.now().toString())
                .put("meterId", "M-2222")
                .put("meterCount", 200.0)
                .put("kindOfMeter", "WASSER")
                .put("substitute", false);

        given()
                .contentType(ContentType.JSON)
                .body(readingJson.toString())
                .when()
                .put("/readings/" + existingReadingId)
                .then()
                .statusCode(200)
                .body(equalTo("Reading updated successfully"));
    }

    @Test
    @Order(4)
    public void testDeleteReading_success() {
        when()
                .delete("/readings/" + existingReadingId)
                .then()
                .statusCode(200)
                .body("message", equalTo("Reading deleted successfully"));
    }

    @Test
    @Order(5)
    public void testGetReadings_noFilters() {
        when()
                .get("/readings")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON);
    }

    @Test
    @Order(6)
    public void testGetReadings_withFilters_success() {
        given()
                .queryParam("customer", existingCustomerId.toString())
                .queryParam("start", LocalDate.now().minusDays(1).toString())
                .queryParam("end", LocalDate.now().plusDays(1).toString())
                .queryParam("kindOfMeter", "STROM")
                .when()
                .get("/readings")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON);
    }

    @Test
    @Order(7)
    public void testGetReadingByUuid_notFound() {
        UUID random = UUID.randomUUID();
        when()
                .get("/readings/" + random)
                .then()
                .statusCode(404)
                .body("error", equalTo("Reading not found"));
    }

    @Test
    @Order(8)
    public void testPutReading_notFound() {
        UUID random = UUID.randomUUID();
        JSONObject readingJson = new JSONObject()
                .put("customer", new JSONObject().put("id", existingCustomerId.toString()))
                .put("dateOfReading", LocalDate.now().toString())
                .put("meterId", "M-9999")
                .put("meterCount", 123.0)
                .put("kindOfMeter", "WASSER")
                .put("substitute", false);

        given()
                .contentType(ContentType.JSON)
                .body(readingJson.toString())
                .when()
                .put("/readings/" + random)
                .then()
                .statusCode(404)
                .body("error", equalTo("Reading not found"));
    }

    @Test
    @Order(9)
    public void testDeleteReading_notFound() {
        UUID random = UUID.randomUUID();
        when()
                .delete("/readings/" + random)
                .then()
                .statusCode(404)
                .body("error", equalTo("Reading not found"));
    }

    @Test
    @Order(10)
    public void testGetReadingByUuid_invalidUUID() {
        when()
                .get("/readings/INVALID-UUID")
                .then()
                .statusCode(400)
                .body("error", equalTo("Invalid UUID format"));
    }

    @Test
    @Order(11)
    public void testGetReadings_invalidDateFormat() {
        given()
                .queryParam("start", "2025-13-99") // ungültiges Datum
                .when()
                .get("/readings")
                .then()
                .statusCode(400)
                .body("error", containsString("Invalid date format"));
    }

    @Test
    @Order(12)
    public void testPostReading_invalidBody() {
        JSONObject invalidReading = new JSONObject() // kein gültiger Kunde etc.
                .put("meterId", "M-FAIL");

        given()
                .contentType(ContentType.JSON)
                .body(invalidReading.toString())
                .when()
                .post("/readings")
                .then()
                .statusCode(anyOf(is(400), is(500))); // abhängig von Schema/DAO-Verhalten
    }
}
