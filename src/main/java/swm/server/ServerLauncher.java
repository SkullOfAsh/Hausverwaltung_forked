package swm.server;

public class ServerLauncher {

    public static void main(String[] args) {
        try {
            Server.startServer("http://localhost:8080/test/ressources");
            System.out.println("Bereit für Anfragen...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}