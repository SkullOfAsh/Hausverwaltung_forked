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
        try (Statement st = connection.createStatement()) {

            String createCustomer = """
                    CREATE TABLE IF NOT EXISTS customer (
                    id UUID PRIMARY KEY,
                    first_name  VARCHAR(100),
                    last_name VARCHAR(100),
                    gender VARCHAR(1), /*D, M, U, W,*/
                    birth_date DATE);
                    """;

            String createReading = """
                    CREATE TABLE IF NOT EXISTS reading(
                    id UUID PRIMARY KEY,
                    customer_id UUID,
                    date_of_reading DATE,
                    kind_of_meter VARCHAR(20),
                    meter_count DOUBLE PRECISION,
                    meter_id VARCHAR(100),
                    comment TEXT,
                    substitute BOOLEAN,
                    FOREIGN KEY (customer_id) REFERENCES customer(id)
                    );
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
        try(Statement st = connection.createStatement()) {
            String removeCustomer = "DROP TABLE IF EXISTS customer";
            String removeReading = "DROP TABLE IF EXISTS reading";
            st.executeUpdate(removeReading);
            st.executeUpdate(removeCustomer);
            System.out.println("Tables were successfully deleted.");
        }catch (final Exception e){
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public void truncateAllTables() {
        try(Statement st = connection.createStatement()) {
            st.execute("SET FOREIGN_KEY_CHECKS = 0");

            String truncateCustomer = "TRUNCATE TABLE customer";
            String truncateReading = "TRUNCATE TABLE reading";
            st.executeUpdate(truncateReading);
            st.executeUpdate(truncateCustomer);

            st.execute("SET FOREIGN_KEY_CHECKS = 1");
        }catch (final Exception e){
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
