package swm.customer;

import io.javalin.Javalin;
import io.javalin.http.Context;
import swm.database.IDatabaseConnection;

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
                //charset=UTF-8 important! Otherwise it can't process ü,ä,ö
                case "xml": ctx.contentType("application/xml; charset=UTF-8"); break;
                case "csv": ctx.contentType("text/csv"); break;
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
