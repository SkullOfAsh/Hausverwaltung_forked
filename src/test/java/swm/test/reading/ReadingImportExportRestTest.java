package swm.test.reading;

import io.javalin.Javalin;
import io.javalin.http.UploadedFile;
import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import swm.customer.Customer;
import swm.customer.CustomerDao;
import swm.database.IDatabaseConnection;
import swm.reading.ImportExportReadings;
import swm.reading.ImportExportRestReadings;
import swm.reading.Reading;
import swm.reading.ReadingDao;
import swm.test.common.DatabaseTestBase;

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
public class ReadingImportExportRestTest extends DatabaseTestBase {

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

        ImportExportRestReadings restReadings = new ImportExportRestReadings(dbConnection);
        restReadings.registerRoutes(app);

        RestAssured.port = app.port();
    }

    @BeforeEach
    void beforeEach() throws Exception {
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
    @DisplayName("REST CSV Import – successful import for HEIZUNG")
    void importCsvRest_heizung_success() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\"\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/readings/import")
                .then()
                .statusCode(200)
                .body(equalTo("Import successful!"));

        List<Reading> readings = new ReadingDao(connection).readAllReadings(customerDao);
        assertEquals(1, readings.size());
        assertEquals("H123", readings.get(0).getMeterId());
        assertEquals(LocalDate.of(2025, 1, 1), readings.get(0).getDateOfReading());
    }

    @Test
    @DisplayName("REST CSV Import – no file uploaded")
    void importCsvRest_noFile() {
        given()
                .formParam("format", "csv")
                .when()
                .post("/readings/import")
                .then()
                .statusCode(400)
                .body(equalTo("No file uploaded"));
    }

    @Test
    @DisplayName("REST CSV Import – invalid file name")
    void importCsvRest_invalidFileName() throws Exception {
        File tempCsv = File.createTempFile("invalid", ".txt");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("dummy content\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/readings/import")
                .then()
                .statusCode(400)
                .body(containsString("Invalid file name"));
    }

    @Test
    @DisplayName("REST CSV Import – invalid format")
    void importCsvRest_invalidFormat() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\"\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "xml") // falsches Format
                .when()
                .post("/readings/import")
                .then()
                .statusCode(400)
                .body(containsString("Invalid format"));
    }

    @Test
    @DisplayName("importReadings – unknown meter type throws exception")
    void importReadings_unknownMeterType_throws() throws Exception {
        File tempCsv = File.createTempFile("unknown", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + UUID.randomUUID() + "\"\n");
        }

        ImportExportReadings service = new ImportExportReadings(new ReadingDao(connection), customerDao);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            service.importReadings(tempCsv, "csv");
        });

        assertTrue(ex.getCause().getMessage().contains("Unknown meter type"));
    }


    @Test
    @DisplayName("importReadings – existing reading is skipped")
    void importReadings_existingReading_skipped() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        Reading existing = new Reading();
        existing.setId(UUID.randomUUID());
        existing.setCustomer(c);
        existing.setMeterId("H123");
        existing.setDateOfReading(LocalDate.of(2025, 1, 1));
        existing.setMeterCount(100.5);
        existing.setKindOfMeter(Reading.KindOfMeter.HEIZUNG);
        existing.setSubstitute(false);
        new ReadingDao(connection).createReading(existing, customerDao);

        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\"\n"); // gleiche Werte wie existing
        }

        ImportExportReadings service = new ImportExportReadings(new ReadingDao(connection), customerDao);
        service.importReadings(tempCsv, "csv");

        List<Reading> all = new ReadingDao(connection).readAllReadings(customerDao);
        assertEquals(1, all.size(), "Existing reading should not be duplicated");
    }


    @Test
    @DisplayName("importReadings – invalid date line is skipped")
    void importReadings_invalidDateLine_skipped() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"31-02-2025\";\"100,5\"\n"); // ungültiges Datum
            writer.write("\"01.01.2025\";\"101,0\"\n");   // gültig
        }

        ImportExportReadings service = new ImportExportReadings(new ReadingDao(connection), customerDao);
        service.importReadings(tempCsv, "csv");

        List<Reading> readings = new ReadingDao(connection).readAllReadings(customerDao);
        assertEquals(1, readings.size());
        assertEquals(101.0, readings.get(0).getMeterCount());
    }

    @Test
    @DisplayName("importReadings – meter change comment updates meterId")
    void importReadings_meterChangeComment_updatesMeterId() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\";\"Zählertausch neue Nummer H999\"\n");
            writer.write("\"02.01.2025\";\"101,0\"\n");
        }

        ImportExportReadings service = new ImportExportReadings(new ReadingDao(connection), customerDao);
        service.importReadings(tempCsv, "csv");

        List<Reading> readings = new ReadingDao(connection).readAllReadings(customerDao);
        assertEquals(2, readings.size());
        assertEquals("H999", readings.get(1).getMeterId());
    }

    @Test
    @DisplayName("REST CSV Import – valid extension but invalid content in filename")
    void importCsvRest_csvWithInvalidContent() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("unknown_content", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("dummy content\n");
        }

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/readings/import")
                .then()
                .statusCode(400)
                .body(containsString("Invalid file name"));
    }

    @Test
    @DisplayName("REST CSV Import – missing format parameter returns 400")
    void importCsvRest_missingFormat_returns400() throws Exception {
        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("dummy content\n");
        }

        given()
                .multiPart("file", tempCsv)
                .when()
                .post("/readings/import")
                .then()
                .statusCode(400)
                .body(containsString("Invalid format"));
    }

    @Test
    @DisplayName("REST CSV Import – import service throws exception triggers 500")
    void importCsvRest_importThrows_returns500() throws Exception {
        // Dummy-Datei, gültiger Name
        File tempCsv = File.createTempFile("heizung_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"invalid\"\n");
        }

        // Hier wird der Importer künstlich fehlschlagen, indem die Datei unlesbar gemacht wird
        tempCsv.setReadable(false);

        given()
                .multiPart("file", tempCsv)
                .formParam("format", "csv")
                .when()
                .post("/readings/import")
                .then()
                .statusCode(500)
                .body(containsString("Server error"));

        tempCsv.setReadable(true); // wieder rückgängig, falls Cleanup läuft
    }

    @Test
    @DisplayName("REST CSV Import – invalid filename ending (not .csv)")
    void importCsvRest_invalidEnding_returns400() throws Exception {
        File tempTxt = File.createTempFile("heizung_readings", ".txt");
        try (FileWriter writer = new FileWriter(tempTxt)) {
            writer.write("dummy content\n");
        }

        given()
                .multiPart("file", tempTxt)
                .formParam("format", "csv")
                .when()
                .post("/readings/import")
                .then()
                .statusCode(400)
                .body(containsString("Invalid file name"));
    }

    @Test
    @DisplayName("REST Export – invalid format returns 400")
    void exportRest_invalidFormat_returns400() {
        given()
                .queryParam("format", "pdf") // ungültiges Format
                .when()
                .get("/readings/export")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid format"));
    }

    @Test
    @DisplayName("REST Export – CSV format returns text/csv and data")
    void exportRest_csv_success() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        Reading r = new Reading();
        r.setId(UUID.randomUUID());
        r.setCustomer(c);
        r.setMeterId("H123");
        r.setDateOfReading(LocalDate.of(2025, 1, 1));
        r.setMeterCount(100.5);
        r.setKindOfMeter(Reading.KindOfMeter.HEIZUNG);
        r.setSubstitute(false);
        new ReadingDao(connection).createReading(r, customerDao);

        given()
                .queryParam("format", "csv")
                .when()
                .get("/readings/export")
                .then()
                .statusCode(200)
                .contentType("text/csv; charset=UTF-8")
                .header("Content-Disposition", containsString("customers.csv"))
                .body(containsString("H123"))
                .body(containsString("100.5"));
    }

    @Test
    @DisplayName("REST Export – JSON format returns application/json")
    void exportRest_json_success() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        Reading r = new Reading();
        r.setId(UUID.randomUUID());
        r.setCustomer(c);
        r.setMeterId("W321");
        r.setDateOfReading(LocalDate.of(2025, 2, 1));
        r.setMeterCount(50.0);
        r.setKindOfMeter(Reading.KindOfMeter.WASSER);
        r.setSubstitute(false);
        new ReadingDao(connection).createReading(r, customerDao);

        given()
                .queryParam("format", "json")
                .when()
                .get("/readings/export")
                .then()
                .statusCode(200)
                .contentType("application/json")
                .header("Content-Disposition", containsString("customers.json"))
                .body(containsString("W321"))
                .body(containsString("50.0"));
    }

    @Test
    @DisplayName("REST Export – XML format returns application/xml")
    void exportRest_xml_success() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        Reading r = new Reading();
        r.setId(UUID.randomUUID());
        r.setCustomer(c);
        r.setMeterId("S555");
        r.setDateOfReading(LocalDate.of(2025, 3, 1));
        r.setMeterCount(300.0);
        r.setKindOfMeter(Reading.KindOfMeter.STROM);
        r.setSubstitute(false);
        new ReadingDao(connection).createReading(r, customerDao);

        given()
                .queryParam("format", "xml")
                .when()
                .get("/readings/export")
                .then()
                .statusCode(200)
                .contentType("application/xml; charset=UTF-8")
                .header("Content-Disposition", containsString("customers.xml"))
                .body(containsString("S555"))
                .body(containsString("300.0"));
    }
}
