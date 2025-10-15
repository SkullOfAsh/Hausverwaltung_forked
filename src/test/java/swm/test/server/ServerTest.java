package swm.test.server;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import swm.server.Server;

import java.sql.SQLException;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ServerTest {
    @BeforeAll
    static void setup() throws SQLException {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = 8080;
        RestAssured.basePath = "/test/ressources";

        Server.startServer("http://localhost:8080/test/ressources");
        System.out.println("Test-Server gestartet");
    }

    @AfterAll
    static void teardown() {
        // Server stoppen
        Server.stopServer();
        System.out.println("Test-Server gestoppt");
    }

    @Test
    @Order(1)
    @DisplayName("Server erreichbar - GET auf Basis-URL liefert 200 oder 404")
    void testServerIsReachable() {
        Response response = given()
                .when()
                .get("/")
                .then()
                .extract().response();

        // Entweder 200 (z.B. Health-Endpoint vorhanden) oder 404 (wenn keine Root-Route existiert)
        Assertions.assertTrue(
                response.getStatusCode() == 200 || response.getStatusCode() == 404,
                "Server sollte antworten (Status 200 oder 404)"
        );
    }

    //TODO: CORS Test wieder aktivieren, wenn CORS in Javalin 5.6.1 funktioniert
    //TODO: Branch Coverage 50%

//    @Test
//    @Order(2)
//    @DisplayName("CORS Header vorhanden")
//    void testCorsHeadersPresent() {
//        given()
//                .when()
//                .get("/test/resources/")
//                .then()
//                .statusCode(anyOf(is(200), is(204)));
//    }

    @Test
    @Order(3)
    @DisplayName("Server kann gestoppt werden")
    void testStopServer() {
        Assertions.assertDoesNotThrow(Server::stopServer);
    }
}
