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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import io.javalin.http.Context;

import org.json.JSONObject;
import org.json.JSONTokener;


public class CustomerController {
    private final CustomerDao customerDao;
    private final ReadingDao readingDao;
    private final Schema schemaCustomer;
    private final Schema schemaCustomerList;
    private final Schema schemaCustomerXReading;

    public CustomerController(Connection connection, Schema schemaCustomer, Schema schemaCustomerList, Schema schemaCustomerXReading) {
        this.customerDao = new CustomerDao(connection);
        this.readingDao = new ReadingDao(connection);
        this.schemaCustomer = loadSchemaCustomer("schemas/customer.json");
        this.schemaCustomerList = loadSchemaCustomer("schemas/customers.json");
        this.schemaCustomerXReading = loadSchemaCustomer("schemas/customerXReading.json");
    }

    private Schema loadSchemaCustomer(String schemaPath){
        try(InputStream inputStream = getClass().getClassLoader().getResourceAsStream(schemaPath)) {
            if (inputStream == null){
                throw new RuntimeException("Could not find schema data.");
            }
            JSONObject jsonObject = new JSONObject(new JSONTokener(inputStream));
            return SchemaLoader.load(jsonObject);
        }catch (Exception e) {
            throw new RuntimeException("Error loading JSON Schema: " + e.getMessage());
        }
    }

    public void registerRoutes(Javalin app){
        app.post("/customer", this::createCustomer);
        app.put("/customer", this::updateCustomer);
        app.get("/customer", this::readAllCustomers);
        app.get("/customers/{uuid}", this::readCustomer);
        app.delete("/customers/{uuid}", this::deleteCustomer);
    }

    private void createCustomer(Context ctx){
        try {
            //Liest den JSON-Request-Body und wandelt ihn in ein JSONObject um.
            JSONObject jsonObject = new JSONObject(ctx.body());
            //Validiert das JSON-Objekt gegen ein JSON-Schema (schemaCustomer), um sicherzustellen, dass es korrekt aufgebaut ist. Wenn es nicht passt, wird eine ValidationException ausgelöst.
            schemaCustomer.validate(jsonObject);

            //Extrahiert das eigentliche Kundenobjekt aus dem JSON unter dem Schlüssel "customer"
            JSONObject jsonCustomer = jsonObject.getJSONObject("customer");

            Customer customer = new Customer();
            if (jsonCustomer.has("id") && !jsonCustomer.isNull("id")){
                customer.setId(UUID.fromString(jsonCustomer.getString("id")));
            }else {
                customer.setId(UUID.randomUUID());
            }
            customer.setFirstName(jsonCustomer.getString("firstName"));
            customer.setLastName(jsonCustomer.getString("lastName"));
            customer.setGender(Customer.Gender.valueOf(jsonCustomer.getString("gender")));
            if (jsonCustomer.has("birthDate") && !jsonCustomer.isNull("birthDate")){
                customer.setBirthDate(LocalDate.parse(jsonCustomer.getString("birthDate")));
            }

            customerDao.createCustomer(customer);

            ctx.status(201).result("New customer was created.");
            ctx.json(customer);



        } catch (ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e){
            ctx.status(400).result("Error while trying to create customer. Exception: " + e.getMessage());
        }
    }

    private void updateCustomer(Context ctx){

    }

