package swm.Reading;

import swm.customer.Customer;
import swm.customer.CustomerDao;

import java.sql.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReadingDao {

    private final Connection connection;

    public ReadingDao(Connection connection) throws SQLException {
        this.connection = connection;
    }

    public Reading createReading(Reading reading, CustomerDao customerDao) throws SQLException {
        UUID readingUuid = reading.getId() != null ? reading.getId() : UUID.randomUUID();

        // Kunde ggf. erstellen
        Boolean newCustomer = false;
        UUID customerUuid = UUID.randomUUID();
        if (reading.getCustomer() == null || reading.getCustomer().getId() == null) {
            Customer customer = new Customer();
            customer.setId(customerUuid);
            customer.setFirstName(reading.getCustomer().getFirstName());
            customer.setLastName(reading.getCustomer().getLastName());
            customer.setGender(reading.getCustomer().getGender());

            CustomerDao customerDaoNew = new CustomerDao(connection);
            customerDaoNew.createCustomer(customer);
            newCustomer = true;
        }

        String sql = """
                    INSERT INTO reading (id, customer_id, date_of_reading, date_of_entry, kind_of_meter, meter_count, meter_id, comment, substitute)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, readingUuid); // hier neue UUID oder vom Test
            pst.setObject(2, reading.getCustomer().getId() == null && newCustomer ? customerUuid : reading.getCustomer().getId());
            pst.setObject(3, reading.getDateOfReading());
            pst.setTimestamp(4, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
            pst.setString(5, reading.getKindOfMeter().toString());
            pst.setDouble(6, reading.getMeterCount());
            pst.setString(7, reading.getMeterId());
            pst.setString(8, reading.getComment());
            pst.setBoolean(9, reading.getSubstitute());
            pst.executeUpdate();

            return this.readReading(readingUuid, customerDao);
        }
    }


    public Reading readReading(UUID id, CustomerDao customerDao) throws SQLException {
        String sql = "SELECT * FROM reading WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, id);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                String customerIdStr = rs.getString("customer_id");
                Customer customer = null;
                if (customerIdStr != null) {
                    UUID customerId = UUID.fromString(customerIdStr);
                    customer = customerDao.readCustomer(customerId);
                }
                Reading reading = new Reading();
                reading.setId(UUID.fromString(rs.getString("id")));
                reading.setComment(rs.getString("comment"));
                reading.setDateOfReading(rs.getDate("date_of_reading").toLocalDate());
                reading.setMeterCount(rs.getDouble("meter_count"));
                reading.setMeterId(rs.getString("meter_id"));
                reading.setCustomer(customer); // jetzt null-sicher
                reading.setSubstitute(rs.getBoolean("substitute"));
                String kindOfMeterStr = rs.getString("kind_of_meter");
                reading.setKindOfMeter(
                        kindOfMeterStr != null && !kindOfMeterStr.isEmpty()
                                ? Reading.KindOfMeter.valueOf(kindOfMeterStr)
                                : null
                );
                return reading;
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
                String customerIdStr = rs.getString("customer_id");
                Customer customer = null;
                if (customerIdStr != null) {
                    UUID customerId = UUID.fromString(customerIdStr);
                    customer = customerDao.readCustomer(customerId);
                }
                Reading reading = new Reading();
                reading.setId(UUID.fromString(rs.getString("id")));
                reading.setComment(rs.getString("comment"));
                reading.setDateOfReading(rs.getDate("date_of_reading").toLocalDate());
                reading.setMeterCount(rs.getDouble("meter_count"));
                reading.setMeterId(rs.getString("meter_id"));
                reading.setCustomer(customer);
                reading.setSubstitute(rs.getBoolean("substitute"));
                String kindOfMeterStr = rs.getString("kind_of_meter");
                reading.setKindOfMeter(
                        kindOfMeterStr != null && !kindOfMeterStr.isEmpty()
                                ? Reading.KindOfMeter.valueOf(kindOfMeterStr)
                                : null
                );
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

    public List<Reading> getFilteredReadings(CustomerDao customerDao, UUID customerId, LocalDate startDate, LocalDate endDate, String kindOfMeter) throws SQLException {
        StringBuilder sqlBaseQuery = new StringBuilder("SELECT * FROM reading WHERE 1=1");
        List<Reading> readings = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        if (customerId != null) {
            sqlBaseQuery.append(" AND customer_id = ?");
            params.add(customerId);
        }
        if (startDate != null) {
            sqlBaseQuery.append(" AND date_of_reading >= ?");
            params.add(Date.valueOf(startDate));
        }
        if (endDate != null) {
            sqlBaseQuery.append(" AND date_of_reading <= ?");
            params.add(Date.valueOf(endDate));
        }
        if (kindOfMeter != null && !kindOfMeter.isEmpty()) {
            sqlBaseQuery.append(" AND kind_of_meter = ?");
            params.add(kindOfMeter);
        }

        try (PreparedStatement pst = connection.prepareStatement(sqlBaseQuery.toString())) {
            for (int i = 0; i < params.size(); i++) {
                pst.setObject(i + 1, params.get(i));
            }
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                String customerIdStr = rs.getString("customer_id");
                Customer customer = null;
                if (customerIdStr != null && !customerIdStr.isEmpty()) {
                    UUID customerUuid = UUID.fromString(customerIdStr);
                    customer = customerDao.readCustomer(customerUuid);
                }
                Reading reading = new Reading();
                reading.setId(UUID.fromString(rs.getString("id")));
                reading.setComment(rs.getString("comment"));
                reading.setDateOfReading(rs.getDate("date_of_reading").toLocalDate());
                reading.setMeterCount(rs.getDouble("meter_count"));
                reading.setMeterId(rs.getString("meter_id"));
                reading.setCustomer(customer);
                reading.setSubstitute(rs.getBoolean("substitute"));
                String kindOfMeterStr = rs.getString("kind_of_meter");
                reading.setKindOfMeter(
                        kindOfMeterStr != null && !kindOfMeterStr.isEmpty()
                                ? Reading.KindOfMeter.valueOf(kindOfMeterStr)
                                : null
                );
                readings.add(reading);
            }
        } catch (Exception e) {
            throw new SQLException("Error retrieving filtered readings: " + e.getMessage(), e);
        }
        return readings;
    }

    public Reading updateReading(UUID uuid, Reading reading, CustomerDao customerDao) throws SQLException {
        String sql = """
                    UPDATE reading SET customer_id = ?, date_of_reading = ?, kind_of_meter = ?, 
                    meter_count = ?, meter_id = ?, comment = ?, substitute = ? WHERE id = ?
                """;
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, reading.getCustomer() != null ? reading.getCustomer().getId() : null);
            pst.setObject(2, reading.getDateOfReading());
            pst.setString(3, reading.getKindOfMeter().toString());
            pst.setDouble(4, reading.getMeterCount());
            pst.setString(5, reading.getMeterId());
            pst.setString(6, reading.getComment());
            pst.setBoolean(7, reading.getSubstitute());
            pst.setObject(8, uuid);

            int affectedRows = pst.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Reading not found: " + uuid);
            }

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
