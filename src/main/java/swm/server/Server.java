package swm.server;

import io.javalin.Javalin;
import swm.reading.ReadingController;
import swm.customer.CustomerController;
import swm.customer.ImportExportRest;
import swm.database.DatabaseConnection;
import swm.database.IDatabaseConnection;

import java.sql.SQLException;

public class Server {

    public static void main(String[] args) throws SQLException {
        startServer("http://localhost:8080/");
    }

    public static void startServer(String url) throws SQLException {
        IDatabaseConnection dbConnection = new DatabaseConnection();
        dbConnection.openConnection("src/main/resources/db.properties");

        ImportExportRest importExportRestCustomer = new ImportExportRest(dbConnection);
        CustomerController customerController = new CustomerController(dbConnection);
        ReadingController readingController = new ReadingController(dbConnection);
        swm.reading.ImportExportRest importExportRestReading = new swm.reading.ImportExportRest(dbConnection);

        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> {
                    it.anyHost();
                });
            });
        }).start(8080);
        System.out.println("Start server");
        System.out.println(url);

        importExportRestCustomer.registerRoutes(app);
        customerController.registerRoutes(app);
        readingController.registerRoutes(app);
        importExportRestReading.registerRoutes(app);


        System.out.println("Ready for Requests....");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                dbConnection.closeConnection();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }));
    }

    public static void stopServer() {
        System.out.println("Server stopped.");
    }
}
