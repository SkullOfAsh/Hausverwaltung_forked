package swm.server;

import io.javalin.Javalin;

public class Server {

    public static void startServer(String url) {
        // Logic to start the server
        Javalin app = Javalin.create().start(8080);
        System.out.println("Start server");
        System.out.println(url);
        app.get("/helloworld", ctx -> {
            ctx.result("Hello World!");
            System.out.println("Hello World request received");
        });
        System.out.println("Ready for Requests....");
    }

    public static void stopServer() {
        // Logic to stop the server
        System.out.println("Server stopped.");
    }
}
