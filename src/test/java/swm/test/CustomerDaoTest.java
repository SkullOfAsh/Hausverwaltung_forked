package swm.test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Nested;
import swm.CustomerDao;
import swm.model.Customer;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.UUID;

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

    @Nested
    @DisplayName("Tests for createCustomer")
    class CreateCustomerTests {

        @Test
        @DisplayName("createCustomer – Successful")
        void createCustomerTest_success() {

        }

        @Test
        @DisplayName("createCustomer – SQL-Exception")
        void createCustomerTest_sqlException() {

        }
    }

    @Nested
    @DisplayName("Tests for readCustomer")
    class ReadCustomerTests {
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
    }

    @Nested
    @DisplayName("Tests for readAllCustomers")
    class ReadAllCustomersTests {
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
    }

    @Nested
    @DisplayName("Tests for updateCustomer")
    class UpdateCustomerTests {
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
    }


    @Nested
    @DisplayName("Tests for deleteCustomer")
    class DeleteCustomerTests {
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
}
