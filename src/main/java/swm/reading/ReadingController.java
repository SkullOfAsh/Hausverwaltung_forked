package swm.reading;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.json.JSONObject;
import swm.customer.CustomerDao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

import swm.common.SchemaValidator;
import swm.database.IDatabaseConnection;

public class ReadingController {

    private final ReadingDao readingDao;
    private final CustomerDao customerDao;

    /**
     * Initializes the controller with DAOs using a database connection.
     *
     * @param dbConnection Database connection provider
     * @throws SQLException if the connection is invalid
     */
    public ReadingController(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
        this.readingDao = new ReadingDao(connection);
    }

    /**
     * Registers all REST endpoints for Reading operations.
     *
     * @param app Javalin application instance
     */
    public void registerRoutes(Javalin app) {
        app.get("/readings/{uuid}", this::getReadingByUuid);
        app.get("/readings", this::getReadingsByFilters);
        app.post("/readings", this::postReading);
        app.put("/readings/{uuid}", this::putReading);
        app.delete("/readings/{uuid}", this::deleteReading);
    }

    /**
     * Parses the UUID path parameter or sends a 400 error if the format is invalid.
     *
     * @param ctx Javalin context containing the path parameter
     * @return Parsed UUID or null if parsing failed (in which case an error response has been sent)
     */
    private UUID parseUuidOrSendError(Context ctx) {
        try {
            return UUID.fromString(ctx.pathParam("uuid"));
        } catch (IllegalArgumentException e) {
            sendError(ctx, 400, "Invalid UUID format");
            return null;
        }
    }

    /**
     * Validates the request body against a JSON schema and returns the deserialized object.
     *
     * @param ctx        Javalin context containing the request body
     * @param clazz      Target class to deserialize the body into
     * @param schemaName Name of the JSON schema to validate against
     * @param <T>        Type of the deserialized object
     * @return Deserialized object of type T
     * @throws org.json.JSONException if construction of the JSON object fails
     */
    private <T> T validateAndReturn(Context ctx, Class<T> clazz, String schemaName) {
        T obj = ctx.bodyAsClass(clazz);
        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject(obj), schemaName, ctx);
        return obj;
    }

    /**
     * Sends a JSON error response with the given HTTP status and message.
     *
     * @param ctx     Javalin context used to send the response
     * @param status  HTTP status code to send
     * @param message Error message to include in the response body
     */
    private void sendError(Context ctx, int status, String message) {
        ctx.status(status);
        ctx.contentType("application/json");
        ctx.result(new JSONObject().put("error", message).toString());
    }

    /**
     * Checks whether a Reading object is null and sends a 404 response if so.
     *
     * @param ctx     Javalin context used to send the response
     * @param reading Reading object to check
     * @return true if the reading was null and a 404 was sent, false otherwise
     */
    private boolean handleReadingNotFound(Context ctx, Reading reading) {
        if (reading == null) {
            sendError(ctx, 404, "Reading not found");
            return true;
        }
        return false;
    }

    /**
     * Parses a date query parameter or returns a default value.
     *
     * @param ctx          Javalin context containing the query parameter
     * @param paramName    Name of the query parameter to parse
     * @param defaultValue Value to return if the parameter is missing or empty
     * @return Parsed LocalDate or the provided defaultValue
     * @throws IllegalArgumentException if the date format is invalid (expected yyyy-MM-dd)
     */
    private LocalDate parseDate(Context ctx, String paramName, LocalDate defaultValue) {
        String dateParam = ctx.queryParam(paramName);
        if (dateParam == null || dateParam.isEmpty()) return defaultValue;
        try {
            return LocalDate.parse(dateParam);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid date format for " + paramName + ", expected yyyy-MM-dd"
            );
        }
    }

    /**
     * Handles GET /readings/{uuid}: retrieves a single Reading by UUID, validates its schema and returns it.
     *
     * @param ctx Javalin context for the request and response
     * @throws SQLException if a database access error occurs
     */
    private void getReadingByUuid(Context ctx) throws SQLException {
        UUID uuid = parseUuidOrSendError(ctx);
        if (uuid == null) return;

        Reading reading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, reading)) return;

        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject(reading), "reading.json", ctx);

        ctx.status(200).contentType("application/json").json(reading);
    }

    /**
     * Handles GET /readings with optional filters: customer, start, end, kindOfMeter.
     * Parses and validates query parameters, fetches readings and validates the response schema.
     *
     * @param ctx Javalin context for the request and response
     * @throws SQLException if a database access error occurs
     */
    private void getReadingsByFilters(Context ctx) throws SQLException {
        UUID customerId = null;
        String customerParam = ctx.queryParam("customer");

        if (customerParam != null && !customerParam.isEmpty()) {
            try {
                customerId = UUID.fromString(customerParam);
            } catch (IllegalArgumentException e) {
                sendError(ctx, 400, "Invalid customer UUID format");
                return;
            }
        }

        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = parseDate(ctx, "start", null);
            endDate = parseDate(ctx, "end", LocalDate.now());
        } catch (IllegalArgumentException e) {
            sendError(ctx, 400, "Invalid date format");
            return;
        }

        String kindOfMeter = ctx.queryParam("kindOfMeter");
        List<Reading> readings = readingDao.getFilteredReadings(customerDao, customerId, startDate, endDate, kindOfMeter);

        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject().put("readings", readings), "readings.json", ctx);

        ctx.status(200).contentType("application/json").json(readings);
    }

    /**
     * Handles POST /readings: validates request body, creates a new Reading and returns it.
     *
     * @param ctx Javalin context for the request and response
     */
    private void postReading(Context ctx) {
        Reading reading = validateAndReturn(ctx, Reading.class, "reading.json");

        try {
            Reading result = readingDao.createReading(reading, customerDao);
            ctx.status(201).contentType("application/json").json(result);
        } catch (SQLException e) {
            sendError(ctx, 400, "Failed to create reading: " + e.getMessage());
        }
    }

    /**
     * Handles PUT /readings/{uuid}: validates UUID and body, updates an existing Reading.
     *
     * @param ctx Javalin context for the request and response
     * @throws SQLException if a database access error occurs
     */
    private void putReading(Context ctx) throws SQLException {
        UUID uuid = parseUuidOrSendError(ctx);
        if (uuid == null) return;

        Reading existing = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, existing)) return;

        Reading reading = validateAndReturn(ctx, Reading.class, "reading.json");

        try {
            readingDao.updateReading(uuid, reading, customerDao);
            ctx.status(200).contentType("text/plain").result("Reading updated successfully");
        } catch (SQLException e) {
            sendError(ctx, 400, "Failed to update reading: " + e.getMessage());
        }
    }

    /**
     * Handles DELETE /readings/{uuid}: validates UUID, confirms existence, validates schema and deletes the Reading.
     *
     * @param ctx Javalin context for the request and response
     * @throws SQLException if a database access error occurs
     */
    private void deleteReading(Context ctx) throws SQLException {
        UUID uuid = parseUuidOrSendError(ctx);
        if (uuid == null) return;

        Reading reading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, reading)) return;

        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject(reading), "reading.json", ctx);

        try {
            readingDao.deleteReading(uuid);
            ctx.status(200).contentType("application/json")
                    .result(new JSONObject().put("message", "Reading deleted successfully").toString());
        } catch (SQLException e) {
            sendError(ctx, 400, "Failed to delete reading: " + e.getMessage());
        }
    }
}
