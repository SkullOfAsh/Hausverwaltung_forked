package swm.test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Nested;

import swm.Reading.Reading;
import swm.Reading.ReadingDao;
import swm.customer.Customer;
import swm.customer.CustomerDao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ReadingDaoTest extends DatabaseTestBase {
    private Connection connection;
    private ReadingDao readingDao;
    private CustomerDao customerDao;

    @BeforeAll
    void setupDatabase() {
        System.out.println("Starting ReadingDao tests...");
    }

    @BeforeEach
    void initDao() throws SQLException {
        connection = DatabaseTestBase.getConnection();
        readingDao = new ReadingDao(connection);
        customerDao = new CustomerDao(connection);
    }

    @AfterAll
    static void readingTestsFinish() {
        System.out.println("ReadingDao testing finished!");
    }

    @AfterEach
    void testFinished() {
        System.out.println("Test completed");
    }

    //TODO: Testing for an SQL-Exception is not straightforward to do in every test case.
    // A common approach is to mock the database connection or use a test database that can throw an exception.
    // For this example, we will simulate a SQL exception by passing a null connection
    // to the ReadingDao, which should throw a SQLException when trying to read a reading.
    @Test
    @DisplayName("SQL-Exception Test")
    void Test_sqlException() {
        Assertions.assertThrows(SQLException.class, () -> {
            ReadingDao faultyDao = new ReadingDao(null);
            faultyDao.readReading(UUID.randomUUID(), customerDao);
        });
    }

    @Nested
    @DisplayName("Tests for createReading")
    class CreateReadingTests {

        @Test
        @DisplayName("createReading – Successful")
        void createReadingTest_success() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customerDao.createCustomer(customer);

            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("Test comment");
            reading.setSubstitute(true);
            reading.setMeterCount(123.45);
            reading.setMeterId("meter123");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            Reading created = readingDao.createReading(reading, customerDao);
            Assertions.assertNotNull(created);
            Assertions.assertEquals("Test comment", created.getComment());
        }
    }

    //TODO: CreateReading without customer and maybe other test methods specific for ReadingDao ??? ?????

    @Nested
    @DisplayName("Tests for readReading")
    class ReadReadingTests {
        @Test
        @DisplayName("readReading – Reading exists")
        void readReadingTest_found() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customerDao.createCustomer(customer);

            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("Read found");
            reading.setSubstitute(false);
            reading.setMeterCount(1.0);
            reading.setMeterId("meterX");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            Reading created = readingDao.createReading(reading, customerDao);
            Reading found = readingDao.readReading(created.getId(), customerDao);
            Assertions.assertNotNull(found);
            Assertions.assertEquals("Read found", found.getComment());
        }

        @Test
        @DisplayName("readReading – Reading not existing")
        void readReadingTest_notFound() throws SQLException {
            Reading found = readingDao.readReading(UUID.randomUUID(), customerDao);
            Assertions.assertNull(found);
        }
    }

    @Nested
    @DisplayName("Tests for readAllReadings")
    class ReadAllReadingsTests {
        @Test
        @DisplayName("readAllReadings –  Reading exists")
        void readAllReadingsTest_found() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customerDao.createCustomer(customer);

            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("All found");
            reading.setSubstitute(false);
            reading.setMeterCount(2.0);
            reading.setMeterId("meterY");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            readingDao.createReading(reading, customerDao);
            List<Reading> readings = readingDao.readAllReadings(customerDao);
            Assertions.assertFalse(readings.isEmpty());
        }

        @Test
        @DisplayName("readAllReadings – Readings not existing")
        void readAllReadingsTest_emptyList() throws SQLException {
            //TODO: Truncate Test Database
            List<Reading> readings = readingDao.readAllReadings(customerDao); //TODO: This should return an empty list if no readings exist. This can only work if the database is empty.
            Assertions.assertNotNull(readings);
        }
    }

    @Nested
    @DisplayName("Tests for updateReading")
    class UpdateReadingTests {
        @Test
        @DisplayName("updateReading – Successful")
        void updateReadingTest_success() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customerDao.createCustomer(customer);

            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("Update before");
            reading.setSubstitute(false);
            reading.setMeterCount(3.0);
            reading.setMeterId("meterZ");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            Reading created = readingDao.createReading(reading, customerDao);
            created.setComment("Update after");
            Reading updated = readingDao.updateReading(created.getId(), created, customerDao);
            Assertions.assertEquals("Update after", updated.getComment());
        }

        @Test
        @DisplayName("updateReading – Reading not existing")
        void updateReadingTest_notFound() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customerDao.createCustomer(customer);
            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("Not found");
            reading.setSubstitute(false);
            reading.setMeterCount(4.0);
            reading.setMeterId("meterA");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            Assertions.assertThrows(SQLException.class, () -> {
                readingDao.updateReading(UUID.randomUUID(), reading, customerDao);
            });
        }
    }

    @Nested
    @DisplayName("Tests for deleteReading")
    class DeleteReadingTests {
        @Test
        @DisplayName("deleteReading – Successful")
        void deleteReadingTest_success() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customerDao.createCustomer(customer);

            Reading reading = new Reading();
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("Delete me");
            reading.setSubstitute(false);
            reading.setMeterCount(5.0);
            reading.setMeterId("meterB");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            Reading created = readingDao.createReading(reading, customerDao);
            readingDao.deleteReading(created.getId());
            Reading found = readingDao.readReading(created.getId(), customerDao);
            Assertions.assertNull(found);
        }

        @Test
        @DisplayName("deleteReading – Reading not existing")
        void deleteReadingTest_notFound() {
            Assertions.assertDoesNotThrow(() -> {
                readingDao.deleteReading(UUID.randomUUID());
            });
        }
    }
}
