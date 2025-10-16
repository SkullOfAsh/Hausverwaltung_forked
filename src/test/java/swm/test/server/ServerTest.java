package swm.test.server;

import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import swm.server.Server;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ServerTest {

    @BeforeAll
    static void setUp() throws Exception {
        // Stelle sicher, dass der Server nur einmal läuft
        Server.startServer("http://localhost:8080/test/resources/");
        RestAssured.baseURI = "http://localhost:8080";
    }

    @AfterAll
    static void tearDown() {
        Server.stopServer();
    }

    @Test
    @Order(1)
    @DisplayName("Server erreichbar und antwortet mit 200")
    void testServerIsReachable() {
        given()
                .when()
                .get("/test/resources/")
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }

    @Test
    @Order(2)
    @DisplayName("CORS-Header werden korrekt gesetzt")
    void testCorsHeadersPresent() {
        given()
                .header("Origin", "http://localhost:3000")
                .when()
                .options("/test/resources/")
                .then()
                .statusCode(anyOf(is(200), is(204)))
                .header("Access-Control-Allow-Origin", "*")
                .header("Access-Control-Allow-Methods", containsString("GET"));
    }
}