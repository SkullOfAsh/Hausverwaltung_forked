package swm.test.customer;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import swm.customer.Customer;
import swm.customer.CustomerDao;
import swm.customer.ImportExportRestCustomer;
import swm.customer.ImportExportCustomer;
import swm.test.common.DatabaseTestBase;
import swm.database.IDatabaseConnection;

import java.io.File;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CustomerImportExportRestTest extends DatabaseTestBase {

    private Connection connection;
    private CustomerDao customerDao;
    private Javalin app;

    @BeforeAll
    void setUp() throws Exception {
        connection = DatabaseTestBase.getConnection();
        customerDao = new CustomerDao(connection);

        // Javalin-Testserver starten
        app = Javalin.create().start(0); // random free port

        // IDatabaseConnection als anonymes Objekt implementieren
        IDatabaseConnection dbConnection = new IDatabaseConnection() {
            @Override
            public void openConnection(String filename) throws SQLException {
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
            public void closeConnection() throws SQLException {
            }

            @Override
            public Connection getConnection() throws SQLException {
                return connection;
            }
        };

        ImportExportRestCustomer restCustomer = new ImportExportRestCustomer(dbConnection);
        restCustomer.registerRoutes(app);

        // Port für RestAssured setzen
        RestAssured.port = app.port();
    }


    @BeforeEach
    void beforeEach() throws Exception {
        // Tabellen löschen
        connection.createStatement().execute("DELETE FROM reading");
        connection.createStatement().execute("DELETE FROM customer");
    }



    @AfterAll
    void tearDown() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    @DisplayName("REST CSV Import – successful import")
    void importCsvRest_success() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,01.01.1990\n");
            writer.write(",Frau,Anna,Schmidt,15.05.1985\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/customers/import")
                .then()
                .statusCode(200)
                .body(equalTo("Import successful!"));

        // Prüfen, dass die Kunden importiert wurden
        List<Customer> allCustomers = customerDao.readAllCustomers();
        assertEquals(2, allCustomers.size());

        Customer max = allCustomers.stream().filter(c -> "Max".equals(c.getFirstName())).findFirst().orElse(null);
        assertNotNull(max);
        assertEquals(Customer.Gender.M, max.getGender());
        assertEquals(LocalDate.of(1990, 1, 1), max.getBirthDate());
    }

    @Test
    @DisplayName("REST CSV Export – successful export")
    void exportCsvRest_success() throws Exception {
        Customer max = new Customer();
        max.setId(UUID.randomUUID());
        max.setGender(Customer.Gender.M);
        max.setFirstName("Max");
        max.setLastName("Mustermann");
        max.setBirthDate(LocalDate.of(1990, 1, 1));
        customerDao.createCustomer(max);

        Customer anna = new Customer();
        anna.setId(UUID.randomUUID());
        anna.setGender(Customer.Gender.W);
        anna.setFirstName("Anna");
        anna.setLastName("Schmidt");
        anna.setBirthDate(LocalDate.of(1985, 5, 15));
        customerDao.createCustomer(anna);



        given()
                .queryParam("format", "csv")
                .when()
                .get("/customers/export")
                .then()
                .statusCode(200)
                .contentType("text/csv; charset=UTF-8")
                .header("Content-Disposition", containsString("customers.csv"))
                .body(containsString("Max"))
                .body(containsString("Anna"));
    }

    @Test
    @DisplayName("REST Import – invalid format returns 400")
    void importInvalidFormat_returns400() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "txt") // ungültiges Format
                .when()
                .post("/customers/import")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }

    @Test
    @DisplayName("REST Export – invalid format returns 400")
    void exportInvalidFormat_returns400() {
        given()
                .queryParam("format", "txt") // ungültiges Format
                .when()
                .get("/customers/export")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }

    @Test
    @DisplayName("REST Import – no file uploaded returns 400")
    void importNoFile_returns400() {
        given()
                .formParam("format", "csv")
                .when()
                .post("/customers/import")
                .then()
                .statusCode(400)
                .body(equalTo("No file uploaded"));
    }

    @Test
    @DisplayName("REST Import – empty format returns 400")
    void importEmptyFormat_returns400() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "") // leeres Format
                .when()
                .post("/customers/import")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }

    @Test
    @DisplayName("REST Export – JSON format")
    void exportJson_returnsJsonContentType() throws Exception {
        Customer max = new Customer();
        max.setId(UUID.randomUUID());
        max.setGender(Customer.Gender.M);
        max.setFirstName("Max");
        max.setLastName("Mustermann");
        max.setBirthDate(LocalDate.of(1990, 1, 1));
        customerDao.createCustomer(max);

        given()
                .queryParam("format", "json")
                .when()
                .get("/customers/export")
                .then()
                .statusCode(200)
                .contentType("application/json")
                .header("Content-Disposition", containsString("customers.json"))
                .body(containsString("Max"));
    }

    @Test
    @DisplayName("REST Export – XML format")
    void exportXml_returnsXmlContentType() throws Exception {
        Customer anna = new Customer();
        anna.setId(UUID.randomUUID());
        anna.setGender(Customer.Gender.W);
        anna.setFirstName("Anna");
        anna.setLastName("Schmidt");
        anna.setBirthDate(LocalDate.of(1985, 5, 15));
        customerDao.createCustomer(anna);

        given()
                .queryParam("format", "xml")
                .when()
                .get("/customers/export")
                .then()
                .statusCode(200)
                .contentType("application/xml; charset=UTF-8")
                .header("Content-Disposition", containsString("customers.xml"))
                .body(containsString("Anna"));
    }

    @Test
    @DisplayName("REST Import – empty CSV file")
    void importEmptyCsv_returnsSuccessNoCustomers() throws Exception {
        File tempCsv = File.createTempFile("empty-customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n"); // nur Header
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/customers/import")
                .then()
                .statusCode(200)
                .body(equalTo("Import successful!"));

        List<Customer> allCustomers = customerDao.readAllCustomers();
        assertEquals(0, allCustomers.size(), "Keine Kunden sollten importiert werden");
    }

    @Test
    @DisplayName("REST Export – null format returns 400")
    void exportNullFormat_returns400() {
        given()
                .queryParam("format", (String) null) // null übergeben
                .when()
                .get("/customers/export")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }

    @Test
    @DisplayName("REST Export – unknown format returns 400")
    void exportUnknownFormat_returns400() {
        given()
                .queryParam("format", "unknown") // ungültiger String
                .when()
                .get("/customers/export")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }

    @Test
    @DisplayName("REST Import – CSV with UUIDs provided")
    void importCsvWithUuid_success() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(UUID.randomUUID() + ",Herr,Max,Mustermann,01.01.1990\n");
            writer.write(UUID.randomUUID() + ",Frau,Anna,Schmidt,15.05.1985\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/customers/import")
                .then()
                .statusCode(200)
                .body(equalTo("Import successful!"));

        List<Customer> allCustomers = customerDao.readAllCustomers();
        assertEquals(2, allCustomers.size());
    }

    @Test
    @DisplayName("REST Import – CSV format in different case")
    void importCsvDifferentCase_success() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,01.01.1990\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "Csv") // Groß-/Kleinschreibung
                .when()
                .post("/customers/import")
                .then()
                .statusCode(200)
                .body(equalTo("Import successful!"));
    }

    @Test
    @DisplayName("REST Import – temp file deletion fails")
    void importTempFileDeletionFails() throws Exception {
        // Temporäre CSV-Datei erstellen
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,01.01.1990\n");
        }

        // Datei read-only setzen, um Löschfehler zu provozieren
        tempCsv.setReadOnly();

        // Upload simulieren
        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/customers/import")
                .then()
                .statusCode(200) // Import selbst sollte noch erfolgreich sein
                .body(equalTo("Import successful!"));

        // Prüfen, dass der Kunde importiert wurde
        List<Customer> allCustomers = customerDao.readAllCustomers();
        assertEquals(1, allCustomers.size());

        // Datei wieder beschreibbar machen, sonst kann sie nicht gelöscht werden
        tempCsv.setWritable(true);
        tempCsv.delete();
    }

    @Test
    @DisplayName("REST Import – null format returns 400")
    void importNullFormat_returns400() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,01.01.1990\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", (String) null) // null format
                .when()
                .post("/customers/import")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }







}
