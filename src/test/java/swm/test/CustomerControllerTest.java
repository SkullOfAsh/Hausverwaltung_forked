//package swm.test;
//
//import io.javalin.Javalin;
//import io.restassured.RestAssured;
//import org.junit.jupiter.api.*;
//import swm.Reading.Reading;
//import swm.Reading.ReadingDao;
//import swm.customer.Customer;
//import swm.customer.CustomerController;
//import swm.customer.CustomerDao;
//
//import java.sql.*;
//import java.time.LocalDate;
//import java.util.UUID;
//
//import static io.restassured.RestAssured.given;
//import static org.hamcrest.Matchers.*;
//
//
//@TestInstance(TestInstance.Lifecycle.PER_CLASS)
//public class CustomerControllerTest {
//
//    private Connection connection;
//    private Javalin app;
//
//    @AfterAll
//    static void customerTestsFinish(){
//        System.out.println("CustomerController testing finished!");
//    }
//
//    @AfterEach
//    void testFinished(){
//        System.out.println("Test Completed");
//    }
//
//    @BeforeEach
//    void clearDatabase() throws Exception {
//        try (Statement st = connection.createStatement()) {
//            st.execute("DELETE FROM reading");
//            st.execute("DELETE FROM customer");
//        }
//    }
//
//
//    @BeforeAll
//    void setup() throws Exception {
//        // H2 In-Memory DB starten
//        connection = DriverManager.getConnection("jdbc:h2:mem:testdb_controller;DB_CLOSE_DELAY=-1");
//        try (Statement st = connection.createStatement()) {
//            st.execute("CREATE TABLE customer (" +
//                    "id VARCHAR(36) PRIMARY KEY," +
//                    "first_name VARCHAR(255)," +
//                    "last_name VARCHAR(255)," +
//                    "gender VARCHAR(1)," +
//                    "birth_date DATE" +
//                    ")");
//            st.execute("CREATE TABLE reading (" +
//                    "id VARCHAR(36) PRIMARY KEY," +
//                    "customer_id VARCHAR(36)," +
//                    "date_of_reading DATE," +
//                    "kind_of_meter VARCHAR(50)," +
//                    "meter_count DOUBLE," +
//                    "meter_id VARCHAR(255)," +
//                    "comment VARCHAR(255)," +
//                    "substitute BOOLEAN" +
//                    ")");
//        }
//
//        app = Javalin.create();
//        new CustomerController(connection).registerRoutes(app);
//        app.start(0); // Port automatisch vergeben
//
//        RestAssured.baseURI = "http://localhost";
//        RestAssured.port = app.port();
//
//    }
//
//    @AfterAll
//    void tearDown() throws Exception {
//        if (app != null) app.stop();
//        if (connection != null) connection.close();
//    }
//
//    @Nested
//    @DisplayName("Tests for createCustomer")
//    class CreateCustomer{
//
//        @Test
//        @DisplayName("successful without id")
//        void createCustomer_successfulNoId() {
//            String jsonBody = """
//        {
//          "customer": {
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "M",
//            "birthDate": "2003-05-01"
//          }
//        }
//        """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().log().all().statusCode(201).body("firstName", equalTo("Falk"))
//                    .body("lastName", equalTo("Penzkirschner")).body("gender", equalTo("M"))
//                    .body("birthDate", contains(2003, 5, 1));
//
//        }
//
//        @Test
//        @DisplayName("successful with id")
//        void createCustomer_successfulId() {
//            String jsonBody = """
//        {
//          "customer": {
//            "id": "11111111-1111-1111-1111-111111111111",
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "M",
//            "birthDate": "2003-05-01"
//          }
//        }
//        """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(201).body("id", equalTo("11111111-1111-1111-1111-111111111111"));
//        }
//
//        @Test
//        @DisplayName("invalid UUID format")
//        void createCustomer_invalidUUID() {
//            String jsonBody = """
//    {
//      "customer": {
//        "id": "invalid-uuid",
//        "firstName": "Falk",
//        "lastName": "Penzkirschner",
//        "gender": "M",
//        "birthDate": "2003-05-01"
//      }
//    }
//    """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(400)
//                    .body(containsString("Error while trying to create customer"));
//        }
//
//        @Test
//        @DisplayName("invalid body")
//        void createCustomer_invalidBody() {
//            // Fehlendes Pflichtfeld gender
//            String jsonBody = """
//        {
//          "customer": {
//            "firstName": "Falk",
//            "lastName": "Penzkirschner"
//          }
//        }
//        """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(400).body(containsString("Invalid customer object"));
//        }
//
//        @Test
//        @DisplayName("missing Customer Object")
//        void createCustomer_missingCustomerObject() {
//            String jsonBody = "{}";
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(400).body(containsString("Invalid customer object"));
//        }
//
//        @Test
//        @DisplayName("empty request body")
//        void createCustomer_emptyBody() {
//            String jsonBody = "";
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(400).body(containsString("Error while trying to create customer"));
//        }
//
//        @Test
//        @DisplayName("invalid Gender")
//        void createCustomer_invalidPart(){
//            String jsonBody = """
//        {
//          "customer": {
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "X",
//            "birthDate": "2003-05-01"
//          }
//        }
//        """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(400).body(containsString("Invalid customer object"));
//        }
//
//        @Test
//        @DisplayName("invalid birthDate format")
//        void createCustomer_invalidBirthDateFormat() {
//            String jsonBody = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "not-a-date"
//                      }
//                    }
//                    """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(400)
//                    .body(containsString("Error while trying to create customer"));
//        }
//
//        @Test
//        @DisplayName("successful with null id")
//        void createCustomer_nullId() {
//            String jsonBody = """
//                    {
//                      "customer": {
//                        "id": null,
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//
//            given().contentType("application/json").body(jsonBody)
//                    .when().post("/customers")
//                    .then().statusCode(201)
//                    .body("id", notNullValue());
//        }
//
//        @Test
//        @DisplayName("successful without birthDate")
//        void createCustomer_noBirthDate() {
//            String jsonBody = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M"
//                      }
//                    }
//                    """;
//
//            given()
//                    .contentType("application/json")
//                    .body(jsonBody)
//                    .when()
//                    .post("/customers")
//                    .then()
//                    .statusCode(201)
//                    .body("birthDate", nullValue())
//                    .body("firstName", equalTo("Falk"))
//                    .body("lastName", equalTo("Penzkirschner"))
//                    .body("gender", equalTo("M"));
//        }
//
//    }
//
//
//    @Nested
//    @DisplayName("Tests for updateCustomer")
//    class updateCustomer{
//        @Test
//        @DisplayName("successful")
//        void updateCustomer_successful() {
//            String createJson = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//            String id = given().contentType("application/json").body(createJson).when().post("/customers")
//                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(201).extract().path("id");
//
//            // Jetzt aktualisieren
//            String updateJson = String.format("""
//                    {
//                      "customer": {
//                        "id": "%s",
//                        "firstName": "Peter",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """, id);
//
//            given().contentType("application/json").body(updateJson).when().put("/customers")
//                    .then().statusCode(200).body(equalTo("Customer was updated"));
//        }
//
//        @Test
//        @DisplayName("missing Id")
//        void updateCustomer_missingId(){
//            String json = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//
//            given().contentType("application/json").body(json).when().put("/customers")
//                    .then().statusCode(400).body(equalTo("Id is missing"));
//        }
//
//
//        @Test
//        @DisplayName("missing Customer Object")
//        void updateCustomer_customerNotFound(){
//            String json = """
//                    {
//                      "customer": {
//                        "id": "00000000-0000-0000-0000-000000000000",
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//
//            given().contentType("application/json").body(json).when().put("/customers")
//                    .then().statusCode(404).body(equalTo("Customer not found"));
//        }
//
//        @Test
//        @DisplayName("invalid gender")
//        void updateCustomer_invalidPart() {
//            // Zuerst einen gültigen Kunden anlegen
//            String createJson = """
//        {
//          "customer": {
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "M",
//            "birthDate": "2003-05-01"
//          }
//        }
//        """;
//
//            String id = given()
//                    .contentType("application/json")
//                    .body(createJson)
//                    .when()
//                    .post("/customers")
//                    .then()
//                    .statusCode(201)
//                    .extract()
//                    .path("id");
//
//            // Nun Update mit ungültigem Gender "X"
//            String updateJson = String.format("""
//        {
//          "customer": {
//            "id": "%s",
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "X",
//            "birthDate": "2003-05-01"
//          }
//        }
//        """, id);
//
//            given()
//                    .contentType("application/json")
//                    .body(updateJson)
//                    .when()
//                    .put("/customers")
//                    .then()
//                    .statusCode(400)
//                    .body(containsString("Invalid customer object"));
//        }
//
//        @Test
//        @DisplayName("invalid UUID in id")
//        void updateCustomer_invalidUUID() {
//            String json = """
//                    {
//                      "customer": {
//                        "id": "invalid-uuid",
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//
//            given().contentType("application/json").body(json).when().put("/customers")
//                    .then().statusCode(400)
//                    .body(containsString("Error while trying to create customer"));
//        }
//
//
//        @Test
//        @DisplayName("invalid birthDate format")
//        void updateCustomer_invalidBirthDate() {
//            // Kunde anlegen
//            String createJson = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//            String id = given()
//                    .contentType("application/json")
//                    .body(createJson)
//                    .when()
//                    .post("/customers")
//                    .then()
//                    .statusCode(201)
//                    .extract()
//                    .path("id");
//
//            // Update mit falschem Datum
//            String updateJson = String.format("""
//                    {
//                      "customer": {
//                        "id": "%s",
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "not-a-date"
//                      }
//                    }
//                    """, id);
//
//            given()
//                    .contentType("application/json")
//                    .body(updateJson)
//                    .when()
//                    .put("/customers")
//                    .then()
//                    .statusCode(400)
//                    .body(containsString("Error while trying to create customer"));
//        }
//
//        @Test
//        @DisplayName("missing birthDate field")
//        void updateCustomer_missingBirthDate() {
//            String createJson = """
//        {
//          "customer": {
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "M",
//            "birthDate": "2003-05-01"
//          }
//        }
//        """;
//            String id = given().contentType("application/json").body(createJson).when().post("/customers")
//                    .then().statusCode(201).extract().path("id");
//
//            String updateJson = String.format("""
//        {
//          "customer": {
//            "id": "%s",
//            "firstName": "Falk",
//            "lastName": "Penzkirschner",
//            "gender": "M"
//          }
//        }
//        """, id);
//
//            given().contentType("application/json").body(updateJson).when().put("/customers")
//                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(200);
//
//
//        }
//
//        @Test
//        @DisplayName("birthDate explicitly null")
//        void updateCustomer_birthDateExplicitlyNull() {
//            // Erst Kunden anlegen
//            String createJson = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//            String id = given().contentType("application/json").body(createJson).when().post("/customers")
//                    .then().statusCode(201).extract().path("id");
//
//            // Update mit birthDate=null
//            String updateJson = String.format("""
//                    {
//                      "customer": {
//                        "id": "%s",
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": null
//                      }
//                    }
//                    """, id);
//
//            given().contentType("application/json").body(updateJson).when().put("/customers")
//                    .then().statusCode(200).body(equalTo("Customer was updated"));
//        }
//
//    }
//
//    @Nested
//    @DisplayName("Tests for readAllCustomers")
//    class readAllCustomers{
//        @Test
//        @DisplayName("successful")
//        void readAllCustomers_successful(){
//            String createJson = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//            given().contentType("application/json").body(createJson).when().post("/customers")
//                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(201).extract().path("id");
//
//            given().when().get("/customers")
//                    .then().statusCode(200).body("customers.size()", equalTo(1));
//        }
//
//        @Test
//        @DisplayName("empty")
//        void readAllCustomers_empty(){
//            given().when().get("/customers")
//                    .then().statusCode(200).body("customers.size()", equalTo(0));
//        }
//
//        @Test
//        @DisplayName("customer with null birthDate")
//        void readAllCustomers_customerWithNullBirthDate() {
//            String jsonBody = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M"
//                      }
//                    }
//                    """;
//
//            given().contentType("application/json").body(jsonBody).when().post("/customers")
//                    .then().statusCode(201);
//
//            given().when().get("/customers")
//                    .then().statusCode(200)
//                    .body("customers.size()", equalTo(1))
//                    .body("customers[0].birthDate", nullValue());
//        }
//
//    }
//
//    @Nested
//    @DisplayName("Tests for readCustomer")
//    class readCustomer{
//        @Test
//        @DisplayName("successful")
//        void readCustomer_successful(){
//            String createJson = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": "2003-05-01"
//                      }
//                    }
//                    """;
//
//            String id = given().contentType("application/json").body(createJson).when().post("/customers")
//                    .then().log().ifStatusCodeIsEqualTo(400).statusCode(201).extract().path("id");
//
//            given().when().get("/customers/" + id).then().statusCode(200).body("customer.id", equalTo(id));
//
//
//
//        }
//
//        @Test
//        @DisplayName("invalid Id")
//        void readCustomer_invalidId(){
//            given().when().get("/customers/uh9asdfuhadf").then().statusCode(500);
//        }
//
//        @Test
//        @DisplayName("missing Customer Object")
//        void readCustomer_customerNotFound(){
//            given().when().get("/customers/00000000-0000-0000-0000-000000000000")
//                    .then().statusCode(404).body(equalTo("Customer not found"));
//        }
//
//        @Test
//        @DisplayName("customer with null birthDate")
//        void readCustomer_customerWithNullBirthDate() {
//            String createJson = """
//                    {
//                      "customer": {
//                        "firstName": "Falk",
//                        "lastName": "Penzkirschner",
//                        "gender": "M",
//                        "birthDate": null
//                      }
//                    }
//                    """;
//
//            String id = given().contentType("application/json").body(createJson).when().post("/customers")
//                    .then().statusCode(201).extract().path("id");
//
//            given().when().get("/customers/" + id)
//                    .then().statusCode(200)
//                    .body("customer.id", equalTo(id))
//                    .body("customer.birthDate", nullValue());
//        }
//
//    }
//
///*
//    @Nested
//    @DisplayName("Tests for deleteCustomer")
//    class deleteCustomer{
//
//        @Test
//        void deleteCustomer_CustomerNotFound_ShouldReturn404() {
//            String fakeUuid = UUID.randomUUID().toString();
//
//            RestAssured.given()
//                    .when()
//                    .delete("/customers/" + fakeUuid)
//                    .then()
//                    .statusCode(404)
//                    .body(equalTo("Customer not found"));
//        }
//
//        @Test
//        void deleteCustomer_CustomerWithoutReadings_ShouldDeleteAndReturnCustomer() throws SQLException {
//            // Kunde ohne Lesungen anlegen
//            UUID customerId = UUID.randomUUID();
//            try (PreparedStatement ps = connection.prepareStatement(
//                    "INSERT INTO customer (id, first_name, last_name, gender, birth_date) VALUES (?, ?, ?, ?, ?)")) {
//                ps.setString(1, customerId.toString());
//                ps.setString(2, "Max");
//                ps.setString(3, "Mustermann");
//                ps.setString(4, "M");
//                ps.setDate(5, Date.valueOf("1980-01-01"));
//                ps.executeUpdate();
//            }
//
//            RestAssured.given()
//                    .when()
//                    .delete("/customers/" + customerId.toString())
//                    .then()
//                    .statusCode(200)
//                    .body("customer.uuid", equalTo(customerId.toString()))
//                    .body("readings.size()", equalTo(0));
//        }
//
//        @Test
//        void deleteCustomer_InvalidUUID_ShouldReturn500() {
//            RestAssured.given()
//                    .when()
//                    .delete("/customers/invalid-uuid")
//                    .then()
//                    .statusCode(500);
//        }
//
//        @Test
//        void deleteCustomer_CustomerWithReadings_ShouldDeleteAndReturnCustomerWithReadings() throws SQLException {
//            // Kunde anlegen
//            UUID customerId = UUID.randomUUID();
//            try (PreparedStatement ps = connection.prepareStatement(
//                    "INSERT INTO customer (id, first_name, last_name, gender, birth_date) VALUES (?, ?, ?, ?, ?)")) {
//                ps.setString(1, customerId.toString());
//                ps.setString(2, "Anna");
//                ps.setString(3, "Schmidt");
//                ps.setString(4, "M");
//                ps.setDate(5, Date.valueOf("1990-05-05"));
//                ps.executeUpdate();
//            }
//
//            // Lesung anlegen
//            UUID readingId = UUID.randomUUID();
//            try (PreparedStatement ps = connection.prepareStatement(
//                    "INSERT INTO reading (id, customer_id, date_of_reading, kind_of_meter, meter_count, meter_id, comment, substitute) " +
//                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
//                ps.setString(1, readingId.toString());
//                ps.setString(2, customerId.toString());
//                ps.setDate(3, Date.valueOf("2023-08-01"));
//                ps.setString(4, "ELECTRIC");
//                ps.setDouble(5, 123.45);
//                ps.setString(6, "meter123");
//                ps.setString(7, "Test reading");
//                ps.setBoolean(8, false);
//                ps.executeUpdate();
//            }
//
//            RestAssured.given()
//                    .when()
//                    .delete("/customers/" + customerId.toString())
//                    .then()
//                    .statusCode(200)
//                    .body("customer.uuid", equalTo(customerId.toString()))
//                    .body("readings.size()", equalTo(1))
//                    .body("readings[0].uuid", equalTo(readingId.toString()))
//                    .body("readings[0].comment", equalTo("Test reading"))
//                    .body("readings[0].customer", nullValue());
//        }
//
//
//
//
//    }
//*/
//}
