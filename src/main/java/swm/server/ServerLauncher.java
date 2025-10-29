package swm.server;

public class ServerLauncher {

    public static void main(String[] args) {
        try {
            Server.startServer("http://localhost:8080/test/resources");
            System.out.println("✅ Server ist bereit für REST-Requests...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}