package swm.test;

public class RestTest {
    public static void main(String[] args) {
        // Start the server
        swm.server.Server.startServer("http://localhost:8080/helloworld");

        // Wait for a while to allow the server to process requests
        try {
            Thread.sleep(5000); // Sleep for 5 seconds
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}
