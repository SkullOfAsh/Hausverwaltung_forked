package swm.test;

import io.javalin.Javalin;
import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import swm.Reading.Reading;
import swm.Reading.ReadingDao;
import swm.customer.Customer;
import swm.customer.CustomerController;
import swm.customer.CustomerDao;
import swm.database.IDatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;


@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CustomerControllerTest extends DatabaseTestBase {

    private Connection connection;
    private Javalin app;
    private CustomerController customerController;

    @BeforeAll
    void setUp() throws SQLException {
        connection = DatabaseTestBase.getConnection();

        IDatabaseConnection dbConn = new IDatabaseConnection() {
            @Override public Connection getConnection() throws SQLException { return connection; }
            @Override public void openConnection(String filename) {}
            @Override
            public void createAllTables() {
                try (Statement st = connection.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS customer (" +
                            "id VARCHAR(36) PRIMARY KEY," +
                            "first_name VARCHAR(255)," +
                            "last_name VARCHAR(255)," +
                            "gender VARCHAR(1)," +
                            "birth_date DATE" +
                            ")");
                    st.execute("CREATE TABLE IF NOT EXISTS reading (" +
                            "id VARCHAR(36) PRIMARY KEY," +
                            "customer_id VARCHAR(36)," +
                            "meter_id VARCHAR(255)," +
                            "date_of_reading DATE," +
                            "meter_count DOUBLE," +
                            "substitute BOOLEAN," +
                            "kind_of_meter VARCHAR(50)," +
                            "comment VARCHAR(255)," +
                            "FOREIGN KEY (customer_id) REFERENCES customer(id) ON DELETE SET NULL" +
                            ")");
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
            @Override public void removeAllTables() {}
            @Override public void truncateAllTables() {}
            @Override public void closeConnection() throws SQLException {}
        };

        customerController = new CustomerController(dbConn);

// **wichtig**
        dbConn.createAllTables(); // <-- Tabellen erstellen





        app = Javalin.create();
        customerController.registerRoutes(app);

        app.start(0);

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = app.port();

        System.out.println("Starting CustomerController tests...");
    }

    @BeforeEach
    void clearDatabase() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("DELETE FROM reading");
            st.execute("DELETE FROM customer");
        }
    }

    @AfterEach
    void testFinished() {
        System.out.println("Test Completed");
    }

    @AfterAll
    void tearDown() throws SQLException {
        if (app != null) app.stop();
        System.out.println("CustomerController testing finished!");
    }

    @Nested
    @DisplayName("Tests for createCustomer")
    class CreateCustomer{

        @Test
        @DisplayName("successful without id")
        void createCustomer_successfulNoId() {
            String jsonBody = """
        {
          "customer": {
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "M",
            "birthDate": "2003-05-01"
          }
        }
        """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().log().all().statusCode(201).body("firstName", equalTo("Falk"))
                    .body("lastName", equalTo("Penzkirschner")).body("gender", equalTo("M"))
                    .body("birthDate", contains(2003, 5, 1));

        }

        @Test
        @DisplayName("successful with id")
        void createCustomer_successfulId() {
            String jsonBody = """
        {
          "customer": {
            "id": "11111111-1111-1111-1111-111111111111",
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "M",
            "birthDate": "2003-05-01"
          }
        }
        """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(201).body("id", equalTo("11111111-1111-1111-1111-111111111111"));
        }

        @Test
        @DisplayName("invalid UUID format")
        void createCustomer_invalidUUID() {
            String jsonBody = """
    {
      "customer": {
        "id": "invalid-uuid",
        "firstName": "Falk",
        "lastName": "Penzkirschner",
        "gender": "M",
        "birthDate": "2003-05-01"
      }
    }
    """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400)
                    .body(containsString("Error while trying to create customer"));
        }

        @Test
        @DisplayName("invalid body")
        void createCustomer_invalidBody() {
            // Fehlendes Pflichtfeld gender
            String jsonBody = """
        {
          "customer": {
            "firstName": "Falk",
            "lastName": "Penzkirschner"
          }
        }
        """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400).body(containsString("Invalid customer object"));
        }

        @Test
        @DisplayName("missing Customer Object")
        void createCustomer_missingCustomerObject() {
            String jsonBody = "{}";

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400).body(containsString("Invalid customer object"));
        }

        @Test
        @DisplayName("empty request body")
        void createCustomer_emptyBody() {
            String jsonBody = "";

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400).body(containsString("Error while trying to create customer"));
        }

        @Test
        @DisplayName("invalid Gender")
        void createCustomer_invalidPart(){
            String jsonBody = """
        {
          "customer": {
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "X",
            "birthDate": "2003-05-01"
          }
        }
        """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400).body(containsString("Invalid customer object"));
        }

        @Test
        @DisplayName("invalid birthDate format")
        void createCustomer_invalidBirthDateFormat() {
            String jsonBody = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "not-a-date"
                      }
                    }
                    """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400)
                    .body(containsString("Error while trying to create customer"));
        }

        @Test
        @DisplayName("successful with null id")
        void createCustomer_nullId() {
            String jsonBody = """
                    {
                      "customer": {
                        "id": null,
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            given().contentType("application/json").body(jsonBody)
                    .when().post("/customers")
                    .then().statusCode(201)
                    .body("id", notNullValue());
        }

        @Test
        @DisplayName("successful without birthDate")
        void createCustomer_noBirthDate() {
            String jsonBody = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M"
                      }
                    }
                    """;

            given()
                    .contentType("application/json")
                    .body(jsonBody)
                    .when()
                    .post("/customers")
                    .then()
                    .statusCode(201)
                    .body("birthDate", nullValue())
                    .body("firstName", equalTo("Falk"))
                    .body("lastName", equalTo("Penzkirschner"))
                    .body("gender", equalTo("M"));
        }

    }


    @Nested
    @DisplayName("Tests for updateCustomer")
    class updateCustomer{
        @Test
        @DisplayName("successful")
        void updateCustomer_successful() {
            String createJson = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;
            String id = given().contentType("application/json").body(createJson).when().post("/customers")
                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(201).extract().path("id");

            // Jetzt aktualisieren
            String updateJson = String.format("""
                    {
                      "customer": {
                        "id": "%s",
                        "firstName": "Peter",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """, id);

            given().contentType("application/json").body(updateJson).when().put("/customers")
                    .then().statusCode(200).body(equalTo("Customer was updated"));
        }

        @Test
        @DisplayName("missing Id")
        void updateCustomer_missingId(){
            String json = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            given().contentType("application/json").body(json).when().put("/customers")
                    .then().statusCode(400).body(equalTo("Id is missing"));
        }


        @Test
        @DisplayName("missing Customer Object")
        void updateCustomer_customerNotFound(){
            String json = """
                    {
                      "customer": {
                        "id": "00000000-0000-0000-0000-000000000000",
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            given().contentType("application/json").body(json).when().put("/customers")
                    .then().statusCode(404).body(equalTo("Customer not found"));
        }

        @Test
        @DisplayName("invalid gender")
        void updateCustomer_invalidPart() {
            // Zuerst einen gültigen Kunden anlegen
            String createJson = """
        {
          "customer": {
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "M",
            "birthDate": "2003-05-01"
          }
        }
        """;

            String id = given()
                    .contentType("application/json")
                    .body(createJson)
                    .when()
                    .post("/customers")
                    .then()
                    .statusCode(201)
                    .extract()
                    .path("id");

            // Nun Update mit ungültigem Gender "X"
            String updateJson = String.format("""
        {
          "customer": {
            "id": "%s",
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "X",
            "birthDate": "2003-05-01"
          }
        }
        """, id);

            given()
                    .contentType("application/json")
                    .body(updateJson)
                    .when()
                    .put("/customers")
                    .then()
                    .statusCode(400)
                    .body(containsString("Invalid customer object"));
        }

        @Test
        @DisplayName("invalid UUID in id")
        void updateCustomer_invalidUUID() {
            String json = """
                    {
                      "customer": {
                        "id": "invalid-uuid",
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            given().contentType("application/json").body(json).when().put("/customers")
                    .then().statusCode(400)
                    .body(containsString("Error while trying to update customer"));
        }


        @Test
        @DisplayName("invalid birthDate format")
        void updateCustomer_invalidBirthDate() {
            // Kunde anlegen
            String createJson = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;
            String id = given()
                    .contentType("application/json")
                    .body(createJson)
                    .when()
                    .post("/customers")
                    .then()
                    .statusCode(201)
                    .extract()
                    .path("id");

            // Update mit falschem Datum
            String updateJson = String.format("""
                    {
                      "customer": {
                        "id": "%s",
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "not-a-date"
                      }
                    }
                    """, id);

            given()
                    .contentType("application/json")
                    .body(updateJson)
                    .when()
                    .put("/customers")
                    .then()
                    .statusCode(400)
                    .body(containsString("Error while trying to update customer"));
        }

        @Test
        @DisplayName("missing birthDate field")
        void updateCustomer_missingBirthDate() {
            String createJson = """
        {
          "customer": {
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "M",
            "birthDate": "2003-05-01"
          }
        }
        """;
            String id = given().contentType("application/json").body(createJson).when().post("/customers")
                    .then().statusCode(201).extract().path("id");

            String updateJson = String.format("""
        {
          "customer": {
            "id": "%s",
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "M"
          }
        }
        """, id);

            given().contentType("application/json").body(updateJson).when().put("/customers")
                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(200);


        }

        @Test
        @DisplayName("birthDate explicitly null")
        void updateCustomer_birthDateExplicitlyNull() {
            // Erst Kunden anlegen
            String createJson = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;
            String id = given().contentType("application/json").body(createJson).when().post("/customers")
                    .then().statusCode(201).extract().path("id");

            // Update mit birthDate=null
            String updateJson = String.format("""
                    {
                      "customer": {
                        "id": "%s",
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": null
                      }
                    }
                    """, id);

            given().contentType("application/json").body(updateJson).when().put("/customers")
                    .then().statusCode(200).body(equalTo("Customer was updated"));
        }

    }

    @Nested
    @DisplayName("Tests for readAllCustomers")
    class readAllCustomers{
        @Test
        @DisplayName("successful")
        void readAllCustomers_successful(){
            String createJson = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;
            given().contentType("application/json").body(createJson).when().post("/customers")
                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(201).extract().path("id");

            given().when().get("/customers")
                    .then().statusCode(200).body("customers.size()", equalTo(1));
        }

        @Test
        @DisplayName("empty")
        void readAllCustomers_empty(){
            given().when().get("/customers")
                    .then().statusCode(200).body("customers.size()", equalTo(0));
        }

        @Test
        @DisplayName("customer with null birthDate")
        void readAllCustomers_customerWithNullBirthDate() {
            String jsonBody = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M"
                      }
                    }
                    """;

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(201);

            given().when().get("/customers")
                    .then().statusCode(200)
                    .body("customers.size()", equalTo(1))
                    .body("customers[0].birthDate", nullValue());
        }

    }

    @Nested
    @DisplayName("Tests for readCustomer")
    class readCustomer{
        @Test
        @DisplayName("successful")
        void readCustomer_successful(){
            String createJson = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            String id = given().contentType("application/json").body(createJson).when().post("/customers")
                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(201).extract().path("id");

            given().when().get("/customers/" + id).then().statusCode(200).body("customer.id", equalTo(id));



        }

        @Test
        @DisplayName("invalid Id")
        void readCustomer_invalidId(){
            given().when().get("/customers/uh9asdfuhadf").then().statusCode(500);
        }

        @Test
        @DisplayName("missing Customer Object")
        void readCustomer_customerNotFound(){
            given().when().get("/customers/00000000-0000-0000-0000-000000000000")
                    .then().statusCode(404).body(equalTo("Customer not found"));
        }

        @Test
        @DisplayName("customer with null birthDate")
        void readCustomer_customerWithNullBirthDate() {
            String createJson = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": null
                      }
                    }
                    """;

            String id = given().contentType("application/json").body(createJson).when().post("/customers")
                    .then().statusCode(201).extract().path("id");

            given().when().get("/customers/" + id)
                    .then().statusCode(200)
                    .body("customer.id", equalTo(id))
                    .body("customer.birthDate", nullValue());
        }

    }

    //TODO: DELETE CUSTOMER ÜBERARBEITEN UND TESTEN!

    @Nested
    @DisplayName("Tests for deleteCustomer")
    class DeleteCustomer {
        @Test
        @DisplayName("Delete existing customer with readings via REST")
        void deleteCustomerWithReadings() throws SQLException {
            // 1. Kunde anlegen
            Customer customer = new Customer();
            customer.setId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
            customer.setFirstName("Max");
            customer.setLastName("Mustermann");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(1990, 1, 1));
            new CustomerDao(connection).createCustomer(customer);

            // 2. Ablesung für den Kunden anlegen
            Reading reading = new Reading();
            reading.setId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.of(2025, 8, 26));
            reading.setMeterId("Meter-01");
            reading.setMeterCount(100.5);
            reading.setSubstitute(false);
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);
            reading.setComment("Test Reading");
            new ReadingDao(connection).createReading(reading, new CustomerDao(connection));

            // 3. DELETE-Request ausführen
            given()
                    .when()
                    .delete("/customers/22222222-2222-2222-2222-222222222222")
                    .then()
                    .statusCode(200)
                    .body("customer.uuid", equalTo("22222222-2222-2222-2222-222222222222"))
                    .body("customer.firstName", equalTo("Max"))
                    .body("readings[0].uuid", equalTo("33333333-3333-3333-3333-333333333333"))
                    .body("readings[0].customer", nullValue())
                    .body("readings[0].meterId", equalTo("Meter-01"))
                    .body("readings[0].kindOfMeter", equalTo("STROM"))
                    .body("readings[0].metercount", equalTo(100.5f))
                    .body("readings[0].substitute", equalTo(false))
                    .body("readings[0].comment", equalTo("Test Reading"));

            // 4. Optional: Prüfen, dass der Kunde wirklich gelöscht wurde
            List<Customer> remainingCustomers = new CustomerDao(connection).readAllCustomers();
            Assertions.assertTrue(remainingCustomers.isEmpty(), "Customer should be deleted");

            // 5. Optional: Prüfen, dass die Ablesung noch existiert und customer = null
            List<Reading> remainingReadings = new ReadingDao(connection).readAllReadings(new CustomerDao(connection));
            Assertions.assertEquals(1, remainingReadings.size());
            Assertions.assertNull(remainingReadings.get(0).getCustomer(), "Reading.customer should be null");
        }




        @Test
        @DisplayName("Delete non-existing customer")
        void deleteNonExistingCustomer() {
            UUID nonExistingId = UUID.randomUUID();
            given()
                    .when().delete("/customers/" + nonExistingId)
                    .then()
                    .statusCode(404)
                    .body(containsString("Customer not found"));
        }

        @Test
        @DisplayName("Delete customer without readings")
        void deleteCustomerWithoutReadings() {
            // Neuen Kunden ohne Ablesung erstellen
            String customerJson = """
                    {
                      "customer": {
                        "firstName": "NoReading",
                        "lastName": "User",
                        "gender": "M"
                      }
                    }
                    """;

            UUID idNoReading = UUID.fromString(
                    given().contentType("application/json").body(customerJson)
                            .when().post("/customers")
                            .then().statusCode(201)
                            .extract().path("id")
            );

            // DELETE: Methode löscht den Kunden und liefert 200 mit leerem readings-Array
            given()
                    .when().delete("/customers/" + idNoReading)
                    .then()
                    .statusCode(200)
                    .body("customer.uuid", equalTo(idNoReading.toString()))
                    .body("readings", hasSize(0));

            // Prüfen, dass Kunde nicht mehr existiert (nach dem Löschen)
            given().when().get("/customers/" + idNoReading)
                    .then().statusCode(404);
        }


        @Test
        @DisplayName("Delete with invalid UUID format")
        void deleteInvalidUUID() {
            given()
                    .when().delete("/customers/invalid-uuid")
                    .then()
                    .statusCode(400);
        }
    }




}
