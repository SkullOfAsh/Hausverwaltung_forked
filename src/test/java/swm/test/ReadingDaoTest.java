package swm.test;

import org.junit.jupiter.api.*;
import swm.ReadingDao;

import java.sql.Connection;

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

    @Test
    @DisplayName("createReading – Successful")
    void testCreateReading_success() {

    }

    @Test
    @DisplayName("createReading – SQL-Exception")
    void testCreateReading_sqlException() {

    }

    //TODO: CreateReading without customer and maybe other test methods specific for ReadingDao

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
