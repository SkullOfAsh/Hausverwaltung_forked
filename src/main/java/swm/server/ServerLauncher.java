package swm.server;

import swm.cli.DataExchangeCLI;
import swm.database.IDatabaseConnection;

public class ServerLauncher {

    public static void main(String[] args) {
        try {
            Server.startServer("http://localhost:8080/test/resources");
            System.out.println("✅ Server ist bereit für REST-Requests...");

            IDatabaseConnection dbConnection = Server.getDatabaseConnection();

            new Thread(() -> DataExchangeCLI.startCli(dbConnection), "DataExchangeCLI").start();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}