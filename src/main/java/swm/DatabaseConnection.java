package swm;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.io.FileInputStream;

public class DatabaseConnection implements IDatabaseConnection {
    private Connection connection;

    @Override
    public Connection getConnection() {
        return connection;
    }

    @Override
    public void openConnection(String filename) throws SQLException {
        filename = "src/main/resources/db.properties";
        Properties prop = new Properties();
        try (FileInputStream fis = new FileInputStream(filename)) {
            prop.load(fis);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        String url = prop.getProperty("db.url");
        String username = prop.getProperty("db.username");
        String password = prop.getProperty("db.password");
        connection = DriverManager.getConnection(url, username, password);
    }

    @Override
    public void createAllTables() {

    }

    @Override
    public void removeAllTables() {

    }

    @Override
    public void truncateAllTables() {

    }

    @Override
    public void closeConnection() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }
}