    /*
    private void updateCustomer(Context ctx){
        try {
            JSONObject jsonObject = new JSONObject(ctx.body());
            schemaCustomer.validate(jsonObject);

            JSONObject objectCustomer = jsonObject.getJSONObject("customer");

            if (!objectCustomer.has("id") || objectCustomer.isNull("id") || objectCustomer.getString("id").isBlank()) {
                ctx.status(400).result("ID ist missing.");
                return;
            }

            UUID id = UUID.fromString(objectCustomer.getString("id"));

            Customer customerExist = customerDao.readCustomer(id);
            if (customerExist == null) {
                ctx.status(404).result("Customer not found");
                return;
            }

            Customer customerUpdate = new Customer();

            customerUpdate.setId(id);
            customerUpdate.setFirstName(objectCustomer.getString("firstName"));
            customerUpdate.setLastName(objectCustomer.getString("lastName"));
            customerUpdate.setGender(Customer.Gender.valueOf(objectCustomer.getString("gender")));
            if (objectCustomer.has("birthDate") && !objectCustomer.isNull("birthDate")) {
                customerUpdate.setBirthDate(java.time.LocalDate.parse(objectCustomer.getString("birthDate")));
            }

            customerDao.updateCustomer(customerUpdate);

            ctx.status(200).result("Customer was updated");
        } catch (org.everit.json.schema.ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e){
            ctx.status(400).result("Error while trying to create customer. Exception: " + e.getMessage());
        }
    }*/

    private void readAllCustomers(Context ctx){
        try {
            List<Customer> customerList = customerDao.readAllCustomers();
            JSONArray jsonArray = new JSONArray();

            for (Customer customer : customerList){
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("id", customer.getId().toString());
                jsonObject.put("firstName", customer.getFirstName());
                jsonObject.put("lastName", customer.getLastName());
                jsonObject.put("gender", customer.getGender().name());
                if (customer.getBirthDate() != null) {
                    jsonObject.put("birthDate", customer.getBirthDate().toString());
                } else {
                    jsonObject.put("birthDate", JSONObject.NULL);
                }

                jsonArray.put(jsonObject);
            }

            JSONObject responseObject = new JSONObject();
            responseObject.put("customers", jsonArray);

            schemaCustomerList.validate(responseObject);

            ctx.status(200).json(responseObject.toMap());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void readCustomer(Context ctx){
        try {
            UUID id = UUID.fromString(ctx.pathParam("uuid"));

            Customer customer = customerDao.readCustomer(id);
            if (customer == null) {
                ctx.status(404).result("Customer not found");
                return;
            }

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("id", customer.getId().toString());
            jsonObject.put("firstName", customer.getFirstName());
            jsonObject.put("lastName", customer.getLastName());
            jsonObject.put("gender", customer.getGender().name());
            if (customer.getBirthDate() != null) {
                jsonObject.put("birthDate", customer.getBirthDate().toString());
            } else {
                jsonObject.put("birthDate", JSONObject.NULL);
            }

            JSONObject customerJson = new JSONObject();
            customerJson.put("customer", jsonObject);

            schemaCustomer.validate(customerJson);


            ctx.status(200).json(customerJson.toMap());

        } catch (org.everit.json.schema.ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e){
            ctx.status(400).result("Error while trying to read customer. Exception: " + e.getMessage());
        }
    }

    private void deleteCustomer(Context ctx){
        try {
            UUID id = UUID.fromString(ctx.pathParam("uuid"));

            Customer customer = customerDao.readCustomer(id);
            if (customer == null) {
                ctx.status(404).result("Customer not found");
                return;
            }

            List<Reading> allReadings = readingDao.readAllReadings(customerDao);
            List<Reading> updatedReadings = new ArrayList<>();

            for (Reading reading : allReadings){
                if (reading.getCustomer() != null && id.equals(reading.getCustomer().getId())){
                    reading.setCustomer(null);
                    UUID readingId = reading.getId();
                    readingDao.updateReading(readingId, reading);
                    updatedReadings.add(reading);
                }
            }

            customerDao.deleteCustomer(id);

            JSONObject customerObject = new JSONObject(customer);
            JSONObject readingsObject = new JSONObject(updatedReadings);

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("customer", customerObject);
            jsonObject.put("readings", readingsObject);

            schemaCustomer.validate(jsonObject);


            ctx.status(200).json(jsonObject.toMap());

        } catch (org.everit.json.schema.ValidationException e) {
            ctx.status(400).result("Invalid customer object. Exception: " + e.getMessage());
        } catch (Exception e){
            ctx.status(400).result("Error while trying to delete customer. Exception: " + e.getMessage());
        }
    }

}

