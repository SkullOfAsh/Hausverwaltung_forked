package swm.customer;

import swm.database.DatabaseConnection;

import java.sql.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomerDao {

    private final Connection connection;

    /**
     * Initializes the DAO with a valid database connection.
     *
     * @param connection Active SQL connection
     */
    public CustomerDao(Connection connection) {
        this.connection = connection;
    }

    /**
     * Creates a new customer entry in the database.
     *
     * @param customer Customer object to create
     * @throws SQLException if creation fails
     */
    public void createCustomer(Customer customer) throws SQLException {
        String sql = "INSERT INTO customer (id, first_name, last_name, gender, birth_date) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, customer.getId().toString());
            pst.setString(2, customer.getFirstName());
            pst.setString(3, customer.getLastName());
            pst.setString(4, customer.getGender().name());
            if (customer.getBirthDate() != null) {
                pst.setDate(5, Date.valueOf(customer.getBirthDate()));
            } else {
                pst.setNull(5, Types.DATE);
            }
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }

    /**
     * Reads a customer entry by its UUID.
     *
     * @param id UUID of the customer
     * @return Customer object or null if not found
     * @throws SQLException if database error occurs
     */
    public Customer readCustomer(UUID id) throws SQLException {
        String sql = "SELECT * FROM customer WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, id.toString());
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                Customer customer = new Customer();
                customer.setId(UUID.fromString(rs.getString("id")));
                customer.setFirstName(rs.getString("first_name"));
                customer.setLastName(rs.getString("last_name"));
                customer.setGender(Customer.Gender.valueOf(rs.getString("gender")));
                Date birthDate = rs.getDate("birth_date");
                if (birthDate != null) {
                    customer.setBirthDate(birthDate.toLocalDate());
                } else {
                    customer.setBirthDate(null);
                }
                return customer;
            }
        } catch (Exception e) {
            throw new SQLException(e);
        }
        return null;
    }

    /**
     * Reads all customer entries from the database.
     *
     * @return List of Customer objects
     * @throws SQLException if database error occurs
     */
    public List<Customer> readAllCustomers() throws SQLException {
        List<Customer> customers = new ArrayList<>();
        String sql = "SELECT * FROM customer";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                Customer customer = new Customer();
                customer.setId(UUID.fromString(rs.getString("id")));
                customer.setFirstName(rs.getString("first_name"));
                customer.setLastName(rs.getString("last_name"));
                customer.setGender(Customer.Gender.valueOf(rs.getString("gender")));
                Date birthDate = rs.getDate("birth_date");
                if (birthDate != null) {
                    customer.setBirthDate(birthDate.toLocalDate());
                } else {
                    customer.setBirthDate(null);
                }

                customers.add(customer);
            }
        } catch (Exception e) {
            throw new SQLException(e);
        }
        return customers;
    }

    /**
     * Updates an existing customer entry.
     *
     * @param customer Updated Customer object
     * @throws SQLException if update fails
     */
    public void updateCustomer(Customer customer) throws SQLException {
        String sql = "UPDATE customer SET first_name = ?, last_name = ?, gender = ?, birth_date = ? WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, customer.getFirstName());
            pst.setString(2, customer.getLastName());
            pst.setString(3, customer.getGender().name());
            if (customer.getBirthDate() != null) {
                pst.setDate(4, Date.valueOf(customer.getBirthDate()));
            } else {
                pst.setNull(4, Types.DATE);
            }

            pst.setString(5, customer.getId().toString());
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }

    /**
     * Deletes a customer entry by its UUID.
     *
     * @param customerId UUID of the customer to delete
     * @throws SQLException if deletion fails
     */
    public void deleteCustomer(UUID customerId) throws SQLException {
        String sql = "UPDATE reading SET customer_id = NULL where customer_id = ?";

        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, customerId.toString());
            pst.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        String sqlDelete = "DELETE FROM customer WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sqlDelete)) {
            pst.setString(1, customerId.toString());
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }
}
