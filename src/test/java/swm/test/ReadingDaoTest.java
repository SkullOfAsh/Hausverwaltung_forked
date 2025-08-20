package swm.test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Nested;

import swm.Reading.Reading;
import swm.Reading.ReadingDao;
import swm.customer.Customer;
import swm.customer.CustomerDao;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Properties;
import java.util.UUID;

@TestInstance(TestInstance.Lifecycle.PER_CLASS) // TODO: ??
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

    @Nested
    @DisplayName("Tests for createReading")
    class CreateReadingTests {
        @Test
        @DisplayName("createReading – Successful")
        void createReadingTest_success() throws SQLException {
            Customer customer = new Customer();
            customer.setId(UUID.fromString("cae12b4c-3d7e-4d84-a8bf-139ee7a44804"));
            Reading reading = new Reading();
            reading.setId(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
            reading.setCustomer(customer);
            reading.setDateOfReading(LocalDate.now());
            reading.setComment("Test comment");
            reading.setSubstitute(true);
            reading.setMeterCount(123.45);
            reading.setMeterId("meter123");
            reading.setKindOfMeter(Reading.KindOfMeter.STROM);

            readingDao.createReading(reading, customerDao);
        }

//        @Test
//        @DisplayName("createReading – SQL-Exception")
//        void createReadingTest_sqlException() {
//            Customer customer = new Customer();
//            customer.setId(UUID.fromString("cae12b4c-3d7e-4d84-a8bf-139ee7a44804"));
//            Reading reading = new Reading();
//            reading.setId(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
//            reading.setCustomer(customer);
//            reading.setDateOfReading(LocalDate.now());
//            reading.setComment("Test comment");
//            reading.setSubstitute(true);
//            reading.setMeterCount(123.45);
//            reading.setMeterId(null);
//            reading.setKindOfMeter(Reading.KindOfMeter.STROM);
//
//            Assertions.assertThrows(SQLException.class, () -> {
//                readingDao.createReading(reading, customerDao);
//            });
//        }
    }

    //TODO: CreateReading without customer and maybe other test methods specific for ReadingDao

    @Nested
    @DisplayName("Tests for readReading")
    class ReadReadingTests {
        @Test
        @DisplayName("readReading – Reading exists")
        void readReadingTest_found() {

        }

        @Test
        @DisplayName("readReading – Reading not existing")
        void readReadingTest_notFound() {

        }

        @Test
        @DisplayName("readReading – SQL-Exception")
        void readReadingTest_sqlException() {

        }
    }

    @Nested
    @DisplayName("Tests for readAllReadings")
    class ReadAllReadingsTests {
        @Test
        @DisplayName("readAllReadings –  Reading exists")
        void readAllReadingsTest_found() {

        }

        @Test
        @DisplayName("readAllReadings – Readings not existing")
        void readAllReadingsTest_emptyList() {

        }

        @Test
        @DisplayName("readAllReadings – SQL-Exception")
        void readAllReadingsTest_sqlException() {

        }
    }

    @Nested
    @DisplayName("Tests for updateReading")
    class UpdateReadingTests {
        @Test
        @DisplayName("updateReading – Successful")
        void updateReadingTest_success() {

        }

        @Test
        @DisplayName("updateReading – Reading not existing")
        void updateReadingTest_notFound() {

        }

        @Test
        @DisplayName("updateReading – SQL-Exception")
        void updateReadingTest_sqlException() {

        }
    }

    @Nested
    @DisplayName("Tests for deleteReading")
    class DeleteReadingTests {
        @Test
        @DisplayName("deleteReading – Successful")
        void deleteReadingTest_success() {

        }

        @Test
        @DisplayName("deleteReading – Reading not existing")
        void deleteReadingTest_notFound() {

        }

        @Test
        @DisplayName("deleteReading – SQL-Exception")
        void deleteReadingTest_sqlException() {

        }
    }
}
