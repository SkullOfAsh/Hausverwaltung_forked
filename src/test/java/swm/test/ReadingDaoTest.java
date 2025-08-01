package swm.test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Nested;

import swm.ReadingDao;
import swm.model.Reading;

import java.sql.Connection;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


public class ReadingDaoTest {
    private Connection connection;
    private ReadingDao readingDao;

    @BeforeAll
    static void readingTestsStart(){
        System.out.println("ReadingDao testing starts...");
    }

    @AfterAll
    static void readingTestsFinish(){
        System.out.println("ReadingDao testing finished!");
    }

    @AfterEach
    void testFinished(){
        System.out.println("Test completed");
    }

    @Nested
    @DisplayName("Tests for createReading")
    class CreateReadingTests {
        @Test
        @DisplayName("createReading – Successful")
        void createReadingTest_success() {

        }

        @Test
        @DisplayName("createReading – SQL-Exception")
        void createReadingTest_sqlException() {

        }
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
