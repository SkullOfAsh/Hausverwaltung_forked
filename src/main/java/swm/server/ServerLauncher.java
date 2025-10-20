package swm.server;

public class ServerLauncher {

    public static void main(String[] args) {
        try {
            Server.startServer("http://localhost:8080/test/resources");
            System.out.println("Ready for Requests...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}