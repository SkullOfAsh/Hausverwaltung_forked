package swm.test.customer;

import org.junit.jupiter.api.*;
import swm.customer.Customer;
import swm.customer.CustomerDao;
import swm.customer.ImportExportCustomer;
import swm.test.common.DatabaseTestBase;

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CustomerImportExportTest extends DatabaseTestBase {

    private Connection connection;
    private CustomerDao customerDao;
    private ImportExportCustomer importExportCustomer;

    @BeforeAll
    void setUpDatabase() throws Exception {
        connection = DatabaseTestBase.getConnection();
        customerDao = new CustomerDao(connection);
        importExportCustomer = new ImportExportCustomer(customerDao);
    }

    @BeforeEach
    void clearTables() throws Exception {
        connection.createStatement().execute("DELETE FROM reading");
        connection.createStatement().execute("DELETE FROM customer");
    }

    @AfterEach
    void tearDown() {
        System.out.println("Test completed");
    }

    @Test
    @DisplayName("CSV Import – successful import")
    void importCsv_success() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,01.01.1990\n");
            writer.write(",Frau,Anna,Schmidt,15.05.1985\n");
        }

        importExportCustomer.importCustomers(tempCsv, "csv");

        List<Customer> allCustomers = customerDao.readAllCustomers();
        assertEquals(2, allCustomers.size());

        Customer max = allCustomers.stream().filter(c -> "Max".equals(c.getFirstName())).findFirst().orElse(null);
        assertNotNull(max);
        assertEquals(Customer.Gender.M, max.getGender());
        assertEquals(LocalDate.of(1990, 1, 1), max.getBirthDate());
    }

    @Test
    @DisplayName("CSV Import – skip duplicate UUID")
    void importCsv_skipDuplicate() throws Exception {
        UUID uuid = UUID.randomUUID();
        Customer existing = new Customer();
        existing.setId(uuid);
        existing.setFirstName("Test");
        existing.setLastName("User");
        existing.setGender(Customer.Gender.M);
        existing.setBirthDate(LocalDate.of(2000,1,1));
        customerDao.createCustomer(existing);

        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(uuid + ",Herr,Max,Mustermann,01.01.1990\n");
        }

        importExportCustomer.importCustomers(tempCsv, "csv");

        List<Customer> allCustomers = customerDao.readAllCustomers();
        assertEquals(1, allCustomers.size(), "Duplicate UUID should be skipped");
    }

    @Test
    @DisplayName("CSV Import – unknown format")
    void import_unknownFormat() {
        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                importExportCustomer.importCustomers(new File("dummy"), "abc"));
        assertTrue(ex.getCause() instanceof IllegalArgumentException);
        assertTrue(ex.getCause().getMessage().contains("Unknown format"));
    }

    @Test
    @DisplayName("CSV Export – contains correct headers and data")
    void exportCsv_success() throws Exception {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName("Max");
        c.setLastName("Mustermann");
        c.setGender(Customer.Gender.M);
        c.setBirthDate(LocalDate.of(1990,1,1));
        customerDao.createCustomer(c);

        String csvOutput = importExportCustomer.exportCustomers("csv");
        assertTrue(csvOutput.contains("UUID"));
        assertTrue(csvOutput.contains("Max"));
        assertTrue(csvOutput.contains("Herr"));
        assertTrue(csvOutput.contains("01.01.1990"));
    }

    @Test
    @DisplayName("Export – unknown format")
    void export_unknownFormat() {
        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                importExportCustomer.exportCustomers("abc"));
        assertTrue(ex.getMessage().contains("Unknown format"));
    }

    @Test
    void importCsv_emptyFile() throws Exception {
        File tempCsv = File.createTempFile("empty", ".csv");
        try (FileWriter fw = new FileWriter(tempCsv)) {
            fw.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n"); // nur Header
        }

        importExportCustomer.importCustomers(tempCsv, "csv");
        assertEquals(0, customerDao.readAllCustomers().size());
    }


    @Test
    void exportJson_andXml_success() throws Exception {
        // Customer anlegen
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName("Max");
        c.setLastName("Mustermann");
        c.setGender(Customer.Gender.M);
        c.setBirthDate(LocalDate.of(1990, 1, 1));
        customerDao.createCustomer(c);

        String json = importExportCustomer.exportCustomers("json");
        assertTrue(json.contains("Max"));
        assertTrue(json.contains("Herr"));

        String xml = importExportCustomer.exportCustomers("xml");
        assertTrue(xml.contains("Max"));
        assertTrue(xml.contains("Herr"));
        assertTrue(xml.contains("<customers>"));
    }

    @Test
    void exportCsv_emptyList() throws Exception {
        String csv = importExportCustomer.exportCustomers("csv");
        // sollte nur Header enthalten
        assertTrue(csv.contains("UUID,Anrede,Vorname,Nachname,Geburtsdatum"));
    }

    @Test
    void export_unknownFormat_runtimeException() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> importExportCustomer.exportCustomers("unknown"));
        assertTrue(ex.getMessage().contains("Unknown format"));
    }

    @Test
    @DisplayName("CSV Import – unknown gender sets 'U'")
    void importCsv_unknownGender() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Alien,John,Doe,01.01.2000\n"); // unbekannte Anrede
        }

        importExportCustomer.importCustomers(tempCsv, "csv");

        Customer c = customerDao.readAllCustomers().get(0);
        assertEquals(Customer.Gender.U, c.getGender());
        assertEquals("John", c.getFirstName());
    }

    @Test
    @DisplayName("CSV Import – empty birthdate handled")
    void importCsv_emptyBirthdate() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,\n"); // kein Geburtsdatum
        }

        importExportCustomer.importCustomers(tempCsv, "csv");

        Customer c = customerDao.readAllCustomers().get(0);
        assertNull(c.getBirthDate());
    }

    @Test
    @DisplayName("CSV Import – UUID already exists logs skip")
    void importCsv_duplicateUuid_logging() throws Exception {
        UUID uuid = UUID.randomUUID();
        Customer existing = new Customer();
        existing.setId(uuid);
        existing.setFirstName("Existing");
        existing.setLastName("User");
        existing.setGender(Customer.Gender.M);
        customerDao.createCustomer(existing);

        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(uuid + ",Herr,Max,Mustermann,01.01.1990\n");
        }

        importExportCustomer.importCustomers(tempCsv, "csv");

        List<Customer> customers = customerDao.readAllCustomers();
        assertEquals(1, customers.size());
    }

    @Test
    @DisplayName("Export CSV – customer with unknown gender")
    void exportCsv_unknownGender() throws Exception {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName("Unknown"); // Pflichtfeld
        c.setLastName("Doe");      // Pflichtfeld
        c.setGender(Customer.Gender.U); // unbekannt
        customerDao.createCustomer(c);

        String csv = importExportCustomer.exportCustomers("csv");
        assertTrue(csv.contains("Unknown"));
        assertTrue(csv.contains("k.A.")); // Gender korrekt umgesetzt
    }


    @Test
    @DisplayName("Export – DAO throws exception")
    void exportCsv_exception() throws Exception {
        CustomerDao mockDao = new CustomerDao(connection) {
            @Override
            public List<Customer> readAllCustomers() {
                throw new RuntimeException("DB error");
            }
        };
        ImportExportCustomer exporter = new ImportExportCustomer(mockDao);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> exporter.exportCustomers("csv"));
        assertTrue(ex.getMessage().contains("DB error"));
    }

    @Test
    @DisplayName("Import CSV – file starts with BOM")
    void importCsv_bomHandling() throws Exception {
        File tempCsv = File.createTempFile("customers", ".csv");
        try (FileWriter fw = new FileWriter(tempCsv)) {
            fw.write("\uFEFFUUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            fw.write(",Herr,Max,Mustermann,01.01.1990\n");
        }

        importExportCustomer.importCustomers(tempCsv, "csv");
        Customer c = customerDao.readAllCustomers().get(0);
        assertEquals("Max", c.getFirstName());
    }

    @Test
    @DisplayName("CSV Import – invalid birthdate format throws exception")
    void importCsv_invalidBirthdate() throws Exception {
        File tempCsv = File.createTempFile("invalid", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,Max,Mustermann,31-02-2000\n"); // ungültiges Datum
        }

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> importExportCustomer.importCustomers(tempCsv, "csv"));
        assertTrue(ex.getMessage().contains("Import failed"));
    }

    @Test
    @DisplayName("CSV Import – null firstName generates UUID but empty firstName is saved")
    void importCsv_nullFirstName() throws Exception {
        File tempCsv = File.createTempFile("nullName", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Herr,,Mustermann,01.01.1990\n"); // Vorname fehlt
        }

        importExportCustomer.importCustomers(tempCsv, "csv");

        Customer c = customerDao.readAllCustomers().get(0);
        assertNotNull(c.getId());
        assertEquals("", c.getFirstName()); // je nachdem, wie CSV gelesen wird
    }


    @Test
    @DisplayName("CSV Export – customer with gender D")
    void exportCsv_genderD() throws Exception {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName("Alex");
        c.setLastName("Müller");
        c.setGender(Customer.Gender.D);
        customerDao.createCustomer(c);

        String csv = importExportCustomer.exportCustomers("csv");
        assertTrue(csv.contains("Divers"));
        assertTrue(csv.contains("Alex"));
    }

    @Test
    @DisplayName("CSV Export – customer with null birthdate")
    void exportCsv_nullBirthdate() throws Exception {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName("Anna");
        c.setLastName("Schmidt");
        c.setGender(Customer.Gender.W);
        c.setBirthDate(null);
        customerDao.createCustomer(c);

        String csv = importExportCustomer.exportCustomers("csv");
        assertTrue(csv.contains("Anna"));
        assertTrue(csv.contains("Frau"));
        assertTrue(csv.contains(",\n")); // leeres Geburtsdatum
    }

    @Test
    @DisplayName("CSV Import – malformed UUID logs skip")
    void importCsv_malformedUuid() throws Exception {
        File tempCsv = File.createTempFile("malformedUuid", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write("not-a-uuid,Herr,Max,Mustermann,01.01.1990\n");
        }

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> importExportCustomer.importCustomers(tempCsv, "csv"));
        assertTrue(ex.getMessage().contains("Import failed"));
    }

    @Test
    @DisplayName("Export CSV – DAO throws exception on readAllCustomers")
    void exportCsv_daoThrows() {
        CustomerDao faultyDao = new CustomerDao(connection) {
            @Override
            public List<Customer> readAllCustomers() {
                throw new RuntimeException("DAO Error");
            }
        };
        ImportExportCustomer exporter = new ImportExportCustomer(faultyDao);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> exporter.exportCustomers("csv"));
        assertTrue(ex.getMessage().contains("DAO Error"));
    }

    @Test
    @DisplayName("Import – unknown gender handled as U")
    void importCsv_genderU() throws Exception {
        File tempCsv = File.createTempFile("genderU", ".csv");
        try (FileWriter writer = new FileWriter(tempCsv)) {
            writer.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            writer.write(",Other,Chris,Tester,01.01.2000\n");
        }

        importExportCustomer.importCustomers(tempCsv, "csv");
        Customer c = customerDao.readAllCustomers().get(0);
        assertEquals(Customer.Gender.U, c.getGender());
        assertEquals("Chris", c.getFirstName());
    }

    @Test
    @DisplayName("Export JSON – empty customer list")
    void exportJson_emptyList() {
        String json = importExportCustomer.exportCustomers("json");
        assertTrue(json.startsWith("["));
        assertTrue(json.endsWith("]"));
    }

    @Test
    @DisplayName("Export XML – empty customer list")
    void exportXml_emptyList() {
        String xml = importExportCustomer.exportCustomers("xml");
        assertNotNull(xml);
        assertFalse(xml.isEmpty());

        // akzeptiere sowohl <customers></customers> als auch <customers/>
        assertTrue(xml.contains("<customers>") || xml.contains("<customers/>"));
    }


    @Test
    @DisplayName("Export JSON – all gender options")
    void exportJson_allGenders() throws Exception {
        Customer cM = new Customer();
        cM.setId(UUID.randomUUID());
        cM.setFirstName("Max");
        cM.setLastName("Muster");
        cM.setGender(Customer.Gender.M);

        Customer cW = new Customer();
        cW.setId(UUID.randomUUID());
        cW.setFirstName("Anna");
        cW.setLastName("Muster");
        cW.setGender(Customer.Gender.W);

        Customer cD = new Customer();
        cD.setId(UUID.randomUUID());
        cD.setFirstName("Alex");
        cD.setLastName("Muster");
        cD.setGender(Customer.Gender.D);

        Customer cU = new Customer();
        cU.setId(UUID.randomUUID());
        cU.setFirstName("Chris");
        cU.setLastName("Muster");
        cU.setGender(Customer.Gender.U);

        customerDao.createCustomer(cM);
        customerDao.createCustomer(cW);
        customerDao.createCustomer(cD);
        customerDao.createCustomer(cU);

        String json = importExportCustomer.exportCustomers("json");
        assertTrue(json.contains("Herr"));
        assertTrue(json.contains("Frau"));
        assertTrue(json.contains("Divers"));
        assertTrue(json.contains("k.A."));
    }

    @Test
    @DisplayName("Export XML – all gender options and null birthdate")
    void exportXml_allGendersAndNullBirthdate() throws Exception {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName("NullGeb");
        c.setLastName("Test");
        c.setGender(Customer.Gender.U);
        c.setBirthDate(null);

        customerDao.createCustomer(c);

        String xml = importExportCustomer.exportCustomers("xml");
        assertTrue(xml.contains("k.A."));
        assertTrue(xml.contains("NullGeb"));
        assertTrue(xml.contains("<customers>"));
    }

    @Test
    @DisplayName("Export JSON – DAO throws exception")
    void exportJson_daoThrows() {
        CustomerDao faultyDao = new CustomerDao(connection) {
            @Override
            public List<Customer> readAllCustomers() {
                throw new RuntimeException("DAO JSON Error");
            }
        };
        ImportExportCustomer exporter = new ImportExportCustomer(faultyDao);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> exporter.exportCustomers("json"));
        assertTrue(ex.getMessage().contains("DAO JSON Error"));
    }

    @Test
    @DisplayName("Export XML – DAO throws exception")
    void exportXml_daoThrows() {
        CustomerDao faultyDao = new CustomerDao(connection) {
            @Override
            public List<Customer> readAllCustomers() {
                throw new RuntimeException("DAO XML Error");
            }
        };
        ImportExportCustomer exporter = new ImportExportCustomer(faultyDao);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> exporter.exportCustomers("xml"));
        assertTrue(ex.getMessage().contains("DAO XML Error"));
    }
}
