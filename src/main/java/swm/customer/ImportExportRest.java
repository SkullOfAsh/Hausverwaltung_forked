package swm.customer;

import io.javalin.Javalin;
import io.javalin.http.Context;
import swm.database.IDatabaseConnection;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;

public class ImportExportRest {
    private final CustomerDao customerDao;

    public ImportExportRest(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
    }

    public void registerRoutes(Javalin app){
        app.get("/customers/export", this::exportCustomers);
        app.post("/customers/import", this::importCustomers);
    }

    private void importCustomers(Context ctx) {
        try {
            var uploadedFile = ctx.uploadedFile("file");
            if (uploadedFile == null) {
                ctx.status(400).result("No file uploaded");
                return;
            }

            // Temporäre Datei erstellen
            File tempFile = File.createTempFile("upload-", "-" + uploadedFile.filename());
            try (var is = uploadedFile.content()) {
                java.nio.file.Files.copy(is, tempFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // Format aus Request
            String format = ctx.formParam("format");
            if (format == null || format.isEmpty()) format = "json"; //TODO: prüfen!!!! und prüfen was passiert, wenn id nicht vorhanden

            ImportExport importer = new ImportExport(customerDao);
            importer.importCustomers(tempFile, format);

            ctx.status(200).result("Import erfolgreich!");
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Server error: " + e.getMessage());
        }
    }



    private void exportCustomers(Context ctx) {
        try {
            String format = ctx.queryParam("format");
            if (format == null || format.isEmpty()) {
                format = "json";
            }

            ImportExport exporter = new ImportExport(customerDao);
            String data = exporter.exportCustomers(format);

            switch (format) {
                case "json": ctx.contentType("application/json"); break;
                //charset=UTF-8 important! Otherwise, it can't process ü,ä,ö
                case "xml": ctx.contentType("application/xml; charset=UTF-8"); break;
                case "csv": ctx.contentType("text/csv; charset=UTF-8"); break;
                default: ctx.contentType("application/octet-stream");
            }

            ctx.header("Content-Disposition", "attachment; filename=customers." + format);
            ctx.result(data);

        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Server error: " + e.getMessage());
        }
    }
}
