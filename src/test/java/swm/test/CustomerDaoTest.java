package swm.test;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.Nested;
import swm.CustomerDao;
import swm.ReadingDao;
import swm.model.Customer;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CustomerDaoTest {
    private Connection connection;
    private CustomerDao customerDao;
    private ReadingDao readingDao;

    /*@BeforeAll
    static void customerTestsStart(){
        System.out.println("CustomerDao testing starts...");
    }*/

    @AfterAll
    static void customerTestsFinish(){
        System.out.println("CustomerDao testing finished!");
    }

    @AfterEach
    void testFinished(){
        System.out.println("Test Completed");
    }

    @BeforeEach
    void setUp() throws Exception {
        connection = java.sql.DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
        try (var stmt = connection.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS customer (" +
                    "id UUID PRIMARY KEY," +
                    "first_name VARCHAR(100)," +
                    "last_name VARCHAR(100)," +
                    "gender VARCHAR(1)," +
                    "birth_date DATE)");

            stmt.execute("""
            CREATE TABLE IF NOT EXISTS reading (
                id UUID PRIMARY KEY,
                customer_id UUID,
                date_of_reading DATE,
                kind_of_meter VARCHAR(50),
                meter_count DOUBLE,
                meter_id VARCHAR(50),
                comment VARCHAR(255),
                substitute BOOLEAN,
                FOREIGN KEY (customer_id) REFERENCES customer(id) ON DELETE SET NULL
            )
        """);
        }
        customerDao = new CustomerDao(connection);
        readingDao = new ReadingDao(connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        try (var stmt = connection.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS reading");
            stmt.execute("DROP TABLE IF EXISTS customer");
        }
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    @Nested
    @DisplayName("Tests for createCustomer")
    class CreateCustomerTests {

        @Test
        @DisplayName("createCustomer – Successful")
        void createCustomerTest_success() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customerDao.createCustomer(customer);

            Customer getCustomer = customerDao.readCustomer(uuid);

            //assertNotNull(getCustomer);
            assertEquals(uuid, getCustomer.getId());
            assertEquals("Falk", getCustomer.getFirstName());
            assertEquals("Penzkirschner", getCustomer.getLastName());
            assertEquals(Customer.Gender.M, getCustomer.getGender());
            assertEquals(LocalDate.of(2003, 5, 1), getCustomer.getBirthDate());

        }

        @Test
        @DisplayName("createCustomer – SQL-Exception")
        void createCustomerTest_sqlException() {
            Customer customer = new Customer();
            customer.setId(UUID.randomUUID());
            customer.setFirstName(null); // NOT NULL-Feld
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003, 5, 1));

            assertThrows(SQLException.class, () -> customerDao.createCustomer(customer));
        }
    }

    @Nested
    @DisplayName("Tests for readCustomer")
    class ReadCustomerTests {
        @Test
        @DisplayName("readCustomer – Customer exists")
        void readCustomerTest_found() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customerDao.createCustomer(customer);

            Customer getCustomer = customerDao.readCustomer(uuid);

            assertEquals(uuid, getCustomer.getId());
            assertEquals("Falk", getCustomer.getFirstName());
            assertEquals("Penzkirschner", getCustomer.getLastName());
            assertEquals(Customer.Gender.M, getCustomer.getGender());
            assertEquals(LocalDate.of(2003, 5, 1), getCustomer.getBirthDate());
        }

        @Test
        @DisplayName("readCustomer – Customer not existing")
        void readCustomerTest_notFound() throws SQLException {
            UUID uuid = UUID.randomUUID();
            UUID uuid2 = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customerDao.createCustomer(customer);

            Customer getCustomer = customerDao.readCustomer(uuid2);

            assertNull(getCustomer);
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
        void readAllCustomersTest_found() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customerDao.createCustomer(customer);

            var customerList = customerDao.readAllCustomers();

            assertEquals(1, customerList.size());

            Customer firstCustomer = customerList.getFirst();
            assertEquals(uuid, firstCustomer.getId());
            assertEquals("Falk", firstCustomer.getFirstName());
            assertEquals("Penzkirschner", firstCustomer.getLastName());
            assertEquals(Customer.Gender.M, firstCustomer.getGender());
            assertEquals(LocalDate.of(2003, 5, 1), firstCustomer.getBirthDate());
        }

        @Test
        @DisplayName("readAllCustomers – Customers not existing")
        void readAllCustomersTest_emptyList() throws SQLException {
            var customerList = customerDao.readAllCustomers();

            assertTrue(customerList.isEmpty());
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
        void updateCustomerTest_success() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customerDao.createCustomer(customer);

            customer.setFirstName("Cemalettin");

            customerDao.updateCustomer(customer);

            Customer getCustomer = customerDao.readCustomer(uuid);

            //assertNotNull(getCustomer);
            assertEquals(uuid, getCustomer.getId());
            assertEquals("Cemalettin", getCustomer.getFirstName());
            assertEquals("Penzkirschner", getCustomer.getLastName());
            assertEquals(Customer.Gender.M, getCustomer.getGender());
            assertEquals(LocalDate.of(2003, 5, 1), getCustomer.getBirthDate());
        }

        @Test
        @DisplayName("updateCustomer – Customer not existing")
        void updateCustomerTest_notFound() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customer.setFirstName("Cemalettin");

            customerDao.updateCustomer(customer);

            Customer getCustomer = customerDao.readCustomer(uuid);

            assertNull(getCustomer);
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
        void deleteCustomerTest_success() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));

            customerDao.createCustomer(customer);

            customerDao.deleteCustomer(uuid);

            var customerList = customerDao.readAllCustomers();

            assertEquals(0, customerList.size());


        }

        @Test
        @DisplayName("deleteCustomer – Customer not existing")
        void deleteCustomerTest_notFound() throws SQLException {
            UUID uuid = UUID.randomUUID();
            Customer customer = new Customer();
            customer.setId(uuid);
            customer.setFirstName("Falk");
            customer.setLastName("Penzkirschner");
            customer.setGender(Customer.Gender.M);
            customer.setBirthDate(LocalDate.of(2003,5,1));
            customerDao.createCustomer(customer);

            UUID uuid2 = UUID.randomUUID();
            customerDao.deleteCustomer(uuid2);

            var customerList = customerDao.readAllCustomers();
            assertEquals(1, customerList.size());
            assertEquals(uuid, customerList.getFirst().getId());
        }

        @Test
        @DisplayName("deleteCustomer – SQL-Exception")
        void deleteCustomerTest_sqlException() {

        }
    }
}
