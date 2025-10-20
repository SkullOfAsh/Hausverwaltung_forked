package swm.customer;

import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import org.everit.json.schema.ValidationException;
import org.json.*;
import swm.reading.Reading;
import swm.reading.ReadingDao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

import io.javalin.http.Context;

import org.json.JSONObject;
import swm.common.SchemaValidator;
import swm.database.IDatabaseConnection;


public class CustomerController {

    private final CustomerDao customerDao;
    private final ReadingDao readingDao;

    /**
     * Initializes the controller with DAOs using a database connection.
     *
     * @param dbConnection Database connection provider
     * @throws SQLException if the connection is invalid
     */
    public CustomerController(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
        this.readingDao = new ReadingDao(connection);
    }

    /**
     * Registers all REST endpoints for customer operations.
     *
     * @param app Javalin application instance
     * Endpoint-URL -> identifies the resource (customers)
     * HTTP-Method -> Defines the kind of action on the resource
     * this::___->Controller-Handler
     */
    public void registerRoutes(Javalin app) {
        app.post("/customers", this::createCustomer);
        app.put("/customers", this::updateCustomer);
        app.get("/customers", this::readAllCustomers);
        app.get("/customers/{uuid}", this::readCustomer);
        app.delete("/customers/{uuid}", this::deleteCustomer);
    }

