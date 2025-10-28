package swm.test.dataExchange;

import org.junit.jupiter.api.*;
import swm.cli.DataExchangeCLI;
import swm.customer.CustomerDao;
import swm.database.IDatabaseConnection;
import swm.reading.ReadingDao;
import swm.test.common.DatabaseTestBase;
import java.nio.charset.StandardCharsets;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class DataExchangeCLITest extends DatabaseTestBase {

    private Connection connection;
    private CustomerDao customerDao;
    private ReadingDao readingDao;
    private File tempFile;

    @BeforeAll
    void setupDatabase() throws Exception {
        connection = DatabaseTestBase.getConnection();
        customerDao = new CustomerDao(connection);
        readingDao = new ReadingDao(connection);
    }

    @BeforeEach
    void beforeEach() throws Exception {
        try (Statement st = connection.createStatement()) {
            st.execute("DELETE FROM customer");
            st.execute("DELETE FROM reading");
        }
        tempFile = File.createTempFile("test", ".txt");

        // Statische DAOs für DataExchangeCLI setzen
        var fieldCustomerDao = DataExchangeCLI.class.getDeclaredField("customerDao");
        var fieldReadingDao = DataExchangeCLI.class.getDeclaredField("readingDao");
        fieldCustomerDao.setAccessible(true);
        fieldReadingDao.setAccessible(true);
        fieldCustomerDao.set(null, customerDao);
        fieldReadingDao.set(null, readingDao);
    }


    @AfterEach
    void cleanup() {
        if (tempFile.exists()) tempFile.delete();
    }

    // ------------------------------------------------------------
    // call() Tests
    // ------------------------------------------------------------

    @Test
    @DisplayName("call() – valid import mode with customers")
    void call_import_customers_success() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "import");
        fieldData.set(cli, "customers");
        fieldPath.set(cli, tempFile.getAbsolutePath());
        fieldFormat.set(cli, "csv");

        // Datei muss existieren, sonst wirft importData Exception
        try (FileWriter fw = new FileWriter(tempFile)) {
            fw.write("UUID,Anrede,Vorname,Nachname,Geburtsdatum\n");
            fw.write("123e4567-e89b-12d3-a456-426614174000,Herr,Max,Muster,01.01.1990\n");
        }


        int result = cli.call();
        assertEquals(0, result, "Import mode should return 0 (success)");
    }

    @Test
    @DisplayName("call() – valid export mode with readings")
    void call_export_readings_success() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "export");
        fieldData.set(cli, "readings");
        fieldPath.set(cli, tempFile.getAbsolutePath());
        fieldFormat.set(cli, "json");

        int result = cli.call();
        assertEquals(0, result, "Export mode should return 0 (success)");
        assertTrue(tempFile.exists(), "Export file should be created");
    }

    @Test
    @DisplayName("call() – invalid mode")
    void call_invalidMode() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "delete");
        fieldData.set(cli, "customers");
        fieldPath.set(cli, tempFile.getAbsolutePath());
        fieldFormat.set(cli, "csv");

        int result = cli.call();
        assertEquals(1, result, "Invalid mode should return 1");
    }

    @Test
    @DisplayName("call() – exception during importData")
    void call_import_fileNotFound() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "import");
        fieldData.set(cli, "customers");
        fieldPath.set(cli, "non_existing_file.csv");
        fieldFormat.set(cli, "csv");

        int result = cli.call();
        assertEquals(1, result, "File not found should return 1");
    }

    // ------------------------------------------------------------
    // writeFile() Tests
    // ------------------------------------------------------------

    @Test
    @DisplayName("writeFile() – writes successfully to file")
    void writeFile_success() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var writeFileMethod = DataExchangeCLI.class.getDeclaredMethod("writeFile", String.class, File.class);
        writeFileMethod.setAccessible(true);

        writeFileMethod.invoke(cli, "Hello World", tempFile);

        String content = Files.readString(tempFile.toPath());
        assertEquals("Hello World", content.trim(), "File content should match");
    }

    @Test
    @DisplayName("exportData() – unknown data type throws RuntimeException")
    void exportData_unknownDataType() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "export");
        fieldData.set(cli, "unknown");
        fieldPath.set(cli, tempFile.getAbsolutePath());
        fieldFormat.set(cli, "json");

        var exportMethod = DataExchangeCLI.class.getDeclaredMethod("exportData");
        exportMethod.setAccessible(true);

        InvocationTargetException e = assertThrows(InvocationTargetException.class, () -> {
            exportMethod.invoke(cli);
        });

        // Prüfe die Ursache
        assertTrue(e.getCause() instanceof RuntimeException);
        assertEquals("Unbekannte Datenart: unknown", e.getCause().getMessage());
    }


    // ------------------------------------------------------------
    // Start CLI (minimal)
    // ------------------------------------------------------------

    @Test
    @DisplayName("startCli() – database connection throws SQLException")
    void startCli_sqlError() {
        IDatabaseConnection fakeConnection = new IDatabaseConnection() {
            @Override
            public Connection getConnection() throws SQLException {
                throw new SQLException("DB error");
            }

            @Override
            public void openConnection(String filename) throws SQLException {
                throw new SQLException("DB error");
            }

            @Override
            public void createAllTables() {
                // not needed for this test
            }

            @Override
            public void removeAllTables() {
                // not needed for this test
            }

            @Override
            public void truncateAllTables() {
                // not needed for this test
            }

            @Override
            public void closeConnection() throws SQLException {
                // not needed for this test
            }
        };

        assertDoesNotThrow(() -> {
            DataExchangeCLI.startCli(fakeConnection);
        }, "startCli should handle SQLException gracefully");
    }

    // ------------------------------------------------------------
