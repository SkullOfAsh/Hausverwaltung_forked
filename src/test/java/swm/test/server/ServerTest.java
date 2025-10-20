package swm.test.server;

import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import swm.server.Server;

import java.lang.reflect.Field;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ServerTest {

    @BeforeAll
    static void setUp() throws Exception {
        Server.startServer("http://localhost:8080/test/resources/");
        RestAssured.baseURI = "http://localhost:8080";
    }

    @AfterAll
    static void tearDown() {
        Server.stopServer();
    }

    @Test
    @Order(1)
    @DisplayName("Server is reachable and responding with 200")
    void testServerIsReachable() {
        given()
                .when()
                .get("/test/resources/")
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }

    @Test
    @Order(2)
    @DisplayName("CORS headers are set correctly")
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

    @Test
    @Order(3)
    @DisplayName("Server stops without an Exception if app and dbConnection are present")
    void testStopServerWithActiveResources() {
        Server.stopServer();

        Assertions.assertTrue(true, "Server stops without Exception");
    }

    @Test
    @Order(4)
    @DisplayName("Server also stops when app and dbConnection are null")
    void testStopServerWithNullValues() throws Exception {
        Field appField = Server.class.getDeclaredField("app");
        Field dbField = Server.class.getDeclaredField("dbConnection");
        appField.setAccessible(true);
        dbField.setAccessible(true);

        appField.set(null, null);
        dbField.set(null, null);

        Server.stopServer();

        Assertions.assertTrue(true, "stopServer also works with null values");
    }
}