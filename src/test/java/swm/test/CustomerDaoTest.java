package swm.test;

import org.junit.jupiter.api.*;
import swm.CustomerDao;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;


public class CustomerDaoTest {
    private Connection connection;
    private CustomerDao customerDao;

    @BeforeAll
    static void customerTestsStart(){
        System.out.println("CustomerDao testing starts...");
    }

    @AfterAll
    static void customerTestsFinish(){
        System.out.println("CustomerDao testing finished!");
    }

    @AfterEach
    void testFinished(){
        System.out.println("Test Completed");
    }

    @Test
    @DisplayName("createCustomer – Successful")
    void testCreateCustomer_success() {

    }

    @Test
    @DisplayName("createCustomer – SQL-Exception")
    void testCreateCustomer_sqlException() {

    }

    @Test
    @DisplayName("readCustomer – Customer exists")
    void readCustomerTest_found() {

    }

    @Test
    @DisplayName("readCustomer – Customer not existing")
    void readCustomerTest_notFound() {

    }

    @Test
    @DisplayName("readCustomer – SQL-Exception")
    void readCustomerTest_sqlException() {

    }

    @Test
    @DisplayName("readAllCustomers –  Customer exists")
    void readAllCustomersTest_found() {

    }

    @Test
    @DisplayName("readAllCustomers – Customers not existing")
    void readAllCustomersTest_emptyList() {

    }

    @Test
    @DisplayName("readAllCustomers – SQL-Exception")
    void readAllCustomersTest_sqlException() {

    }

    @Test
    @DisplayName("updateCustomer – Successful")
    void updateCustomerTest_success() {

    }

    @Test
    @DisplayName("updateCustomer – Customer not existing")
    void updateCustomerTest_notFound() {

    }

    @Test
    @DisplayName("updateCustomer – SQL-Exception")
    void updateCustomerTest_sqlException() {

    }

    @Test
    @DisplayName("deleteCustomer – Successful")
    void deleteCustomerTest_success() {

    }

    @Test
    @DisplayName("deleteCustomer – Customer not existing")
    void deleteCustomerTest_notFound() {

    }

    @Test
    @DisplayName("deleteCustomer – SQL-Exception")
    void deleteCustomerTest_sqlException() {

    }
}