    /**
     * Parses the UUID from the path parameter.
     *
     * @param ctx Javalin context --> used to access the HTTP request and response
     * @return UUID from the path
     * @throws BadRequestResponse if the format is invalid
     */
    private UUID parseUuid(Context ctx) {
        String raw = ctx.pathParam("uuid");
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw new BadRequestResponse("Invalid UUID format");
        }
    }

    /**
     * Validates a JSON object against a specified schema.
     *
     * @param obj        JSON object to validate
     * @param schemaName Name of the schema file
     * @param ctx        Javalin context for error handling
     * @throws ValidationException if validation fails
     */
    private void validateJsonSchema(Object obj, String schemaName, Context ctx) {
        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject(obj), schemaName, ctx);
    }

    /**
     * Handles the case when a customer is not found.
     *
     * @param ctx      Javalin context
     * @param customer Customer object to check
     * @return true if customer is null and response is set, false otherwise
     */
    private boolean handleCustomerNotFound(Context ctx, Customer customer) {
        if (customer == null) {
            ctx.status(404).result("Customer not found");
            return true;
        }
        return false;
    }

    /**
     * Handles POST /customers: Creates a new customer.
     *
     * @param ctx Javalin context
     */
    private void createCustomer(Context ctx) {
        try {
            // Reads the JSON request body and converts it into a JSONObject
            //body includes the object information (firstname, lastname,...) -> HTTP-Request-Body
            JSONObject jsonObject = new JSONObject(ctx.body());

            // Validates the JSON object against a JSON schema (schemaCustomer) to ensure it is properly structured
            // Throws a ValidationException if the validation fails
            validateJsonSchema(jsonObject, "customer.json", ctx);

            if (!jsonObject.has("customer") || jsonObject.isNull("customer")) {
                ctx.status(400).result("Invalid customer object");
                return;
            }

            // Extracts the actual customer object from the JSON under the key "customer"
            JSONObject jsonCustomer = jsonObject.getJSONObject("customer");

            if (!jsonCustomer.has("gender") || jsonCustomer.isNull("gender")
                    || jsonCustomer.getString("gender").isBlank()) {
                ctx.status(400).result("Invalid customer object -> gender is null");
                return;
            }

            Customer customer = new Customer();
            if (jsonCustomer.has("id") && !jsonCustomer.isNull("id")) {
                customer.setId(UUID.fromString(jsonCustomer.getString("id")));
            } else {
                customer.setId(UUID.randomUUID());
            }
            customer.setFirstName(jsonCustomer.getString("firstName"));
            customer.setLastName(jsonCustomer.getString("lastName"));
            if (jsonCustomer.getString("firstName").isBlank() || jsonCustomer.getString("lastName").isBlank()) {
                ctx.status(400).result("First Name and Last Name cannot be empty");
                return;
            }
            try {
                customer.setGender(Customer.Gender.valueOf(jsonCustomer.getString("gender")));
            } catch (IllegalArgumentException e) {
                ctx.status(400).result("Invalid customer object -> invalid gender");
                return;
            }

            if (jsonCustomer.has("birthDate") && !jsonCustomer.isNull("birthDate")) {
                customer.setBirthDate(LocalDate.parse(jsonCustomer.getString("birthDate")));
            }

            //saves customer in db
            customerDao.createCustomer(customer);

            //sends it back to the client
            //Controller(Backend-Server)->Framework(ctx)->Client(Frontend)
            ctx.status(201).json(customer);

        } catch (ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e) {
            ctx.status(400).result("Error while trying to create customer. Exception: " + e.getMessage());
        }
    }

    /**
     * Handles PUT /customers: Updates an existing customer.
     *
     * @param ctx Javalin context
     */
    private void updateCustomer(Context ctx) {
        try {
            // Reads the JSON request body and converts it into a JSONObject
            //body includes the object information (firstname, lastname,...) -> HTTP-Request-Body
            JSONObject jsonObject = new JSONObject(ctx.body());

            // Validates the JSON object against a JSON schema (schemaCustomer) to ensure it is properly structured
            // Throws a ValidationException if the validation fails
            validateJsonSchema(jsonObject, "customer.json", ctx);

            // Extracts the actual customer object from the JSON under the key "customer"
            JSONObject customerJson = jsonObject.getJSONObject("customer");

            if (!customerJson.has("id") || customerJson.isNull("id") || customerJson.getString("id").isBlank()) {
                ctx.status(400).result("Id is missing");
                return;
            }

            if (!customerJson.has("firstName") || customerJson.getString("firstName").isBlank()) {
                ctx.status(400).result("Invalid customer object -> firstName is required");
                return;
            }

            if (!customerJson.has("lastName") || customerJson.getString("lastName").isBlank()) {
                ctx.status(400).result("Invalid customer object -> lastName is required");
                return;
            }

            if (!customerJson.has("gender") || customerJson.getString("gender").isBlank()) {
                ctx.status(400).result("Invalid customer object -> gender is required");
                return;
            }

            UUID id = UUID.fromString(customerJson.getString("id"));

            Customer customerExist = customerDao.readCustomer(id);
            if (handleCustomerNotFound(ctx, customerExist)) return;

            Customer updatedCustomer = new Customer();
            updatedCustomer.setId(id);
            updatedCustomer.setFirstName(customerJson.getString("firstName"));
            updatedCustomer.setLastName(customerJson.getString("lastName"));
            try {
                updatedCustomer.setGender(Customer.Gender.valueOf(customerJson.getString("gender")));
            } catch (IllegalArgumentException e) {
                ctx.status(400).result("Invalid customer object -> invalid gender");
                return;
            }
            if (customerJson.has("birthDate") && !customerJson.isNull("birthDate") && !customerJson.getString("birthDate").isBlank()) {
                updatedCustomer.setBirthDate(LocalDate.parse(customerJson.getString("birthDate")));
            }

            customerDao.updateCustomer(updatedCustomer);

            //Controller(Backend-Server)->Framework(ctx)->Client(Frontend)
            ctx.status(200).result("Customer was updated");

        } catch (ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e) {
            ctx.status(400).result("Error while trying to update customer. Exception: " + e.getMessage());
        }
    }

    /**
     * Handles GET /customers: Retrieves all customers.
     *
     * @param ctx Javalin context
     */
    private void readAllCustomers(Context ctx) {
        try {
            //get all Customers from DB
            List<Customer> customerList = customerDao.readAllCustomers();
            JSONArray jsonArray = new JSONArray();

            for (Customer customer : customerList) {
                JSONObject customerJson = new JSONObject();
                customerJson.put("id", customer.getId().toString());
                customerJson.put("firstName", customer.getFirstName());
                customerJson.put("lastName", customer.getLastName());
                customerJson.put("gender", customer.getGender().name());
                if (customer.getBirthDate() != null) {
                    customerJson.put("birthDate", customer.getBirthDate().toString());
                } else {
                    customerJson.put("birthDate", JSONObject.NULL);
                }

                jsonArray.put(customerJson);
            }

            //needed for right structure -> responseObject has the key customers
            JSONObject responseObject = new JSONObject();
            responseObject.put("customers", jsonArray);

            validateJsonSchema(responseObject, "customers.json", ctx);

            //after setting the status -> sends the data back as an HTTP response
            //Javalin doesn't know how to serialize responseObject -> toMap needed
            // -> converts it to a normal java object
            ctx.status(200).json(responseObject.toMap());


        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Handles GET /customers/{uuid}: Retrieves a specific customer by UUID.
     *
     * @param ctx Javalin context
     * @throws SQLException if a database error occurs
     */
    private void readCustomer(Context ctx) throws SQLException {
        UUID id = parseUuid(ctx); //throws BadRequestResponse -> Javalin delivers 400 if format invalid

        Customer customerExist = customerDao.readCustomer(id);

        //if customer does not exist -> 404 to client
        if (handleCustomerNotFound(ctx, customerExist)){
            return;
        }


        JSONObject customerJson = new JSONObject();
        customerJson.put("id", customerExist.getId().toString());
        customerJson.put("firstName", customerExist.getFirstName());
        customerJson.put("lastName", customerExist.getLastName());
        customerJson.put("gender", customerExist.getGender().name());
        if (customerExist.getBirthDate() != null) {
            customerJson.put("birthDate", customerExist.getBirthDate().toString());
        } else {
            customerJson.put("birthDate", JSONObject.NULL);
        }

        JSONObject jsonObject = new JSONObject();
        //response json with key "customer"
        jsonObject.put("customer", customerJson);

        // Validates the JSON object against a JSON schema (schemaCustomer) to ensure it is properly structured
        // Throws a ValidationException if the validation fails
        validateJsonSchema(jsonObject, "customer.json", ctx);

        //after setting the status -> sends the data back as an HTTP response
        //Javalin doesn't know how to serialize responseObject -> toMap needed
        // -> converts it to a normal java object
        ctx.status(200).json(jsonObject.toMap());
    }

    /**
     * Handles DELETE /customers/{uuid}: Deletes a specific customer by UUID.
     *
     * @param ctx Javalin context
     * @throws SQLException if a database error occurs
     */
    private void deleteCustomer(Context ctx) throws SQLException {
        UUID id = parseUuid(ctx); //throws BadRequestResponse -> Javalin delivers 400 if format invalid

        Customer customerExist = customerDao.readCustomer(id);

        //if customer does not exist -> 404 to client
        if (handleCustomerNotFound(ctx, customerExist)){
            return;
        }

        //evaluate readings and its customer id with the customer that should be deleted
        List<Reading> allReadings = readingDao.readAllReadings(customerDao);
        List<Reading> readingsForCustomer = new ArrayList<>();
        for (Reading reading : allReadings) {
            if (reading.getCustomer() != null && id.equals(reading.getCustomer().getId())) {
                readingsForCustomer.add(reading);
            }
        }

        //check if customer doesn't have any readings -> if yes -> delete the customer immediately
        if (readingsForCustomer.isEmpty()) {
            customerDao.deleteCustomer(id);

            //builds jsonobject with customer data that just were deleted
            //needed because frontend needs to delete it too
            JSONObject customerJson = new JSONObject();
            customerJson.put("uuid", customerExist.getId().toString());
            customerJson.put("firstName", customerExist.getFirstName());
            customerJson.put("lastName", customerExist.getLastName());
            customerJson.put("gender", customerExist.getGender().name());
            if (customerExist.getBirthDate() != null) {
                customerJson.put("birthDate", customerExist.getBirthDate().toString());
            } else {
                customerJson.put("birthDate", JSONObject.NULL);
            }

            JSONArray readingsArray = new JSONArray(); // empty

            JSONObject responseJson = new JSONObject();
            responseJson.put("customer", customerJson);
            responseJson.put("readings", readingsArray);

            validateJsonSchema(responseJson, "customerXReading.json", ctx);

            //after setting the status -> sends the data back as an HTTP response
            //Javalin doesn't know how to serialize responseObject -> toMap needed
            // -> converts it to a normal java object
            ctx.status(200).json(responseJson.toMap());
            //end method because customer has already been deleted
            return;
        }


        //same as deleting a customer, but first sets the customer ID in its readings to null
        for (Reading reading : readingsForCustomer) {
            reading.setCustomer(null);
            readingDao.updateReading(reading.getId(), reading, customerDao);
        }

        customerDao.deleteCustomer(id);

        //builds jsonobject with customer data that just were deleted
        //needed because frontend needs to delete it too
        JSONObject customerJson = new JSONObject();
        customerJson.put("uuid", customerExist.getId().toString());
        customerJson.put("firstName", customerExist.getFirstName());
        customerJson.put("lastName", customerExist.getLastName());
        customerJson.put("gender", customerExist.getGender().name());
        if (customerExist.getBirthDate() != null) {
            customerJson.put("birthDate", customerExist.getBirthDate().toString());
        } else {
            customerJson.put("birthDate", JSONObject.NULL);
        }

        JSONArray readingsArray = new JSONArray();
        //array to tell frontend which readings belonged to customer and need to be changed
        for (Reading reading : readingsForCustomer) {
            JSONObject r = new JSONObject();
            r.put("uuid", reading.getId().toString());
            r.put("customer", JSONObject.NULL);
            r.put("dateOfReading", reading.getDateOfReading().toString());
            r.put("comment", reading.getComment() != null ? reading.getComment() : JSONObject.NULL);
            r.put("meterId", reading.getMeterId());
            r.put("substitute", reading.getSubstitute());
            r.put("metercount", reading.getMeterCount());
            r.put("kindOfMeter", reading.getKindOfMeter().name());
            readingsArray.put(r);
        }

        JSONObject responseJson = new JSONObject();
        //response json with key "customer"
        responseJson.put("customer", customerJson);
        //response json with key "readings"
        responseJson.put("readings", readingsArray);

        validateJsonSchema(responseJson, "customerXReading.json", ctx);

        //after setting the status -> sends the data back as an HTTP response
        //Javalin doesn't know how to serialize responseObject -> toMap needed
        // -> converts it to a normal java object
        ctx.status(200).json(responseJson.toMap());
    }
}