// importData() – unknown data type throws RuntimeException
// ------------------------------------------------------------
    @Test
    @DisplayName("importData() – unknown data type throws RuntimeException")
    void importData_unknownDataType() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "import");
        fieldData.set(cli, "unknown");
        fieldPath.set(cli, tempFile.getAbsolutePath());
        fieldFormat.set(cli, "csv");

        var importMethod = DataExchangeCLI.class.getDeclaredMethod("importData");
        importMethod.setAccessible(true);

        InvocationTargetException e = assertThrows(InvocationTargetException.class, () -> {
            importMethod.invoke(cli);
        });

        assertTrue(e.getCause() instanceof RuntimeException);
        assertEquals("Unbekannte Datenart: unknown", e.getCause().getMessage());
    }

    // ------------------------------------------------------------
// call() – exception during exportData
// ------------------------------------------------------------
    @Test
    @DisplayName("call() – exception during exportData")
    void call_export_exception() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        var fieldMode = DataExchangeCLI.class.getDeclaredField("mode");
        var fieldData = DataExchangeCLI.class.getDeclaredField("data");
        var fieldPath = DataExchangeCLI.class.getDeclaredField("path");
        var fieldFormat = DataExchangeCLI.class.getDeclaredField("format");
        fieldMode.setAccessible(true);
        fieldData.setAccessible(true);
        fieldPath.setAccessible(true);
        fieldFormat.setAccessible(true);

        fieldMode.set(cli, "export");
        fieldData.set(cli, "customers");
        fieldPath.set(cli, "/invalid/path/file.csv"); // Pfad, der Schreibfehler erzeugt
        fieldFormat.set(cli, "csv");

        int result = cli.call();
        assertEquals(1, result, "Export with invalid file path should return 1");
    }

    // ------------------------------------------------------------
// startCli() – empty input and unknown command
// ------------------------------------------------------------
    @Test
    @DisplayName("startCli() – empty input and unknown command")
    void startCli_emptyAndUnknownCommand() throws Exception {
        // Use a fake scanner via System.setIn
        String input = "\nunknowncmd\nexit\n";
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));

        IDatabaseConnection fakeConnection = new IDatabaseConnection() {
            @Override
            public Connection getConnection() throws SQLException {
                return connection;
            }
            @Override
            public void openConnection(String filename) {}
            @Override
            public void createAllTables() {}
            @Override
            public void removeAllTables() {}
            @Override
            public void truncateAllTables() {}
            @Override
            public void closeConnection() {}
        };

        assertDoesNotThrow(() -> DataExchangeCLI.startCli(fakeConnection));
    }

    // ------------------------------------------------------------
// writeFile() – IOException handling (simulate)
    // ------------------------------------------------------------
    @Test
    @DisplayName("writeFile() – IOException handling")
    void writeFile_ioException() throws Exception {
        DataExchangeCLI cli = new DataExchangeCLI();

        File readOnlyFile = File.createTempFile("readonly", ".txt");
        readOnlyFile.setReadOnly();

        var writeFileMethod = DataExchangeCLI.class.getDeclaredMethod("writeFile", String.class, File.class);
        writeFileMethod.setAccessible(true);

        InvocationTargetException e = assertThrows(InvocationTargetException.class, () -> {
            writeFileMethod.invoke(cli, "test", readOnlyFile);
        });

        assertNotNull(e.getCause());
        assertTrue(e.getCause() instanceof Exception);
    }


}
