package swm.test.reading;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Nested;

import swm.reading.Reading;
import swm.reading.ReadingDao;
import swm.customer.Customer;
import swm.customer.CustomerDao;
import swm.test.common.DatabaseTestBase;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ReadingDaoTest extends DatabaseTestBase {
    private Connection connection;
    private ReadingDao readingDao;
    private CustomerDao customerDao;

    @BeforeAll
    void beforeAll() {
        System.out.println("=== Starting ReadingDao Integration Tests ===");
    }

    @BeforeEach
    void initDao() throws SQLException {
        connection = DatabaseTestBase.getConnection();
        readingDao = new ReadingDao(connection);
        customerDao = new CustomerDao(connection);
    }

    @AfterAll
    static void afterAll() {
        System.out.println("=== Finished ReadingDao Integration Tests ===");
    }

    @AfterEach
    void testFinished() {
        System.out.println("Test completed");
    }

    private Customer createTestCustomer(String firstName) throws SQLException {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setFirstName(firstName);
        c.setLastName("Tester");
        c.setGender(Customer.Gender.M);
        customerDao.createCustomer(c);
        return c;
    }

    private Reading createTestReading(Customer c, String comment) throws SQLException {
        Reading r = new Reading();
        r.setCustomer(c);
        r.setDateOfReading(LocalDate.now());
        r.setComment(comment);
        r.setSubstitute(false);
        r.setMeterCount(42.0);
        r.setMeterId("Meter123");
        r.setKindOfMeter(Reading.KindOfMeter.STROM);
        return readingDao.createReading(r, customerDao);
    }

    @Test
    @DisplayName("Throws SQLException if DAO has no connection")
    void testSqlExceptionThrown() {
        Assertions.assertThrows(SQLException.class, () -> {
            ReadingDao faultyDao = new ReadingDao(null);
            faultyDao.readReading(UUID.randomUUID(), customerDao);
        });
    }

    @Nested
    @DisplayName("Tests for createReading")
    class CreateReadingTests {
        @Test
        void createsReadingWithExistingCustomer() throws SQLException {
            Customer c = createTestCustomer("Test");
            Reading created = createTestReading(c, "Test comment");

            Assertions.assertNotNull(created.getId());
            Assertions.assertEquals("Test comment", created.getComment());
            Assertions.assertEquals(c.getId(), created.getCustomer().getId());
        }

        @Test
        void createsReadingWithoutCustomer() throws SQLException {
            Customer customer = new Customer();
            customer.setFirstName("NoCust");
            customer.setLastName("Test");
            customer.setGender(Customer.Gender.M);

            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("No customer test");
            reading.setMeterCount(50.0);
            reading.setMeterId("M100");
            reading.setSubstitute(false);
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            Reading created = readingDao.createReading(reading, customerDao);
            Assertions.assertNotNull(created.getCustomer());
            Assertions.assertNotNull(created.getCustomer().getId());
        }
    }

    @Nested
    @DisplayName("Tests for readReading")
    class ReadReadingTests {
        @Test
        void returnsReadingWhenExists() throws SQLException {
            Customer c = createTestCustomer("Test");
            Reading created = createTestReading(c, "Found");

            Reading found = readingDao.readReading(created.getId(), customerDao);
            Assertions.assertNotNull(found);
            Assertions.assertEquals("Found", found.getComment());
        }

        @Test
        void returnsNullWhenNotFound() throws SQLException {
            Reading found = readingDao.readReading(UUID.randomUUID(), customerDao);
            Assertions.assertNull(found);
        }
    }

    @Nested
    @DisplayName("Tests for readAllReadings")
    class ReadAllReadingsTests {
        @Test
        void returnsReadingsWhenExist() throws SQLException {
            Customer c = createTestCustomer("Max");
            createTestReading(c, "All readings test");

            List<Reading> readings = readingDao.readAllReadings(customerDao);

            Assertions.assertFalse(readings.isEmpty());
        }

        @Test
        @DisplayName("readAllReadings – Empty list when no readings exist")
        void readAllReadingsTest_emptyList() throws SQLException {
            try (Statement stmt = connection.createStatement()) {
                stmt.executeUpdate("DELETE FROM reading");
                stmt.executeUpdate("DELETE FROM customer");
            }
            List<Reading> readings = readingDao.readAllReadings(customerDao);
            Assertions.assertTrue(readings.isEmpty());
        }
    }

    @Nested
    @DisplayName("Tests for getFilteredReadings")
    class GetFilteredReadingsTests {
        private Customer customer;

        @BeforeEach
        void setupFilter() throws SQLException {
            try (Statement stmt = connection.createStatement()) {
                stmt.executeUpdate("DELETE FROM reading");
                stmt.executeUpdate("DELETE FROM customer");
            }

            customer = createTestCustomer("Karl");

            Reading baseReading = new Reading();
            baseReading.setCustomer(customer);
            baseReading.setDateOfReading(LocalDate.of(2023, 1, 1));
            baseReading.setComment("Filter me");
            baseReading.setSubstitute(false);
            baseReading.setMeterCount(11.1);
            baseReading.setMeterId("F123");
            baseReading.setKindOfMeter(Reading.KindOfMeter.STROM);
            readingDao.createReading(baseReading, customerDao);
        }

        @Test
        void getFiltered_byCustomerId() throws SQLException {
            List<Reading> result = readingDao.getFilteredReadings(customerDao, customer.getId(), null, null, null);
            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("Filter me", result.getFirst().getComment());
        }

        @Test
        void getFiltered_byDateRange() throws SQLException {
            List<Reading> result = readingDao.getFilteredReadings(
                    customerDao, null, LocalDate.of(2022, 12, 31), LocalDate.of(2023, 12, 31), null);
            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("Filter me", result.getFirst().getComment());
        }

        @Test
        void getFiltered_byKindOfMeter() throws SQLException {
            List<Reading> result = readingDao.getFilteredReadings(customerDao, null, null, null, "STROM");
            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("Filter me", result.getFirst().getComment());
        }

        @Test
        void getFiltered_combinedFilters() throws SQLException {
            List<Reading> result = readingDao.getFilteredReadings(
                    customerDao, customer.getId(), LocalDate.of(2022, 12, 31), LocalDate.of(2023, 12, 31), "STROM");
            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("Filter me", result.getFirst().getComment());
        }

        @Test
        void getFiltered_noMatches() throws SQLException {
            List<Reading> result = readingDao.getFilteredReadings(
                    customerDao, customer.getId(),
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                    "WASSER");
            Assertions.assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Tests for updateReading")
    class UpdateReadingTests {
        @Test
        void updatesReadingSuccessfully() throws SQLException {
            Customer c = createTestCustomer("Anna");
            Reading created = createTestReading(c, "Before update");

            created.setComment("After update");
            Reading updated = readingDao.updateReading(created.getId(), created, customerDao);
            Assertions.assertEquals("After update", updated.getComment());
        }

        @Test
        void throwsWhenUpdatingNonExisting() throws SQLException {
            Customer c = createTestCustomer("NoExist");
            Reading r = createTestReading(c, "Ghost");

            Assertions.assertThrows(SQLException.class, () -> {
                readingDao.updateReading(UUID.randomUUID(), r, customerDao);
            });
        }
    }

    @Nested
    @DisplayName("Tests for deleteReading")
    class DeleteReadingTests {
        @Test
        void deletesExistingReading() throws SQLException {
            Customer c = createTestCustomer("Del");
            Reading created = createTestReading(c, "Delete me");

            readingDao.deleteReading(created.getId());
            Reading found = readingDao.readReading(created.getId(), customerDao);
            Assertions.assertNull(found);
        }

        @Test
        void doesNotThrowWhenDeletingNonExisting() {
            Assertions.assertDoesNotThrow(() -> {
                readingDao.deleteReading(UUID.randomUUID());
            });
        }
    }
}