package swm.server;

import io.javalin.Javalin;
import swm.Reading.ReadingController;

public class Server {

    public static void startServer(String url) {
        // Logic to start the server
        Javalin app = Javalin.create().start(8080);
        System.out.println("Start server");
        System.out.println(url);
        app.get("/helloworld", ctx -> {
            ReadingController readingController = new ReadingController();
            String data = readingController.getReading();
            ctx.json(data);
            System.out.println("Hello World request received");
            ctx.status(201);
        });
        System.out.println("Ready for Requests....");
    }

    public static void stopServer() {
        // Logic to stop the server
        System.out.println("Server stopped.");
    }
}
