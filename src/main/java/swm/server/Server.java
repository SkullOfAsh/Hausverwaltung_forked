package swm.server;

import io.javalin.Javalin;
import swm.reading.ImportExportRestReadings;
import swm.reading.ReadingController;
import swm.customer.CustomerController;
import swm.customer.ImportExportRestCustomer;
import swm.database.DatabaseConnection;
import swm.database.IDatabaseConnection;

import java.sql.SQLException;

public class Server {

    // saves the running Javalin instance -> used for developing the REST API
    private static Javalin app;
    private static IDatabaseConnection dbConnection;

    /**
     * Starts the REST server and registers all endpoints.
     *
     * @param url The base URL where the server is accessible
     * @throws SQLException if the database connection fails
     */
    public static void startServer(String url) throws SQLException {
        System.out.println("Starting REST-API: " + url);

        dbConnection = new DatabaseConnection();
        dbConnection.openConnection("src/main/resources/db.properties");

        app = Javalin.create(config -> {
            // Enable CORS (Cross-Origin Resource Sharing) for all hosts
            // Allow requests from any website -> otherwise the browser could block access to the REST server
            config.bundledPlugins.enableCors(cors -> cors.addRule(it -> it.anyHost()));
            // Set the base path for all routes, e.g., "/test/ressources/..."
            config.router.contextPath = "/test/resources";
        }).start(8080);

        new ImportExportRestReadings(dbConnection).registerRoutes(app);
        new ImportExportRestCustomer(dbConnection).registerRoutes(app);
        new CustomerController(dbConnection).registerRoutes(app);
        new ReadingController(dbConnection).registerRoutes(app);

        // Health check
        app.get("/", ctx -> ctx.result("Server is running").status(200));

        // CORS Preflight handling
        app.options("/*", ctx -> {
            ctx.header("Access-Control-Allow-Origin", "*");
            ctx.header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            ctx.header("Access-Control-Allow-Headers", "Content-Type, Authorization");
            ctx.status(200);
        });
    }

    /**
     * Stops the running server and closes the database connection.
     */
    public static void stopServer() {
        System.out.println("Stopping Server...");
        if (app != null) {
            app.stop();
        }
        if (dbConnection != null) {
            try {
                dbConnection.closeConnection();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        System.out.println("Server stopped.");
    }

    // Returns the active used DBConnection to start the CLI-Interface
    public static IDatabaseConnection getDatabaseConnection() {
        return dbConnection;
    }
}
