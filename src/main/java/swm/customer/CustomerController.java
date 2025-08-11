package swm.customer;

import io.javalin.Javalin;
import org.everit.json.schema.ValidationException;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.*;
import swm.Reading.Reading;
import swm.Reading.ReadingDao;

import org.everit.json.schema.Schema;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

import io.javalin.http.Context;

import org.json.JSONObject;
import org.json.JSONTokener;
import swm.database.IDatabaseConnection;


public class CustomerController {
    private final CustomerDao customerDao;
    private final ReadingDao readingDao;
    private final Schema schemaCustomer;
    private final Schema schemaCustomerList;
    private final Schema schemaCustomerXReading;

    public CustomerController(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
        this.readingDao = new ReadingDao(connection);
        this.schemaCustomer = loadSchemaCustomer("schemas/customer.json");
        this.schemaCustomerList = loadSchemaCustomer("schemas/customers.json");
        this.schemaCustomerXReading = loadSchemaCustomer("schemas/customerXReading.json");
    }

    private Schema loadSchemaCustomer(String schemaPath) {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(schemaPath)) {
            if (inputStream == null) {
                throw new RuntimeException("Could not find schema data.");
            }
            JSONObject jsonObject = new JSONObject(new JSONTokener(inputStream));
            return SchemaLoader.load(jsonObject);
        } catch (Exception e) {
            throw new RuntimeException("Error loading JSON Schema: " + e.getMessage());
        }
    }

    public void registerRoutes(Javalin app) {
        app.post("/customers", this::createCustomer);
        app.put("/customers", this::updateCustomer);
        app.get("/customers", this::readAllCustomers);
        app.get("/customers/{uuid}", this::readCustomer);
        app.delete("/customers/{uuid}", this::deleteCustomer);
    }

    private void createCustomer(Context ctx) {
        try {
            //Liest den JSON-Request-Body und wandelt ihn in ein JSONObject um.
            JSONObject jsonObject = new JSONObject(ctx.body());
            //Validiert das JSON-Objekt gegen ein JSON-Schema (schemaCustomer), um sicherzustellen, dass es korrekt aufgebaut ist. Wenn es nicht passt, wird eine ValidationException ausgelöst.
            schemaCustomer.validate(jsonObject);

            //Extrahiert das eigentliche Kundenobjekt aus dem JSON unter dem Schlüssel "customer"
            JSONObject jsonCustomer = jsonObject.getJSONObject("customer");

            Customer customer = new Customer();
            if (jsonCustomer.has("id") && !jsonCustomer.isNull("id")) {
                customer.setId(UUID.fromString(jsonCustomer.getString("id")));
            } else {
                customer.setId(UUID.randomUUID());
            }
            customer.setFirstName(jsonCustomer.getString("firstName"));
            customer.setLastName(jsonCustomer.getString("lastName"));
            customer.setGender(Customer.Gender.valueOf(jsonCustomer.getString("gender")));
            if (jsonCustomer.has("birthDate") && !jsonCustomer.isNull("birthDate")) {
                customer.setBirthDate(LocalDate.parse(jsonCustomer.getString("birthDate")));
            }

            customerDao.createCustomer(customer);

            ctx.status(201).json(customer);

            /*ctx.status(201).result("New customer was created.");
            ctx.json(customer);*/


        } catch (ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e) {
            ctx.status(400).result("Error while trying to create customer. Exception: " + e.getMessage());
        }
    }

    private void updateCustomer(Context ctx) {
        try {
            JSONObject jsonObject = new JSONObject(ctx.body());
            schemaCustomer.validate(jsonObject);

            JSONObject customerJson = jsonObject.getJSONObject("customer");

            if (!customerJson.has("id") || customerJson.isNull("id") || customerJson.getString("id").isBlank()) {
                ctx.status(400).result("Id is missing");
                return;
            }

            UUID id = UUID.fromString(customerJson.getString("id"));

            Customer customerExist = customerDao.readCustomer(id);
            if (customerExist == null) {
                ctx.status(404).result("Customer not found");
                return;
            }

            Customer updatedCustomer = new Customer();
            updatedCustomer.setId(id);
            updatedCustomer.setFirstName(customerJson.getString("firstName"));
            updatedCustomer.setLastName(customerJson.getString("lastName"));
            updatedCustomer.setGender(Customer.Gender.valueOf(customerJson.getString("gender")));
            if (customerJson.has("birthDate") && !customerJson.isNull("birthDate")) {
                updatedCustomer.setBirthDate(LocalDate.parse(customerJson.getString("birthDate")));
            }

            customerDao.updateCustomer(updatedCustomer);
            ctx.status(200).result("Customer was updated");

        } catch (ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e) {
            ctx.status(400).result("Error while trying to create customer. Exception: " + e.getMessage());
        }
    }

    private void readAllCustomers(Context ctx) {
        try {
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

            JSONObject responseObject = new JSONObject();
            responseObject.put("customers", jsonArray);

            schemaCustomerList.validate(responseObject);


            ctx.status(200).json(responseObject.toMap());


        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void readCustomer(Context ctx) {
        try {
            UUID id = UUID.fromString(ctx.pathParam("uuid"));
            Customer customerExist = customerDao.readCustomer(id);
            if (customerExist == null) {
                ctx.status(404).result("Customer not found");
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
            jsonObject.put("customer", customerJson);

            schemaCustomer.validate(jsonObject);
            ctx.status(200).json(jsonObject.toMap());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    //TODO: Not working!
    private void deleteCustomer(Context ctx) {
        try {
            UUID id = UUID.fromString(ctx.pathParam("uuid"));

            Customer customerExist = customerDao.readCustomer(id);
            if (customerExist == null) {
                ctx.status(404).result("Customer not found");
                return;
            }

            List<Reading> allReadings = readingDao.readAllReadings(customerDao);
            List<Reading> readingsForCustomer = new ArrayList<>();
            for (Reading reading : allReadings) {
                if (reading.getCustomer() != null && id.equals(reading.getCustomer().getId())) {
                    readingsForCustomer.add(reading);
                }
            }

            if (readingsForCustomer.isEmpty()) {
                readingsForCustomer = new ArrayList<>();
            }

            customerDao.deleteCustomer(id);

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
            responseJson.put("customer", customerJson);
            responseJson.put("readings", readingsArray);

            schemaCustomerXReading.validate(responseJson);

            ctx.status(200).json(responseJson.toMap());

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


}

