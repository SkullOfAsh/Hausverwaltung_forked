package swm.customer;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.UploadedFile;
import swm.database.IDatabaseConnection;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;

public class ImportExportRestCustomer {
    private final CustomerDao customerDao;

    public ImportExportRestCustomer(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
    }

    public void registerRoutes(Javalin app){
        app.get("/customers/export", this::exportCustomers);
        app.post("/customers/import", this::importCustomers);
    }

    private void importCustomers(Context ctx) {
        File tempFile = null;
        try {
            UploadedFile uploadedFile = ctx.uploadedFile("file");
            if (uploadedFile == null) {
                ctx.status(400).result("No file uploaded");
                return;
            }

            //creating temporary file on server
            tempFile = File.createTempFile("upload-", "-" + uploadedFile.filename());
            //reading selected File
            try (InputStream inputStream = uploadedFile.content()) {
                Files.copy(inputStream, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            //format from request -> optional to make sure the format is correct
            String format = ctx.formParam("format");
            if (format == null || format.isEmpty() || (!format.equalsIgnoreCase("json")
                    && !format.equalsIgnoreCase("xml")
                    && !format.equalsIgnoreCase("csv"))){
                ctx.status(400).result("Invalid format");
                return;
            }

            ImportExportCustomer importer = new ImportExportCustomer(customerDao);
            importer.importCustomers(tempFile, format);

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



    private void exportCustomers(Context ctx) {
        try {
            String format = ctx.queryParam("format");

            //optional to avoid invalid url input
            if (format == null || (!format.equals("json") && !format.equals("xml") && !format.equals("csv"))) {
                ctx.status(400).result("Invalid format");
                return;
            }


            ImportExportCustomer exporter = new ImportExportCustomer(customerDao);
            String data = exporter.exportCustomers(format);

            switch (format) {
                case "json":
                    ctx.contentType("application/json");
                    break;
                //charset=UTF-8 important! Otherwise, it can't process ü,ä,ö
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

            //content-dispo: telling browser to download -> attach: starts download
            ctx.header("Content-Disposition", "attachment; filename=customers." + format);
            ctx.result(data);

        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Server error: " + e.getMessage());
        }
    }
}
