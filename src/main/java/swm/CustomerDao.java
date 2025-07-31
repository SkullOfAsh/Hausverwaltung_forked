package swm;

import swm.model.Customer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomerDao {
    private Connection con;


    public CustomerDao(IDatabaseConnection dbConnection){
        this.con = dbConnection.getConnection();
    }

    public void createCustomer(Customer customer){
        String sqlCreate = "INSERT INTO customer (id, first_name, last_name, gender, birth_date) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pst = con.prepareStatement(sqlCreate)){
            pst.setObject(1, customer.getId());
            pst.setString(2, customer.getFirstName());
            pst.setString(3, customer.getLastName());
            pst.setString(4, customer.getGender().name());
            pst.setDate(5, Date.valueOf(customer.getBirthDate()));
            pst.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Customer readCustomerWithId(UUID id){
        String sqlRead = "SELECT * FROM customer WHERE id = ?";
        try(PreparedStatement pst = con.prepareStatement(sqlRead)){
            pst.setObject(1, id);
            ResultSet rs = pst.executeQuery();
            if(rs.next()){
                Customer customer = new Customer();
                customer.setId(UUID.fromString(rs.getString("id")));
                customer.setFirstName(rs.getString("first_name"));
                customer.setLastName(rs.getString("last_name"));
                customer.setGender(Customer.Gender.valueOf(rs.getString("gender")));
                customer.setBirthDate(rs.getDate("birth_date").toLocalDate());
                return customer;
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return null;
    }

    public List<Customer> showAllCustomers(){
        String sqlRead = "SELECT * FROM customer";
        List<Customer> customers = new ArrayList<>();
        try(PreparedStatement pst = con.prepareStatement(sqlRead)) {
            ResultSet rs = pst.executeQuery();
            while (rs.next()){
                Customer customer = new Customer();
                customer.setId(UUID.fromString(rs.getString("id")));
                customer.setFirstName(rs.getString("first_name"));
                customer.setLastName(rs.getString("last_name"));
                customer.setGender(Customer.Gender.valueOf(rs.getString("gender")));
                customer.setBirthDate(rs.getDate("birth_date").toLocalDate());
                customers.add(customer);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return customers;
    }

    public void updateCustomer(Customer customer){
        String sqlUpdate = "UPDATE customer SET first_name = ?, last_name = ?, gender = ?, birth_date = ? WHERE id = ?";
        try (PreparedStatement pst = con.prepareStatement(sqlUpdate)){
            pst.setString(1, customer.getFirstName());
            pst.setString(2, customer.getLastName());
            pst.setString(3, customer.getGender().name());
            pst.setDate(4, Date.valueOf(customer.getBirthDate()));
            pst.setObject(5, customer.getId());
            pst.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void deleteCustomer(UUID customerId){
        String sqlSetNull = "UPDATE reading SET customer_id = NULL where customer_id = ?";

        try(PreparedStatement pst = con.prepareStatement(sqlSetNull)){
            pst.setObject(1, customerId);
            pst.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        String sqlDelete = "DELETE FROM customer WHERE id = ?";
        try(PreparedStatement pst = con.prepareStatement(sqlDelete)) {
            pst.setObject(1, customerId);
            pst.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


}
