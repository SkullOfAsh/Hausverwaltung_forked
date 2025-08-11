package swm.Reading;

import swm.customer.Customer;
import swm.customer.CustomerDao;

import swm.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReadingDao {

    private final Connection connection;

    public ReadingDao(Connection connection) throws SQLException {
        this.connection = connection;
    }

    public Reading createReading(Reading reading, CustomerDao customerDao) throws SQLException {
        if (reading.getCustomer() == null || reading.getCustomer().getId() == null) { //TODO: Why double check for IllegalArgument twice??
            throw new IllegalArgumentException("A reading must contain a valid customer.");
        }

        String uuid = UUID.randomUUID().toString();
        //TODO: If the Reading contains a Customer that isn't in de the DB it should be added. Only after that the Reading should be applied.
        String sql = """
                    INSERT INTO reading (id, customer_id, date_of_reading, date_of_entry, kind_of_meter, meter_count, meter_id, comment, substitute)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, uuid);
            pst.setObject(2, reading.getCustomer().getId());
            pst.setObject(3, reading.getDateOfReading());
            pst.setTimestamp(4, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
            pst.setString(5, reading.getKindOfMeter().toString());
            pst.setDouble(6, reading.getMeterCount());
            pst.setString(7, reading.getMeterId());
            pst.setString(8, reading.getComment());
            pst.setBoolean(9, reading.getSubstitute());
            int result = pst.executeUpdate();
            System.out.println(reading);
            System.out.println("Reading created with ID: " + result);
            return this.readReading(UUID.fromString(uuid), customerDao);
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }

    public Reading readReading(UUID id, CustomerDao customerDao) throws SQLException {
        String sql = "SELECT * FROM reading WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, id);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                UUID customerId = UUID.fromString(rs.getString("customer_id"));
                Customer customer = customerDao.readCustomer(customerId);
                Reading reading = new Reading();
                reading.setId(UUID.fromString(rs.getString("id")));
                reading.setComment(rs.getString("comment"));
                reading.setDateOfReading(rs.getDate("date_of_reading").toLocalDate());
                reading.setMeterCount(rs.getDouble("meter_count"));
                reading.setMeterId(rs.getString("meter_id"));
                reading.setCustomer(customer);
                reading.setSubstitute(rs.getBoolean("substitute"));
                reading.setKindOfMeter(Reading.KindOfMeter.valueOf(rs.getString("kind_of_meter")));
                return reading;
                /*
                return new Reading(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("comment"),
                        rs.getDate("date_of_reading").toLocalDate(),
                        rs.getDouble("meter_count"),
                        rs.getString("meter_id"),
                        customer,
                        rs.getBoolean("substitute"),
                        KindOfMeter.valueOf(rs.getString("kind_of_meter"))
                );
                */
            }
        } catch (Exception e) {
            throw new SQLException(e);
        }
        return null;
    }

    public List<Reading> readAllReadings(CustomerDao customerDao) throws SQLException {
        List<Reading> readings = new ArrayList<>();
        String sql = "SELECT * FROM reading";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                UUID customerId = UUID.fromString(rs.getString("customer_id"));
                Customer customer = customerDao.readCustomer(customerId);
                Reading reading = new Reading();
                reading.setId(UUID.fromString(rs.getString("id")));
                reading.setComment(rs.getString("comment"));
                reading.setDateOfReading(rs.getDate("date_of_reading").toLocalDate());
                reading.setMeterCount(rs.getDouble("meter_count"));
                reading.setMeterId(rs.getString("meter_id"));
                reading.setCustomer(customer);
                reading.setSubstitute(rs.getBoolean("substitute"));
                reading.setKindOfMeter(Reading.KindOfMeter.valueOf(rs.getString("kind_of_meter")));
                readings.add(reading);
                /*
                UUID customerId = UUID.fromString(rs.getString("id"));
                Customer customer = customerDao.readCustomerWithId(customerId);
                readings.add(new Reading(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("comment"),
                        rs.getDate("date_of_reading").toLocalDate(),
                        rs.getDouble("meter_count"),
                        rs.getString("meter_id"),
                        customer,
                        rs.getBoolean("substitute"),
                        KindOfMeter.valueOf(rs.getString("kind_of_meter"))
                ));
                */
            }
        } catch (Exception e) {
            throw new SQLException(e);
        }
        return readings;
    }

    public Reading updateReading(UUID uuid, Reading reading, CustomerDao customerDao) throws SQLException {
        if (reading.getCustomer() == null || reading.getCustomer().getId() == null) {
            throw new IllegalArgumentException("A reading must contain a valid customer.");
        }

        String sql = """
                    UPDATE reading SET customer_id = ?, date_of_reading = ?, kind_of_meter = ?, 
                    meter_count = ?, meter_id = ?, comment = ?, substitute = ? WHERE id = ?
                """;
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, reading.getCustomer().getId());
            pst.setObject(2, reading.getDateOfReading());
            pst.setObject(3, reading.getKindOfMeter().toString());
            pst.setDouble(4, reading.getMeterCount());
            pst.setString(5, reading.getMeterId());
            pst.setString(6, reading.getComment());
            pst.setBoolean(7, reading.getSubstitute());
            pst.setObject(8, uuid);
            pst.executeUpdate();
            return this.readReading(uuid, customerDao);
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }

    public void deleteReading(UUID id) throws SQLException {
        String sql = "DELETE FROM reading WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, id);
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }
}
