//package swm.test;
//
//import org.junit.jupiter.api.*;
//import org.junit.jupiter.api.Nested;
//import swm.customer.CustomerDao;
//import swm.Reading.ReadingDao;
//import swm.customer.Customer;
//import swm.database.DatabaseConnection;
//
//import java.sql.Connection;
//import java.sql.SQLException;
//import java.time.LocalDate;
//import java.util.UUID;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
//public class CustomerDaoTest {
//    private DatabaseConnection connection;
//    private CustomerDao customerDao;
//    private ReadingDao readingDao;
//
//    /*@BeforeAll
//    static void customerTestsStart(){
//        System.out.println("CustomerDao testing starts...");
//    }*/
//
//    @AfterAll
//    static void customerTestsFinish(){
//        System.out.println("CustomerDao testing finished!");
//    }
//
//    @AfterEach
//    void testFinished(){
//        System.out.println("Test Completed");
//    }
//
//    @BeforeEach
//    void setUp() throws Exception {
//        //TODO: use createAllTables from DatabaseConnection?
//        //DatabaseConnection databaseConnection = new DatabaseConnection();
//        //databaseConnection.createAllTables();
//        connection = java.sql.DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
//        try (var statement = connection.createStatement()) {
//            statement.execute("CREATE TABLE IF NOT EXISTS customer (" +
//                    "id UUID PRIMARY KEY," +
//                    "first_name VARCHAR(100)," +
//                    "last_name VARCHAR(100)," +
//                    "gender VARCHAR(1)," +
//                    "birth_date DATE)");
//
//            statement.execute("""
//            CREATE TABLE IF NOT EXISTS reading (
//                id UUID PRIMARY KEY,
//                customer_id UUID,
//                date_of_reading DATE,
//                kind_of_meter VARCHAR(50),
//                meter_count DOUBLE,
//                meter_id VARCHAR(50),
//                comment VARCHAR(255),
//                substitute BOOLEAN,
//                FOREIGN KEY (customer_id) REFERENCES customer(id) ON DELETE SET NULL
//            )
//        """);
//        }
//        customerDao = new CustomerDao(connection);
//        readingDao = new ReadingDao(connection);
//    }
//
//    @AfterEach
//    void tearDown() throws Exception {
//        try (var statement = connection.createStatement()) {
//            statement.execute("DROP TABLE IF EXISTS reading");
//            statement.execute("DROP TABLE IF EXISTS customer");
//        }
//        if (connection != null && !connection.isClosed()) {
//            connection.close();
//        }
//    }
//
//    @Nested
//    @DisplayName("Tests for createCustomer")
//    class CreateCustomerTests {
//
//        @Test
//        @DisplayName("createCustomer – Successful")
//        void createCustomerTest_success() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customerDao.createCustomer(customer);
//
//            Customer getCustomer = customerDao.readCustomer(uuid);
//
//            assertNotNull(getCustomer,"Customer should nod be null");
//            assertEquals(uuid, getCustomer.getId(), "Object id and DB id should match");
//            assertEquals("Falk", getCustomer.getFirstName(), "Object firstName and DB firstName should match");
//            assertEquals("Penzkirschner", getCustomer.getLastName(), "Object lastName and DB lastName should match");
//            assertEquals(Customer.Gender.M, getCustomer.getGender(), "Object gender and DB gender should match");
//            assertEquals(LocalDate.of(2003, 5, 1), getCustomer.getBirthDate(), "Object date and DB date should match");
//
//        }
//
//        @Test
//        @DisplayName("createCustomer – SQL-Exception")
//        void createCustomerTest_sqlException() {
//            assertThrows(SQLException.class, () -> {
//                try (var stmt = connection.createStatement()) {
//                    stmt.execute("DROP TABLE customer");
//                }
//
//                UUID uuid = UUID.randomUUID();
//                Customer customer = new Customer();
//                customer.setId(uuid);
//                customer.setFirstName("Falk");
//                customer.setLastName("Penzkirschner");
//                customer.setGender(Customer.Gender.M);
//                customer.setBirthDate(LocalDate.of(2003, 5, 1));
//
//                customerDao.createCustomer(customer);
//            }, "Should throw SQL-Exception");
//        }
//    }
//
//    @Nested
//    @DisplayName("Tests for readCustomer")
//    class ReadCustomerTests {
//        @Test
//        @DisplayName("readCustomer – Customer exists")
//        void readCustomerTest_found() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customerDao.createCustomer(customer);
//
//            Customer getCustomer = customerDao.readCustomer(uuid);
//
//            assertEquals(uuid, getCustomer.getId(),"Object id and DB id should match");
//            assertEquals("Falk", getCustomer.getFirstName(),"Object firstName and DB firstName should match");
//            assertEquals("Penzkirschner", getCustomer.getLastName(),"Object lastName and DB lastName should match");
//            assertEquals(Customer.Gender.M, getCustomer.getGender(),"Object gender and DB gender should match");
//            assertEquals(LocalDate.of(2003, 5, 1), getCustomer.getBirthDate(),"Object date and DB date should match");
//        }
//
//        @Test
//        @DisplayName("readCustomer – Customer not existing")
//        void readCustomerTest_notFound() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            UUID uuid2 = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customerDao.createCustomer(customer);
//
//            Customer getCustomer = customerDao.readCustomer(uuid2);
//
//            assertNull(getCustomer,"Customer should be null");
//        }
//
//        @Test
//        @DisplayName("readCustomer – SQL-Exception")
//        void readCustomerTest_sqlException() {
//            assertThrows(SQLException.class, () -> {
//                try (var statement = connection.createStatement()) {
//                    statement.execute("DROP TABLE customer");
//                }
//
//                customerDao.readCustomer(UUID.randomUUID());
//            }, "Should throw SQL-Exception");
//        }
//    }
//
//    @Nested
//    @DisplayName("Tests for readAllCustomers")
//    class ReadAllCustomersTests {
//        @Test
//        @DisplayName("readAllCustomers –  Customer exists")
//        void readAllCustomersTest_found() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customerDao.createCustomer(customer);
//
//            var customerList = customerDao.readAllCustomers();
//
//            assertEquals(1, customerList.size(),"CustomerList Size should be 1");
//
//            Customer firstCustomer = customerList.getFirst();
//            assertEquals(uuid, firstCustomer.getId(),"Object id and DB id should match");
//            assertEquals("Falk", firstCustomer.getFirstName(),"Object firstName and DB firstName should match");
//            assertEquals("Penzkirschner", firstCustomer.getLastName(),"Object lastName and DB lastName should match");
//            assertEquals(Customer.Gender.M, firstCustomer.getGender(),"Object gender and DB gender should match");
//            assertEquals(LocalDate.of(2003, 5, 1), firstCustomer.getBirthDate(),"Object date and DB date should match");
//
//        }
//
//        @Test
//        @DisplayName("readAllCustomers – Customers not existing")
//        void readAllCustomersTest_emptyList() throws SQLException {
//            var customerList = customerDao.readAllCustomers();
//
//            assertTrue(customerList.isEmpty(),"CustomerList should be empty");
//        }
//
//        @Test
//        @DisplayName("readAllCustomers – SQL-Exception")
//        void readAllCustomersTest_sqlException() {
//            assertThrows(SQLException.class, () -> {
//                try (var statement = connection.createStatement()) {
//                    statement.execute("DROP TABLE customer");
//                }
//
//                customerDao.readAllCustomers();
//            }, "Should throw SQL-Exception");
//        }
//    }
//
//    @Nested
//    @DisplayName("Tests for updateCustomer")
//    class UpdateCustomerTests {
//        @Test
//        @DisplayName("updateCustomer – Successful")
//        void updateCustomerTest_success() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customerDao.createCustomer(customer);
//
//            customer.setFirstName("Cemalettin");
//
//            customerDao.updateCustomer(customer);
//
//            Customer getCustomer = customerDao.readCustomer(uuid);
//
//            //assertNotNull(getCustomer);
//            assertEquals(uuid, getCustomer.getId(),"Object id and DB id should match");
//            assertEquals("Cemalettin", getCustomer.getFirstName(),"FirstName should be changed to Cemalettin");
//            assertEquals("Penzkirschner", getCustomer.getLastName(),"Object lastName and DB lastName should match");
//            assertEquals(Customer.Gender.M, getCustomer.getGender(),"Object gender and DB gender should match");
//            assertEquals(LocalDate.of(2003, 5, 1), getCustomer.getBirthDate(),"Object date and DB date should match");
//        }
//
//        @Test
//        @DisplayName("updateCustomer – Customer not existing")
//        void updateCustomerTest_notFound() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customer.setFirstName("Cemalettin");
//
//            customerDao.updateCustomer(customer);
//
//            Customer getCustomer = customerDao.readCustomer(uuid);
//
//            assertNull(getCustomer,"Customer should be null");
//        }
//
//        @Test
//        @DisplayName("updateCustomer – SQL-Exception")
//        void updateCustomerTest_sqlException() {
//            assertThrows(SQLException.class, () -> {
//                try (var statement = connection.createStatement()) {
//                    statement.execute("DROP TABLE customer");
//                }
//
//                UUID uuid = UUID.randomUUID();
//                Customer customer = new Customer();
//                customer.setId(uuid);
//                customer.setFirstName("Falk");
//                customer.setLastName("Penzkirschner");
//                customer.setGender(Customer.Gender.M);
//                customer.setBirthDate(LocalDate.of(2003,5,1));
//
//                customerDao.updateCustomer(customer);
//
//            }, "Should throw SQL-Exception");
//
//        }
//    }
//
//
//    @Nested
//    @DisplayName("Tests for deleteCustomer")
//    class DeleteCustomerTests {
//        @Test
//        @DisplayName("deleteCustomer – Successful")
//        void deleteCustomerTest_success() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//
//            customerDao.createCustomer(customer);
//
//            customerDao.deleteCustomer(uuid);
//
//            var customerList = customerDao.readAllCustomers();
//
//            assertEquals(0, customerList.size(),"CustomerList Size should be 0");
//
//
//        }
//
//        @Test
//        @DisplayName("deleteCustomer – Customer not existing")
//        void deleteCustomerTest_notFound() throws SQLException {
//            UUID uuid = UUID.randomUUID();
//            Customer customer = new Customer();
//            customer.setId(uuid);
//            customer.setFirstName("Falk");
//            customer.setLastName("Penzkirschner");
//            customer.setGender(Customer.Gender.M);
//            customer.setBirthDate(LocalDate.of(2003,5,1));
//            customerDao.createCustomer(customer);
//
//            UUID uuid2 = UUID.randomUUID();
//            customerDao.deleteCustomer(uuid2);
//
//            var customerList = customerDao.readAllCustomers();
//            assertEquals(1, customerList.size(),"CustomerList Size should be 1");
//            assertEquals(uuid, customerList.getFirst().getId(),"Existing IDs should be equal");
//        }
//
//        @Test
//        @DisplayName("deleteCustomer – SQL-Exception")
//        void deleteCustomerTest_sqlException() {
//            assertThrows(SQLException.class, () -> {
//                try (var statement = connection.createStatement()) {
//                    statement.execute("DROP TABLE customer");
//                }
//
//                customerDao.deleteCustomer(UUID.randomUUID());
//            }, "Should throw SQL-Exception");
//        }
//    }
//}
