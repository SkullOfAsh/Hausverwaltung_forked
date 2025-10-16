package swm.test.server;

import org.junit.jupiter.api.*;
import swm.server.Server;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

public class ServerLauncherTest {

    @Test
    @DisplayName("Server kann ohne Fehler gestartet werden")
    void testServerLaunch() {
        assertDoesNotThrow(() -> Server.startServer("http://localhost:8080/test/resources/"));
        Server.stopServer();
    }
}
