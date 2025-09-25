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

    //TODO: dark & whitemode
    //TODO: import Schnittstelle SICHERSTELLEN DASS KLAPPT WENN UUID BEREITS VORHANDEN!!
    public static void startServer(String url) throws SQLException {
        IDatabaseConnection dbConnection = new DatabaseConnection();
        dbConnection.openConnection("src/main/resources/db.properties");

        ImportExportRest importExportRest = new ImportExportRest(dbConnection);
        CustomerController customerController = new CustomerController(dbConnection);
        ReadingController readingController = new ReadingController(dbConnection);

        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> {
                    it.anyHost();
                });
            });
        }).start(8080);
        System.out.println("Start server");
        System.out.println(url);

        importExportRest.registerRoutes(app);
        customerController.registerRoutes(app);
        readingController.registerRoutes(app);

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
        // Logic to stop the server
        System.out.println("Server stopped.");
    }
}
