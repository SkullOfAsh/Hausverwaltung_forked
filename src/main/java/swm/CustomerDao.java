package swm;

import swm.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomerDao {

    private Connection connection;

    public CustomerDao(Connection connection) {
        this.connection = connection;
    }

    public void createCustomer(Customer customer) throws SQLException {
        String sql = "INSERT INTO customer (id, first_name, last_name, gender, birth_date) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, customer.getId());
            pst.setString(2, customer.getFirstName());
            pst.setString(3, customer.getLastName());
            pst.setString(4, customer.getGender().name());
            pst.setDate(5, Date.valueOf(customer.getBirthDate()));
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }

    public Customer readCustomer(UUID id) throws SQLException {
        String sql = "SELECT * FROM customer WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, id);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                Customer customer = new Customer();
                customer.setId(UUID.fromString(rs.getString("id")));
                customer.setFirstName(rs.getString("first_name"));
                customer.setLastName(rs.getString("last_name"));
                customer.setGender(Customer.Gender.valueOf(rs.getString("gender")));
                customer.setBirthDate(rs.getDate("birth_date").toLocalDate());
                return customer;
            }
        } catch (Exception e) {
            throw new SQLException(e);
        }
        return null;
    }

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
                customer.setBirthDate(rs.getDate("birth_date").toLocalDate());
                customers.add(customer);
            }
        } catch (Exception e) {
            throw new SQLException(e);
        }
        return customers;
    }

    public void updateCustomer(Customer customer) throws SQLException {
        String sql = "UPDATE customer SET first_name = ?, last_name = ?, gender = ?, birth_date = ? WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setString(1, customer.getFirstName());
            pst.setString(2, customer.getLastName());
            pst.setString(3, customer.getGender().name());
            pst.setDate(4, Date.valueOf(customer.getBirthDate()));
            pst.setObject(5, customer.getId());
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }

    public void deleteCustomer(UUID customerId) throws SQLException {
        String sql = "UPDATE reading SET customer_id = NULL where customer_id = ?";

        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            pst.setObject(1, customerId);
            pst.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        String sqlDelete = "DELETE FROM customer WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(sqlDelete)) {
            pst.setObject(1, customerId);
            pst.executeUpdate();
        } catch (Exception e) {
            throw new SQLException(e);
        }
    }
}
