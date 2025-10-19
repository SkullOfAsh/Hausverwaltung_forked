package swm.test.customer;

import io.javalin.Javalin;
import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import swm.reading.Reading;
import swm.reading.ReadingDao;
import swm.customer.Customer;
import swm.customer.CustomerController;
import swm.customer.CustomerDao;
import swm.database.IDatabaseConnection;
import swm.test.common.DatabaseTestBase;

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

        dbConn.createAllTables();

        //Factory Method -> initializes new Javalin-Application
        app = Javalin.create();
        customerController.registerRoutes(app);

        //starts webserver -> 0 means there is no given port -> operating systems gives port automatically
        app.start(0);

        //test-request will be sent to local server
        RestAssured.baseURI = "http://localhost";
        //tells RestAssured the actual used port of the Javalin instance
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
        if (app != null){
            app.stop();
        }
        System.out.println("CustomerController testing finished!");
    }

    @Nested
    @DisplayName("Tests for createCustomer")
    class CreateCustomer {

        @Test
        @DisplayName("createCustomer - Successful without id")
        void createCustomer_successfulNoId() {
            //defines request body -> information that are sent to server as http-post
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

            //given->starts request definition | contentType -> sets HTTP-Header -> so that server knows that it is json
            //body -> sets json-text to request body | when -> leads to action | post -> executes http post request
            //then -> switchin from request to checking the response | statusCode -> check if server answer is 201
            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(201).body("firstName", equalTo("Falk"))
                    .body("lastName", equalTo("Penzkirschner")).body("gender", equalTo("M"))
                    .body("birthDate", contains(2003, 5, 1));

        }

        @Test
        @DisplayName("createCustomer - Successful with id")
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
        @DisplayName("createCustomer - Invalid UUID format")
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
        @DisplayName("createCustomer - Invalid body")
        void createCustomer_invalidBody() {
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
        @DisplayName("createCustomer - Missing customer object")
        void createCustomer_missingCustomerObject() {
            String jsonBody = "{}";

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400).body(containsString("Invalid customer object"));
        }

        @Test
        @DisplayName("createCustomer - Empty request body")
        void createCustomer_emptyBody() {
            String jsonBody = "";

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(400).body(containsString("Error while trying to create customer"));
        }

        @Test
        @DisplayName("createCustomer - Invalid gender")
        void createCustomer_invalidPart() {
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
        @DisplayName("createCustomer - Invalid birthDate format")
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
        @DisplayName("createCustomer - Successful with null id")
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
        @DisplayName("createCustomer - Successful without birthDate")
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

            given().contentType("application/json").body(jsonBody).when().post("/customers")
                    .then().statusCode(201).body("birthDate", nullValue()).body("firstName", equalTo("Falk"))
                    .body("lastName", equalTo("Penzkirschner")).body("gender", equalTo("M"));
        }

        @Test
        @DisplayName("createCustomer - Empty firstName or lastName")
        void createCustomer_emptyFirstOrLastName() {
            String jsonBodyFirstEmpty = """
                    {
                      "customer": {
                        "firstName": "",
                        "lastName": "Penzkirschner",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            given().contentType("application/json").body(jsonBodyFirstEmpty)
                    .when().post("/customers")
                    .then().statusCode(400)
                    .body(containsString("First Name and Last Name cannot be empty"));

            String jsonBodyLastEmpty = """
                    {
                      "customer": {
                        "firstName": "Falk",
                        "lastName": "",
                        "gender": "M",
                        "birthDate": "2003-05-01"
                      }
                    }
                    """;

            given().contentType("application/json").body(jsonBodyLastEmpty)
                    .when().post("/customers")
                    .then().statusCode(400)
                    .body(containsString("First Name and Last Name cannot be empty"));
        }


    }


    @Nested
    @DisplayName("Tests for updateCustomer")
    class updateCustomer{
        @Test
        @DisplayName("updateCustomer - Successful")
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
                    .then().statusCode(201).extract().path("id");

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
        @DisplayName("updateCustomer - Missing id")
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
        @DisplayName("updateCustomer - Missing customer object")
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
        @DisplayName("updateCustomer - Invalid gender")
        void updateCustomer_invalidPart() {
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
            "gender": "X",
            "birthDate": "2003-05-01"
          }
        }
        """, id);

            given().contentType("application/json").body(updateJson).when().put("/customers").then()
                    .statusCode(400).body(containsString("Invalid customer object"));
        }

        @Test
        @DisplayName("updateCustomer - Invalid UUID in id")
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
                    .then().statusCode(400).body(containsString("Error while trying to update customer"));
        }


        @Test
        @DisplayName("updateCustomer - Invalid birthDate format")
        void updateCustomer_invalidBirthDate() {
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
            String id = given().contentType("application/json").body(createJson).when().post("/customers").then()
                    .statusCode(201).extract().path("id");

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

            given().contentType("application/json").body(updateJson).when().put("/customers").then()
                    .statusCode(400).body(containsString("Error while trying to update customer"));
        }

        @Test
        @DisplayName("updateCustomer - Missing birthDate field")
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
                    .then().statusCode(200);


        }

        @Test
        @DisplayName("updateCustomer - BirthDate explicitly null")
        void updateCustomer_birthDateExplicitlyNull() {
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
                        "gender": "M",
                        "birthDate": null
                      }
                    }
                    """, id);

            given().contentType("application/json").body(updateJson).when().put("/customers")
                    .then().statusCode(200).body(equalTo("Customer was updated"));
        }

        @Test
        @DisplayName("updateCustomer - Missing firstName")
        void updateCustomer_missingFirstName() {
            //create customer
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

            //--Request Post Customer--
            //extract says I want a specific part of the answer, path says I want the id
            String id = given().contentType("application/json").body(createJson)
                    .when().post("/customers").then().statusCode(201).extract().path("id");


            //prepare update Json and gives the id that was extracted just before
            String updateJson = String.format("""
            {
              "customer": {
                "id": "%s",
                "lastName": "Penzkirschner",
                "gender": "M",
                "birthDate": "2003-05-01"
              }
            }
            """, id);

            //request updating customer
            given().contentType("application/json").body(updateJson)
                    .when().put("/customers")
                    .then().statusCode(400).body(equalTo("Invalid customer object -> firstName is required"));
        }

        @Test
        @DisplayName("updateCustomer - Empty lastName")
        void updateCustomer_emptyLastName() {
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
            String id = given().contentType("application/json").body(createJson)
                    .when().post("/customers").then().statusCode(201).extract().path("id");

            String updateJson = String.format("""
            {
              "customer": {
                "id": "%s",
                "firstName": "Falk",
                "lastName": "",
                "gender": "M",
                "birthDate": "2003-05-01"
              }
            }
            """, id);

            given().contentType("application/json").body(updateJson)
                    .when().put("/customers")
                    .then().statusCode(400).body(equalTo("Invalid customer object -> lastName is required"));
        }

        @Test
        @DisplayName("updateCustomer - Empty gender")
        void updateCustomer_emptyGender() {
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
            String id = given().contentType("application/json").body(createJson)
                    .when().post("/customers").then().statusCode(201).extract().path("id");

            String updateJson = String.format("""
        {
          "customer": {
            "id": "%s",
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "",
            "birthDate": "2003-05-01"
          }
        }
        """, id);

            given().contentType("application/json").body(updateJson)
                    .when().put("/customers")
                    .then().statusCode(400).body(equalTo("Invalid customer object -> gender is required"));
        }

        @Test
        @DisplayName("updateCustomer - Invalid gender value")
        void updateCustomer_invalidGenderValue() {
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
            String id = given().contentType("application/json").body(createJson)
                    .when().post("/customers").then().statusCode(201).extract().path("id");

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

            given().contentType("application/json").body(updateJson)
                    .when().put("/customers")
                    .then().statusCode(400).body(equalTo("Invalid customer object -> invalid gender"));
        }

        @Test
        @DisplayName("updateCustomer - Empty id")
        void updateCustomer_emptyId() {
            String updateJson = """
        {
          "customer": {
            "id": "",
            "firstName": "Falk",
            "lastName": "Penzkirschner",
            "gender": "M",
            "birthDate": "2003-05-01"
          }
        }
        """;

            given().contentType("application/json").body(updateJson)
                    .when().put("/customers")
                    .then().statusCode(400).body(equalTo("Id is missing"));
        }

    }

    @Nested
    @DisplayName("Tests for readAllCustomers")
    class readAllCustomers{
        @Test
        @DisplayName("readAllCustomers - Successful")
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
                    .then().statusCode(201).extract().path("id");

            given().when().get("/customers")
                    .then().statusCode(200).body("customers.size()", equalTo(1));
        }

        @Test
        @DisplayName("readAllCustomers - Empty")
        void readAllCustomers_empty(){
            given().when().get("/customers")
                    .then().statusCode(200).body("customers.size()", equalTo(0));
        }

        @Test
        @DisplayName("readAllCustomers - Customer with null birthDate")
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

            given().when().get("/customers").then().statusCode(200).body("customers.size()", equalTo(1))
                    .body("customers[0].birthDate", nullValue());
        }

    }

    @Nested
    @DisplayName("Tests for readCustomer")
    class readCustomer{
        @Test
        @DisplayName("readCustomer - Successful")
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
                    .then().statusCode(201).extract().path("id");

            given().when().get("/customers/" + id).then().statusCode(200).body("customer.id", equalTo(id));



        }

        @Test
        @DisplayName("readCustomer - Invalid Id")
        void readCustomer_invalidId(){
            given().when().get("/customers/uh9asdfuhadf").then().statusCode(400);
        }

        @Test
        @DisplayName("readCustomer - Customer not found")
        void readCustomer_customerNotFound(){
            given().when().get("/customers/00000000-0000-0000-0000-000000000000")
                    .then().statusCode(404).body(equalTo("Customer not found"));
        }

        @Test
        @DisplayName("readCustomer - Customer with null birthDate")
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

            given().when().get("/customers/" + id).then().statusCode(200).body("customer.id", equalTo(id))
                    .body("customer.birthDate", nullValue());
        }

    }

    @Nested
    @DisplayName("Tests for deleteCustomer")
    class DeleteCustomer {
        @Test
        @DisplayName("deleteCustomer - Delete existing customer with readings")
        void deleteCustomerWithReadings() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
            customer.setFirstName("Max");
            customer.setLastName("Mustermann");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(1990, 1, 1));
            new CustomerDao(connection).createCustomer(customer);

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

            given().when().delete("/customers/22222222-2222-2222-2222-222222222222").then().statusCode(200)
                    .body("customer.uuid", equalTo("22222222-2222-2222-2222-222222222222"))
                    .body("customer.firstName", equalTo("Max"))
                    .body("readings[0].uuid", equalTo("33333333-3333-3333-3333-333333333333"))
                    .body("readings[0].customer", nullValue())
                    .body("readings[0].meterId", equalTo("Meter-01"))
                    .body("readings[0].kindOfMeter", equalTo("STROM"))
                    .body("readings[0].metercount", equalTo(100.5f))
                    .body("readings[0].substitute", equalTo(false))
                    .body("readings[0].comment", equalTo("Test Reading"));

            List<Customer> remainingCustomers = new CustomerDao(connection).readAllCustomers();
            Assertions.assertTrue(remainingCustomers.isEmpty(), "Customer should be deleted");

            List<Reading> remainingReadings = new ReadingDao(connection).readAllReadings(new CustomerDao(connection));
            Assertions.assertEquals(1, remainingReadings.size());
            Assertions.assertNull(remainingReadings.get(0).getCustomer(), "Reading.customer should be null");
        }

        @Test
        @DisplayName("deleteCustomer - Delete customer with multiple readings")
        void deleteCustomerWithMultipleReadings() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.fromString("44444444-4444-4444-4444-444444444444"));
            customer.setFirstName("Anna");
            customer.setLastName("Musterfrau");
            customer.setGender(Customer.Gender.W);
            customer.setBirthDate(LocalDate.of(1995, 6, 15));
            new CustomerDao(connection).createCustomer(customer);

            Reading reading1 = new Reading();
            reading1.setId(UUID.fromString("55555555-5555-5555-5555-555555555555"));
            reading1.setCustomer(customer);
            reading1.setDateOfReading(LocalDate.of(2025, 8, 25));
            reading1.setMeterId("Meter-A");
            reading1.setMeterCount(50.0);
            reading1.setSubstitute(false);
            reading1.setKindOfMeter(Reading.KindOfMeter.WASSER);

            Reading reading2 = new Reading();
            reading2.setId(UUID.fromString("66666666-6666-6666-6666-666666666666"));
            reading2.setCustomer(customer);
            reading2.setDateOfReading(LocalDate.of(2025, 8, 26));
            reading2.setMeterId("Meter-B");
            reading2.setMeterCount(75.5);
            reading2.setSubstitute(true);
            reading2.setKindOfMeter(Reading.KindOfMeter.STROM);

            ReadingDao readingDao = new ReadingDao(connection);
            CustomerDao customerDao = new CustomerDao(connection);

            readingDao.createReading(reading1, customerDao);
            readingDao.createReading(reading2, customerDao);

            given().when().delete("/customers/44444444-4444-4444-4444-444444444444").then().statusCode(200)
                    .body("customer.uuid", equalTo("44444444-4444-4444-4444-444444444444"))
                    .body("readings", hasSize(2)).body("readings[0].customer", nullValue())
                    .body("readings[1].customer", nullValue());

            Assertions.assertTrue(customerDao.readAllCustomers().stream()
                    .noneMatch(c -> c.getId().equals(customer.getId())));

            List<Reading> readings = readingDao.readAllReadings(customerDao);
            Assertions.assertEquals(2, readings.size());
            Assertions.assertTrue(readings.stream().allMatch(r -> r.getCustomer() == null));
        }


        @Test
        @DisplayName("deleteCustomer - Delete non-existing customer")
        void deleteNonExistingCustomer() {
            UUID nonExistingId = UUID.randomUUID();
            given().when().delete("/customers/" + nonExistingId).then().statusCode(404)
                    .body(containsString("Customer not found"));
        }

        @Test
        @DisplayName("deleteCustomer - Delete customer without readings")
        void deleteCustomerWithoutReadings() {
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
                    given().contentType("application/json").body(customerJson).when().post("/customers")
                            .then().statusCode(201).extract().path("id")
            );

            given().when().delete("/customers/" + idNoReading).then().statusCode(200)
                    .body("customer.uuid", equalTo(idNoReading.toString())).body("readings", hasSize(0));

            given().when().get("/customers/" + idNoReading).then().statusCode(404);
        }


        @Test
        @DisplayName("deleteCustomer - Delete with invalid UUID format")
        void deleteInvalidUUID() {
            given().when().delete("/customers/invalid-uuid").then().statusCode(400);
        }
    }
}
