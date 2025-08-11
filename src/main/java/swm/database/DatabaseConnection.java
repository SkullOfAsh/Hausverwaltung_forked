package swm.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.io.FileInputStream;

public class DatabaseConnection implements IDatabaseConnection {
    private Connection connection;

    @Override
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String filename = "src/main/resources/db.properties";
            openConnection(filename);
        }
        return connection;
    }

    @Override
    public void openConnection(String filename) throws SQLException {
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
        try (Statement st = connection.createStatement()) {
            String createCustomer = """
                    CREATE TABLE `customer` (
                      `id` uuid NOT NULL,
                      `first_name` varchar(100) DEFAULT NULL,
                      `last_name` varchar(100) DEFAULT NULL,
                      `gender` enum('M','D','U','W') DEFAULT NULL,
                      `birth_date` date DEFAULT NULL,
                      PRIMARY KEY (`id`)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
                    """;

            String createReading = """
                    CREATE TABLE `reading` (
                      `id` uuid NOT NULL,
                      `real_id` int(11) NOT NULL AUTO_INCREMENT,
                      `customer_id` uuid DEFAULT NULL,
                      `date_of_reading` date DEFAULT NULL,
                      `date_of_entry` datetime DEFAULT NULL,
                      `kind_of_meter` enum('HEIZUNG','STROM','UNBEKANNT','WASSER') DEFAULT NULL,
                      `meter_count` double DEFAULT NULL,
                      `meter_id` varchar(100) DEFAULT NULL,
                      `comment` text DEFAULT NULL,
                      `substitute` tinyint(1) DEFAULT NULL,
                      PRIMARY KEY (`id`),
                      UNIQUE KEY `real_id` (`real_id`),
                      KEY `customer_id` (`customer_id`),
                      CONSTRAINT `reading_ibfk_1` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
                    """;

            st.executeUpdate(createCustomer);
            st.executeUpdate(createReading);

            System.out.println("Tables were successfully created.");
        } catch (final Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public void removeAllTables() {
        try (Statement st = connection.createStatement()) {
            String removeCustomer = "DROP TABLE IF EXISTS customer";
            String removeReading = "DROP TABLE IF EXISTS reading";
            st.executeUpdate(removeReading);
            st.executeUpdate(removeCustomer);
            System.out.println("Tables were successfully deleted.");
        } catch (final Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public void truncateAllTables() {
        try (Statement st = connection.createStatement()) {
            st.execute("SET FOREIGN_KEY_CHECKS = 0");

            String truncateCustomer = "TRUNCATE TABLE customer";
            String truncateReading = "TRUNCATE TABLE reading";
            st.executeUpdate(truncateReading);
            st.executeUpdate(truncateCustomer);

            st.execute("SET FOREIGN_KEY_CHECKS = 1");
        } catch (final Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public void closeConnection() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }
}
