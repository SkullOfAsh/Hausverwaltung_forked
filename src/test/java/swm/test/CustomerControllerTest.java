package swm.test;

import io.javalin.Javalin;
import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import swm.customer.CustomerController;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;


@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CustomerControllerTest {

    private Connection connection;
    private Javalin app;

    @AfterAll
    static void customerTestsFinish(){
        System.out.println("CustomerController testing finished!");
    }

    @AfterEach
    void testFinished(){
        System.out.println("Test Completed");
    }

    @BeforeEach
    void clearDatabase() throws Exception {
        try (Statement st = connection.createStatement()) {
            st.execute("DELETE FROM reading");
            st.execute("DELETE FROM customer");
        }
    }


    @BeforeAll
    void setup() throws Exception {
        // H2 In-Memory DB starten
        connection = DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
        try (Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE customer (" +
                    "id VARCHAR(36) PRIMARY KEY," +
                    "first_name VARCHAR(255)," +
                    "last_name VARCHAR(255)," +
                    "gender VARCHAR(1)," +
                    "birth_date DATE" +
                    ")");
            st.execute("CREATE TABLE reading (" +
                    "id VARCHAR(36) PRIMARY KEY," +
                    "customer_id VARCHAR(36)" +
                    ")");
        }

        app = Javalin.create();
        new CustomerController(connection).registerRoutes(app);
        app.start(0); // Port automatisch vergeben

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = app.port();

    }

    @AfterAll
    void tearDown() throws Exception {
        if (app != null) app.stop();
        if (connection != null) connection.close();
    }

    @Nested
    @DisplayName("Tests for createCustomer")
    class CreateCustomer{

        @Test
        @DisplayName("successful")
        void createCustomer_successful() {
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
    }
//TODO: Wenn birthdate auf null ist, entsteht fehler! Teste mit update!!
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
            String id = given().contentType("application/json").body(createJson).when().post("/customers")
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
    }

    @Nested
    @DisplayName("Tests for readCustomer")
    class readCustomer{
        @Test
        @DisplayName("successful")
        void readCustomer_successful(){

        }

        @Test
        @DisplayName("missing Id")
        void readCustomer_missingId(){

        }

        @Test
        @DisplayName("missing Customer Object")
        void readCustomer_customerNotFound(){

        }
    }


    @Nested
    @DisplayName("Tests for deleteCustomer")
    class deleteCustomer{
        @Test
        @DisplayName("successful")
        void deleteCustomer_successful(){

        }

        @Test
        @DisplayName("missing Id")
        void deleteCustomer_missingId(){

        }

        @Test
        @DisplayName("missing Customer Object")
        void deleteCustomer_customerNotFound(){

        }
    }






}
