package swm.server;

import io.javalin.Javalin;
import swm.Reading.ReadingController;
import swm.customer.CustomerController;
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

        CustomerController customerController = new CustomerController(dbConnection);
        ReadingController readingController = new ReadingController(dbConnection);

        // Logic to start the server
        Javalin app = Javalin.create().start(8080);
        System.out.println("Start server");
        System.out.println(url);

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
