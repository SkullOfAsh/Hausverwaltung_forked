package swm.reading;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.UploadedFile;
import swm.customer.CustomerDao;
import swm.database.IDatabaseConnection;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;

public class ImportExportRestReadings {
    private final ReadingDao readingDao;
    private final CustomerDao customerDao;

    public ImportExportRestReadings(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.readingDao = new ReadingDao(connection);
        this.customerDao = new CustomerDao(connection);
    }

    public void registerRoutes(Javalin app) {
        app.post("/readings/import", this::importReadings);
        app.get("/readings/export", this::exportReadings);
    }

    private void importReadings(Context ctx) {
        File tempFile = null;
        try {
            UploadedFile uploadedFile = ctx.uploadedFile("file");
            if (uploadedFile == null) {
                ctx.status(400).result("No file uploaded");
                return;
            }

            String originalFileName = uploadedFile.filename().toLowerCase();
            if (!originalFileName.endsWith(".csv") || (!originalFileName.contains("heizung") && !originalFileName.contains("strom") && !originalFileName.contains("wasser"))) {
                ctx.status(400).result("Invalid file name. Must contain 'heizung', 'strom', or 'wasser' and end with '.csv'");
                return;
            }

            tempFile = File.createTempFile("upload-", "-" + uploadedFile.filename());
            try (InputStream inputStream = uploadedFile.content()) {
                Files.copy(inputStream, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            String format = ctx.formParam("format");
            if (format == null || !format.equalsIgnoreCase("csv")) {
                ctx.status(400).result("Invalid format. Only CSV is supported for readings.");
                return;
            }

            ImportExportReadings importer = new ImportExportReadings(readingDao, customerDao);
            importer.importReadings(tempFile, "csv");

            ctx.status(200).result("Import successful!");
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Server error: " + e.getMessage());
        } finally {
            if (tempFile != null && tempFile.exists()) {
                if (!tempFile.delete()) {
                    System.err.println("Could not delete temporary file: " + tempFile.getAbsolutePath());
                }
            }
        }
    }

    private void exportReadings(Context ctx) {
        try {
            String format = ctx.queryParam("format");

            if (format == null || (!format.equals("json") && !format.equals("xml") && !format.equals("csv"))) {
                ctx.status(400).result("Invalid format");
                return;
            }

            ImportExportReadings exporter = new ImportExportReadings(readingDao, customerDao);
            String data = exporter.exportReadings(format);

            switch (format) {
                case "json":
                    ctx.contentType("application/json");
                    break;
                case "xml":
                    ctx.contentType("application/xml; charset=UTF-8");
                    break;
                case "csv":
                    ctx.contentType("text/csv; charset=UTF-8");
                    break;
                default:
                    ctx.status(400).result("Invalid export format: " + format);
                    return;
            }

            ctx.header("Content-Disposition", "attachment; filename=customers." + format);
            ctx.result(data);
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Server error: " + e.getMessage());
        }
    }
}
