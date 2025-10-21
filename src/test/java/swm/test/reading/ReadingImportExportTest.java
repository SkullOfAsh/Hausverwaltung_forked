package swm.test.reading;

import org.junit.jupiter.api.*;
import swm.customer.Customer;
import swm.customer.CustomerDao;
import swm.reading.ImportExportReadings;
import swm.reading.Reading;
import swm.reading.ReadingDao;
import swm.test.common.DatabaseTestBase;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ReadingImportExportTest extends DatabaseTestBase {

    private Connection connection;
    private CustomerDao customerDao;
    private ReadingDao readingDao;
    private ImportExportReadings importExportReadings;

    @BeforeAll
    void setUpDatabase() throws Exception {
        connection = DatabaseTestBase.getConnection();
        customerDao = new CustomerDao(connection);
        readingDao = new ReadingDao(connection);
        importExportReadings = new ImportExportReadings(readingDao, customerDao);
    }

    @BeforeEach
    void clearTables() throws Exception {
        connection.createStatement().execute("DELETE FROM reading");
        connection.createStatement().execute("DELETE FROM customer");
    }

    @Test
    @DisplayName("CSV Import – HEIZUNG readings")
    void importCsv_heizung_success() throws Exception {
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
            writer.write("\"02.01.2025\";\"101,0\";\"Zählertausch neue Nummer H124\"\n");
            writer.write("\"03.01.2025\";\"102,0\"\n");
            writer.write("\"UngültigeZeile\";\"abc\"\n");
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(3, readings.size());

        readings.sort((r1, r2) -> r1.getDateOfReading().compareTo(r2.getDateOfReading()));

        Reading first = readings.get(0);
        assertEquals(LocalDate.of(2025, 1, 1), first.getDateOfReading());
        Reading second = readings.get(1);
        assertEquals(LocalDate.of(2025, 1, 2), second.getDateOfReading());
        Reading third = readings.get(2);
        assertEquals(LocalDate.of(2025, 1, 3), third.getDateOfReading());

        assertEquals(LocalDate.of(2025, 1, 1), first.getDateOfReading());
        assertEquals("H123", first.getMeterId());

        Reading fourth = readings.get(1);
        assertTrue(fourth.getSubstitute());
        assertEquals("H124", fourth.getMeterId());

        Reading fifth = readings.get(2);
        assertEquals("H124", fifth.getMeterId());
    }

    @Test
    @DisplayName("CSV Import – unknown meter type throws exception")
    void importCsv_unknownMeterType() throws Exception {
        File tempCsv = File.createTempFile("unknown_readings", ".csv");

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                importExportReadings.importReadings(tempCsv, "csv"));

        assertTrue(ex.getCause() instanceof IllegalArgumentException);
        assertTrue(ex.getCause().getMessage().contains("Unknown meter type"));
    }


    @Test
    @DisplayName("Import – unknown format throws exception")
    void import_unknownFormat() {
        File tempCsv = new File("dummy.csv");
        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                importExportReadings.importReadings(tempCsv, "xml"));
        assertTrue(ex.getCause() instanceof IllegalArgumentException);
        assertTrue(ex.getCause().getMessage().contains("Unknown format"));
    }


    @Test
    @DisplayName("CSV Import – skip existing readings")
    void importCsv_skipExisting() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");           // optional
        c.setLastName("Penzkirschner");   // optional
        c.setGender(Customer.Gender.M);   // <-- unbedingt setzen
        customerDao.createCustomer(c);


        File tempCsv = File.createTempFile("heizung_readings2", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H200\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\"\n");
        }

        // Import einmal
        importExportReadings.importReadings(tempCsv, "csv");

        // Import erneut (sollte überspringen)
        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(1, readings.size());
    }

    @Test
    @DisplayName("CSV Import – skip invalid lines")
    void importCsv_skipInvalidLines() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_invalid_lines", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H500\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"invalid_date\";\"100\"\n"); // ungültiges Datum
            writer.write("\"01.01.2025\";\"not_a_number\"\n"); // ungültiger Zählerstand
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(0, readings.size()); // beide Zeilen werden übersprungen
    }

    @Test
    @DisplayName("CSV Import – STROM readings")
    void importCsv_strom_success() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("strom_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"S100\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.02.2025\";\"200\"\n");
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(1, readings.size());
        assertEquals(Reading.KindOfMeter.STROM, readings.get(0).getKindOfMeter());
    }

    @Test
    @DisplayName("CSV Import – WASSER readings")
    void importCsv_wasser_success() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("wasser_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"W100\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.03.2025\";\"300\"\n");
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(1, readings.size());
        assertEquals(Reading.KindOfMeter.WASSER, readings.get(0).getKindOfMeter());
    }

    @Test
    @DisplayName("CSV Import – comment is null or empty")
    void importCsv_commentNullOrEmpty() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Falk");
        c.setLastName("Penzkirschner");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_empty_comment", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\";\"\"\n"); // leeres comment-Feld
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(1, readings.size());
        assertFalse(readings.get(0).getSubstitute()); // kein Zählertausch
    }

    @Test
    @DisplayName("CSV Import – invalid customer UUID throws exception")
    void importCsv_invalidCustomerUuid() throws Exception {
        File tempCsv = File.createTempFile("heizung_invalid_uuid_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"not-a-uuid\"\n");
            writer.write("\"Zählernummer\";\"H999\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,5\"\n");
        }

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                importExportReadings.importReadings(tempCsv, "csv"));
        assertTrue(ex.getCause() instanceof IllegalArgumentException);
        assertTrue(ex.getCause().getMessage().contains("Invalid UUID"));
    }

    @Test
    @DisplayName("CSV Import – IOException triggers RuntimeException")
    void importCsv_fileNotFound() {
        File nonExistentFile = new File("does_not_exist.csv");

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                importExportReadings.importReadings(nonExistentFile, "csv"));

        assertTrue(ex.getCause() instanceof RuntimeException || ex.getCause() instanceof IOException);
    }




    @Test
    @DisplayName("CSV Import – null comment does not trigger substitute")
    void importCsv_nullComment() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_null_comment_readings", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H321\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.04.2025\";\"123,45\";\n"); // Kommentarfeld leer
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(1, readings.size());
        assertFalse(readings.get(0).getSubstitute());
    }


    @Test
    @DisplayName("CSV Import – line with too few columns")
    void importCsv_tooFewColumns() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_too_few_columns", ".csv"); // <--- Keyword "heizung" hinzugefügt
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H777\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.05.2025\"\n"); // fehlender Wert
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(0, readings.size()); // Zeile wird übersprungen
    }


    @Test
    @DisplayName("CSV Import – file empty or only headers")
    void importCsv_emptyFile() throws Exception {
        File tempCsv = File.createTempFile("heizung_empty_readings", ".csv"); // Keyword "heizung" hinzugefügt
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"00000000-0000-0000-0000-000000000000\"\n");
            writer.write("\"Zählernummer\";\"H000\"\n");
            writer.write("\"Datum\"\n");
        }

        importExportReadings.importReadings(tempCsv, "csv");
        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(0, readings.size());
    }

    @Test
    @DisplayName("CSV Import – existing reading with different customer is not skipped")
    void importCsv_existingReadingDifferentCustomer() throws Exception {
        // Customer 1
        UUID customerId1 = UUID.randomUUID();
        Customer c1 = new Customer();
        c1.setId(customerId1);
        c1.setFirstName("Customer1");
        c1.setLastName("One");
        c1.setGender(Customer.Gender.M);
        customerDao.createCustomer(c1);

        // Customer 2
        UUID customerId2 = UUID.randomUUID();
        Customer c2 = new Customer();
        c2.setId(customerId2);
        c2.setFirstName("Customer2");
        c2.setLastName("Two");
        c2.setGender(Customer.Gender.W);
        customerDao.createCustomer(c2);

        // CSV für Customer1
        File tempCsv1 = File.createTempFile("heizung_existing_diff_customer", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv1)) {
            writer.write("\"Kunde\";\"" + customerId1 + "\"\n");
            writer.write("\"Zählernummer\";\"H999\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,0\"\n");
        }
        importExportReadings.importReadings(tempCsv1, "csv");

        // CSV für Customer2 – gleiche Zählernummer und Datum
        File tempCsv2 = File.createTempFile("heizung_existing_diff_customer2", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv2)) {
            writer.write("\"Kunde\";\"" + customerId2 + "\"\n");
            writer.write("\"Zählernummer\";\"H999\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"100,0\"\n");
        }
        importExportReadings.importReadings(tempCsv2, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(2, readings.size()); // beide Customers werden importiert
    }

    @Test
    @DisplayName("CSV Import – invalid number triggers skipping")
    void importCsv_invalidNumber() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_invalid_number", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"01.01.2025\";\"not_a_number\"\n"); // ungültige Zahl
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(0, readings.size()); // Zeile wird übersprungen
    }

    @Test
    @DisplayName("CSV Import – empty line is skipped")
    void importCsv_emptyLine() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_empty_line", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H123\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\n"); // leere Zeile
            writer.write("\"01.01.2025\";\"123,45\"\n");
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(1, readings.size()); // nur gültige Zeile wird importiert
    }

    @Test
    @DisplayName("CSV Import – line with invalid date and number is skipped")
    void importCsv_invalidDateAndNumber() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer c = new Customer();
        c.setId(customerId);
        c.setFirstName("Test");
        c.setLastName("User");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);

        File tempCsv = File.createTempFile("heizung_invalid_date_number", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("\"Kunde\";\"" + customerId + "\"\n");
            writer.write("\"Zählernummer\";\"H999\"\n");
            writer.write("\"Datum\"\n");
            writer.write("\"not_a_date\";\"not_a_number\"\n"); // beide ungültig
        }

        importExportReadings.importReadings(tempCsv, "csv");

        List<Reading> readings = readingDao.readAllReadings(customerDao);
        assertEquals(0, readings.size()); // Zeile wird übersprungen
    }






}
